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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.api.ApiConnectionStatus
import com.example.api.ApiDiagnosticsSnapshot
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticsScreen(
    diagnostics: ApiDiagnosticsSnapshot,
    isCheckingApi: Boolean,
    isTv: Boolean,
    onRunConnectionTest: () -> Unit,
    onOpenSettings: () -> Unit,
    onGoHome: () -> Unit,
    onBack: () -> Unit
) {
    val horizPad = if (isTv) 32.dp else 16.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = horizPad, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("diagnostics_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Connection Diagnostics",
                    style = if (isTv) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    modifier = Modifier.testTag("diagnostics_screen_title")
                )
            }
        }

        item {
            val (statusIcon, statusTint) = when (diagnostics.connectionStatus) {
                ApiConnectionStatus.CONNECTED -> Icons.Rounded.CheckCircle to SuccessEmerald
                ApiConnectionStatus.CHECKING -> Icons.Rounded.Sync to MutedGrey
                ApiConnectionStatus.DEMO_MODE -> Icons.Rounded.ErrorOutline to WarningAmber
                else -> Icons.Rounded.ErrorOutline to ErrorCoral
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "API Connection Status",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedGrey
                            )
                            Text(
                                text = diagnostics.connectionStatus.label,
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                modifier = Modifier.testTag("diagnostics_connection_status")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRunConnectionTest,
                            enabled = !isCheckingApi,
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("diagnostics_test_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isCheckingApi) "Testing..." else "Test Connection")
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("diagnostics_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Server Settings", color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = onGoHome,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("diagnostics_home_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Go to Home", color = PureWhite)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Telemetry Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    DiagnosticRow("Startup Initialization Status", diagnostics.startupStatus, "diag_startup_status")
                    DiagnosticDivider()
                    DiagnosticRow("Configured API URL", diagnostics.serverUrl, "diag_server_url")
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Requested Endpoint",
                        diagnostics.requestedEndpoint ?: "None yet",
                        "diag_requested_endpoint"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "HTTP Status Code",
                        diagnostics.httpStatusCode?.toString() ?: "No HTTP response",
                        "diag_http_status"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Response Time",
                        diagnostics.responseTimeMs?.let { "$it ms" } ?: "Not measured yet",
                        "diag_response_time"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Number of Movies Received",
                        diagnostics.movieCountReceived.toString(),
                        "diag_movie_count"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Poster URL Validation Status",
                        diagnostics.posterValidationStatus,
                        "diag_poster_validation"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "JSON Parsing Errors",
                        if (diagnostics.jsonParseErrorCount > 0) {
                            "${diagnostics.jsonParseErrorCount} error(s): ${diagnostics.lastJsonParseError ?: "Parse failure"}"
                        } else {
                            "0 errors"
                        },
                        "diag_json_parse_errors"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Failed Endpoint",
                        diagnostics.failedEndpoint ?: "None",
                        "diag_failed_endpoint"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Last Error Message",
                        diagnostics.lastErrorMessage ?: "None",
                        "diag_error_message"
                    )
                    DiagnosticDivider()
                    DiagnosticRow(
                        "Last Successful Request",
                        diagnostics.lastSuccessfulRequest ?: "Never",
                        "diag_last_success"
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Raw Response Preview (Credentials Redacted)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = diagnostics.rawResponsePreview ?: "No response captured yet.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MutedGrey,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("diag_raw_response_preview")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    tag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MutedGrey
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = PureWhite,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun DiagnosticDivider() {
    HorizontalDivider(color = HairlineBorder.copy(alpha = 0.45f))
}
