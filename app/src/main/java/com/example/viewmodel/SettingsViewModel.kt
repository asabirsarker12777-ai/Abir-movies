package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.annotation.ExperimentalCoilApi
import com.example.api.ApiDiagnosticsSnapshot
import com.example.database.LocalUserPreferences
import com.example.database.UserDataRepository
import com.example.database.UserPreferencesStore
import com.example.model.CatalogSourceStatus
import com.example.repository.MediaCatalogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val preferencesStore: UserPreferencesStore,
    private val catalogRepository: MediaCatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val imageLoader: ImageLoader,
    private val appContext: Context
) : ViewModel() {

    val preferences: StateFlow<LocalUserPreferences> = preferencesStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalUserPreferences()
        )

    val diagnosticsState: StateFlow<ApiDiagnosticsSnapshot> = catalogRepository.diagnosticsTracker.state

    private val _apiStatus = MutableStateFlow<CatalogSourceStatus?>(null)
    val apiStatus: StateFlow<CatalogSourceStatus?> = _apiStatus.asStateFlow()

    private val _isCheckingApi = MutableStateFlow(false)
    val isCheckingApi: StateFlow<Boolean> = _isCheckingApi.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        checkApiConnection()
    }

    fun checkApiConnection() {
        viewModelScope.launch {
            _isCheckingApi.value = true
            _apiStatus.value = catalogRepository.checkApiHealth()
            _isCheckingApi.value = false
        }
    }

    fun updateApiBaseUrl(url: String) {
        viewModelScope.launch {
            val validationError = com.example.api.ApiEndpointConfig.validateHttpsServerUrl(url)
            if (validationError != null) {
                _statusBanner.value = validationError
                return@launch
            }
            preferencesStore.setApiBaseUrl(url)
            catalogRepository.updateServerUrl(url)
            _statusBanner.value = "HTTPS server URL saved"
            checkApiConnection()
        }
    }

    fun loginToApiServer(identifier: String, password: String) {
        viewModelScope.launch {
            val result = catalogRepository.loginToServer(identifier, password)
            result.fold(
                onSuccess = {
                    _statusBanner.value = "Connected to MovieBox API account"
                    checkApiConnection()
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "API login failed"
                }
            )
        }
    }

    fun setPreferredLanguage(code: String) {
        viewModelScope.launch {
            preferencesStore.setPreferredLanguage(code)
            val current = preferences.value
            userDataRepository.updateUserPreferences(
                preferredLanguage = code,
                defaultQuality = current.defaultQuality,
                subtitlesEnabled = current.subtitlesEnabled
            )
        }
    }

    fun setDefaultQuality(quality: String) {
        viewModelScope.launch {
            preferencesStore.setDefaultQuality(quality)
            val current = preferences.value
            userDataRepository.updateUserPreferences(
                preferredLanguage = current.preferredLanguage,
                defaultQuality = quality,
                subtitlesEnabled = current.subtitlesEnabled
            )
        }
    }

    fun setSubtitlesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setSubtitlesEnabled(enabled)
            val current = preferences.value
            userDataRepository.updateUserPreferences(
                preferredLanguage = current.preferredLanguage,
                defaultQuality = current.defaultQuality,
                subtitlesEnabled = enabled
            )
        }
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoPlayNextEpisode(enabled)
        }
    }

    fun setAppearanceMode(mode: String) {
        viewModelScope.launch {
            preferencesStore.setAppearanceMode(mode)
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
                appContext.cacheDir.resolve("poster_cache").deleteRecursively()
            }
            _statusBanner.value = "Image & poster cache cleared"
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            userDataRepository.clearWatchHistory().fold(
                onSuccess = { _statusBanner.value = "Watch history cleared" },
                onFailure = { _statusBanner.value = "Failed to clear watch history" }
            )
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            userDataRepository.clearSearchHistory().fold(
                onSuccess = { _statusBanner.value = "Search history cleared" },
                onFailure = { _statusBanner.value = "Failed to clear search history" }
            )
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }
}
