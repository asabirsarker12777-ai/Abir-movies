package com.example.api

import android.util.Base64
import com.example.model.CastMember
import com.example.model.CatalogSourceStatus
import com.example.model.Episode
import com.example.model.HomeCatalog
import com.example.model.HomeSection
import com.example.model.MediaDetail
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.Season
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.SubtitleTrack
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import java.io.IOException

class ApiParseException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class ParsedLoginResult(
    val token: String?,
    val message: String?
)

data class ParsedStreamsResult(
    val streams: List<StreamSource>
)

/**
 * Defensive JSON parser for moviebox-internal-api payloads built on Moshi dynamic maps/lists.
 * Works identically on Android and JVM tests. Handles direct JSON or {code, data} envelopes,
 * BFF operatingList/banner/customData/subjectList blocks, mixed string/number fields,
 * cover objects vs URL strings, stills arrays, null/missing fields, and bad image URLs.
 */
object MovieBoxJsonParser {

    private val moshi: Moshi = Moshi.Builder().build()
    private val anyAdapter = moshi.adapter(Any::class.java)
    private val yearRegex = Regex("\\b(19\\d{2}|20\\d{2})\\b")

    fun parseLogin(rawJson: String): ParsedLoginResult {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)
        val token = firstNonBlankString(payload, "token", "access_token", "accessToken")
            ?: firstNonBlankString(root, "token", "access_token", "accessToken")
        val msg = firstNonBlankString(payload, "message", "msg", "detail")
            ?: firstNonBlankString(root, "message", "msg", "detail")
        return ParsedLoginResult(token = token, message = msg)
    }

    fun parseDiscovery(rawJson: String, baseUrl: String, latencyMs: Long): HomeCatalog {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)

        val sections = mutableListOf<HomeSection>()
        val bannerHeroItems = mutableListOf<MediaItem>()

        // 1. Parse BFF operatingList / sections / rows
        val sectionsArray = optList(payload, "sections", "operatingList", "rows")
        if (sectionsArray != null) {
            sectionsArray.forEachIndexed { idx, entry ->
                val secObj = asMap(entry) ?: return@forEachIndexed
                val blockType = firstNonBlankString(secObj, "type", "blockType").orEmpty()

                // Banner blocks often wrap items inside secObj.banner.items
                val bannerMap = asMap(secObj["banner"])
                if (bannerMap != null) {
                    val bItems = optList(bannerMap, "items", "list", "subjects", "subjectList")
                    bannerHeroItems.addAll(parseItemList(bItems, baseUrl))
                } else if (blockType.equals("BANNER", ignoreCase = true)) {
                    val bItems = optList(secObj, "items", "list", "subjects", "subjectList")
                    bannerHeroItems.addAll(parseItemList(bItems, baseUrl))
                }

                val customDataMap = asMap(secObj["customData"])
                val secTitle = firstNonBlankString(secObj, "title", "name", "label")
                    ?: customDataMap?.let { firstNonBlankString(it, "title", "name") }
                    ?: "Featured"

                val rawKey = firstNonBlankString(secObj, "key", "id", "slug")
                val normalizedKey = canonicalSectionKey(rawKey, secTitle, idx)

                val rawItems = optList(secObj, "items", "subjects", "subjectList", "list")
                    ?: customDataMap?.let { optList(it, "items", "subjects", "subjectList", "list") }
                val mapped = parseItemList(rawItems, baseUrl)
                if (mapped.isNotEmpty()) {
                    mergeIntoSection(sections, normalizedKey, canonicalTitle(normalizedKey, secTitle), mapped)
                }
            }
        }

        // 2. Parse direct category keys if present at root/data level
        fun addCategoryIfPresent(key: String, title: String, vararg jsonKeys: String) {
            for (jsonKey in jsonKeys) {
                val arr = optList(payload, jsonKey)
                val mapped = parseItemList(arr, baseUrl)
                if (mapped.isNotEmpty()) {
                    mergeIntoSection(sections, key, title, mapped)
                    return
                }
            }
        }

        addCategoryIfPresent("trending", "Trending Movies", "trending", "trendingMovies", "trending_movies", "hot")
        addCategoryIfPresent("popular", "Popular Movies", "popular", "popularMovies", "popular_movies")
        addCategoryIfPresent("latest", "Latest Movies", "latest", "latestMovies", "latest_movies", "newReleases")
        addCategoryIfPresent("top_rated", "Top Rated Movies", "topRated", "top_rated", "topRatedMovies", "highestRated")
        addCategoryIfPresent("recommended", "Recommended", "recommended", "forYou", "for_you")
        addCategoryIfPresent("tv_series", "TV Shows", "tvSeries", "tv_series", "tvShows", "tv_shows", "series")
        addCategoryIfPresent("anime", "Anime", "anime", "animation")
        addCategoryIfPresent("recently_added", "Recently Added", "recentlyAdded", "recently_added")

        // 3. Parse root-level banner/featured arrays or flat item arrays
        val topBannerMap = asMap(payload["banner"])
        val topBannerList = topBannerMap?.let { optList(it, "items", "list", "subjects") }
            ?: optList(payload, "featured", "banner", "hero", "topPicks")
        val parsedTopBanner = parseItemList(topBannerList, baseUrl)
        bannerHeroItems.addAll(parsedTopBanner)

        if (sections.isEmpty()) {
            val fallbackArray = optList(payload, "items", "subjects", "results", "subjectList", "list")
            val mapped = parseItemList(fallbackArray, baseUrl)
            if (mapped.isNotEmpty()) {
                sections.add(HomeSection("trending", "Trending Movies", mapped))
            }
        }

        val hero = bannerHeroItems.distinctBy { it.id }
            .ifEmpty {
                sections.firstOrNull { it.key == "trending" }?.items
                    ?: sections.firstOrNull()?.items.orEmpty()
            }
            .take(5)

        return HomeCatalog(
            heroItems = hero,
            sections = sections,
            sourceStatus = CatalogSourceStatus.LiveApi(baseUrl, latencyMs)
        )
    }

    fun parseSearch(rawJson: String, baseUrl: String): List<MediaItem> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parsed = parseAny(trimmed)
        if (parsed is List<*>) {
            return parseItemList(parsed, baseUrl)
        }
        val root = asMap(parsed) ?: throw ApiParseException("Unexpected JSON structure in search response")
        val payload = unwrapEnvelope(root)
        val arr = optList(payload, "items", "results", "subjects", "subjectList", "list")
            ?: asMap(payload["pager"])?.let { optList(it, "items", "list") }
        return parseItemList(arr, baseUrl)
    }

    fun parseDetail(rawJson: String, fallbackId: String, baseUrl: String): MediaDetail {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)
        val subjectObj = asMap(payload["subject"])
            ?: asMap(payload["detail"])
            ?: payload

        val item = parseSubject(subjectObj, baseUrl, fallbackId, outerWrapper = payload) ?: MediaItem(
            id = fallbackId,
            title = "Untitled",
            mediaType = MediaType.MOVIE,
            posterUrl = "",
            backdropUrl = "",
            releaseYear = "",
            rating = 0.0,
            genres = emptyList(),
            durationMinutes = 0,
            overview = ""
        )

        val staffArray = optList(payload, "cast", "staffList", "stars")
            ?: optList(subjectObj, "cast", "staffList", "stars")

        var resolvedDirector = firstNonBlankString(subjectObj, "director")
            ?: firstNonBlankString(payload, "director")
            ?: ""

        val castMembers = mutableListOf<CastMember>()
        staffArray?.forEach { entry ->
            val m = asMap(entry) ?: return@forEach
            val name = firstNonBlankString(m, "name", "staffName")?.trim().orEmpty()
            if (name.isEmpty()) return@forEach
            val staffType = firstNonBlankString(m, "staffType", "type").orEmpty()
            val role = firstNonBlankString(m, "character", "role", "position").orEmpty()
            if (resolvedDirector.isBlank() &&
                (staffType.equals("director", true) || role.equals("director", true))
            ) {
                resolvedDirector = name
            } else {
                val avatar = ImageUrlSanitizer.sanitize(
                    extractImageUrl(m, "avatar", "avatarUrl", "avatar_url", "photo", "img"),
                    baseUrl
                )
                castMembers.add(CastMember(name, role.ifBlank { "Cast" }, avatar))
            }
        }

        val seasonsArray = optList(payload, "seasons", "seasonList")
            ?: optList(subjectObj, "seasons", "seasonList")
            ?: asMap(payload["resource"])?.let { optList(it, "seasons") }
        val seasons = parseSeasonsList(seasonsArray, item.backdropUrl, baseUrl)

        val relatedArr = optList(payload, "related", "recommendations", "forYou")
            ?: optList(subjectObj, "related")
        val related = parseItemList(relatedArr, baseUrl)

        val trailerRaw = firstNonBlankString(payload, "trailerUrl", "trailer_url")
            ?: firstNonBlankString(subjectObj, "trailerUrl", "trailer_url")
            ?: extractImageUrl(payload, "trailer")
            ?: extractImageUrl(subjectObj, "trailer")
            ?: ""
        val trailerUrl = ImageUrlSanitizer.sanitize(trailerRaw, baseUrl)

        return MediaDetail(
            item = item,
            director = resolvedDirector,
            cast = castMembers,
            trailerUrl = trailerUrl,
            seasons = seasons,
            relatedItems = related
        )
    }

    fun parseEpisodes(rawJson: String, fallbackThumb: String, baseUrl: String): List<Season> {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)
        val seasonsArr = optList(payload, "seasons", "seasonList")
        val fromSeasons = parseSeasonsList(seasonsArr, fallbackThumb, baseUrl)
        if (fromSeasons.isNotEmpty()) return fromSeasons

        val flatArr = optList(payload, "episodes", "list")
        val flatEpisodes = parseEpisodesList(flatArr, 1, fallbackThumb, baseUrl)
        return if (flatEpisodes.isNotEmpty()) listOf(Season(1, "Season 1", flatEpisodes)) else emptyList()
    }

    fun parseStreams(rawJson: String, baseUrl: String): ParsedStreamsResult {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)

        val list = mutableListOf<StreamSource>()
        val rawVariants = optList(payload, "streams", "downloads", "list", "playInfo")

        rawVariants?.forEachIndexed { idx, entry ->
            val v = asMap(entry) ?: return@forEachIndexed
            val rawUrl = firstNonBlankString(v, "url", "streamUrl", "playUrl").orEmpty()
            val safeUrl = resolveStreamUrl(rawUrl, firstNonBlankString(v, "signCookie"), baseUrl)
            if (safeUrl.isEmpty()) return@forEachIndexed
            val id = firstNonBlankString(v, "id") ?: "stream_$idx"
            val quality = firstNonBlankString(v, "resolution", "quality", "definition") ?: "Auto"
            val fmtHint = firstNonBlankString(v, "format", "type")
            val codec = firstNonBlankString(v, "codec").orEmpty()
            val size = firstNonBlankString(v, "size", "sizeStr").orEmpty()
            val headersMap = parseStringMap(asMap(v["headers"]))
            list.add(
                StreamSource(
                    id = id,
                    url = safeUrl,
                    qualityLabel = quality,
                    format = detectStreamFormat(safeUrl, fmtHint),
                    codec = codec,
                    sizeLabel = size,
                    headers = headersMap
                )
            )
        }

        if (list.isEmpty()) {
            val directUrl = firstNonBlankString(payload, "url", "streamUrl", "playUrl").orEmpty()
            val safeDirect = resolveStreamUrl(directUrl, firstNonBlankString(payload, "signCookie"), baseUrl)
            if (safeDirect.isNotEmpty()) {
                list.add(
                    StreamSource(
                        id = "primary",
                        url = safeDirect,
                        qualityLabel = "Default",
                        format = detectStreamFormat(safeDirect, firstNonBlankString(payload, "format"))
                    )
                )
            }
        }

        return ParsedStreamsResult(list)
    }

    fun parseSubtitles(rawJson: String, baseUrl: String): List<SubtitleTrack> {
        val root = parseRootMap(rawJson)
        val payload = unwrapEnvelope(root)
        val arr = optList(payload, "subtitles", "captions", "list") ?: return emptyList()

        val tracks = mutableListOf<SubtitleTrack>()
        arr.forEachIndexed { idx, entry ->
            val s = asMap(entry) ?: return@forEachIndexed
            val rawUrl = firstNonBlankString(s, "url", "subUrl").orEmpty()
            val url = ImageUrlSanitizer.sanitize(rawUrl, baseUrl)
            if (url.isEmpty()) return@forEachIndexed
            val id = firstNonBlankString(s, "id") ?: "sub_$idx"
            val lan = firstNonBlankString(s, "lan", "language", "lang") ?: "en"
            val label = firstNonBlankString(s, "lanName", "label", "name") ?: lan.uppercase()
            val fmt = firstNonBlankString(s, "format")
            val mime = if (url.endsWith(".srt", true) || fmt.equals("srt", true)) {
                "application/x-subrip"
            } else {
                "text/vtt"
            }
            tracks.add(SubtitleTrack(id = id, languageCode = lan, label = label, url = url, mimeType = mime))
        }
        return tracks
    }

    fun countPosterStats(items: List<MediaItem>): Pair<Int, Int> {
        if (items.isEmpty()) return 0 to 0
        val distinct = items.distinctBy { it.id }
        val valid = distinct.count { it.posterUrl.isNotBlank() || it.backdropUrl.isNotBlank() }
        return valid to distinct.size
    }

    private fun mergeIntoSection(
        sections: MutableList<HomeSection>,
        key: String,
        title: String,
        newItems: List<MediaItem>
    ) {
        val existingIdx = sections.indexOfFirst { it.key == key }
        if (existingIdx >= 0) {
            val combined = (sections[existingIdx].items + newItems).distinctBy { it.id }
            sections[existingIdx] = sections[existingIdx].copy(items = combined)
        } else {
            sections.add(HomeSection(key, title, newItems.distinctBy { it.id }))
        }
    }

    private fun canonicalSectionKey(rawKey: String?, title: String, idx: Int): String {
        val normalized = (rawKey ?: title).lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return when {
            normalized.contains("trend") || normalized == "hot" || normalized.contains("hot_movie") -> "trending"
            normalized.contains("popular") || normalized.contains("most_watch") -> "popular"
            normalized.contains("latest") || normalized.contains("new_release") || normalized == "new" -> "latest"
            normalized.contains("top_rated") || normalized.contains("toprated") || normalized.contains("highest") -> "top_rated"
            normalized.contains("recommend") || normalized.contains("for_you") -> "recommended"
            normalized.contains("tv") || normalized.contains("series") || normalized.contains("drama") -> "tv_series"
            normalized.contains("anime") || normalized.contains("anim") -> "anime"
            normalized.contains("recent") -> "recently_added"
            normalized.isNotBlank() -> normalized
            else -> "section_$idx"
        }
    }

    private fun canonicalTitle(key: String, fallbackTitle: String): String {
        return when (key) {
            "trending" -> "Trending Movies"
            "popular" -> "Popular Movies"
            "latest" -> "Latest Movies"
            "top_rated" -> "Top Rated Movies"
            "tv_series" -> "TV Shows"
            "anime" -> "Anime"
            else -> fallbackTitle
        }
    }

    private fun parseAny(rawJson: String): Any? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) throw ApiParseException("Server returned an empty response body")
        if (trimmed.startsWith("<")) {
            throw ApiParseException("Server returned HTML instead of JSON API data. Verify the URL points to the deployed FastAPI backend.")
        }
        return try {
            anyAdapter.fromJson(trimmed)
        } catch (e: JsonDataException) {
            throw ApiParseException("Server returned invalid JSON format", e)
        } catch (e: IOException) {
            throw ApiParseException("Server returned malformed JSON", e)
        } catch (e: Exception) {
            throw ApiParseException("Failed to parse JSON response", e)
        }
    }

    private fun parseRootMap(rawJson: String): Map<String, Any?> {
        return asMap(parseAny(rawJson))
            ?: throw ApiParseException("Expected JSON object in response")
    }

    private fun unwrapEnvelope(root: Map<String, Any?>): Map<String, Any?> {
        val rawCode = root["code"]
        if (rawCode != null) {
            val code = parseSafeInt(rawCode, 0)
            if (code != 0 && code != 200) {
                val msg = firstNonBlankString(root, "message", "msg", "detail") ?: "API error code $code"
                throw ApiParseException(msg)
            }
        }
        val dataObj = asMap(root["data"])
        if (dataObj != null) return dataObj
        return root
    }

    private fun parseItemList(arr: List<*>?, baseUrl: String): List<MediaItem> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { entry ->
            val obj = asMap(entry) ?: return@mapNotNull null
            parseSubject(obj, baseUrl)
        }
    }

    private fun parseSubject(
        obj: Map<String, Any?>,
        baseUrl: String,
        fallbackId: String? = null,
        outerWrapper: Map<String, Any?>? = null
    ): MediaItem? {
        // BFF banner/operatingList items often nest the actual media fields inside "subject"
        val nestedSubject = asMap(obj["subject"]) ?: asMap(obj["detail"])
        val primary = nestedSubject ?: obj
        val outer = outerWrapper ?: if (nestedSubject != null) obj else null

        val id = firstNonBlankString(primary, "subjectId", "subject_id", "id", "detailPath")
            ?: outer?.let { firstNonBlankString(it, "subjectId", "subject_id", "id", "detailPath") }
            ?: fallbackId
            ?: return null

        val title = firstNonBlankString(primary, "title", "name", "subjectName", "mediaName")
            ?: outer?.let { firstNonBlankString(it, "title", "name", "subjectName") }
            ?: "Untitled"

        val rawType = firstNonBlankString(primary, "subjectType", "subject_type", "type", "mediaType")
            ?: outer?.let { firstNonBlankString(it, "subjectType", "subject_type", "type") }

        val rawPoster = extractImageUrl(
            primary,
            "poster", "posterUrl", "poster_url", "posterPath", "poster_path",
            "cover", "coverUrl", "cover_url", "verticalCover", "thumb", "thumbnail",
            "pic", "img", "image", "backdrop"
        ) ?: outer?.let {
            extractImageUrl(it, "poster", "posterUrl", "cover", "image", "pic", "img")
        }

        val rawBackdrop = extractImageUrl(
            primary,
            "backdrop", "backdropUrl", "backdrop_url", "backdropPath", "backdrop_path",
            "stills", "banner", "horizontalCover"
        ) ?: outer?.let {
            extractImageUrl(it, "image", "backdrop", "banner", "stills")
        } ?: extractImageUrl(primary, "cover", "image", "poster")
            ?: outer?.let { extractImageUrl(it, "cover") }

        val posterUrl = ImageUrlSanitizer.sanitize(rawPoster, baseUrl)
        val backdropUrl = ImageUrlSanitizer.sanitize(rawBackdrop, baseUrl).ifEmpty { posterUrl }
        val finalPoster = posterUrl.ifEmpty { backdropUrl }

        val releaseRaw = firstNonBlankString(
            primary,
            "releaseDate", "release_date", "releaseTime", "release_time", "year", "publishTime"
        ).orEmpty()
        val releaseYear = yearRegex.find(releaseRaw)?.value ?: releaseRaw.take(4)

        val rating = parseSafeDouble(primary["rating"])
            ?: parseSafeDouble(primary["imdbRatingValue"])
            ?: parseSafeDouble(primary["imdb_rating"])
            ?: parseSafeDouble(primary["score"])
            ?: parseSafeDouble(primary["voteAverage"])
            ?: parseSafeDouble(primary["vote_average"])
            ?: 0.0

        val genres = parseGenres(primary)
        val rawDuration = parseSafeInt(primary["duration"], parseSafeInt(primary["runtime"], 0))
        val duration = if (rawDuration > 300) rawDuration / 60 else rawDuration
        val overview = firstNonBlankString(
            primary,
            "description", "overview", "synopsis", "summary", "intro"
        ).orEmpty()
        val qualities = parseStringArray(primary["qualities"] as? List<*>)
        val country = firstNonBlankString(primary, "countryName", "country", "region").orEmpty()

        return MediaItem(
            id = id,
            title = title,
            mediaType = MediaType.fromRaw(rawType),
            posterUrl = finalPoster,
            backdropUrl = backdropUrl,
            releaseYear = releaseYear,
            rating = rating.coerceIn(0.0, 10.0),
            genres = genres,
            durationMinutes = duration.coerceAtLeast(0),
            overview = overview,
            qualityBadges = qualities,
            country = country
        )
    }

    private fun parseSeasonsList(arr: List<*>?, fallbackThumb: String, baseUrl: String): List<Season> {
        if (arr == null) return emptyList()
        return arr.mapIndexedNotNull { idx, entry ->
            val sObj = asMap(entry) ?: return@mapIndexedNotNull null
            val sNum = parseSafeInt(sObj["se"], parseSafeInt(sObj["season"], idx + 1))
            val title = firstNonBlankString(sObj, "title", "name") ?: "Season $sNum"
            val eps = parseEpisodesList(sObj["episodes"] as? List<*>, sNum, fallbackThumb, baseUrl)
            Season(seasonNumber = sNum, title = title, episodes = eps)
        }
    }

    private fun parseEpisodesList(
        arr: List<*>?,
        defaultSeason: Int,
        fallbackThumb: String,
        baseUrl: String
    ): List<Episode> {
        if (arr == null) return emptyList()
        return arr.mapIndexedNotNull { idx, entry ->
            val eObj = asMap(entry) ?: return@mapIndexedNotNull null
            val sNum = parseSafeInt(eObj["se"], parseSafeInt(eObj["season"], defaultSeason))
            val eNum = parseSafeInt(eObj["ep"], parseSafeInt(eObj["episode"], idx + 1))
            val id = firstNonBlankString(eObj, "id") ?: "s${sNum}_e${eNum}"
            val title = firstNonBlankString(eObj, "title", "name") ?: "Episode $eNum"
            val desc = firstNonBlankString(eObj, "description", "overview", "synopsis").orEmpty()
            val rawThumb = extractImageUrl(eObj, "thumbnail", "thumbnailUrl", "thumbnail_url", "cover", "stills", "image")
            val thumb = ImageUrlSanitizer.sanitize(rawThumb, baseUrl).ifEmpty { fallbackThumb }
            val duration = parseSafeInt(eObj["duration"], 24).coerceAtLeast(1)
            Episode(
                id = id,
                seasonNumber = sNum,
                episodeNumber = eNum,
                title = title,
                description = desc,
                thumbnailUrl = thumb,
                durationMinutes = duration
            )
        }
    }

    private fun resolveStreamUrl(rawUrl: String, signCookie: String?, baseUrl: String): String {
        val sanitizedDirect = ImageUrlSanitizer.sanitize(rawUrl, baseUrl)
        if (!signCookie.isNullOrBlank() && signCookie.contains("urlprefix=")) {
            val decoded = decodeUrlPrefix(signCookie)
            if (!decoded.isNullOrBlank()) {
                val candidate = if (decoded.endsWith("/")) "${decoded}index.m3u8" else "$decoded/index.m3u8"
                val sanitizedCookieUrl = ImageUrlSanitizer.sanitize(candidate, baseUrl)
                if (sanitizedCookieUrl.isNotEmpty()) return sanitizedCookieUrl
            }
        }
        return sanitizedDirect
    }

    private fun decodeUrlPrefix(signCookie: String): String? {
        return try {
            val match = Regex("urlprefix=([^;&\\s]+)").find(signCookie)?.groupValues?.getOrNull(1) ?: return null
            val bytes = try {
                Base64.decode(match, Base64.DEFAULT)
            } catch (_: Throwable) {
                java.util.Base64.getDecoder().decode(match)
            }
            String(bytes, Charsets.UTF_8).trim().takeIf { it.startsWith("http://") || it.startsWith("https://") }
        } catch (_: Exception) {
            null
        }
    }

    private fun detectStreamFormat(url: String, formatHint: String?): StreamFormat {
        val hint = formatHint?.lowercase().orEmpty()
        val lowerUrl = url.lowercase()
        return when {
            hint.contains("hls") || lowerUrl.contains(".m3u8") -> StreamFormat.HLS
            hint.contains("dash") || lowerUrl.contains(".mpd") -> StreamFormat.DASH
            else -> StreamFormat.MP4
        }
    }

    private fun asMap(value: Any?): Map<String, Any?>? {
        if (value !is Map<*, *>) return null
        val result = LinkedHashMap<String, Any?>(value.size)
        for ((k, v) in value) {
            if (k is String) result[k] = v
        }
        return result
    }

    private fun optList(obj: Map<String, Any?>, vararg keys: String): List<*>? {
        for (key in keys) {
            val v = obj[key]
            if (v is List<*>) return v
        }
        return null
    }

    private fun extractImageUrl(obj: Map<String, Any?>, vararg keys: String): String? {
        for (key in keys) {
            val value = obj[key] ?: continue
            val extracted = extractUrlFromValue(value)
            if (!extracted.isNullOrBlank()) return extracted
        }
        return null
    }

    private fun extractUrlFromValue(value: Any?): String? {
        return when (value) {
            is String -> {
                val trimmed = value.trim()
                if (trimmed.isNotEmpty() && !trimmed.equals("null", true)) trimmed else null
            }
            is Map<*, *> -> {
                val nestedMap = asMap(value) ?: return null
                firstNonBlankString(nestedMap, "url", "src", "imageUrl", "image_url", "path")
            }
            is List<*> -> {
                value.firstNotNullOfOrNull { item -> extractUrlFromValue(item) }
            }
            else -> null
        }
    }

    private fun firstNonBlankString(obj: Map<String, Any?>, vararg keys: String): String? {
        for (key in keys) {
            val value = obj[key] ?: continue
            val str = when (value) {
                is String -> value.trim()
                is Double -> {
                    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
                }
                is Number -> value.toString()
                is Boolean -> value.toString()
                else -> null
            }
            if (!str.isNullOrBlank() && !str.equals("null", ignoreCase = true)) {
                return str
            }
        }
        return null
    }

    private fun parseSafeDouble(value: Any?): Double? {
        return when (value) {
            is Number -> value.toDouble()
            is String -> value.trim().toDoubleOrNull()
            else -> null
        }
    }

    private fun parseSafeInt(value: Any?, default: Int): Int {
        return when (value) {
            is Number -> value.toInt()
            is String -> {
                val trimmed = value.trim()
                trimmed.toIntOrNull()
                    ?: trimmed.toDoubleOrNull()?.toInt()
                    ?: Regex("\\d+").find(trimmed)?.value?.toIntOrNull()
                    ?: default
            }
            else -> default
        }
    }

    private fun parseGenres(obj: Map<String, Any?>): List<String> {
        val arr = (obj["genres"] as? List<*>) ?: (obj["tags"] as? List<*>)
        if (arr != null) return parseStringArray(arr)
        val rawStr = firstNonBlankString(obj, "genre", "tags", "category").orEmpty()
        return rawStr.split(",", "|", "/").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun parseStringArray(arr: List<*>?): List<String> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { item ->
            when (item) {
                is Map<*, *> -> {
                    val m = asMap(item)
                    m?.let { firstNonBlankString(it, "name", "title", "label") }
                }
                else -> {
                    val s = item?.toString()?.trim().orEmpty()
                    if (s.isNotEmpty() && !s.equals("null", true)) s else null
                }
            }
        }
    }

    private fun parseStringMap(obj: Map<String, Any?>?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        for ((k, v) in obj) {
            val str = v?.toString()?.trim().orEmpty()
            if (k.isNotBlank() && str.isNotBlank()) map[k] = str
        }
        return map
    }
}
