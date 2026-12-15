package com.example.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppContainer
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.model.MediaDetail
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.PlaybackBundle
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.UiState
import com.example.model.WatchProgressItem
import com.example.player.VideoPlayerScreen
import com.example.ui.components.AbirMoviesBrandMark
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.CatalogViewModel
import com.example.viewmodel.DetailViewModel
import com.example.viewmodel.SearchViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UserLibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class TopLevelNavItem(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun AbirMoviesApp(
    appContainer: AppContainer,
    isTv: Boolean
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            isTv = isTv,
            onAuthSuccess = {}
        )
    } else {
        LaunchedEffect(user.uid) {
            appContainer.userDataRepository.ensureUserProfile(user)
        }
        key(user.uid) {
            AuthenticatedStreamingShell(
                appContainer = appContainer,
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
                isTv = isTv
            )
        }
    }
}

@Composable
private fun AuthenticatedStreamingShell(
    appContainer: AppContainer,
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    isTv: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val catalogViewModel: CatalogViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                CatalogViewModel(
                    catalogRepository = appContainer.catalogRepository,
                    awaitPreferences = appContainer::awaitInitialPreferences
                )
            }
        }
    )
    val libraryViewModel: UserLibraryViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer { UserLibraryViewModel(appContainer.userDataRepository, currentUserId) }
        }
    )
    val searchViewModel: SearchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                SearchViewModel(appContainer.catalogRepository, appContainer.userDataRepository, currentUserId)
            }
        }
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    preferencesStore = appContainer.preferencesStore,
                    catalogRepository = appContainer.catalogRepository,
                    userDataRepository = appContainer.userDataRepository,
                    imageLoader = appContainer.imageLoader,
                    appContext = context.applicationContext
                )
            }
        }
    )

    val homeState by catalogViewModel.homeState.collectAsStateWithLifecycle()
    val moviesState by catalogViewModel.moviesState.collectAsStateWithLifecycle()
    val tvShowsState by catalogViewModel.tvShowsState.collectAsStateWithLifecycle()
    val watchlistState by libraryViewModel.watchlistState.collectAsStateWithLifecycle()
    val watchHistoryState by libraryViewModel.watchHistoryState.collectAsStateWithLifecycle()
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

    var preparedBundle by remember { mutableStateOf<PlaybackBundle?>(null) }
    var preparedResumeMs by remember { mutableStateOf(0L) }

    fun launchItemPlayback(item: MediaItem, seasonNumber: Int = 0, episodeNumber: Int = 0) {
        scope.launch {
            val detailResult = appContainer.catalogRepository.fetchDetail(item.id)
            detailResult.fold(
                onSuccess = { detail ->
                    val s = if (seasonNumber > 0) seasonNumber else detail.seasons.firstOrNull()?.seasonNumber ?: 0
                    val e = if (episodeNumber > 0) episodeNumber else detail.seasons.firstOrNull()?.episodes?.firstOrNull()?.episodeNumber ?: 0
                    val bundleRes = appContainer.catalogRepository.resolvePlaybackBundle(detail, s, e)
                    bundleRes.fold(
                        onSuccess = { bundle ->
                            val resumeMs = appContainer.userDataRepository.getSavedPositionMs(detail.item.id, s, e)
                            preparedBundle = bundle
                            preparedResumeMs = resumeMs
                            navController.navigate(PlayerRoute(detail.item.id, s, e, false))
                        },
                        onFailure = { err ->
                            snackbarHostState.showSnackbar(err.localizedMessage ?: "No stream available")
                        }
                    )
                },
                onFailure = { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Unable to open title")
                }
            )
        }
    }

    fun launchProgressResume(progress: WatchProgressItem) {
        launchItemPlayback(
            item = progress.toMediaItem(),
            seasonNumber = progress.seasonNumber.toInt(),
            episodeNumber = progress.episodeNumber.toInt()
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isPlayerRoute = currentDest?.hasRoute<PlayerRoute>() == true
    val isTopLevelRoute = currentDest == null ||
        currentDest.hasRoute<HomeRoute>() ||
        currentDest.hasRoute<MoviesRoute>() ||
        currentDest.hasRoute<TvShowsRoute>() ||
        currentDest.hasRoute<SearchRoute>() ||
        currentDest.hasRoute<MyListRoute>() ||
        (isTv && currentDest.hasRoute<SettingsRoute>())

    val primaryTabs = listOf(
        TopLevelNavItem("Home", HomeRoute, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        TopLevelNavItem("Movies", MoviesRoute, Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_movies"),
        TopLevelNavItem("TV Shows", TvShowsRoute, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_tv"),
        TopLevelNavItem("Search", SearchRoute, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
        TopLevelNavItem("My List", MyListRoute, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_my_list")
    )

    val railTabs = primaryTabs + TopLevelNavItem(
        "Settings", SettingsRoute, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"
    )

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useSideRail = isTv || maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = if (isPlayerRoute) WindowInsets(0) else WindowInsets.navigationBars,
            bottomBar = {
                if (!useSideRail && !isPlayerRoute && isTopLevelRoute) {
                    NavigationBar(
                        containerColor = CharcoalElevated,
                        contentColor = PureWhite,
                        tonalElevation = 0.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                is MoviesRoute -> currentDest?.hasRoute<MoviesRoute>() == true
                                is TvShowsRoute -> currentDest?.hasRoute<TvShowsRoute>() == true
                                is SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                is MyListRoute -> currentDest?.hasRoute<MyListRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = PureWhite,
                                    unselectedIconColor = MutedGrey,
                                    unselectedTextColor = MutedGrey
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (!useSideRail && !isPlayerRoute && isTopLevelRoute) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                if (useSideRail && !isPlayerRoute && isTopLevelRoute) {
                    if (isTv) {
                        TvSideNavigationRail(
                            tabs = railTabs,
                            isSelected = { route ->
                                when (route) {
                                    is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                    is MoviesRoute -> currentDest?.hasRoute<MoviesRoute>() == true
                                    is TvShowsRoute -> currentDest?.hasRoute<TvShowsRoute>() == true
                                    is SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                    is MyListRoute -> currentDest?.hasRoute<MyListRoute>() == true
                                    is SettingsRoute -> currentDest?.hasRoute<SettingsRoute>() == true
                                    else -> false
                                }
                            },
                            onSelect = { navigateTopLevel(it) }
                        )
                    } else {
                        NavigationRail(
                            containerColor = CharcoalElevated,
                            contentColor = PureWhite,
                            modifier = Modifier
                                .fillMaxHeight()
                                .safeDrawingPadding()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AbirMoviesBrandMark(showWordmark = false, compact = true)
                            Spacer(modifier = Modifier.height(18.dp))
                            railTabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                    is MoviesRoute -> currentDest?.hasRoute<MoviesRoute>() == true
                                    is TvShowsRoute -> currentDest?.hasRoute<TvShowsRoute>() == true
                                    is SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                    is MyListRoute -> currentDest?.hasRoute<MyListRoute>() == true
                                    is SettingsRoute -> currentDest?.hasRoute<SettingsRoute>() == true
                                    else -> false
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsidianBlack,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = PureWhite,
                                        unselectedIconColor = MutedGrey,
                                        unselectedTextColor = MutedGrey
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                homeState = homeState,
                                watchHistoryState = watchHistoryState,
                                isTv = isTv,
                                onRetry = { catalogViewModel.refreshAll() },
                                onRetrySection = { key -> catalogViewModel.retrySection(key) },
                                onDismissError = { catalogViewModel.dismissConnectionError() },
                                onActivateDebugDemo = { catalogViewModel.activateDebugSampleCatalog() },
                                onItemClick = { item -> navController.navigate(DetailRoute(item.id)) },
                                onQuickPlay = { item -> launchItemPlayback(item) },
                                onResumeProgress = { progress -> launchProgressResume(progress) },
                                onOpenSettings = { navController.navigate(SettingsRoute) },
                                onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) }
                            )
                        }

                        composable<MoviesRoute> {
                            BrowseScreen(
                                title = "Movies",
                                itemsState = moviesState,
                                isTv = isTv,
                                onRetry = { catalogViewModel.loadMovies(reset = true) },
                                onLoadMore = { catalogViewModel.loadMovies(reset = false) },
                                onItemClick = { item -> navController.navigate(DetailRoute(item.id)) },
                                onGoHome = { navigateTopLevel(HomeRoute) },
                                onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) }
                            )
                        }

                        composable<TvShowsRoute> {
                            BrowseScreen(
                                title = "TV Shows",
                                itemsState = tvShowsState,
                                isTv = isTv,
                                onRetry = { catalogViewModel.loadTvShows(reset = true) },
                                onLoadMore = { catalogViewModel.loadTvShows(reset = false) },
                                onItemClick = { item -> navController.navigate(DetailRoute(item.id)) },
                                onGoHome = { navigateTopLevel(HomeRoute) },
                                onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) }
                            )
                        }

                        composable<SearchRoute> {
                            val q by searchViewModel.query.collectAsStateWithLifecycle()
                            val filter by searchViewModel.selectedFilter.collectAsStateWithLifecycle()
                            val results by searchViewModel.resultsState.collectAsStateWithLifecycle()
                            val history by searchViewModel.searchHistory.collectAsStateWithLifecycle()
                            SearchScreen(
                                query = q,
                                selectedFilter = filter,
                                resultsState = results,
                                searchHistory = history,
                                suggestions = searchViewModel.suggestions,
                                isTv = isTv,
                                onQueryChange = searchViewModel::onQueryChanged,
                                onSubmitSearch = searchViewModel::submitSearch,
                                onSelectFilter = searchViewModel::selectFilter,
                                onClearHistory = searchViewModel::clearHistory,
                                onItemClick = { item -> navController.navigate(DetailRoute(item.id)) }
                            )
                        }

                        composable<MyListRoute> {
                            MyListScreen(
                                watchlistState = watchlistState,
                                watchHistoryState = watchHistoryState,
                                isTv = isTv,
                                onItemClick = { item -> navController.navigate(DetailRoute(item.id)) },
                                onResumeProgress = { progress -> launchProgressResume(progress) }
                            )
                        }

                        composable<DetailRoute> { entry ->
                            val route = entry.toRoute<DetailRoute>()
                            val detailViewModel: DetailViewModel = viewModel(
                                key = "${currentUserId}_${route.subjectId}",
                                factory = viewModelFactory {
                                    initializer {
                                        DetailViewModel(
                                            subjectId = route.subjectId,
                                            catalogRepository = appContainer.catalogRepository,
                                            userDataRepository = appContainer.userDataRepository
                                        )
                                    }
                                }
                            )
                            val detailState by detailViewModel.detailState.collectAsStateWithLifecycle()
                            val selectedSeason by detailViewModel.selectedSeasonNumber.collectAsStateWithLifecycle()
                            val streamLoading by detailViewModel.streamLoading.collectAsStateWithLifecycle()
                            val actionMessage by detailViewModel.actionMessage.collectAsStateWithLifecycle()

                            DetailScreen(
                                detailState = detailState,
                                selectedSeasonNumber = selectedSeason,
                                watchlistItems = (watchlistState as? UiState.Success)?.data.orEmpty(),
                                watchHistoryItems = (watchHistoryState as? UiState.Success)?.data.orEmpty(),
                                streamLoading = streamLoading,
                                actionMessage = actionMessage,
                                isTv = isTv,
                                onClearMessage = detailViewModel::clearMessage,
                                onRetry = detailViewModel::loadDetail,
                                onSelectSeason = detailViewModel::selectSeason,
                                onWatchNow = { season, episode ->
                                    detailViewModel.preparePlayback(season, episode) { bundle, resumeMs ->
                                        preparedBundle = bundle
                                        preparedResumeMs = resumeMs
                                        navController.navigate(PlayerRoute(route.subjectId, season, episode, false))
                                    }
                                },
                                onWatchTrailer = { detail ->
                                    if (detail.trailerUrl.isNotBlank()) {
                                        preparedBundle = PlaybackBundle(
                                            subjectId = detail.item.id,
                                            title = "${detail.item.title} — Trailer",
                                            subtitle = "Official Trailer",
                                            mediaType = detail.item.mediaType,
                                            posterUrl = detail.item.posterUrl,
                                            backdropUrl = detail.item.backdropUrl,
                                            streams = listOf(
                                                StreamSource(
                                                    id = "trailer",
                                                    url = detail.trailerUrl,
                                                    qualityLabel = "Trailer",
                                                    format = if (detail.trailerUrl.contains(".m3u8")) StreamFormat.HLS else StreamFormat.MP4
                                                )
                                            ),
                                            subtitles = emptyList()
                                        )
                                        preparedResumeMs = 0L
                                        navController.navigate(PlayerRoute(route.subjectId, 0, 0, true))
                                    }
                                },
                                onToggleWatchlist = detailViewModel::toggleWatchlist,
                                onToggleFavorite = detailViewModel::toggleFavorite,
                                onRelatedItemClick = { related ->
                                    navController.navigate(DetailRoute(related.id))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<SettingsRoute> {
                            val apiStatus by settingsViewModel.apiStatus.collectAsStateWithLifecycle()
                            val isCheckingApi by settingsViewModel.isCheckingApi.collectAsStateWithLifecycle()
                            val statusBanner by settingsViewModel.statusBanner.collectAsStateWithLifecycle()
                            SettingsScreen(
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                preferences = preferences,
                                apiStatus = apiStatus,
                                isCheckingApi = isCheckingApi,
                                statusBanner = statusBanner,
                                isTv = isTv,
                                onClearBanner = settingsViewModel::clearStatusBanner,
                                onTestApiConnection = settingsViewModel::checkApiConnection,
                                onUpdateApiBaseUrl = { url ->
                                    val error = com.example.api.ApiEndpointConfig.validateHttpsServerUrl(url)
                                    settingsViewModel.updateApiBaseUrl(url)
                                    if (error == null) {
                                        catalogViewModel.refreshAll()
                                    }
                                },
                                onLoginToApiServer = settingsViewModel::loginToApiServer,
                                onSetAppearanceMode = settingsViewModel::setAppearanceMode,
                                onSetLanguage = settingsViewModel::setPreferredLanguage,
                                onSetQuality = settingsViewModel::setDefaultQuality,
                                onSetSubtitlesEnabled = settingsViewModel::setSubtitlesEnabled,
                                onSetAutoPlayNext = settingsViewModel::setAutoPlayNextEpisode,
                                onClearCache = settingsViewModel::clearImageCache,
                                onClearWatchHistory = settingsViewModel::clearWatchHistory,
                                onClearSearchHistory = settingsViewModel::clearSearchHistory,
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onOpenDiagnostics = { navController.navigate(DiagnosticsRoute) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<DiagnosticsRoute> {
                            val diagnostics by catalogViewModel.diagnosticsState.collectAsStateWithLifecycle()
                            val isCheckingApi by settingsViewModel.isCheckingApi.collectAsStateWithLifecycle()
                            DiagnosticsScreen(
                                diagnostics = diagnostics,
                                isCheckingApi = isCheckingApi,
                                isTv = isTv,
                                onRunConnectionTest = settingsViewModel::checkApiConnection,
                                onOpenSettings = { navController.navigate(SettingsRoute) },
                                onGoHome = {
                                    catalogViewModel.dismissConnectionError()
                                    navigateTopLevel(HomeRoute)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val route = entry.toRoute<PlayerRoute>()
                            var activeBundle by remember(route) {
                                mutableStateOf(preparedBundle?.takeIf { it.subjectId == route.subjectId })
                            }
                            var resumePos by remember(route) { mutableStateOf(preparedResumeMs) }
                            var loadError by remember(route) { mutableStateOf<String?>(null) }

                            LaunchedEffect(route) {
                                if (activeBundle == null && !route.isTrailer) {
                                    appContainer.catalogRepository.fetchDetail(route.subjectId).fold(
                                        onSuccess = { detail ->
                                            appContainer.catalogRepository.resolvePlaybackBundle(
                                                detail,
                                                route.seasonNumber,
                                                route.episodeNumber
                                            ).fold(
                                                onSuccess = { b ->
                                                    resumePos = appContainer.userDataRepository.getSavedPositionMs(
                                                        route.subjectId,
                                                        route.seasonNumber,
                                                        route.episodeNumber
                                                    )
                                                    activeBundle = b
                                                },
                                                onFailure = { loadError = it.localizedMessage ?: "No playable stream" }
                                            )
                                        },
                                        onFailure = { loadError = it.localizedMessage ?: "Failed to load stream" }
                                    )
                                }
                            }

                            when {
                                loadError != null -> ErrorStateView(
                                    title = "Stream Unavailable",
                                    message = loadError!!,
                                    onRetry = {
                                        loadError = null
                                        activeBundle = null
                                    },
                                    onOpenSettings = { navController.navigate(SettingsRoute) }
                                )
                                activeBundle == null -> LoadingStateView("Preparing Media3 ExoPlayer...")
                                else -> {
                                    val bundle = activeBundle!!
                                    val nextEp = bundle.nextEpisode
                                    VideoPlayerScreen(
                                        bundle = bundle,
                                        initialPositionMs = resumePos,
                                        defaultSubtitlesEnabled = preferences.subtitlesEnabled,
                                        autoPlayNext = preferences.autoPlayNextEpisode,
                                        isTv = isTv,
                                        onSaveProgress = { posMs, durMs, sNum, eNum ->
                                            if (!route.isTrailer && durMs > 0L) {
                                                scope.launch {
                                                    appContainer.userDataRepository.saveWatchProgress(
                                                        subjectId = bundle.subjectId,
                                                        mediaType = bundle.mediaType,
                                                        title = bundle.title,
                                                        posterUrl = bundle.posterUrl,
                                                        backdropUrl = bundle.backdropUrl,
                                                        seasonNumber = sNum,
                                                        episodeNumber = eNum,
                                                        episodeTitle = bundle.subtitle,
                                                        positionMs = posMs,
                                                        durationMs = durMs
                                                    )
                                                }
                                            }
                                        },
                                        onNextEpisode = if (nextEp != null) {
                                            {
                                                scope.launch {
                                                    appContainer.catalogRepository.fetchDetail(bundle.subjectId).onSuccess { detail ->
                                                        appContainer.catalogRepository.resolvePlaybackBundle(
                                                            detail,
                                                            nextEp.seasonNumber,
                                                            nextEp.episodeNumber
                                                        ).onSuccess { nextBundle ->
                                                            preparedBundle = nextBundle
                                                            preparedResumeMs = 0L
                                                            navController.navigate(
                                                                PlayerRoute(
                                                                    subjectId = bundle.subjectId,
                                                                    seasonNumber = nextEp.seasonNumber,
                                                                    episodeNumber = nextEp.episodeNumber,
                                                                    isTrailer = false
                                                                )
                                                            ) {
                                                                popUpTo(route) { inclusive = true }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else null,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSideNavigationRail(
    tabs: List<TopLevelNavItem>,
    isSelected: (Any) -> Boolean,
    onSelect: (Any) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(216.dp)
            .background(CharcoalElevated)
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AbirMoviesBrandMark(showWordmark = true, compact = true, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp))
        Spacer(modifier = Modifier.height(10.dp))

        tabs.forEach { tab ->
            val selected = isSelected(tab.route)
            var focused by remember { mutableStateOf(false) }
            Surface(
                onClick = { onSelect(tab.route) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    selected -> PureWhite
                    focused -> CharcoalSurface
                    else -> CharcoalElevated
                },
                border = when {
                    focused -> BorderStroke(2.5.dp, CinemaCrimson)
                    selected -> null
                    else -> BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.4f))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .onFocusChanged { focused = it.isFocused }
                    .testTag(tab.testTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) ObsidianBlack else PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) ObsidianBlack else PureWhite
                    )
                }
            }
        }
    }
}
