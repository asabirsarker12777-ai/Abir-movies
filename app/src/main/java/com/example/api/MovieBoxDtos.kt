package com.example.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    @Json(name = "email") val email: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class LoginResponseDto(
    @Json(name = "token") val token: String? = null,
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "user") val user: Map<String, Any?>? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class SubjectItemDto(
    @Json(name = "subjectId") val subjectId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "subjectType") val subjectType: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "poster") val poster: String? = null,
    @Json(name = "backdrop") val backdrop: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "year") val year: String? = null,
    @Json(name = "imdbRatingValue") val imdbRatingValue: String? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "genres") val genres: List<String>? = null,
    @Json(name = "duration") val duration: Int? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "countryName") val countryName: String? = null,
    @Json(name = "qualities") val qualities: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class DiscoverySectionDto(
    @Json(name = "key") val key: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "items") val items: List<SubjectItemDto>? = null,
    @Json(name = "subjects") val subjects: List<SubjectItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class DiscoveryResponseDto(
    @Json(name = "banner") val banner: List<SubjectItemDto>? = null,
    @Json(name = "featured") val featured: List<SubjectItemDto>? = null,
    @Json(name = "trending") val trending: List<SubjectItemDto>? = null,
    @Json(name = "popular") val popular: List<SubjectItemDto>? = null,
    @Json(name = "latest") val latest: List<SubjectItemDto>? = null,
    @Json(name = "topRated") val topRated: List<SubjectItemDto>? = null,
    @Json(name = "recommended") val recommended: List<SubjectItemDto>? = null,
    @Json(name = "tvSeries") val tvSeries: List<SubjectItemDto>? = null,
    @Json(name = "anime") val anime: List<SubjectItemDto>? = null,
    @Json(name = "recentlyAdded") val recentlyAdded: List<SubjectItemDto>? = null,
    @Json(name = "sections") val sections: List<DiscoverySectionDto>? = null,
    @Json(name = "items") val items: List<SubjectItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class SearchResponseDto(
    @Json(name = "items") val items: List<SubjectItemDto>? = null,
    @Json(name = "results") val results: List<SubjectItemDto>? = null,
    @Json(name = "subjects") val subjects: List<SubjectItemDto>? = null,
    @Json(name = "total") val total: Int? = null,
    @Json(name = "page") val page: Int? = null
)

@JsonClass(generateAdapter = true)
data class StaffMemberDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "character") val character: String? = null,
    @Json(name = "avatar") val avatar: String? = null,
    @Json(name = "staffType") val staffType: String? = null
)

@JsonClass(generateAdapter = true)
data class EpisodeDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "se") val se: Int? = null,
    @Json(name = "season") val season: Int? = null,
    @Json(name = "ep") val ep: Int? = null,
    @Json(name = "episode") val episode: Int? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "thumbnail") val thumbnail: String? = null,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "duration") val duration: Int? = null
)

@JsonClass(generateAdapter = true)
data class SeasonDto(
    @Json(name = "se") val se: Int? = null,
    @Json(name = "season") val season: Int? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "episodes") val episodes: List<EpisodeDto>? = null
)

@JsonClass(generateAdapter = true)
data class DetailResponseDto(
    @Json(name = "subjectId") val subjectId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "subjectType") val subjectType: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "poster") val poster: String? = null,
    @Json(name = "backdrop") val backdrop: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "imdbRatingValue") val imdbRatingValue: String? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "genres") val genres: List<String>? = null,
    @Json(name = "duration") val duration: Int? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "director") val director: String? = null,
    @Json(name = "staffList") val staffList: List<StaffMemberDto>? = null,
    @Json(name = "cast") val cast: List<StaffMemberDto>? = null,
    @Json(name = "trailerUrl") val trailerUrl: String? = null,
    @Json(name = "qualities") val qualities: List<String>? = null,
    @Json(name = "seasons") val seasons: List<SeasonDto>? = null,
    @Json(name = "related") val related: List<SubjectItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class EpisodesResponseDto(
    @Json(name = "seasons") val seasons: List<SeasonDto>? = null,
    @Json(name = "episodes") val episodes: List<EpisodeDto>? = null
)

@JsonClass(generateAdapter = true)
data class StreamVariantDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "resolution") val resolution: String? = null,
    @Json(name = "quality") val quality: String? = null,
    @Json(name = "format") val format: String? = null,
    @Json(name = "codec") val codec: String? = null,
    @Json(name = "size") val size: String? = null,
    @Json(name = "headers") val headers: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class StreamResponseDto(
    @Json(name = "streams") val streams: List<StreamVariantDto>? = null,
    @Json(name = "downloads") val downloads: List<StreamVariantDto>? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "hasResource") val hasResource: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class SubtitleItemDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "lan") val lan: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "lanName") val lanName: String? = null,
    @Json(name = "label") val label: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "format") val format: String? = null
)

@JsonClass(generateAdapter = true)
data class SubtitlesResponseDto(
    @Json(name = "subtitles") val subtitles: List<SubtitleItemDto>? = null,
    @Json(name = "captions") val captions: List<SubtitleItemDto>? = null
)
