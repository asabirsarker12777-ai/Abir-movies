package com.example.model

enum class MediaType(val apiValue: String, val label: String) {
    MOVIE("MOVIE", "Movie"),
    TV_SERIES("TV_SERIES", "TV Series"),
    ANIME("ANIME", "Anime");

    companion object {
        fun fromRaw(raw: String?): MediaType {
            return when (raw?.uppercase()) {
                "TV", "TV_SERIES", "SERIES", "2" -> TV_SERIES
                "ANIME", "3" -> ANIME
                else -> MOVIE
            }
        }
    }
}

data class MediaItem(
    val id: String,
    val title: String,
    val mediaType: MediaType,
    val posterUrl: String,
    val backdropUrl: String,
    val releaseYear: String,
    val rating: Double,
    val genres: List<String>,
    val durationMinutes: Int,
    val overview: String,
    val qualityBadges: List<String> = emptyList(),
    val country: String = ""
)

data class CastMember(
    val name: String,
    val role: String,
    val avatarUrl: String = ""
)

data class Episode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val durationMinutes: Int
)

data class Season(
    val seasonNumber: Int,
    val title: String,
    val episodes: List<Episode>
)

data class MediaDetail(
    val item: MediaItem,
    val director: String = "",
    val cast: List<CastMember> = emptyList(),
    val trailerUrl: String = "",
    val seasons: List<Season> = emptyList(),
    val relatedItems: List<MediaItem> = emptyList()
)

enum class StreamFormat {
    HLS,
    DASH,
    MP4
}

data class StreamSource(
    val id: String,
    val url: String,
    val qualityLabel: String,
    val format: StreamFormat,
    val codec: String = "",
    val sizeLabel: String = "",
    val headers: Map<String, String> = emptyMap()
)

data class SubtitleTrack(
    val id: String,
    val languageCode: String,
    val label: String,
    val url: String,
    val mimeType: String = "text/vtt"
)

data class PlaybackBundle(
    val subjectId: String,
    val title: String,
    val subtitle: String,
    val mediaType: MediaType,
    val posterUrl: String,
    val backdropUrl: String,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val streams: List<StreamSource>,
    val subtitles: List<SubtitleTrack>,
    val nextEpisode: Episode? = null
)

data class HomeSection(
    val key: String,
    val title: String,
    val items: List<MediaItem>
)

sealed interface CatalogSourceStatus {
    data class LiveApi(val serverUrl: String, val latencyMs: Long) : CatalogSourceStatus
    data class DevelopmentFallback(val serverUrl: String, val reason: String) : CatalogSourceStatus
    data class Unavailable(val serverUrl: String, val message: String) : CatalogSourceStatus
}

data class HomeCatalog(
    val heroItems: List<MediaItem>,
    val sections: List<HomeSection>,
    val sourceStatus: CatalogSourceStatus
)

sealed interface SectionLoadState {
    data object Loading : SectionLoadState
    data class Ready(val items: List<MediaItem>) : SectionLoadState
    data class Failed(val message: String) : SectionLoadState
}

data class HomeCategoryFeed(
    val key: String,
    val title: String,
    val state: SectionLoadState
)

data class HomeDashboardState(
    val heroState: SectionLoadState = SectionLoadState.Loading,
    val sections: List<HomeCategoryFeed> = emptyList(),
    val sourceStatus: CatalogSourceStatus = CatalogSourceStatus.Unavailable(
        serverUrl = "",
        message = "Connecting..."
    ),
    val allRequestsFailed: Boolean = false,
    val errorBannerDismissed: Boolean = false,
    val isDemoMode: Boolean = false
)
