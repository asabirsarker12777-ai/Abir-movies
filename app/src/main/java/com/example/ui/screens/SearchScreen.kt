package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.SearchHistoryEntry
import com.example.model.UiState
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosterMediaCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    selectedFilter: MediaType?,
    resultsState: UiState<List<MediaItem>>,
    searchHistory: List<SearchHistoryEntry>,
    suggestions: List<String>,
    isTv: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectFilter: (MediaType?) -> Unit,
    onClearHistory: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val horizPad = if (isTv) 32.dp else 16.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "Search",
            style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = horizPad, vertical = 12.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text("Search movies, TV series, anime, genres...", color = MutedGrey)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = PureWhite)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = MutedGrey)
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CharcoalElevated,
                unfocusedContainerColor = CharcoalSurface,
                focusedBorderColor = PureWhite,
                unfocusedBorderColor = HairlineBorder,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                cursorColor = PureWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizPad)
                .testTag("search_input_field")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter row
        val filterOptions = listOf<Pair<String, MediaType?>>(
            "All" to null,
            "Movies" to MediaType.MOVIE,
            "TV Series" to MediaType.TV_SERIES,
            "Anime" to MediaType.ANIME
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions) { (label, type) ->
                val active = selectedFilter == type
                FilterChip(
                    selected = active,
                    onClick = { onSelectFilter(type) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PureWhite,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = CharcoalSurface,
                        labelColor = MutedGrey
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = HairlineBorder,
                        selectedBorderColor = PureWhite
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (query.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizPad)
            ) {
                if (searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = MutedGrey, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_search_history_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MutedGrey, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", color = MutedGrey)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        searchHistory.forEach { entry ->
                            Surface(
                                onClick = { onSubmitSearch(entry.queryText) },
                                shape = RoundedCornerShape(10.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = entry.queryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = MutedGrey, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Suggested Searches", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { term ->
                        Surface(
                            onClick = { onSubmitSearch(term) },
                            shape = RoundedCornerShape(10.dp),
                            color = CharcoalElevated,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Text(
                                text = term,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        } else {
            when (resultsState) {
                is UiState.Loading -> LoadingStateView("Searching for \"$query\"...")
                is UiState.Error -> ErrorStateView(
                    title = "Search Failed",
                    message = resultsState.message,
                    onRetry = { onSubmitSearch(query) }
                )
                is UiState.Success -> {
                    val items = resultsState.data
                    if (items.isEmpty()) {
                        EmptyLibraryView(
                            title = "No Results Found",
                            subtitle = "No movies or series matched \"$query\". Try another title or genre."
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 124.dp),
                            contentPadding = PaddingValues(horizontal = horizPad, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 22.dp else 16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id }) { item ->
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
}
