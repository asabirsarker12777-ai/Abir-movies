package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.database.UserDataRepository
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SearchHistoryEntry
import com.example.model.UiState
import com.example.repository.MediaCatalogRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(
    private val catalogRepository: MediaCatalogRepository,
    private val userDataRepository: UserDataRepository,
    currentUserId: String
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedFilter = MutableStateFlow<MediaType?>(null)
    val selectedFilter: StateFlow<MediaType?> = _selectedFilter.asStateFlow()

    private val _resultsState = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Success(emptyList()))
    val resultsState: StateFlow<UiState<List<MediaItem>>> = _resultsState.asStateFlow()

    val searchHistory: StateFlow<List<SearchHistoryEntry>> =
        userDataRepository.observeSearchHistory(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("SearchVM", "Search history error", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val suggestions = listOf(
        "Sci-Fi", "Fantasy", "Action", "Animation", "Sintel", "Tears of Steel", "Cosmos", "Anime"
    )

    private var searchJob: Job? = null

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _resultsState.value = UiState.Success(emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            delay(320)
            executeSearch(newQuery, saveHistory = false)
        }
    }

    fun submitSearch(rawQuery: String = _query.value) {
        val trimmed = rawQuery.trim()
        _query.value = trimmed
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            _resultsState.value = UiState.Success(emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            executeSearch(trimmed, saveHistory = true)
        }
    }

    fun selectFilter(filter: MediaType?) {
        _selectedFilter.value = filter
        if (_query.value.isNotBlank()) {
            submitSearch(_query.value)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            userDataRepository.clearSearchHistory()
        }
    }

    private suspend fun executeSearch(q: String, saveHistory: Boolean) {
        _resultsState.value = UiState.Loading
        if (saveHistory) {
            userDataRepository.saveSearchQuery(q)
        }
        val res = catalogRepository.search(query = q, mediaTypeFilter = _selectedFilter.value)
        _resultsState.value = res.fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error(it.localizedMessage ?: "Search failed") }
        )
    }
}
