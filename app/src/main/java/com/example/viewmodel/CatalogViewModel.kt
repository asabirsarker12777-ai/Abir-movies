package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.ApiDiagnosticsSnapshot
import com.example.model.CatalogSourceStatus
import com.example.model.HomeCategoryFeed
import com.example.model.HomeDashboardState
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SectionLoadState
import com.example.model.UiState
import com.example.repository.MediaCatalogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CatalogViewModel(
    private val catalogRepository: MediaCatalogRepository,
    private val awaitPreferences: suspend () -> Unit = {}
) : ViewModel() {

    private val _homeState = MutableStateFlow(initialLoadingDashboard())
    val homeState: StateFlow<HomeDashboardState> = _homeState.asStateFlow()

    private val _moviesState = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Loading)
    val moviesState: StateFlow<UiState<List<MediaItem>>> = _moviesState.asStateFlow()

    private val _tvShowsState = MutableStateFlow<UiState<List<MediaItem>>>(UiState.Loading)
    val tvShowsState: StateFlow<UiState<List<MediaItem>>> = _tvShowsState.asStateFlow()

    val diagnosticsState: StateFlow<ApiDiagnosticsSnapshot> = catalogRepository.diagnosticsTracker.state

    private var moviesPage = 1
    private var tvPage = 1
    private var canLoadMoreMovies = true
    private var canLoadMoreTv = true
    private var homeLoadJob: Job? = null

    init {
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            catalogRepository.diagnosticsTracker.updateStartupStatus("Initializing startup state...")
            withTimeoutOrNull(1_500L) {
                awaitPreferences()
            }
            val elapsed = System.currentTimeMillis() - start
            catalogRepository.diagnosticsTracker.updateStartupStatus("Home UI ready (${elapsed}ms)")
            refreshAll()
        }
    }

    fun refreshAll() {
        loadHome()
        loadMovies(reset = true)
        loadTvShows(reset = true)
    }

    fun dismissConnectionError() {
        _homeState.update { it.copy(errorBannerDismissed = true) }
    }

    fun activateDebugSampleCatalog() {
        if (!BuildConfig.DEBUG) return
        homeLoadJob?.cancel()
        val sample = catalogRepository.getDebugSampleCatalog()
        _homeState.value = HomeDashboardState(
            heroState = SectionLoadState.Ready(sample.heroItems),
            sections = sample.sections.map { HomeCategoryFeed(it.key, it.title, SectionLoadState.Ready(it.items)) },
            sourceStatus = sample.sourceStatus,
            allRequestsFailed = false,
            errorBannerDismissed = true,
            isDemoMode = true
        )
        _moviesState.value = UiState.Success(
            sample.sections.flatMap { it.items }.filter { it.mediaType == MediaType.MOVIE }.distinctBy { it.id }
        )
        _tvShowsState.value = UiState.Success(
            sample.sections.flatMap { it.items }.filter { it.mediaType != MediaType.MOVIE }.distinctBy { it.id }
        )
    }

    fun loadHome() {
        homeLoadJob?.cancel()
        val serverUrl = catalogRepository.currentServerUrl()
        _homeState.value = initialLoadingDashboard(serverUrl)

        homeLoadJob = viewModelScope.launch {
            val discoveryJob = async {
                loadDiscoverySections(serverUrl)
            }

            val popularMoviesJob = async {
                loadIndependentCategory(
                    key = "popular",
                    title = "Popular Movies",
                    mediaType = MediaType.MOVIE,
                    page = 1,
                    fallbackPromoteHero = true
                )
            }

            val tvShowsJob = async {
                loadIndependentCategory(
                    key = "tv_series",
                    title = "TV Shows",
                    mediaType = MediaType.TV_SERIES,
                    page = 1,
                    fallbackPromoteHero = false
                )
            }

            val animeJob = async {
                loadIndependentCategory(
                    key = "anime",
                    title = "Anime",
                    mediaType = MediaType.ANIME,
                    page = 1,
                    fallbackPromoteHero = false
                )
            }

            discoveryJob.await()

            // If /discovery omitted Latest Movies or Top Rated Movies (or failed), load them independently via /search
            val latestNeedsSearch = sectionNeedsLoad("latest")
            val topRatedNeedsSearch = sectionNeedsLoad("top_rated")
            val fallbackJobs = buildList {
                if (latestNeedsSearch) {
                    add(
                        async {
                            loadIndependentCategory(
                                key = "latest",
                                title = "Latest Movies",
                                mediaType = MediaType.MOVIE,
                                page = 2,
                                fallbackPromoteHero = false
                            )
                        }
                    )
                }
                if (topRatedNeedsSearch) {
                    add(
                        async {
                            loadIndependentCategory(
                                key = "top_rated",
                                title = "Top Rated Movies",
                                mediaType = MediaType.MOVIE,
                                page = 3,
                                fallbackPromoteHero = false
                            )
                        }
                    )
                }
            }

            awaitAll(popularMoviesJob, tvShowsJob, animeJob)
            fallbackJobs.awaitAll()

            // Guarantee NO section or hero remains stuck in Loading
            _homeState.update { current ->
                val finalizedSections = current.sections.map { sec ->
                    when (val st = sec.state) {
                        is SectionLoadState.Loading -> sec.copy(
                            state = SectionLoadState.Failed("No ${sec.title.lowercase()} returned by API")
                        )
                        is SectionLoadState.Ready -> {
                            if (st.items.isEmpty()) {
                                sec.copy(state = SectionLoadState.Failed("No ${sec.title.lowercase()} returned by API"))
                            } else {
                                sec
                            }
                        }
                        is SectionLoadState.Failed -> sec
                    }
                }

                val promotedHero = when (val hero = current.heroState) {
                    is SectionLoadState.Ready -> {
                        if (hero.items.isNotEmpty()) hero
                        else promoteHeroFromSections(finalizedSections)
                    }
                    is SectionLoadState.Loading, is SectionLoadState.Failed -> {
                        promoteHeroFromSections(finalizedSections, fallbackError = (hero as? SectionLoadState.Failed)?.message)
                    }
                }

                val anyReady = finalizedSections.any { it.state is SectionLoadState.Ready && it.state.items.isNotEmpty() } ||
                    (promotedHero is SectionLoadState.Ready && promotedHero.items.isNotEmpty())
                val statusMsg = if (anyReady) {
                    "Home ready • Live catalog loaded"
                } else {
                    "Home ready • API unreachable"
                }
                catalogRepository.diagnosticsTracker.updateStartupStatus(statusMsg)
                current.copy(
                    heroState = promotedHero,
                    sections = finalizedSections,
                    allRequestsFailed = !anyReady
                )
            }
        }
    }

    fun retrySection(key: String) {
        when (key) {
            "featured" -> viewModelScope.launch {
                _homeState.update { it.copy(heroState = SectionLoadState.Loading) }
                loadDiscoverySections(catalogRepository.currentServerUrl())
                _homeState.update { current ->
                    val resolvedHero = if (current.heroState is SectionLoadState.Ready && current.heroState.items.isNotEmpty()) {
                        current.heroState
                    } else {
                        promoteHeroFromSections(current.sections, (current.heroState as? SectionLoadState.Failed)?.message)
                    }
                    current.copy(heroState = resolvedHero)
                }
                recomputeFailureFlag()
            }
            "trending" -> viewModelScope.launch {
                setSectionState("trending", SectionLoadState.Loading)
                loadDiscoverySections(catalogRepository.currentServerUrl(), targetOnlyKey = "trending")
                _homeState.update { current ->
                    val finalized = current.sections.map { sec ->
                        if (sec.key == "trending" && sec.state is SectionLoadState.Loading) {
                            sec.copy(state = SectionLoadState.Failed("No trending titles returned by API"))
                        } else {
                            sec
                        }
                    }
                    current.copy(sections = finalized)
                }
                recomputeFailureFlag()
            }
            "popular" -> viewModelScope.launch {
                setSectionState(key, SectionLoadState.Loading)
                loadIndependentCategory("popular", "Popular Movies", MediaType.MOVIE, page = 1, fallbackPromoteHero = true)
                recomputeFailureFlag()
            }
            "latest" -> viewModelScope.launch {
                setSectionState(key, SectionLoadState.Loading)
                loadIndependentCategory("latest", "Latest Movies", MediaType.MOVIE, page = 2, fallbackPromoteHero = false)
                recomputeFailureFlag()
            }
            "top_rated" -> viewModelScope.launch {
                setSectionState(key, SectionLoadState.Loading)
                loadIndependentCategory("top_rated", "Top Rated Movies", MediaType.MOVIE, page = 3, fallbackPromoteHero = false)
                recomputeFailureFlag()
            }
            "tv_series" -> viewModelScope.launch {
                setSectionState(key, SectionLoadState.Loading)
                loadIndependentCategory("tv_series", "TV Shows", MediaType.TV_SERIES, page = 1, fallbackPromoteHero = false)
                recomputeFailureFlag()
            }
            "anime" -> viewModelScope.launch {
                setSectionState(key, SectionLoadState.Loading)
                loadIndependentCategory("anime", "Anime", MediaType.ANIME, page = 1, fallbackPromoteHero = false)
                recomputeFailureFlag()
            }
            else -> loadHome()
        }
    }

    private suspend fun loadDiscoverySections(serverUrl: String, targetOnlyKey: String? = null) {
        val res = catalogRepository.fetchDiscovery()
        res.fold(
            onSuccess = { catalog ->
                _homeState.update { current ->
                    val updatedSections = current.sections.toMutableList()
                    catalog.sections.forEach { apiSec ->
                        if (targetOnlyKey != null && apiSec.key != targetOnlyKey) return@forEach
                        if (apiSec.items.isEmpty()) return@forEach
                        val idx = updatedSections.indexOfFirst { it.key == apiSec.key }
                        val feed = HomeCategoryFeed(apiSec.key, apiSec.title, SectionLoadState.Ready(apiSec.items))
                        if (idx >= 0) {
                            updatedSections[idx] = feed
                        } else {
                            updatedSections.add(feed)
                        }
                    }

                    // If discovery succeeded without returning a "trending" list, don't leave trending loading forever
                    val trendingIdx = updatedSections.indexOfFirst { it.key == "trending" }
                    if (trendingIdx >= 0 && updatedSections[trendingIdx].state is SectionLoadState.Loading) {
                        val fallbackItems = catalog.sections.firstOrNull { it.items.isNotEmpty() }?.items.orEmpty()
                        updatedSections[trendingIdx] = if (fallbackItems.isNotEmpty()) {
                            updatedSections[trendingIdx].copy(state = SectionLoadState.Ready(fallbackItems))
                        } else {
                            updatedSections[trendingIdx].copy(state = SectionLoadState.Failed("No trending titles returned by /discovery"))
                        }
                    }

                    val updatedHero = if (catalog.heroItems.isNotEmpty()) {
                        SectionLoadState.Ready(catalog.heroItems)
                    } else if (current.heroState is SectionLoadState.Ready && current.heroState.items.isNotEmpty()) {
                        current.heroState
                    } else {
                        SectionLoadState.Failed("No featured titles returned by /discovery")
                    }

                    current.copy(
                        heroState = updatedHero,
                        sections = updatedSections,
                        sourceStatus = catalog.sourceStatus,
                        isDemoMode = false
                    )
                }
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Unable to connect to movie service"
                _homeState.update { current ->
                    val updatedSections = current.sections.map { sec ->
                        if (sec.key == "trending" && sec.state is SectionLoadState.Loading) {
                            sec.copy(state = SectionLoadState.Failed(msg))
                        } else {
                            sec
                        }
                    }
                    val updatedHero = if (current.heroState is SectionLoadState.Loading) {
                        SectionLoadState.Failed(msg)
                    } else {
                        current.heroState
                    }
                    current.copy(
                        heroState = updatedHero,
                        sections = updatedSections,
                        sourceStatus = CatalogSourceStatus.Unavailable(serverUrl, msg)
                    )
                }
            }
        )
    }

    private suspend fun loadIndependentCategory(
        key: String,
        title: String,
        mediaType: MediaType,
        page: Int,
        fallbackPromoteHero: Boolean
    ) {
        val result = catalogRepository.search(query = "", mediaTypeFilter = mediaType, page = page, pageSize = 16)
        result.fold(
            onSuccess = { items ->
                _homeState.update { current ->
                    val existingIdx = current.sections.indexOfFirst { it.key == key }
                    val existingReady = existingIdx >= 0 &&
                        current.sections[existingIdx].state is SectionLoadState.Ready &&
                        (current.sections[existingIdx].state as SectionLoadState.Ready).items.isNotEmpty()
                    val updatedSections = current.sections.toMutableList()
                    if (!existingReady) {
                        val nextState = if (items.isNotEmpty()) {
                            SectionLoadState.Ready(items)
                        } else {
                            SectionLoadState.Failed("No $title returned by API")
                        }
                        val feed = HomeCategoryFeed(key, title, nextState)
                        if (existingIdx >= 0) updatedSections[existingIdx] = feed else updatedSections.add(feed)
                    }
                    val updatedHero = if (fallbackPromoteHero &&
                        (current.heroState !is SectionLoadState.Ready || current.heroState.items.isEmpty()) &&
                        items.isNotEmpty()
                    ) {
                        SectionLoadState.Ready(items.take(5))
                    } else {
                        current.heroState
                    }
                    val updatedStatus = if (items.isNotEmpty() && current.sourceStatus is CatalogSourceStatus.Unavailable) {
                        CatalogSourceStatus.LiveApi(catalogRepository.currentServerUrl(), 0L)
                    } else {
                        current.sourceStatus
                    }
                    current.copy(
                        heroState = updatedHero,
                        sections = updatedSections,
                        sourceStatus = updatedStatus,
                        allRequestsFailed = false
                    )
                }
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Failed to load $title"
                _homeState.update { current ->
                    val existingIdx = current.sections.indexOfFirst { it.key == key }
                    if (existingIdx >= 0 && current.sections[existingIdx].state !is SectionLoadState.Ready) {
                        val updated = current.sections.toMutableList()
                        updated[existingIdx] = updated[existingIdx].copy(state = SectionLoadState.Failed(msg))
                        current.copy(sections = updated)
                    } else {
                        current
                    }
                }
            }
        )
    }

    private fun sectionNeedsLoad(key: String): Boolean {
        val sec = _homeState.value.sections.firstOrNull { it.key == key } ?: return false
        return sec.state !is SectionLoadState.Ready || sec.state.items.isEmpty()
    }

    private fun promoteHeroFromSections(
        sections: List<HomeCategoryFeed>,
        fallbackError: String? = null
    ): SectionLoadState {
        val candidate = sections
            .mapNotNull { (it.state as? SectionLoadState.Ready)?.items }
            .firstOrNull { it.isNotEmpty() }
        return if (!candidate.isNullOrEmpty()) {
            SectionLoadState.Ready(candidate.take(5))
        } else {
            SectionLoadState.Failed(fallbackError ?: "Unable to load featured titles")
        }
    }

    private fun setSectionState(key: String, state: SectionLoadState) {
        _homeState.update { current ->
            val updated = current.sections.map {
                if (it.key == key) it.copy(state = state) else it
            }
            current.copy(sections = updated)
        }
    }

    private fun recomputeFailureFlag() {
        _homeState.update { current ->
            val anyReady = current.sections.any { it.state is SectionLoadState.Ready && it.state.items.isNotEmpty() } ||
                (current.heroState is SectionLoadState.Ready && current.heroState.items.isNotEmpty())
            val anyLoading = current.sections.any { it.state is SectionLoadState.Loading }
            current.copy(allRequestsFailed = !anyReady && !anyLoading)
        }
    }

    fun loadMovies(reset: Boolean = false) {
        if (!reset && !canLoadMoreMovies) return
        viewModelScope.launch {
            if (reset) {
                moviesPage = 1
                canLoadMoreMovies = true
                _moviesState.value = UiState.Loading
            }
            val result = catalogRepository.search(query = "", mediaTypeFilter = MediaType.MOVIE, page = moviesPage, pageSize = 20)
            result.fold(
                onSuccess = { fetched ->
                    val current = if (reset) emptyList() else (_moviesState.value as? UiState.Success)?.data.orEmpty()
                    val merged = (current + fetched).distinctBy { it.id }
                    canLoadMoreMovies = fetched.size >= 20
                    if (fetched.isNotEmpty()) moviesPage++
                    _moviesState.value = UiState.Success(merged)
                },
                onFailure = { err ->
                    if (reset) {
                        _moviesState.value = UiState.Error(err.localizedMessage ?: "Unable to connect to movie service")
                    }
                }
            )
        }
    }

    fun loadTvShows(reset: Boolean = false) {
        if (!reset && !canLoadMoreTv) return
        viewModelScope.launch {
            if (reset) {
                tvPage = 1
                canLoadMoreTv = true
                _tvShowsState.value = UiState.Loading
            }
            val result = catalogRepository.search(query = "", mediaTypeFilter = MediaType.TV_SERIES, page = tvPage, pageSize = 20)
            result.fold(
                onSuccess = { fetched ->
                    val current = if (reset) emptyList() else (_tvShowsState.value as? UiState.Success)?.data.orEmpty()
                    val merged = (current + fetched).distinctBy { it.id }
                    canLoadMoreTv = fetched.size >= 20
                    if (fetched.isNotEmpty()) tvPage++
                    _tvShowsState.value = UiState.Success(merged)
                },
                onFailure = { err ->
                    if (reset) {
                        _tvShowsState.value = UiState.Error(err.localizedMessage ?: "Unable to connect to movie service")
                    }
                }
            )
        }
    }

    private fun initialLoadingDashboard(serverUrl: String = catalogRepository.currentServerUrl()): HomeDashboardState {
        return HomeDashboardState(
            heroState = SectionLoadState.Loading,
            sections = listOf(
                HomeCategoryFeed("trending", "Trending Movies", SectionLoadState.Loading),
                HomeCategoryFeed("popular", "Popular Movies", SectionLoadState.Loading),
                HomeCategoryFeed("latest", "Latest Movies", SectionLoadState.Loading),
                HomeCategoryFeed("top_rated", "Top Rated Movies", SectionLoadState.Loading),
                HomeCategoryFeed("tv_series", "TV Shows", SectionLoadState.Loading),
                HomeCategoryFeed("anime", "Anime", SectionLoadState.Loading)
            ),
            sourceStatus = CatalogSourceStatus.Unavailable(serverUrl, "Connecting..."),
            allRequestsFailed = false,
            errorBannerDismissed = false,
            isDemoMode = false
        )
    }
}
