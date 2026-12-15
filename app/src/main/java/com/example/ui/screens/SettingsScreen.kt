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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.database.LocalUserPreferences
import com.example.model.CatalogSourceStatus
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userEmail: String?,
    userDisplayName: String?,
    preferences: LocalUserPreferences,
    apiStatus: CatalogSourceStatus?,
    isCheckingApi: Boolean,
    statusBanner: String?,
    isTv: Boolean,
    onClearBanner: () -> Unit,
    onTestApiConnection: () -> Unit,
    onUpdateApiBaseUrl: (String) -> Unit,
    onLoginToApiServer: (String, String) -> Unit,
    onSetAppearanceMode: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetQuality: (String) -> Unit,
    onSetSubtitlesEnabled: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onBack: (() -> Unit)?
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var serverUrlDraft by remember(preferences.apiBaseUrl) { mutableStateOf(preferences.apiBaseUrl) }
    var bffIdentifier by remember { mutableStateOf("") }
    var bffPassword by remember { mutableStateOf("") }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            onClearBanner()
        }
    }

    val horizPad = if (isTv) 32.dp else 16.dp

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = horizPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null && !isTv) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "Settings",
                        style = if (isTv) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
                        color = PureWhite
                    )
                }
            }

            // Account section
            item {
                SettingsCard(title = "Account & Cloud Sync") {
                    Text(
                        text = userDisplayName?.ifBlank { "Google Account" } ?: "Signed In",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MutedGrey)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = PureWhite)
                    }
                }
            }

            // API Connection Status & Configurable Server URL
            item {
                SettingsCard(title = "API Connection Status") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            val (statusIcon, statusTint, statusLabel) = when (apiStatus) {
                                is CatalogSourceStatus.LiveApi -> Triple(
                                    Icons.Rounded.CheckCircle,
                                    SuccessEmerald,
                                    "Connected (${apiStatus.latencyMs}ms)"
                                )
                                is CatalogSourceStatus.DevelopmentFallback -> Triple(
                                    Icons.Rounded.Warning,
                                    WarningAmber,
                                    "Dev Sample Mode (API Unreachable)"
                                )
                                is CatalogSourceStatus.Unavailable -> Triple(
                                    Icons.Rounded.Warning,
                                    ErrorCoral,
                                    "Disconnected: ${apiStatus.message}"
                                )
                                null -> Triple(Icons.Rounded.Dns, MutedGrey, "Checking connection...")
                            }
                            Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(statusLabel, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = onTestApiConnection,
                            enabled = !isCheckingApi,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("test_api_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isCheckingApi) "Testing..." else "Test", color = PureWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = serverUrlDraft,
                        onValueChange = { serverUrlDraft = it },
                        label = { Text("MovieBox BFF Server URL", color = MutedGrey) },
                        placeholder = { Text("https://your-moviebox-api.example.com/", color = MutedGrey) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onUpdateApiBaseUrl(serverUrlDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("save_server_url_button")
                        ) {
                            Text("Save Server URL")
                        }
                        OutlinedButton(
                            onClick = onOpenDiagnostics,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("settings_diagnostics_button")
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connection Diagnostics", color = PureWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Optional API Session Login (POST /login)", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = bffIdentifier,
                        onValueChange = { bffIdentifier = it },
                        label = { Text("Email or Phone", color = MutedGrey) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bffPassword,
                        onValueChange = { bffPassword = it },
                        label = { Text("Password", color = MutedGrey) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (bffIdentifier.isNotBlank() && bffPassword.isNotBlank()) {
                                onLoginToApiServer(bffIdentifier, bffPassword)
                            }
                        },
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Text("Authenticate with Server", color = PureWhite)
                    }
                }
            }

            // Appearance & Language
            item {
                SettingsCard(title = "Appearance & Language") {
                    Text("Theme", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    val appearances = listOf("OBSIDIAN_DARK" to "Obsidian Black", "CINEMA_CONTRAST" to "High Contrast")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        appearances.forEach { (key, label) ->
                            val selected = preferences.appearanceMode == key
                            FilterChip(
                                selected = selected,
                                onClick = { onSetAppearanceMode(key) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureWhite,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CharcoalSurface,
                                    labelColor = MutedGrey
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Preferred Language", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    val languages = listOf("en" to "English", "hi" to "Hindi", "es" to "Español", "fr" to "Français", "ja" to "Japanese")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { (code, label) ->
                            val selected = preferences.preferredLanguage == code
                            FilterChip(
                                selected = selected,
                                onClick = { onSetLanguage(code) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureWhite,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CharcoalSurface,
                                    labelColor = MutedGrey
                                )
                            )
                        }
                    }
                }
            }

            // Playback & Subtitles
            item {
                SettingsCard(title = "Playback & Subtitles") {
                    Text("Default Video Quality", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    val qualities = listOf("AUTO", "1080P", "720P", "480P")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        qualities.forEach { q ->
                            val selected = preferences.defaultQuality == q
                            FilterChip(
                                selected = selected,
                                onClick = { onSetQuality(q) },
                                label = { Text(q) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureWhite,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CharcoalSurface,
                                    labelColor = MutedGrey
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Subtitles by Default", style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                            Text("Automatically turn on available subtitle tracks", style = MaterialTheme.typography.bodySmall, color = MutedGrey)
                        }
                        Switch(
                            checked = preferences.subtitlesEnabled,
                            onCheckedChange = onSetSubtitlesEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = CinemaCrimson, checkedThumbColor = PureWhite)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Play Next Episode", style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                            Text("Continue automatically to the next series episode", style = MaterialTheme.typography.bodySmall, color = MutedGrey)
                        }
                        Switch(
                            checked = preferences.autoPlayNextEpisode,
                            onCheckedChange = onSetAutoPlayNext,
                            colors = SwitchDefaults.colors(checkedTrackColor = CinemaCrimson, checkedThumbColor = PureWhite)
                        )
                    }
                }
            }

            // Storage & Data Management
            item {
                SettingsCard(title = "Storage & History") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearCache,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Image Cache", color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = onClearWatchHistory,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("clear_watch_history_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Watch History", color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = onClearSearchHistory,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("clear_search_history_settings_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Search History", color = PureWhite)
                        }
                    }
                }
            }

            // About ABIR MOVIES
            item {
                SettingsCard(title = "About ABIR MOVIES") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Version 1.0 • Package com.abir.movies", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Built with Jetpack Compose, Android TV Material 3, Media3 ExoPlayer (HLS / DASH / MP4), DataStore, and Cloud Firestore sync. Configured for phone, tablet, and Android TV remote navigation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGrey
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
