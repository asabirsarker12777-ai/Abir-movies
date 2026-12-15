package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val defaultQuality: String = "AUTO",
    val subtitlesEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf(
            "userId" to userId,
            "displayName" to displayName.take(80).ifBlank { "Viewer" },
            "email" to email?.take(160),
            "photoUrl" to photoUrl?.take(1000),
            "preferredLanguage" to preferredLanguage.take(16).ifBlank { "en" },
            "defaultQuality" to defaultQuality.takeIf { it in ALLOWED_QUALITIES }.orEmpty().ifBlank { "AUTO" },
            "subtitlesEnabled" to subtitlesEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    companion object {
        val ALLOWED_QUALITIES = setOf("AUTO", "1080P", "720P", "480P")
    }
}

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val subjectId: String = "",
    val userId: String = "",
    val subjectType: String = MediaType.MOVIE.apiValue,
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val rating: Double = 0.0,
    val genre: String = "",
    val favorite: Boolean = false,
    val inWatchlist: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "subjectType" to subjectType.takeIf { it in ALLOWED_TYPES }.orEmpty().ifBlank { "MOVIE" },
        "title" to title.take(200).ifBlank { "Untitled" },
        "posterUrl" to posterUrl.take(1000),
        "backdropUrl" to backdropUrl.take(1000),
        "releaseYear" to releaseYear.take(20),
        "rating" to rating.coerceIn(0.0, 10.0),
        "genre" to genre.take(120),
        "favorite" to favorite,
        "inWatchlist" to inWatchlist,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toMediaItem(): MediaItem = MediaItem(
        id = subjectId,
        title = title,
        mediaType = MediaType.fromRaw(subjectType),
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = releaseYear,
        rating = rating,
        genres = genre.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        durationMinutes = 0,
        overview = ""
    )

    companion object {
        val ALLOWED_TYPES = setOf("MOVIE", "TV_SERIES", "ANIME")
    }
}

@Keep
@IgnoreExtraProperties
data class WatchProgressItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectType: String = MediaType.MOVIE.apiValue,
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val seasonNumber: Long = 0L,
    val episodeNumber: Long = 0L,
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "subjectId" to subjectId.take(128),
        "subjectType" to subjectType.takeIf { it in WatchlistItem.ALLOWED_TYPES }.orEmpty().ifBlank { "MOVIE" },
        "title" to title.take(200).ifBlank { "Untitled" },
        "posterUrl" to posterUrl.take(1000),
        "backdropUrl" to backdropUrl.take(1000),
        "seasonNumber" to seasonNumber.coerceIn(0L, 1000L),
        "episodeNumber" to episodeNumber.coerceIn(0L, 10000L),
        "episodeTitle" to episodeTitle.take(200),
        "positionMs" to positionMs.coerceIn(0L, 86400000L),
        "durationMs" to durationMs.coerceIn(0L, 86400000L),
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toMediaItem(): MediaItem = MediaItem(
        id = subjectId,
        title = title,
        mediaType = MediaType.fromRaw(subjectType),
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = "",
        rating = 0.0,
        genres = emptyList(),
        durationMinutes = (durationMs / 60000L).toInt(),
        overview = episodeTitle
    )
}

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val queryText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
