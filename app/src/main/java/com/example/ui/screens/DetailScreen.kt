package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Episode
import com.example.model.MediaDetail
import com.example.model.MediaItem
import com.example.model.UiState
import com.example.model.WatchProgressItem
import com.example.model.WatchlistItem
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MediaCarouselRow
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RatingGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    detailState: UiState<MediaDetail>,
    selectedSeasonNumber: Int,
    watchlistItems: List<WatchlistItem>,
    watchHistoryItems: List<WatchProgressItem>,
    streamLoading: Boolean,
    actionMessage: String?,
    isTv: Boolean,
    onClearMessage: () -> Unit,
    onRetry: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onWatchNow: (seasonNumber: Int, episodeNumber: Int) -> Unit,
    onWatchTrailer: (MediaDetail) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onRelatedItemClick: (MediaItem) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearMessage()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when (detailState) {
            is UiState.Loading -> LoadingStateView("Loading title details...", Modifier.padding(innerPadding))
            is UiState.Error -> ErrorStateView(
                title = "Failed to Load Details",
                message = detailState.message,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding)
            )
            is UiState.Success -> {
                val detail = detailState.data
                val item = detail.item
                val libraryEntry = watchlistItems.find { it.subjectId == item.id }
                val isInWatchlist = libraryEntry?.inWatchlist == true
                val isFavorite = libraryEntry?.favorite == true
                val itemHistory = watchHistoryItems.filter { it.subjectId == item.id }
                val latestProgress = itemHistory.firstOrNull { !it.completed && it.positionMs > 0L }

                val horizPad = if (isTv) 32.dp else 16.dp

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentPadding = PaddingValues(bottom = 36.dp)
                ) {
                    // Backdrop + Poster Header
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTv) 380.dp else 320.dp)
                        ) {
                            AsyncImage(
                                model = item.backdropUrl.ifBlank { item.posterUrl },
                                contentDescription = item.title,
                                placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
                                error = painterResource(id = R.drawable.img_cinema_backdrop),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                ObsidianBlack.copy(alpha = 0.4f),
                                                ObsidianBlack.copy(alpha = 0.55f),
                                                ObsidianBlack
                                            )
                                        )
                                    )
                            )

                            if (!isTv) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .statusBarsPadding()
                                        .padding(12.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianBlack.copy(alpha = 0.65f))
                                        .testTag("detail_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = PureWhite
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = horizPad, vertical = 12.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .width(if (isTv) 128.dp else 96.dp)
                                        .aspectRatio(2f / 3f)
                                ) {
                                    AsyncImage(
                                        model = item.posterUrl.ifBlank { item.backdropUrl },
                                        contentDescription = item.title,
                                        placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
                                        error = painterResource(id = R.drawable.img_cinema_backdrop),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
                                        color = PureWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.releaseYear.isNotBlank()) {
                                            Text(item.releaseYear, style = MaterialTheme.typography.labelMedium, color = MutedGrey)
                                        }
                                        if (item.rating > 0.0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("%.1f".format(item.rating), style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                            }
                                        }
                                        if (item.durationMinutes > 0) {
                                            Text("${item.durationMinutes} min", style = MaterialTheme.typography.labelMedium, color = MutedGrey)
                                        }
                                        Text(item.mediaType.label, style = MaterialTheme.typography.labelMedium, color = MutedGrey)
                                    }
                                    if (item.qualityBadges.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item.qualityBadges.forEach { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = CharcoalSurface,
                                                    border = BorderStroke(1.dp, HairlineBorder)
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PureWhite,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Action Buttons
                    item {
                        Column(modifier = Modifier.padding(horizontal = horizPad, vertical = 12.dp)) {
                            val defaultSeason = if (detail.seasons.isNotEmpty()) {
                                latestProgress?.seasonNumber?.toInt()?.takeIf { it > 0 } ?: detail.seasons.first().seasonNumber
                            } else 0
                            val defaultEpisode = if (detail.seasons.isNotEmpty()) {
                                latestProgress?.episodeNumber?.toInt()?.takeIf { it > 0 }
                                    ?: detail.seasons.firstOrNull()?.episodes?.firstOrNull()?.episodeNumber ?: 1
                            } else 0

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                var playFocused by remember { mutableStateOf(false) }
                                Button(
                                    onClick = { onWatchNow(defaultSeason, defaultEpisode) },
                                    enabled = !streamLoading,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                                    border = if (playFocused) BorderStroke(2.5.dp, CinemaCrimson) else null,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { playFocused = it.isFocused }
                                        .testTag("detail_watch_button")
                                ) {
                                    if (streamLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading Stream...")
                                    } else {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val ctaLabel = when {
                                            latestProgress != null && defaultSeason > 0 ->
                                                "Resume S${defaultSeason} E${defaultEpisode}"
                                            latestProgress != null ->
                                                "Resume Watching"
                                            else -> "Watch Now"
                                        }
                                        Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                var watchlistFocused by remember { mutableStateOf(false) }
                                OutlinedButton(
                                    onClick = { onToggleWatchlist(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (watchlistFocused) BorderStroke(2.5.dp, PureWhite) else BorderStroke(1.dp, HairlineBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isInWatchlist) CharcoalSurface else Color.Transparent,
                                        contentColor = PureWhite
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { watchlistFocused = it.isFocused }
                                        .testTag("detail_watchlist_button")
                                ) {
                                    Icon(
                                        imageVector = if (isInWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isInWatchlist) "In Watchlist" else "Watchlist")
                                }

                                var favFocused by remember { mutableStateOf(false) }
                                OutlinedButton(
                                    onClick = { onToggleFavorite(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (favFocused) BorderStroke(2.5.dp, CinemaCrimson) else BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { favFocused = it.isFocused }
                                        .testTag("detail_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFavorite) CinemaCrimson else PureWhite
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isFavorite) "Favorited" else "Favorite", color = PureWhite)
                                }

                                if (detail.trailerUrl.isNotBlank()) {
                                    var trailerFocused by remember { mutableStateOf(false) }
                                    OutlinedButton(
                                        onClick = { onWatchTrailer(detail) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (trailerFocused) BorderStroke(2.5.dp, PureWhite) else BorderStroke(1.dp, HairlineBorder),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .onFocusChanged { trailerFocused = it.isFocused }
                                            .testTag("detail_trailer_button")
                                    ) {
                                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = PureWhite)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Trailer", color = PureWhite)
                                    }
                                }
                            }

                            if (item.genres.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = item.genres.joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedGrey
                                )
                            }

                            if (item.overview.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            }

                            if (detail.director.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Director: ${detail.director}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedGrey
                                )
                            }
                        }
                    }

                    // Cast section
                    if (detail.cast.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = "Cast & Crew",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = horizPad)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizPad),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(detail.cast) { member ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = CharcoalElevated,
                                            border = BorderStroke(1.dp, HairlineBorder)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                                Text(member.name, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                                if (member.role.isNotBlank()) {
                                                    Text(member.role, style = MaterialTheme.typography.bodySmall, color = MutedGrey)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TV Series Seasons & Episodes
                    if (detail.seasons.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                Text(
                                    text = "Episodes",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = horizPad)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizPad),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(detail.seasons, key = { it.seasonNumber }) { season ->
                                        val selected = season.seasonNumber == selectedSeasonNumber
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectSeason(season.seasonNumber) },
                                            label = { Text(season.title) },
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
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        val activeSeason = detail.seasons.find { it.seasonNumber == selectedSeasonNumber }
                            ?: detail.seasons.first()
                        items(activeSeason.episodes, key = { it.id }) { ep ->
                            val epProgress = itemHistory.find {
                                it.seasonNumber.toInt() == ep.seasonNumber &&
                                    it.episodeNumber.toInt() == ep.episodeNumber
                            }
                            EpisodeCard(
                                episode = ep,
                                progress = epProgress,
                                onClick = { onWatchNow(ep.seasonNumber, ep.episodeNumber) },
                                modifier = Modifier.padding(horizontal = horizPad, vertical = 5.dp)
                            )
                        }
                    }

                    // Related Titles
                    if (detail.relatedItems.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            MediaCarouselRow(
                                title = "More Like This",
                                items = detail.relatedItems,
                                onItemClick = onRelatedItemClick,
                                isTv = isTv
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: Episode,
    progress: WatchProgressItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        border = if (focused) BorderStroke(2.5.dp, PureWhite) else BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .testTag("episode_card_${episode.seasonNumber}_${episode.episodeNumber}")
    ) {
        Column {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CharcoalSurface)
                ) {
                    AsyncImage(
                        model = episode.thumbnailUrl,
                        contentDescription = episode.title,
                        placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
                        error = painterResource(id = R.drawable.img_cinema_backdrop),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play episode", tint = PureWhite)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${episode.episodeNumber}. ${episode.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${episode.durationMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGrey
                    )
                    if (episode.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = episode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGrey,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (progress != null && progress.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    color = CinemaCrimson,
                    trackColor = PureWhite.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }
}
