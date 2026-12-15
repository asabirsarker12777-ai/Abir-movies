package com.example.api

import com.example.model.CastMember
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
import com.example.model.CatalogSourceStatus

/**
 * Development-only sample catalog backed by publicly accessible open-license Blender Foundation
 * and Google Media3 test HLS/DASH/MP4 streams so playback, subtitles, seasons, and search can be
 * verified end-to-end when no local moviebox-internal-api FastAPI server is running.
 * Only used in BuildConfig.DEBUG builds.
 */
object DevelopmentCatalogProvider {

    private val items: List<MediaItem> = listOf(
        MediaItem(
            id = "sintel_2010",
            title = "Sintel",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/800px-Sintel_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e2/Sintel-screen-11.jpg/1280px-Sintel-screen-11.jpg",
            releaseYear = "2010",
            rating = 8.4,
            genres = listOf("Fantasy", "Adventure", "Animation"),
            durationMinutes = 15,
            overview = "A wandering warrior named Sintel embarks on a perilous quest across frozen peaks and ancient cities to reunite with Scales, a baby dragon she rescued and lost.",
            qualityBadges = listOf("4K", "HLS", "MP4", "HDR"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "tears_of_steel_2012",
            title = "Tears of Steel",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/70/Tears_of_Steel_poster.jpg/800px-Tears_of_Steel_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/49/Tears_of_Steel_01.jpg/1280px-Tears_of_Steel_01.jpg",
            releaseYear = "2012",
            rating = 8.1,
            genres = listOf("Sci-Fi", "Action", "Cyberpunk"),
            durationMinutes = 12,
            overview = "In a dystopian Amsterdam overrun by biomechanical machines, a team of warriors and scientists stages a desperate stand inside Oude Kerk to rewrite the past.",
            qualityBadges = listOf("1080P", "DASH", "HLS"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "big_buck_bunny_2008",
            title = "Big Buck Bunny",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Big_buck_bunny_poster_big.jpg/800px-Big_buck_bunny_poster_big.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a7/Big_Buck_Bunny_thumbnail_vlc.png/1280px-Big_Buck_Bunny_thumbnail_vlc.png",
            releaseYear = "2008",
            rating = 7.9,
            genres = listOf("Comedy", "Family", "Animation"),
            durationMinutes = 10,
            overview = "A gentle giant rabbit's peaceful forest morning turns into a battle of wits when three mischievous rodents bully the woodland creatures.",
            qualityBadges = listOf("1080P", "HLS", "MP4"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "cosmos_laundromat_2015",
            title = "Cosmos Laundromat",
            mediaType = MediaType.TV_SERIES,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/59/Cosmos_Laundromat_-_First_Cycle_poster.jpg/800px-Cosmos_Laundromat_-_First_Cycle_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/22/Cosmos_Laundromat_still.jpg/1280px-Cosmos_Laundromat_still.jpg",
            releaseYear = "2015",
            rating = 8.6,
            genres = listOf("Sci-Fi", "Mystery", "Series"),
            durationMinutes = 42,
            overview = "On a desolate island, a discouraged sheep named Franck encounters a mysterious salesman offering the chance to live infinite alternate lifetimes.",
            qualityBadges = listOf("1080P", "HLS", "5.1"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "spring_2019",
            title = "Spring",
            mediaType = MediaType.ANIME,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/Spring_-_Blender_Open_Movie_poster.jpg/800px-Spring_-_Blender_Open_Movie_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/1/12/Spring_-_Blender_Open_Movie_01.jpg/1280px-Spring_-_Blender_Open_Movie_01.jpg",
            releaseYear = "2019",
            rating = 8.8,
            genres = listOf("Fantasy", "Anime", "Adventure"),
            durationMinutes = 24,
            overview = "A young shepherdess and her loyal hound descend through misty mountain cliffs to awaken ancient spirits guarding the arrival of spring.",
            qualityBadges = listOf("4K", "HLS", "SUB"),
            country = "International"
        ),
        MediaItem(
            id = "elephants_dream_2006",
            title = "Elephants Dream",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e4/Elephants_Dream_poster.jpg/800px-Elephants_Dream_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/Elephants_Dream_s5_proog.jpg/1280px-Elephants_Dream_s5_proog.jpg",
            releaseYear = "2006",
            rating = 7.7,
            genres = listOf("Surreal", "Sci-Fi", "Drama"),
            durationMinutes = 11,
            overview = "Two travelers navigate an ever-shifting mechanical labyrinth where imagination bends reality and trust fractures under pressure.",
            qualityBadges = listOf("1080P", "MP4"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "agent_327_series",
            title = "Agent 327: Operation Barbershop",
            mediaType = MediaType.TV_SERIES,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/50/Agent_327_Operation_Barbershop_poster.jpg/800px-Agent_327_Operation_Barbershop_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3c/Agent_327_still.jpg/1280px-Agent_327_still.jpg",
            releaseYear = "2017",
            rating = 8.5,
            genres = listOf("Action", "Espionage", "Thriller"),
            durationMinutes = 28,
            overview = "Secret operative Hendrik IJzerbroot uncovers a subterranean syndicate concealed beneath an unassuming Amsterdam barbershop.",
            qualityBadges = listOf("1080P", "HLS", "DASH"),
            country = "Netherlands"
        ),
        MediaItem(
            id = "charge_2022",
            title = "Charge: Chronicles",
            mediaType = MediaType.TV_SERIES,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/70/Tears_of_Steel_poster.jpg/800px-Tears_of_Steel_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/49/Tears_of_Steel_01.jpg/1280px-Tears_of_Steel_01.jpg",
            releaseYear = "2022",
            rating = 8.7,
            genres = listOf("Sci-Fi", "Action", "Drama"),
            durationMinutes = 35,
            overview = "In an energy-starved metropolis, a scavenger infiltrates a heavily fortified reactor tower where each floor guards a forgotten truth.",
            qualityBadges = listOf("4K", "HLS", "HDR"),
            country = "International"
        ),
        MediaItem(
            id = "sprite_fright_2021",
            title = "Sprite Fright",
            mediaType = MediaType.ANIME,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/Spring_-_Blender_Open_Movie_poster.jpg/800px-Spring_-_Blender_Open_Movie_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/1/12/Spring_-_Blender_Open_Movie_01.jpg/1280px-Spring_-_Blender_Open_Movie_01.jpg",
            releaseYear = "2021",
            rating = 8.3,
            genres = listOf("Comedy", "Fantasy", "Anime"),
            durationMinutes = 22,
            overview = "A rowdy band of teenage hikers stumbles into an enchanted woodland where tiny forest sprites defend their territory with chaotic magic.",
            qualityBadges = listOf("1080P", "HLS", "MP4"),
            country = "International"
        ),
        MediaItem(
            id = "coffee_run_2020",
            title = "Coffee Run",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/800px-Sintel_poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e2/Sintel-screen-11.jpg/1280px-Sintel-screen-11.jpg",
            releaseYear = "2020",
            rating = 7.8,
            genres = listOf("Drama", "Mystery"),
            durationMinutes = 8,
            overview = "Fueled by espresso, a runner races through rain-soaked memories where every city corner unlocks another chapter of her life.",
            qualityBadges = listOf("1080P", "MP4"),
            country = "International"
        )
    )

    fun getDiscovery(serverUrl: String, reason: String): HomeCatalog {
        val movies = items.filter { it.mediaType == MediaType.MOVIE }
        val series = items.filter { it.mediaType == MediaType.TV_SERIES }
        val anime = items.filter { it.mediaType == MediaType.ANIME }

        return HomeCatalog(
            heroItems = listOf(items[0], items[1], items[3], items[4]),
            sections = listOf(
                HomeSection("trending", "Trending Now", items.take(6)),
                HomeSection("popular", "Popular Movies", movies),
                HomeSection("latest", "Latest Releases", items.reversed().take(6)),
                HomeSection("top_rated", "Top Rated", items.sortedByDescending { it.rating }),
                HomeSection("recommended", "Recommended For You", items.shuffled().take(6)),
                HomeSection("tv_series", "TV Series", series),
                HomeSection("anime", "Anime", anime),
                HomeSection("recently_added", "Recently Added", items.takeLast(5))
            ),
            sourceStatus = CatalogSourceStatus.DevelopmentFallback(serverUrl, reason)
        )
    }

    fun getAllItems(): List<MediaItem> = items

    fun hasItem(subjectId: String): Boolean = items.any { it.id == subjectId }

    fun search(query: String, typeFilter: MediaType? = null): List<MediaItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val typeOk = typeFilter == null || item.mediaType == typeFilter
            val queryOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) } ||
                item.overview.lowercase().contains(q)
            typeOk && queryOk
        }
    }

    fun getDetail(subjectId: String): MediaDetail {
        val item = items.find { it.id == subjectId } ?: items.first()
        val seasons = if (item.mediaType != MediaType.MOVIE) {
            listOf(
                Season(
                    seasonNumber = 1,
                    title = "Season 1",
                    episodes = listOf(
                        Episode(
                            id = "${item.id}_s1_e1",
                            seasonNumber = 1,
                            episodeNumber = 1,
                            title = "Pilot: First Signal",
                            description = "An unexpected discovery shatters the quiet routine and sets the mission in motion.",
                            thumbnailUrl = item.backdropUrl,
                            durationMinutes = 24
                        ),
                        Episode(
                            id = "${item.id}_s1_e2",
                            seasonNumber = 1,
                            episodeNumber = 2,
                            title = "Fractured Horizon",
                            description = "New allies emerge as the clock ticks down on a critical operation.",
                            thumbnailUrl = items[1].backdropUrl,
                            durationMinutes = 26
                        ),
                        Episode(
                            id = "${item.id}_s1_e3",
                            seasonNumber = 1,
                            episodeNumber = 3,
                            title = "Echoes in Obsidian",
                            description = "Secrets behind the syndicate come into sharp focus during a high-stakes standoff.",
                            thumbnailUrl = items[0].backdropUrl,
                            durationMinutes = 29
                        )
                    )
                ),
                Season(
                    seasonNumber = 2,
                    title = "Season 2",
                    episodes = listOf(
                        Episode(
                            id = "${item.id}_s2_e1",
                            seasonNumber = 2,
                            episodeNumber = 1,
                            title = "Aftermath",
                            description = "Rebuilding from the wreckage leads to an uncharted frontier.",
                            thumbnailUrl = items[4].backdropUrl,
                            durationMinutes = 31
                        ),
                        Episode(
                            id = "${item.id}_s2_e2",
                            seasonNumber = 2,
                            episodeNumber = 2,
                            title = "Final Convergence",
                            description = "All threads collide in a breathtaking season finale.",
                            thumbnailUrl = items[3].backdropUrl,
                            durationMinutes = 35
                        )
                    )
                )
            )
        } else {
            emptyList()
        }

        return MediaDetail(
            item = item,
            director = when (item.id) {
                "sintel_2010" -> "Colin Levy"
                "tears_of_steel_2012" -> "Ian Hubert"
                "big_buck_bunny_2008" -> "Sacha Goedegebure"
                else -> "Ton Roosendaal"
            },
            cast = listOf(
                CastMember("Halina Reijn", "Lead Role"),
                CastMember("Derek de Lint", "Supporting"),
                CastMember("Thom Hoffman", "Ensemble"),
                CastMember("Sergio Hasselbaink", "Ensemble")
            ),
            trailerUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            seasons = seasons,
            relatedItems = items.filter { it.id != item.id }.take(6)
        )
    }

    fun getStreams(subjectId: String): List<StreamSource> {
        return when (subjectId) {
            "tears_of_steel_2012" -> listOf(
                StreamSource(
                    id = "tos_hls",
                    url = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
                    qualityLabel = "1080P HLS",
                    format = StreamFormat.HLS,
                    codec = "H.264",
                    sizeLabel = "Adaptive"
                ),
                StreamSource(
                    id = "tos_dash",
                    url = "https://storage.googleapis.com/wvmedia/clear/h264/tears/tears.mpd",
                    qualityLabel = "1080P DASH",
                    format = StreamFormat.DASH,
                    codec = "H.264",
                    sizeLabel = "Adaptive"
                ),
                StreamSource(
                    id = "tos_mp4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    qualityLabel = "720P MP4",
                    format = StreamFormat.MP4,
                    codec = "H.264",
                    sizeLabel = "185 MB"
                )
            )
            "sintel_2010" -> listOf(
                StreamSource(
                    id = "sintel_hls",
                    url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
                    qualityLabel = "1080P HLS",
                    format = StreamFormat.HLS,
                    codec = "H.264",
                    sizeLabel = "Adaptive"
                ),
                StreamSource(
                    id = "sintel_mp4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    qualityLabel = "720P MP4",
                    format = StreamFormat.MP4,
                    codec = "H.264",
                    sizeLabel = "192 MB"
                )
            )
            "big_buck_bunny_2008" -> listOf(
                StreamSource(
                    id = "bbb_hls",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    qualityLabel = "1080P HLS",
                    format = StreamFormat.HLS,
                    codec = "H.264",
                    sizeLabel = "Adaptive"
                ),
                StreamSource(
                    id = "bbb_mp4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    qualityLabel = "720P MP4",
                    format = StreamFormat.MP4,
                    codec = "H.264",
                    sizeLabel = "158 MB"
                )
            )
            else -> listOf(
                StreamSource(
                    id = "${subjectId}_hls",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    qualityLabel = "1080P HLS",
                    format = StreamFormat.HLS,
                    codec = "H.264",
                    sizeLabel = "Adaptive"
                ),
                StreamSource(
                    id = "${subjectId}_mp4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    qualityLabel = "720P MP4",
                    format = StreamFormat.MP4,
                    codec = "H.264",
                    sizeLabel = "140 MB"
                )
            )
        }
    }

    fun getSubtitles(subjectId: String): List<SubtitleTrack> {
        return if (subjectId == "sintel_2010") {
            listOf(
                SubtitleTrack(
                    id = "en",
                    languageCode = "en",
                    label = "English",
                    url = "https://bitdash-a.akamaihd.net/content/sintel/subtitles/subtitles_en.vtt",
                    mimeType = "text/vtt"
                ),
                SubtitleTrack(
                    id = "es",
                    languageCode = "es",
                    label = "Español",
                    url = "https://bitdash-a.akamaihd.net/content/sintel/subtitles/subtitles_es.vtt",
                    mimeType = "text/vtt"
                )
            )
        } else {
            emptyList()
        }
    }
}
