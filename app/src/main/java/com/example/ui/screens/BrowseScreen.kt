package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.MediaItem
import com.example.model.UiState
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosterMediaCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun BrowseScreen(
    title: String,
    itemsState: UiState<List<MediaItem>>,
    isTv: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onGoHome: (() -> Unit)? = null,
    onOpenDiagnostics: (() -> Unit)? = null
) {
    var selectedGenre by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = title,
            style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = if (isTv) 32.dp else 16.dp, vertical = 14.dp)
        )

        when (itemsState) {
            is UiState.Loading -> LoadingStateView("Loading $title...")
            is UiState.Error -> ErrorStateView(
                title = "Unable to connect to movie service",
                message = itemsState.message,
                onRetry = onRetry,
                onGoHome = onGoHome,
                onOpenDiagnostics = onOpenDiagnostics
            )
            is UiState.Success -> {
                val allItems = itemsState.data
                val genres = remember(allItems) {
                    listOf("All") + allItems.flatMap { it.genres }.distinct().take(10)
                }
                val filtered = remember(allItems, selectedGenre) {
                    if (selectedGenre == "All") allItems
                    else allItems.filter { it.genres.any { g -> g.equals(selectedGenre, ignoreCase = true) } }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = if (isTv) 32.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(genres) { genre ->
                        val selected = genre == selectedGenre
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGenre = genre },
                            label = { Text(genre) },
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

                Spacer(modifier = Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    EmptyLibraryView(
                        title = "No $title Found",
                        subtitle = "Try selecting a different genre or refreshing the catalog."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 124.dp),
                        contentPadding = PaddingValues(
                            horizontal = if (isTv) 32.dp else 16.dp,
                            vertical = 8.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 22.dp else 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
                            if (index >= filtered.lastIndex - 3) {
                                LaunchedEffect(filtered.size) {
                                    onLoadMore()
                                }
                            }
                            PosterMediaCard(
                                item = item,
                                onClick = { onItemClick(item) },
                                isTv = isTv,
                                cardWidth = if (isTv) 168.dp else 132.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
