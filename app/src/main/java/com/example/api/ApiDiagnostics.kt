package com.example.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ApiConnectionStatus(val label: String) {
    CHECKING("Checking connection"),
    UNCONFIGURED("HTTPS backend URL required"),
    CONNECTED("Connected"),
    TIMEOUT("Timed out (10s limit)"),
    NETWORK_UNREACHABLE("Network unreachable"),
    HTTP_ERROR("HTTP error"),
    PARSE_ERROR("Invalid response format"),
    DEMO_MODE("Demo catalog active")
}

data class ApiDiagnosticsSnapshot(
    val connectionStatus: ApiConnectionStatus = ApiConnectionStatus.CHECKING,
    val startupStatus: String = "Starting application...",
    val serverUrl: String = ApiEndpointConfig.DEFAULT_BASE_URL.ifBlank { "Not configured" },
    val requestedEndpoint: String? = null,
    val responseTimeMs: Long? = null,
    val httpStatusCode: Int? = null,
    val failedEndpoint: String? = null,
    val lastErrorMessage: String? = null,
    val rawResponsePreview: String? = null,
    val jsonParseErrorCount: Int = 0,
    val lastJsonParseError: String? = null,
    val movieCountReceived: Int = 0,
    val validPosterCount: Int = 0,
    val totalItemsChecked: Int = 0,
    val posterValidationStatus: String = "Not checked yet",
    val lastSuccessfulRequest: String? = null,
    val isDemoMode: Boolean = false
)

class ApiDiagnosticsTracker {
    private val _state = MutableStateFlow(ApiDiagnosticsSnapshot())
    val state: StateFlow<ApiDiagnosticsSnapshot> = _state.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun updateStartupStatus(status: String) {
        _state.update { it.copy(startupStatus = status) }
    }

    fun updateServerUrl(rawUrl: String) {
        _state.update { it.copy(serverUrl = sanitizeServerUrlForDisplay(rawUrl)) }
    }

    fun markChecking(serverUrl: String) {
        _state.update {
            it.copy(
                connectionStatus = ApiConnectionStatus.CHECKING,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl)
            )
        }
    }

    fun recordRequestAttempt(endpoint: String, serverUrl: String) {
        _state.update {
            it.copy(
                requestedEndpoint = endpoint,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl)
            )
        }
    }

    fun recordSuccess(
        endpoint: String,
        serverUrl: String,
        httpStatusCode: Int,
        responseTimeMs: Long,
        itemsReceived: Int,
        rawResponseBody: String? = null,
        validPosters: Int = 0,
        totalItemsForPosters: Int = 0
    ) {
        val timestamp = synchronized(timeFormat) { timeFormat.format(Date()) }
        val sanitizedPreview = rawResponseBody?.let { sanitizeRawPreview(it) }
        _state.update { current ->
            val nextValid = current.validPosterCount + validPosters
            val nextTotal = current.totalItemsChecked + totalItemsForPosters
            val posterSummary = if (nextTotal > 0) {
                "$nextValid / $nextTotal valid poster URLs"
            } else {
                current.posterValidationStatus
            }
            current.copy(
                connectionStatus = ApiConnectionStatus.CONNECTED,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl),
                requestedEndpoint = endpoint,
                responseTimeMs = responseTimeMs,
                httpStatusCode = httpStatusCode,
                failedEndpoint = null,
                lastErrorMessage = null,
                rawResponsePreview = sanitizedPreview ?: current.rawResponsePreview,
                movieCountReceived = maxOf(current.movieCountReceived, itemsReceived),
                validPosterCount = nextValid,
                totalItemsChecked = nextTotal,
                posterValidationStatus = posterSummary,
                lastSuccessfulRequest = "$endpoint ($itemsReceived items at $timestamp)",
                isDemoMode = false
            )
        }
    }

    fun recordParseError(
        endpoint: String,
        serverUrl: String,
        httpStatusCode: Int,
        responseTimeMs: Long,
        parseErrorMessage: String?,
        rawResponseBody: String?
    ) {
        val sanitizedMsg = redactSensitiveData(parseErrorMessage ?: ApiConnectionStatus.PARSE_ERROR.label)
        val sanitizedPreview = rawResponseBody?.let { sanitizeRawPreview(it) }
        _state.update { current ->
            current.copy(
                connectionStatus = ApiConnectionStatus.PARSE_ERROR,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl),
                requestedEndpoint = endpoint,
                responseTimeMs = responseTimeMs,
                httpStatusCode = httpStatusCode,
                failedEndpoint = endpoint,
                lastErrorMessage = sanitizedMsg,
                rawResponsePreview = sanitizedPreview ?: current.rawResponsePreview,
                jsonParseErrorCount = current.jsonParseErrorCount + 1,
                lastJsonParseError = sanitizedMsg,
                isDemoMode = false
            )
        }
    }

    fun recordFailure(
        endpoint: String,
        serverUrl: String,
        status: ApiConnectionStatus,
        httpStatusCode: Int?,
        responseTimeMs: Long?,
        rawErrorMessage: String?,
        rawResponseBody: String? = null
    ) {
        val sanitizedMsg = redactSensitiveData(rawErrorMessage ?: status.label)
        val sanitizedPreview = rawResponseBody?.let { sanitizeRawPreview(it) }
        _state.update { current ->
            val isParseErr = status == ApiConnectionStatus.PARSE_ERROR
            current.copy(
                connectionStatus = status,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl),
                requestedEndpoint = endpoint,
                responseTimeMs = responseTimeMs,
                httpStatusCode = httpStatusCode,
                failedEndpoint = endpoint,
                lastErrorMessage = sanitizedMsg,
                rawResponsePreview = sanitizedPreview ?: current.rawResponsePreview,
                jsonParseErrorCount = if (isParseErr) current.jsonParseErrorCount + 1 else current.jsonParseErrorCount,
                lastJsonParseError = if (isParseErr) sanitizedMsg else current.lastJsonParseError,
                isDemoMode = false
            )
        }
    }

    fun markDemoMode(serverUrl: String, itemCount: Int) {
        _state.update {
            it.copy(
                connectionStatus = ApiConnectionStatus.DEMO_MODE,
                serverUrl = sanitizeServerUrlForDisplay(serverUrl),
                movieCountReceived = itemCount,
                isDemoMode = true
            )
        }
    }

    companion object {
        fun sanitizeServerUrlForDisplay(rawUrl: String): String {
            if (rawUrl.isBlank()) return "Not configured"
            return try {
                val uri = URI(rawUrl.trim())
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    val portPart = if (uri.port != -1) ":${uri.port}" else ""
                    val pathPart = uri.rawPath.orEmpty().ifBlank { "/" }
                    "${uri.scheme}://${uri.host}$portPart$pathPart"
                } else {
                    redactSensitiveData(rawUrl)
                }
            } catch (_: Exception) {
                redactSensitiveData(rawUrl)
            }
        }

        fun sanitizeRawPreview(rawBody: String, maxChars: Int = 360): String {
            val singleLine = rawBody.trim().replace(Regex("\\s+"), " ")
            if (singleLine.isEmpty()) return "(empty response body)"
            val redactedJsonFields = singleLine
                .replace(
                    Regex("(?i)\"(token|access_token|accessToken|password|secret|authorization|cookie|signCookie)\"\\s*:\\s*\"[^\"]*\""),
                    "\"$1\":\"[REDACTED]\""
                )
            return redactSensitiveData(redactedJsonFields, maxChars = maxChars)
        }

        fun redactSensitiveData(input: String, maxChars: Int = 300): String {
            return input
                .replace(Regex("(?i)bearer\\s+[a-zA-Z0-9._\\-]+"), "Bearer [REDACTED]")
                .replace(Regex("(?i)(token|password|secret|key|auth)=[^&\\s]+"), "$1=[REDACTED]")
                .replace(Regex("://[^/@\\s]+:[^/@\\s]+@"), "://[REDACTED]@")
                .take(maxChars)
        }
    }
}

object ImageUrlSanitizer {
    fun sanitize(rawUrl: String?, baseUrl: String): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase(Locale.US)
        if (lower == "null" || lower == "none" || lower == "n/a" || lower == "undefined") return ""
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) return ""

        val candidate = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> {
                val origin = extractOrigin(baseUrl)
                if (origin.isNotEmpty()) "$origin$trimmed" else ""
            }
            looksLikeRelativeImagePath(trimmed) -> {
                val origin = extractOrigin(baseUrl)
                if (origin.isNotEmpty()) "$origin/$trimmed" else ""
            }
            else -> ""
        }
        if (candidate.isEmpty()) return ""

        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host
            if ((scheme == "http" || scheme == "https") && !host.isNullOrBlank()) {
                candidate
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun looksLikeRelativeImagePath(path: String): Boolean {
        if (path.contains(" ") || path.contains(":")) return false
        return path.contains("/") ||
            path.endsWith(".jpg", ignoreCase = true) ||
            path.endsWith(".jpeg", ignoreCase = true) ||
            path.endsWith(".png", ignoreCase = true) ||
            path.endsWith(".webp", ignoreCase = true) ||
            path.endsWith(".avif", ignoreCase = true)
    }

    private fun extractOrigin(baseUrl: String): String {
        return try {
            val uri = URI(baseUrl.trim())
            val scheme = uri.scheme
            val host = uri.host
            if (!scheme.isNullOrBlank() && !host.isNullOrBlank()) {
                val port = if (uri.port != -1) ":${uri.port}" else ""
                "$scheme://$host$port"
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }
}
