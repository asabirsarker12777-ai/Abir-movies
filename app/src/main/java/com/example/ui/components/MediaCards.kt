package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.MediaItem
import com.example.model.WatchProgressItem
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RatingGold

@Composable
fun PosterMediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    isTv: Boolean = false,
    cardWidth: Dp = if (isTv) 168.dp else 128.dp,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && isTv) 1.07f else 1f,
        label = "poster_focus_scale"
    )
    val context = LocalContext.current
    val resolvedUrl = item.posterUrl.ifBlank { item.backdropUrl }
    var imageFailed by remember(resolvedUrl) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(cardWidth)
            .scale(scale)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = CharcoalSurface,
            border = if (focused) {
                BorderStroke(2.5.dp, PureWhite)
            } else {
                BorderStroke(1.dp, HairlineBorder)
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .onFocusChanged { focused = it.isFocused }
                .testTag("poster_card_${item.id}")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = remember(resolvedUrl) {
                        ImageRequest.Builder(context)
                            .data(resolvedUrl.ifBlank { null })
                            .crossfade(true)
                            .build()
                    },
                    contentDescription = item.title,
                    placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
                    error = painterResource(id = R.drawable.img_cinema_backdrop),
                    fallback = painterResource(id = R.drawable.img_cinema_backdrop),
                    onSuccess = { imageFailed = false },
                    onError = { imageFailed = true },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (resolvedUrl.isBlank() || imageFailed) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack.copy(alpha = 0.58f))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = MutedGrey,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (item.rating > 0.0) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = RatingGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "%.1f".format(item.rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = if (isTv) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (focused) PureWhite else PureWhite.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.releaseYear.isNotBlank()) {
            Text(
                text = "${item.releaseYear} • ${item.mediaType.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    progress: WatchProgressItem,
    onClick: () -> Unit,
    isTv: Boolean = false,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && isTv) 1.06f else 1f,
        label = "cw_focus_scale"
    )
    val cardWidth = if (isTv) 264.dp else 216.dp
    val context = LocalContext.current
    val resolvedUrl = progress.backdropUrl.ifBlank { progress.posterUrl }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalSurface,
        border = if (focused) BorderStroke(2.5.dp, PureWhite) else BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .width(cardWidth)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .testTag("continue_card_${progress.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                AsyncImage(
                    model = remember(resolvedUrl) {
                        ImageRequest.Builder(context)
                            .data(resolvedUrl.ifBlank { null })
                            .crossfade(true)
                            .build()
                    },
                    contentDescription = progress.title,
                    placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
                    error = painterResource(id = R.drawable.img_cinema_backdrop),
                    fallback = painterResource(id = R.drawable.img_cinema_backdrop),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.5f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = PureWhite)
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    color = CinemaCrimson,
                    trackColor = PureWhite.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = progress.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = if (progress.seasonNumber > 0) {
                    "S${progress.seasonNumber} E${progress.episodeNumber} • ${progress.episodeTitle}"
                } else {
                    "${(progress.progressFraction * 100).toInt()}% watched"
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MediaCarouselRow(
    title: String,
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    isTv: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = if (isTv) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = if (isTv) 32.dp else 16.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = if (isTv) 32.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp)
        ) {
            items(items, key = { it.id }) { media ->
                PosterMediaCard(
                    item = media,
                    onClick = { onItemClick(media) },
                    isTv = isTv
                )
            }
        }
    }
}

@Composable
fun HeroFeaturedBanner(
    item: MediaItem,
    onWatchNow: () -> Unit,
    onDetails: () -> Unit,
    isTv: Boolean = false,
    modifier: Modifier = Modifier
) {
    var watchFocused by remember { mutableStateOf(false) }
    var infoFocused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val resolvedUrl = item.backdropUrl.ifBlank { item.posterUrl }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isTv) 420.dp else 440.dp)
    ) {
        AsyncImage(
            model = remember(resolvedUrl) {
                ImageRequest.Builder(context)
                    .data(resolvedUrl.ifBlank { null })
                    .crossfade(true)
                    .build()
            },
            contentDescription = item.title,
            placeholder = painterResource(id = R.drawable.img_cinema_backdrop),
            error = painterResource(id = R.drawable.img_cinema_backdrop),
            fallback = painterResource(id = R.drawable.img_cinema_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.25f),
                            ObsidianBlack.copy(alpha = 0.45f),
                            ObsidianBlack
                        )
                    )
                )
        )
        if (isTv) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.88f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = if (isTv) 32.dp else 20.dp, vertical = 22.dp)
                .fillMaxWidth(if (isTv) 0.62f else 1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CinemaCrimson,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = item.mediaType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (item.releaseYear.isNotBlank()) {
                    Text(
                        text = item.releaseYear,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.85f)
                    )
                }
                if (item.rating > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("%.1f".format(item.rating), style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.overview.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.82f),
                    maxLines = if (isTv) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onWatchNow,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                    border = if (watchFocused) BorderStroke(2.5.dp, CinemaCrimson) else null,
                    modifier = Modifier
                        .height(48.dp)
                        .onFocusChanged { watchFocused = it.isFocused }
                        .testTag("hero_watch_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch Now", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onDetails,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CharcoalElevated.copy(alpha = 0.72f),
                        contentColor = PureWhite
                    ),
                    border = if (infoFocused) BorderStroke(2.5.dp, PureWhite) else BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .onFocusChanged { infoFocused = it.isFocused }
                        .testTag("hero_details_button")
                ) {
                    Text("Details", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
