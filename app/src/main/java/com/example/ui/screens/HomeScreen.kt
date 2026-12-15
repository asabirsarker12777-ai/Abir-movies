package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.CatalogSourceStatus
import com.example.model.HomeDashboardState
import com.example.model.MediaItem
import com.example.model.SectionLoadState
import com.example.model.UiState
import com.example.model.WatchProgressItem
import com.example.ui.components.AbirMoviesBrandMark
import com.example.ui.components.ApiSourceStatusBanner
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HeroFeaturedBanner
import com.example.ui.components.MediaCarouselRow
import com.example.ui.components.MovieServiceUnavailableView
import com.example.ui.components.SectionFailedRow
import com.example.ui.components.SectionLoadingRow
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    homeState: HomeDashboardState,
    watchHistoryState: UiState<List<WatchProgressItem>>,
    isTv: Boolean,
    onRetry: () -> Unit,
    onRetrySection: (String) -> Unit,
    onDismissError: () -> Unit,
    onActivateDebugDemo: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onQuickPlay: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgressItem) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val continueWatching = (watchHistoryState as? UiState.Success)?.data
        ?.filter { !it.completed && it.positionMs > 0L }
        .orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = if (isTv) 48.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        if (!isTv) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AbirMoviesBrandMark(showWordmark = true, compact = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("home_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh catalog",
                                tint = PureWhite
                            )
                        }
                        IconButton(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier.testTag("home_diagnostics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = "Connection Diagnostics",
                                tint = PureWhite
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = PureWhite
                            )
                        }
                    }
                }
            }
        }

        if (homeState.allRequestsFailed && !homeState.errorBannerDismissed) {
            item(key = "service_unavailable") {
                val msg = (homeState.sourceStatus as? CatalogSourceStatus.Unavailable)?.message
                    ?: "Could not reach the movie API server."
                MovieServiceUnavailableView(
                    message = msg,
                    onRetry = onRetry,
                    onGoHome = onDismissError,
                    onOpenDiagnostics = onOpenDiagnostics
                )
            }
        } else {
            // Hero Banner (independent state)
            when (val hero = homeState.heroState) {
                is SectionLoadState.Loading -> {
                    item(key = "hero_loading") {
                        HeroLoadingPlaceholder(isTv = isTv)
                    }
                }
                is SectionLoadState.Ready -> {
                    if (hero.items.isNotEmpty()) {
                        item(key = "hero_ready") {
                            if (isTv) {
                                var heroIndex by remember { mutableIntStateOf(0) }
                                LaunchedEffect(hero.items.size) {
                                    while (hero.items.size > 1) {
                                        delay(9000)
                                        heroIndex = (heroIndex + 1) % hero.items.size
                                    }
                                }
                                val featured = hero.items[heroIndex % hero.items.size]
                                HeroFeaturedBanner(
                                    item = featured,
                                    onWatchNow = { onQuickPlay(featured) },
                                    onDetails = { onItemClick(featured) },
                                    isTv = true
                                )
                            } else {
                                val pagerState = rememberPagerState(pageCount = { hero.items.size })
                                Column {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.fillMaxWidth()
                                    ) { page ->
                                        val featured = hero.items[page]
                                        HeroFeaturedBanner(
                                            item = featured,
                                            onWatchNow = { onQuickPlay(featured) },
                                            onDetails = { onItemClick(featured) },
                                            isTv = false
                                        )
                                    }
                                    if (hero.items.size > 1) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            repeat(hero.items.size) { idx ->
                                                val active = idx == pagerState.currentPage
                                                Box(
                                                    modifier = Modifier
                                                        .padding(horizontal = 3.dp)
                                                        .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (active) PureWhite else PureWhite.copy(alpha = 0.28f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is SectionLoadState.Failed -> {
                    item(key = "hero_failed_strip") {
                        OfflineHomeControlsStrip(
                            isTv = isTv,
                            errorMessage = hero.message,
                            isPartialFailure = !homeState.allRequestsFailed,
                            onRetry = {
                                if (homeState.allRequestsFailed) onRetry() else onRetrySection("featured")
                            },
                            onOpenDiagnostics = onOpenDiagnostics,
                            onActivateDebugDemo = if (BuildConfig.DEBUG) onActivateDebugDemo else null
                        )
                    }
                }
            }
        }

        if (homeState.isDemoMode) {
            item(key = "source_banner") {
                ApiSourceStatusBanner(
                    status = homeState.sourceStatus,
                    onRetry = onRetry,
                    onConfigureApi = onOpenSettings
                )
            }
        }

        if (continueWatching.isNotEmpty()) {
            item(key = "continue_watching") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Continue Watching",
                        style = if (isTv) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = if (isTv) 32.dp else 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = if (isTv) 32.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp)
                    ) {
                        items(continueWatching, key = { it.id }) { progress ->
                            ContinueWatchingCard(
                                progress = progress,
                                onClick = { onResumeProgress(progress) },
                                isTv = isTv
                            )
                        }
                    }
                }
            }
        }

        items(homeState.sections, key = { it.key }) { section ->
            when (val secState = section.state) {
                is SectionLoadState.Loading -> {
                    SectionLoadingRow(title = section.title, isTv = isTv)
                }
                is SectionLoadState.Ready -> {
                    MediaCarouselRow(
                        title = section.title,
                        items = secState.items,
                        onItemClick = onItemClick,
                        isTv = isTv
                    )
                }
                is SectionLoadState.Failed -> {
                    if (!homeState.allRequestsFailed || homeState.errorBannerDismissed) {
                        SectionFailedRow(
                            title = section.title,
                            errorMessage = secState.message,
                            isTv = isTv,
                            onRetry = { onRetrySection(section.key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroLoadingPlaceholder(isTv: Boolean) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 32.dp else 16.dp)
            .height(if (isTv) 340.dp else 260.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalElevated.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = PureWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Loading featured titles...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedGrey
                )
            }
        }
    }
}

@Composable
private fun OfflineHomeControlsStrip(
    isTv: Boolean,
    errorMessage: String,
    isPartialFailure: Boolean,
    onRetry: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onActivateDebugDemo: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 32.dp else 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isPartialFailure) "Featured Titles Unavailable" else "Offline / Server Unreachable",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isPartialFailure) {
                    errorMessage.ifBlank { "Unable to load featured titles." }
                } else {
                    "Unable to connect to movie service. Individual sections below can be retried, or inspect diagnostics."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MutedGrey
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry", color = PureWhite)
                }
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Diagnostics", color = PureWhite)
                }
                if (onActivateDebugDemo != null) {
                    OutlinedButton(
                        onClick = onActivateDebugDemo,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("load_debug_demo_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Demo Catalog", color = PureWhite)
                    }
                }
            }
        }
    }
}
