package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CatalogSourceStatus
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

@Composable
fun LoadingStateView(
    message: String = "Loading catalog...",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = PureWhite,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedGrey
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieServiceUnavailableView(
    message: String,
    onRetry: () -> Unit,
    onGoHome: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp),
            shape = RoundedCornerShape(18.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MutedGrey,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Unable to connect to movie service",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("movie_service_error_title")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message.ifBlank { "The movie server did not respond within the timeout window." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("error_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                    OutlinedButton(
                        onClick = onGoHome,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("error_go_home_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go to Home", color = PureWhite)
                    }
                    OutlinedButton(
                        onClick = onOpenDiagnostics,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("error_diagnostics_button")
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connection Diagnostics", color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorStateView(
    title: String = "Unable to connect to movie service",
    message: String,
    onRetry: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onGoHome: (() -> Unit)? = null,
    onOpenDiagnostics: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onGoHome != null && onOpenDiagnostics != null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MovieServiceUnavailableView(
                message = message,
                onRetry = onRetry,
                onGoHome = onGoHome,
                onOpenDiagnostics = onOpenDiagnostics
            )
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 440.dp),
            shape = RoundedCornerShape(16.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MutedGrey,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("error_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                    if (onOpenDiagnostics != null) {
                        OutlinedButton(
                            onClick = onOpenDiagnostics,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connection Diagnostics", color = PureWhite)
                        }
                    } else if (onOpenSettings != null) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("API Settings", color = PureWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLoadingRow(
    title: String,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    val horizPad = if (isTv) 32.dp else 16.dp
    val cardWidth = if (isTv) 168.dp else 128.dp
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = if (isTv) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            CircularProgressIndicator(
                color = MutedGrey,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizPad),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
            userScrollEnabled = false
        ) {
            items(4) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .width(cardWidth)
                        .aspectRatio(2f / 3f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CharcoalElevated.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
fun SectionFailedRow(
    title: String,
    errorMessage: String,
    isTv: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val horizPad = if (isTv) 32.dp else 16.dp
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = horizPad)) {
        Text(
            text = title,
            style = if (isTv) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            color = PureWhite
        )
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Section unavailable",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGrey,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("section_retry_${title.lowercase().replace(" ", "_")}")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Retry", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun EmptyLibraryView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.size(width = 200.dp, height = 140.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_watchlist),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedGrey,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ApiSourceStatusBanner(
    status: CatalogSourceStatus,
    onRetry: () -> Unit,
    onConfigureApi: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status is CatalogSourceStatus.DevelopmentFallback) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dev Sample Catalog Active",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "Server: ${status.serverUrl}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGrey
                    )
                }
                OutlinedButton(
                    onClick = onConfigureApi,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Server", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Live API", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }
        }
    }
}
