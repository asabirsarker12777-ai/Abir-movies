package com.example.database

import android.content.Context
import com.example.R
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SearchHistoryEntry
import com.example.model.UserProfile
import com.example.model.WatchProgressItem
import com.example.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class UserDataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun sanitizeFirestoreId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank {
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = user.displayName?.take(80)?.ifBlank { "Viewer" } ?: "Viewer",
                    email = user.email?.take(160),
                    photoUrl = user.photoUrl?.toString()?.take(1000),
                    preferredLanguage = "en",
                    defaultQuality = "AUTO",
                    subtitlesEnabled = true
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserPreferences(
        preferredLanguage: String,
        defaultQuality: String,
        subtitlesEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            val safeQuality = defaultQuality.takeIf { it in UserProfile.ALLOWED_QUALITIES } ?: "AUTO"
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to preferredLanguage.take(16).ifBlank { "en" },
                    "defaultQuality" to safeQuality,
                    "subtitlesEnabled" to subtitlesEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/watchlist"
        emitAll(
            db.collection("users").document(uid).collection("watchlist")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleWatchlist(item: MediaItem): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = sanitizeFirestoreId(item.id)
        val path = "users/$uid/watchlist/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentInWatchlist = existing.getBoolean("inWatchlist") ?: false
                val currentFavorite = existing.getBoolean("favorite") ?: false
                val nextInWatchlist = !currentInWatchlist
                if (!nextInWatchlist && !currentFavorite) {
                    docRef.delete().await()
                } else {
                    docRef.update(
                        mapOf(
                            "inWatchlist" to nextInWatchlist,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(nextInWatchlist)
            } else {
                val model = WatchlistItem(
                    subjectId = docId,
                    userId = uid,
                    subjectType = item.mediaType.apiValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.backdropUrl,
                    releaseYear = item.releaseYear,
                    rating = item.rating,
                    genre = item.genres.joinToString(", "),
                    favorite = false,
                    inWatchlist = true
                )
                docRef.set(model.toCreateMap(uid)).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(item: MediaItem): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = sanitizeFirestoreId(item.id)
        val path = "users/$uid/watchlist/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentFavorite = existing.getBoolean("favorite") ?: false
                val currentInWatchlist = existing.getBoolean("inWatchlist") ?: false
                val nextFavorite = !currentFavorite
                if (!nextFavorite && !currentInWatchlist) {
                    docRef.delete().await()
                } else {
                    docRef.update(
                        mapOf(
                            "favorite" to nextFavorite,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(nextFavorite)
            } else {
                val model = WatchlistItem(
                    subjectId = docId,
                    userId = uid,
                    subjectType = item.mediaType.apiValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.backdropUrl,
                    releaseYear = item.releaseYear,
                    rating = item.rating,
                    genre = item.genres.joinToString(", "),
                    favorite = true,
                    inWatchlist = false
                )
                docRef.set(model.toCreateMap(uid)).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchProgressItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/watchHistory"
        emitAll(
            db.collection("users").document(uid).collection("watchHistory")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchProgressItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveWatchProgress(
        subjectId: String,
        mediaType: MediaType,
        title: String,
        posterUrl: String,
        backdropUrl: String,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeTitle: String,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanSubjectId = sanitizeFirestoreId(subjectId)
        val docId = sanitizeFirestoreId("${cleanSubjectId}_s${seasonNumber}_e${episodeNumber}")
        val path = "users/$uid/watchHistory/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("watchHistory").document(docId)
            val safePos = positionMs.coerceIn(0L, 86400000L)
            val safeDur = durationMs.coerceIn(0L, 86400000L)
            val isCompleted = safeDur > 0L && safePos >= (safeDur * 0.92).toLong()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "subjectType" to mediaType.apiValue,
                        "title" to title.take(200).ifBlank { "Untitled" },
                        "posterUrl" to posterUrl.take(1000),
                        "backdropUrl" to backdropUrl.take(1000),
                        "seasonNumber" to seasonNumber.toLong().coerceIn(0L, 1000L),
                        "episodeNumber" to episodeNumber.toLong().coerceIn(0L, 10000L),
                        "episodeTitle" to episodeTitle.take(200),
                        "positionMs" to safePos,
                        "durationMs" to safeDur,
                        "completed" to isCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val model = WatchProgressItem(
                    id = docId,
                    userId = uid,
                    subjectId = cleanSubjectId,
                    subjectType = mediaType.apiValue,
                    title = title,
                    posterUrl = posterUrl,
                    backdropUrl = backdropUrl,
                    seasonNumber = seasonNumber.toLong(),
                    episodeNumber = episodeNumber.toLong(),
                    episodeTitle = episodeTitle,
                    positionMs = safePos,
                    durationMs = safeDur,
                    completed = isCompleted
                )
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun getSavedPositionMs(subjectId: String, seasonNumber: Int, episodeNumber: Int): Long {
        val uid = auth.currentUser?.uid ?: return 0L
        val cleanSubjectId = sanitizeFirestoreId(subjectId)
        val docId = sanitizeFirestoreId("${cleanSubjectId}_s${seasonNumber}_e${episodeNumber}")
        val path = "users/$uid/watchHistory/$docId"
        return try {
            val snap = db.collection("users").document(uid)
                .collection("watchHistory").document(docId)
                .get().await()
            if (snap.exists()) {
                val completed = snap.getBoolean("completed") ?: false
                if (completed) 0L else (snap.getLong("positionMs") ?: 0L)
            } else {
                0L
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            0L
        }
    }

    suspend fun clearWatchHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/watchHistory"
        return try {
            requireUserId()
            val snapshots = db.collection("users").document(uid).collection("watchHistory").get().await()
            if (!snapshots.isEmpty) {
                val batch = db.batch()
                snapshots.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/searchHistory"
        emitAll(
            db.collection("users").document(uid).collection("searchHistory")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SearchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSearchQuery(queryText: String): Result<Unit> {
        val trimmed = queryText.trim().take(120)
        if (trimmed.isEmpty()) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = sanitizeFirestoreId(trimmed.lowercase())
        val path = "users/$uid/searchHistory/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("searchHistory").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "queryText" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "queryText" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearSearchHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/searchHistory"
        return try {
            requireUserId()
            val snapshots = db.collection("users").document(uid).collection("searchHistory").get().await()
            if (!snapshots.isEmpty) {
                val batch = db.batch()
                snapshots.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
