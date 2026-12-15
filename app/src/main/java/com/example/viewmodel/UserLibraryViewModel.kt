package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.database.UserDataRepository
import com.example.model.MediaItem
import com.example.model.UiState
import com.example.model.WatchProgressItem
import com.example.model.WatchlistItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserLibraryViewModel(
    private val userDataRepository: UserDataRepository,
    currentUserId: String
) : ViewModel() {

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        userDataRepository.observeWatchlist(currentUserId)
            .map<List<WatchlistItem>, UiState<List<WatchlistItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("UserLibraryVM", "Error observing watchlist", root)
                emit(UiState.Error(root.message ?: "Failed to load watchlist"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val watchHistoryState: StateFlow<UiState<List<WatchProgressItem>>> =
        userDataRepository.observeWatchHistory(currentUserId)
            .map<List<WatchProgressItem>, UiState<List<WatchProgressItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("UserLibraryVM", "Error observing watch history", root)
                emit(UiState.Error(root.message ?: "Failed to load watch history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch {
            userDataRepository.toggleWatchlist(item)
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            userDataRepository.toggleFavorite(item)
        }
    }
}
