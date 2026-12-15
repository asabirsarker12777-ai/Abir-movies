package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.MediaItem
import com.example.model.UiState
import com.example.model.WatchProgressItem
import com.example.model.WatchlistItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosterMediaCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

private enum class LibraryTab(val label: String) {
    WATCHLIST("Watchlist"),
    FAVORITES("Favorites"),
    CONTINUE("Continue Watching"),
    HISTORY("Recently Watched")
}

@Composable
fun MyListScreen(
    watchlistState: UiState<List<WatchlistItem>>,
    watchHistoryState: UiState<List<WatchProgressItem>>,
    isTv: Boolean,
    onItemClick: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgressItem) -> Unit
) {
    var activeTab by remember { mutableStateOf(LibraryTab.WATCHLIST) }
    val horizPad = if (isTv) 32.dp else 16.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "My List",
            style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = horizPad, vertical = 12.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = horizPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                val selected = tab == activeTab
                FilterChip(
                    selected = selected,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PureWhite,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = CharcoalSurface,
                        labelColor = MutedGrey
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = HairlineBorder,
                        selectedBorderColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (activeTab) {
            LibraryTab.WATCHLIST, LibraryTab.FAVORITES -> {
                when (watchlistState) {
                    is UiState.Loading -> LoadingStateView("Syncing your library...")
                    is UiState.Error -> ErrorStateView(
                        title = "Unable to Load Library",
                        message = watchlistState.message,
                        onRetry = {}
                    )
                    is UiState.Success -> {
                        val list = if (activeTab == LibraryTab.WATCHLIST) {
                            watchlistState.data.filter { it.inWatchlist }
                        } else {
                            watchlistState.data.filter { it.favorite }
                        }
                        if (list.isEmpty()) {
                            EmptyLibraryView(
                                title = if (activeTab == LibraryTab.WATCHLIST) "Your Watchlist Is Empty" else "No Favorites Yet",
                                subtitle = "Browse movies and series and save titles to see them synced across your devices."
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 124.dp),
                                contentPadding = PaddingValues(horizontal = horizPad, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 22.dp else 16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(list, key = { it.subjectId }) { item ->
                                    PosterMediaCard(
                                        item = item.toMediaItem(),
                                        onClick = { onItemClick(item.toMediaItem()) },
                                        isTv = isTv,
                                        cardWidth = if (isTv) 168.dp else 132.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            LibraryTab.CONTINUE, LibraryTab.HISTORY -> {
                when (watchHistoryState) {
                    is UiState.Loading -> LoadingStateView("Syncing watch history...")
                    is UiState.Error -> ErrorStateView(
                        title = "Unable to Load History",
                        message = watchHistoryState.message,
                        onRetry = {}
                    )
                    is UiState.Success -> {
                        val list = if (activeTab == LibraryTab.CONTINUE) {
                            watchHistoryState.data.filter { !it.completed && it.positionMs > 0L }
                        } else {
                            watchHistoryState.data
                        }
                        if (list.isEmpty()) {
                            EmptyLibraryView(
                                title = if (activeTab == LibraryTab.CONTINUE) "Nothing to Resume" else "No Watch History Yet",
                                subtitle = "Start watching any movie or episode to resume seamlessly across devices."
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 260.dp else 200.dp),
                                contentPadding = PaddingValues(horizontal = horizPad, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 22.dp else 16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(list, key = { it.id }) { progress ->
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
            }
        }
    }
}
