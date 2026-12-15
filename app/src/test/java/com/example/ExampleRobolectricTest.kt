package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.api.ApiConnectionStatus
import com.example.api.ApiDiagnosticsSnapshot
import com.example.model.CatalogSourceStatus
import com.example.model.HomeCategoryFeed
import com.example.model.HomeDashboardState
import com.example.model.SectionLoadState
import com.example.model.UiState
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AbirMoviesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ABIR MOVIES", appName)
    }

    @Test
    fun `home screen renders immediately without blocking loading spinner`() {
        val loadingDashboard = HomeDashboardState(
            heroState = SectionLoadState.Loading,
            sections = listOf(
                HomeCategoryFeed("trending", "Trending Movies", SectionLoadState.Loading),
                HomeCategoryFeed("popular", "Popular Movies", SectionLoadState.Loading),
                HomeCategoryFeed("tv_series", "TV Shows", SectionLoadState.Loading)
            ),
            allRequestsFailed = false
        )

        composeRule.setContent {
            AbirMoviesTheme(isTv = false) {
                HomeScreen(
                    homeState = loadingDashboard,
                    watchHistoryState = UiState.Success(emptyList()),
                    isTv = false,
                    onRetry = {},
                    onRetrySection = {},
                    onDismissError = {},
                    onActivateDebugDemo = {},
                    onItemClick = {},
                    onQuickPlay = {},
                    onResumeProgress = {},
                    onOpenSettings = {},
                    onOpenDiagnostics = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
        composeRule.onNodeWithText("Loading ABIR MOVIES...").assertDoesNotExist()
        composeRule.onNodeWithText("Trending Movies").assertIsDisplayed()
        composeRule.onNodeWithText("Popular Movies").assertIsDisplayed()
    }

    @Test
    fun `home screen displays Unable to connect error card with required actions`() {
        var retried = false
        var wentHome = false
        var openedDiag = false

        val failedDashboard = HomeDashboardState(
            heroState = SectionLoadState.Failed("Timeout"),
            sections = emptyList(),
            sourceStatus = CatalogSourceStatus.Unavailable("https://api.abir-movies.example/", "Request timed out after 10s"),
            allRequestsFailed = true,
            errorBannerDismissed = false
        )

        composeRule.setContent {
            AbirMoviesTheme(isTv = false) {
                HomeScreen(
                    homeState = failedDashboard,
                    watchHistoryState = UiState.Success(emptyList()),
                    isTv = false,
                    onRetry = { retried = true },
                    onRetrySection = {},
                    onDismissError = { wentHome = true },
                    onActivateDebugDemo = {},
                    onItemClick = {},
                    onQuickPlay = {},
                    onResumeProgress = {},
                    onOpenSettings = {},
                    onOpenDiagnostics = { openedDiag = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Unable to connect to movie service").assertIsDisplayed()
        composeRule.onNodeWithTag("error_retry_button").performClick()
        composeRule.onNodeWithTag("error_go_home_button").performClick()
        composeRule.onNodeWithTag("error_diagnostics_button").performClick()
        composeRule.waitForIdle()

        assertTrue(retried)
        assertTrue(wentHome)
        assertTrue(openedDiag)
    }

    @Test
    fun `diagnostics screen renders live telemetry fields`() {
        val snapshot = ApiDiagnosticsSnapshot(
            connectionStatus = ApiConnectionStatus.HTTP_ERROR,
            startupStatus = "Home UI ready (14ms)",
            serverUrl = "http://192.168.1.50:8000/",
            responseTimeMs = 412L,
            httpStatusCode = 503,
            failedEndpoint = "GET /discovery",
            lastErrorMessage = "HTTP 503 Service Unavailable",
            movieCountReceived = 18,
            lastSuccessfulRequest = "GET /search?type=1 (18 items at 22:10:00)"
        )

        composeRule.setContent {
            AbirMoviesTheme(isTv = false) {
                DiagnosticsScreen(
                    diagnostics = snapshot,
                    isCheckingApi = false,
                    isTv = false,
                    onRunConnectionTest = {},
                    onOpenSettings = {},
                    onGoHome = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("diagnostics_screen_title").assertIsDisplayed()
        composeRule.onNodeWithText("HTTP error").assertIsDisplayed()
        composeRule.onNodeWithText("412 ms").assertIsDisplayed()
        composeRule.onNodeWithText("503").assertIsDisplayed()
        composeRule.onNodeWithText("GET /discovery").assertIsDisplayed()
        composeRule.onNodeWithText("18").assertIsDisplayed()
    }
}
