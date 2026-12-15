package com.example.repository

import com.example.BuildConfig
import com.example.api.ApiConnectionStatus
import com.example.api.ApiDiagnosticsTracker
import com.example.api.ApiEndpointConfig
import com.example.api.ApiParseException
import com.example.api.DevelopmentCatalogProvider
import com.example.api.LoginRequestDto
import com.example.api.MovieBoxApiService
import com.example.api.MovieBoxJsonParser
import com.example.model.CatalogSourceStatus
import com.example.model.Episode
import com.example.model.HomeCatalog
import com.example.model.MediaDetail
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlaybackBundle
import com.example.model.Season
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ApiHttpException(val statusCode: Int, message: String) : Exception(message)

private data class ParsedPayloadMetrics<T>(
    val value: T,
    val itemCount: Int,
    val validPosters: Int = 0,
    val totalPosterChecks: Int = 0
)

class MediaCatalogRepository(
    private val apiService: MovieBoxApiService,
    private val endpointConfig: ApiEndpointConfig,
    val diagnosticsTracker: ApiDiagnosticsTracker = ApiDiagnosticsTracker(),
    private val requestTimeoutMs: Long = DEFAULT_REQUEST_TIMEOUT_MS,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    companion object {
        const val DEFAULT_REQUEST_TIMEOUT_MS = 10_000L
    }

    fun currentServerUrl(): String = endpointConfig.getBaseUrl()

    fun updateServerUrl(rawUrl: String) {
        endpointConfig.setBaseUrl(rawUrl)
        diagnosticsTracker.updateServerUrl(endpointConfig.getBaseUrl())
    }

    fun getDebugSampleCatalog(): HomeCatalog {
        val url = endpointConfig.getBaseUrl()
        val catalog = DevelopmentCatalogProvider.getDiscovery(
            serverUrl = url,
            reason = "Debug sample catalog loaded"
        )
        val totalCount = (catalog.heroItems + catalog.sections.flatMap { it.items }).distinctBy { it.id }.size
        diagnosticsTracker.markDemoMode(url, totalCount)
        return catalog
    }

    suspend fun loginToServer(identifier: String, password: String): Result<String> = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        executeRequest(
            endpointLabel = "POST /login",
            serverUrl = url,
            allowRetry = false,
            call = {
                apiService.login(
                    LoginRequestDto(
                        email = if (identifier.contains("@")) identifier.trim() else null,
                        phone = if (!identifier.contains("@")) identifier.trim() else null,
                        password = password
                    )
                )
            },
            parse = { raw, _ ->
                val parsed = MovieBoxJsonParser.parseLogin(raw)
                val token = parsed.token
                if (!token.isNullOrBlank()) {
                    endpointConfig.setSessionToken(token)
                    ParsedPayloadMetrics(value = token, itemCount = 1)
                } else {
                    throw ApiHttpException(401, parsed.message ?: "Server returned no session token")
                }
            }
        )
    }

    suspend fun checkApiHealth(): CatalogSourceStatus = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        diagnosticsTracker.markChecking(url)
        val result = fetchDiscovery()
        result.fold(
            onSuccess = { catalog -> catalog.sourceStatus },
            onFailure = { err ->
                CatalogSourceStatus.Unavailable(
                    serverUrl = url,
                    message = err.localizedMessage ?: "Unable to connect to movie service"
                )
            }
        )
    }

    suspend fun fetchDiscovery(): Result<HomeCatalog> = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        executeRequest(
            endpointLabel = "GET /discovery",
            serverUrl = url,
            allowRetry = true,
            call = { apiService.getDiscovery() },
            parse = { raw, elapsedMs ->
                val catalog = MovieBoxJsonParser.parseDiscovery(raw, url, elapsedMs)
                val distinctItems = (catalog.heroItems + catalog.sections.flatMap { it.items }).distinctBy { it.id }
                val (validPosters, totalChecked) = MovieBoxJsonParser.countPosterStats(distinctItems)
                ParsedPayloadMetrics(
                    value = catalog,
                    itemCount = distinctItems.size,
                    validPosters = validPosters,
                    totalPosterChecks = totalChecked
                )
            }
        )
    }

    suspend fun search(
        query: String,
        mediaTypeFilter: MediaType? = null,
        page: Int = 1,
        pageSize: Int = 20
    ): Result<List<MediaItem>> = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        val typeParam = when (mediaTypeFilter) {
            MediaType.MOVIE -> 1
            MediaType.TV_SERIES -> 2
            MediaType.ANIME -> 3
            null -> 0
        }
        val endpoint = "GET /search?keyword=${query.take(24)}&type=$typeParam&page=$page"
        executeRequest(
            endpointLabel = endpoint,
            serverUrl = url,
            allowRetry = true,
            call = { apiService.search(keyword = query, type = typeParam, page = page, pageSize = pageSize) },
            parse = { raw, _ ->
                val list = MovieBoxJsonParser.parseSearch(raw, url)
                val (validPosters, totalChecked) = MovieBoxJsonParser.countPosterStats(list)
                ParsedPayloadMetrics(
                    value = list,
                    itemCount = list.size,
                    validPosters = validPosters,
                    totalPosterChecks = totalChecked
                )
            }
        )
    }

    suspend fun fetchDetail(subjectId: String): Result<MediaDetail> = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        val endpoint = "GET /detail/$subjectId"
        val result = executeRequest(
            endpointLabel = endpoint,
            serverUrl = url,
            allowRetry = true,
            call = { apiService.getDetail(subjectId) },
            parse = { raw, _ ->
                val detail = MovieBoxJsonParser.parseDetail(raw, subjectId, url)
                val (validPosters, totalChecked) = MovieBoxJsonParser.countPosterStats(listOf(detail.item))
                ParsedPayloadMetrics(
                    value = detail,
                    itemCount = 1,
                    validPosters = validPosters,
                    totalPosterChecks = totalChecked
                )
            }
        )

        result.fold(
            onSuccess = { detail ->
                val resolvedSeasons = if (detail.seasons.isEmpty() && detail.item.mediaType != MediaType.MOVIE) {
                    val epRes = executeRequest(
                        endpointLabel = "GET /episodes/$subjectId",
                        serverUrl = url,
                        allowRetry = false,
                        call = { apiService.getEpisodes(subjectId) },
                        parse = { raw, _ ->
                            val seasons = MovieBoxJsonParser.parseEpisodes(raw, detail.item.backdropUrl, url)
                            ParsedPayloadMetrics(
                                value = seasons,
                                itemCount = seasons.sumOf { it.episodes.size }
                            )
                        }
                    )
                    epRes.getOrNull().orEmpty()
                } else {
                    detail.seasons
                }
                Result.success(detail.copy(seasons = resolvedSeasons))
            },
            onFailure = { err ->
                if (BuildConfig.DEBUG && DevelopmentCatalogProvider.hasItem(subjectId)) {
                    Result.success(DevelopmentCatalogProvider.getDetail(subjectId))
                } else {
                    Result.failure(err)
                }
            }
        )
    }

    suspend fun resolvePlaybackBundle(
        detail: MediaDetail,
        seasonNumber: Int = 0,
        episodeNumber: Int = 0
    ): Result<PlaybackBundle> = withContext(ioDispatcher) {
        val url = endpointConfig.getBaseUrl()
        if (BuildConfig.DEBUG && DevelopmentCatalogProvider.hasItem(detail.item.id) &&
            diagnosticsTracker.state.value.isDemoMode
        ) {
            return@withContext Result.success(buildDemoBundle(detail, seasonNumber, episodeNumber))
        }

        coroutineScope {
            val streamsDeferred = async {
                executeRequest(
                    endpointLabel = "GET /stream/${detail.item.id}",
                    serverUrl = url,
                    allowRetry = true,
                    call = { apiService.getStreams(detail.item.id, seasonNumber, episodeNumber) },
                    parse = { raw, _ ->
                        val parsed = MovieBoxJsonParser.parseStreams(raw, url)
                        ParsedPayloadMetrics(value = parsed, itemCount = parsed.streams.size)
                    }
                )
            }
            val subtitlesDeferred = async {
                executeRequest(
                    endpointLabel = "GET /subtitles/${detail.item.id}",
                    serverUrl = url,
                    allowRetry = false,
                    call = { apiService.getSubtitles(detail.item.id, seasonNumber, episodeNumber) },
                    parse = { raw, _ ->
                        val subs = MovieBoxJsonParser.parseSubtitles(raw, url)
                        ParsedPayloadMetrics(value = subs, itemCount = subs.size)
                    }
                ).getOrNull().orEmpty()
            }

            val streamResult = streamsDeferred.await()
            val subs = subtitlesDeferred.await()
            val episodeObj = findEpisode(detail, seasonNumber, episodeNumber)
            val nextEp = findNextEpisode(detail, seasonNumber, episodeNumber)
            val subtitleText = if (episodeObj != null) {
                "S${seasonNumber} E${episodeNumber} • ${episodeObj.title}"
            } else {
                detail.item.releaseYear
            }

            streamResult.fold(
                onSuccess = { parsed ->
                    if (parsed.streams.isEmpty()) {
                        Result.failure(IllegalStateException("No authorized playable stream is available for this title."))
                    } else {
                        Result.success(
                            PlaybackBundle(
                                subjectId = detail.item.id,
                                title = detail.item.title,
                                subtitle = subtitleText,
                                mediaType = detail.item.mediaType,
                                posterUrl = detail.item.posterUrl,
                                backdropUrl = episodeObj?.thumbnailUrl?.ifBlank { detail.item.backdropUrl } ?: detail.item.backdropUrl,
                                seasonNumber = seasonNumber,
                                episodeNumber = episodeNumber,
                                streams = parsed.streams,
                                subtitles = subs,
                                nextEpisode = nextEp
                            )
                        )
                    }
                },
                onFailure = { err ->
                    if (BuildConfig.DEBUG && DevelopmentCatalogProvider.hasItem(detail.item.id)) {
                        Result.success(buildDemoBundle(detail, seasonNumber, episodeNumber))
                    } else {
                        Result.failure(err)
                    }
                }
            )
        }
    }

    private suspend fun <T> executeRequest(
        endpointLabel: String,
        serverUrl: String,
        allowRetry: Boolean,
        call: suspend () -> Response<ResponseBody>,
        parse: (String, Long) -> ParsedPayloadMetrics<T>
    ): Result<T> {
        val urlValidationError = endpointConfig.validateConfiguredUrl()
        if (urlValidationError != null) {
            diagnosticsTracker.recordFailure(
                endpoint = endpointLabel,
                serverUrl = serverUrl,
                status = ApiConnectionStatus.UNCONFIGURED,
                httpStatusCode = null,
                responseTimeMs = null,
                rawErrorMessage = urlValidationError
            )
            return Result.failure(IllegalStateException(urlValidationError))
        }

        val startedAt = System.currentTimeMillis()
        var lastThrowable: Throwable? = null
        val maxAttempts = if (allowRetry) 2 else 1
        diagnosticsTracker.recordRequestAttempt(endpointLabel, serverUrl)

        return try {
            withTimeout(requestTimeoutMs) {
                for (attempt in 1..maxAttempts) {
                    val attemptStart = System.currentTimeMillis()
                    var capturedRawBody: String? = null
                    var capturedCode = 200
                    try {
                        val response = call()
                        val elapsed = (System.currentTimeMillis() - attemptStart).coerceAtLeast(1L)
                        val code = response.code()
                        capturedCode = code
                        if (!response.isSuccessful) {
                            val errBody = runCatching { response.errorBody()?.string() }.getOrNull()
                            val readable = buildString {
                                append("HTTP $code")
                                if (response.message().isNotBlank()) append(" ${response.message()}")
                                if (!errBody.isNullOrBlank()) append(": ${errBody.take(180)}")
                            }
                            val httpErr = ApiHttpException(code, readable)
                            val remainingMs = requestTimeoutMs - (System.currentTimeMillis() - startedAt)
                            if (attempt < maxAttempts && code >= 500 && remainingMs > 3_000L) {
                                lastThrowable = httpErr
                                delay(250)
                                continue
                            }
                            diagnosticsTracker.recordFailure(
                                endpoint = endpointLabel,
                                serverUrl = serverUrl,
                                status = ApiConnectionStatus.HTTP_ERROR,
                                httpStatusCode = code,
                                responseTimeMs = elapsed,
                                rawErrorMessage = readable,
                                rawResponseBody = errBody
                            )
                            return@withTimeout Result.failure(httpErr)
                        }

                        val contentType = response.headers()["Content-Type"]?.lowercase().orEmpty()
                        val rawBody = response.body()?.string().orEmpty()
                        capturedRawBody = rawBody
                        if (contentType.contains("text/html") || rawBody.trimStart().startsWith("<")) {
                            throw ApiParseException(
                                "Endpoint returned HTML ($contentType) instead of JSON. Ensure your URL points to the deployed FastAPI server."
                            )
                        }
                        val metrics = parse(rawBody, elapsed)
                        diagnosticsTracker.recordSuccess(
                            endpoint = endpointLabel,
                            serverUrl = serverUrl,
                            httpStatusCode = code,
                            responseTimeMs = elapsed,
                            itemsReceived = metrics.itemCount,
                            rawResponseBody = rawBody,
                            validPosters = metrics.validPosters,
                            totalItemsForPosters = metrics.totalPosterChecks
                        )
                        return@withTimeout Result.success(metrics.value)
                    } catch (e: TimeoutCancellationException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: ApiParseException) {
                        val elapsed = System.currentTimeMillis() - startedAt
                        diagnosticsTracker.recordParseError(
                            endpoint = endpointLabel,
                            serverUrl = serverUrl,
                            httpStatusCode = capturedCode,
                            responseTimeMs = elapsed,
                            parseErrorMessage = e.message,
                            rawResponseBody = capturedRawBody
                        )
                        return@withTimeout Result.failure(e)
                    } catch (e: ApiHttpException) {
                        val elapsed = System.currentTimeMillis() - startedAt
                        diagnosticsTracker.recordFailure(
                            endpoint = endpointLabel,
                            serverUrl = serverUrl,
                            status = ApiConnectionStatus.HTTP_ERROR,
                            httpStatusCode = e.statusCode,
                            responseTimeMs = elapsed,
                            rawErrorMessage = e.message,
                            rawResponseBody = capturedRawBody
                        )
                        return@withTimeout Result.failure(e)
                    } catch (e: IOException) {
                        lastThrowable = e
                        val remainingMs = requestTimeoutMs - (System.currentTimeMillis() - startedAt)
                        if (attempt < maxAttempts && remainingMs > 3_000L) {
                            delay(250)
                            continue
                        }
                        val elapsed = System.currentTimeMillis() - startedAt
                        val status = classifyIoException(e)
                        diagnosticsTracker.recordFailure(
                            endpoint = endpointLabel,
                            serverUrl = serverUrl,
                            status = status,
                            httpStatusCode = null,
                            responseTimeMs = elapsed,
                            rawErrorMessage = e.localizedMessage ?: status.label
                        )
                        return@withTimeout Result.failure(e)
                    } catch (e: Exception) {
                        val elapsed = System.currentTimeMillis() - startedAt
                        diagnosticsTracker.recordFailure(
                            endpoint = endpointLabel,
                            serverUrl = serverUrl,
                            status = ApiConnectionStatus.NETWORK_UNREACHABLE,
                            httpStatusCode = null,
                            responseTimeMs = elapsed,
                            rawErrorMessage = e.localizedMessage ?: e::class.java.simpleName
                        )
                        return@withTimeout Result.failure(e)
                    }
                }
                val fallbackErr = lastThrowable ?: IOException("Request failed")
                Result.failure(fallbackErr)
            }
        } catch (_: TimeoutCancellationException) {
            val elapsed = System.currentTimeMillis() - startedAt
            val err = SocketTimeoutException("Request timed out after ${requestTimeoutMs / 1000}s")
            diagnosticsTracker.recordFailure(
                endpoint = endpointLabel,
                serverUrl = serverUrl,
                status = ApiConnectionStatus.TIMEOUT,
                httpStatusCode = null,
                responseTimeMs = elapsed,
                rawErrorMessage = err.message
            )
            Result.failure(err)
        }
    }

    private fun classifyIoException(e: IOException): ApiConnectionStatus {
        return when (e) {
            is SocketTimeoutException -> ApiConnectionStatus.TIMEOUT
            is UnknownHostException -> ApiConnectionStatus.NETWORK_UNREACHABLE
            else -> ApiConnectionStatus.NETWORK_UNREACHABLE
        }
    }

    private fun buildDemoBundle(
        detail: MediaDetail,
        seasonNumber: Int,
        episodeNumber: Int
    ): PlaybackBundle {
        val devStreams = DevelopmentCatalogProvider.getStreams(detail.item.id)
        val devSubs = DevelopmentCatalogProvider.getSubtitles(detail.item.id)
        val episodeObj = findEpisode(detail, seasonNumber, episodeNumber)
        val nextEp = findNextEpisode(detail, seasonNumber, episodeNumber)
        val subtitleText = if (episodeObj != null) {
            "S${seasonNumber} E${episodeNumber} • ${episodeObj.title}"
        } else {
            detail.item.releaseYear
        }
        return PlaybackBundle(
            subjectId = detail.item.id,
            title = detail.item.title,
            subtitle = subtitleText,
            mediaType = detail.item.mediaType,
            posterUrl = detail.item.posterUrl,
            backdropUrl = episodeObj?.thumbnailUrl?.ifBlank { detail.item.backdropUrl } ?: detail.item.backdropUrl,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            streams = devStreams,
            subtitles = devSubs,
            nextEpisode = nextEp
        )
    }

    private fun findEpisode(detail: MediaDetail, season: Int, episode: Int): Episode? {
        if (season <= 0 || episode <= 0) return null
        return detail.seasons.find { it.seasonNumber == season }?.episodes?.find { it.episodeNumber == episode }
    }

    private fun findNextEpisode(detail: MediaDetail, season: Int, episode: Int): Episode? {
        if (season <= 0 || episode <= 0) return null
        val allEpisodes = detail.seasons.sortedBy { it.seasonNumber }.flatMap { s ->
            s.episodes.sortedBy { it.episodeNumber }
        }
        val currentIdx = allEpisodes.indexOfFirst { it.seasonNumber == season && it.episodeNumber == episode }
        return if (currentIdx >= 0 && currentIdx + 1 < allEpisodes.size) {
            allEpisodes[currentIdx + 1]
        } else {
            null
        }
    }
}
