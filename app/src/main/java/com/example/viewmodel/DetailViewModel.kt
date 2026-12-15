package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.database.UserDataRepository
import com.example.model.MediaDetail
import com.example.model.MediaItem
import com.example.model.PlaybackBundle
import com.example.model.UiState
import com.example.repository.MediaCatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(
    private val subjectId: String,
    private val catalogRepository: MediaCatalogRepository,
    private val userDataRepository: UserDataRepository
) : ViewModel() {

    private val _detailState = MutableStateFlow<UiState<MediaDetail>>(UiState.Loading)
    val detailState: StateFlow<UiState<MediaDetail>> = _detailState.asStateFlow()

    private val _selectedSeasonNumber = MutableStateFlow(1)
    val selectedSeasonNumber: StateFlow<Int> = _selectedSeasonNumber.asStateFlow()

    private val _streamLoading = MutableStateFlow(false)
    val streamLoading: StateFlow<Boolean> = _streamLoading.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            val result = catalogRepository.fetchDetail(subjectId)
            result.fold(
                onSuccess = { detail ->
                    val firstSeason = detail.seasons.firstOrNull()?.seasonNumber ?: 1
                    _selectedSeasonNumber.value = firstSeason
                    _detailState.value = UiState.Success(detail)
                },
                onFailure = { err ->
                    _detailState.value = UiState.Error(err.localizedMessage ?: "Failed to load title details")
                }
            )
        }
    }

    fun selectSeason(seasonNumber: Int) {
        _selectedSeasonNumber.value = seasonNumber
    }

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch {
            userDataRepository.toggleWatchlist(item).fold(
                onSuccess = { added ->
                    _actionMessage.value = if (added) "Added to My List" else "Removed from My List"
                },
                onFailure = {
                    _actionMessage.value = "Could not update My List"
                }
            )
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            userDataRepository.toggleFavorite(item).fold(
                onSuccess = { fav ->
                    _actionMessage.value = if (fav) "Added to Favorites" else "Removed from Favorites"
                },
                onFailure = {
                    _actionMessage.value = "Could not update Favorites"
                }
            )
        }
    }

    fun preparePlayback(
        seasonNumber: Int = 0,
        episodeNumber: Int = 0,
        onReady: (PlaybackBundle, Long) -> Unit
    ) {
        val detail = (_detailState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _streamLoading.value = true
            val bundleResult = catalogRepository.resolvePlaybackBundle(detail, seasonNumber, episodeNumber)
            bundleResult.fold(
                onSuccess = { bundle ->
                    val resumeMs = userDataRepository.getSavedPositionMs(
                        subjectId = detail.item.id,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber
                    )
                    _streamLoading.value = false
                    onReady(bundle, resumeMs)
                },
                onFailure = { err ->
                    _streamLoading.value = false
                    _actionMessage.value = err.localizedMessage ?: "No playable stream available"
                }
            )
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
