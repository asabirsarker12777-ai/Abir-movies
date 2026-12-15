package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class ApiEndpointConfig(
    initialBaseUrl: String = DEFAULT_BASE_URL,
    private val requireHttps: Boolean = true
) {
    private val baseUrlRef = AtomicReference(normalizeInitialUrl(initialBaseUrl, requireHttps))
    private val sessionTokenRef = AtomicReference<String?>(null)

    fun getBaseUrl(): String = baseUrlRef.get()

    fun setBaseUrl(rawUrl: String) {
        val normalized = normalizeUrl(rawUrl)
        if (!requireHttps || validateHttpsServerUrl(normalized) == null) {
            baseUrlRef.set(normalized)
        } else if (rawUrl.isBlank()) {
            baseUrlRef.set("")
        }
    }

    fun validateConfiguredUrl(): String? {
        val current = getBaseUrl()
        if (!requireHttps) {
            return if (current.isBlank()) "Backend URL is not configured." else null
        }
        return validateHttpsServerUrl(current)
    }

    fun isConfigured(): Boolean = validateConfiguredUrl() == null

    fun getSessionToken(): String? = sessionTokenRef.get()

    fun setSessionToken(token: String?) {
        sessionTokenRef.set(token?.takeIf { it.isNotBlank() })
    }

    companion object {
        private const val RETROFIT_PLACEHOLDER_BASE_URL = "https://unconfigured.abir-movies.invalid/"

        private val LOCAL_OR_EMULATOR_HOSTS = setOf(
            "localhost",
            "127.0.0.1",
            "0.0.0.0",
            "10.0.2.2",
            "10.0.3.2",
            "::1",
            "[::1]"
        )

        val DEFAULT_BASE_URL: String by lazy {
            val buildConfigured = BuildConfig.MOVIEBOX_API_BASE_URL.trim()
            if (validateHttpsServerUrl(buildConfigured) == null) {
                normalizeUrl(buildConfigured)
            } else {
                ""
            }
        }

        private fun normalizeInitialUrl(raw: String, requireHttps: Boolean): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val normalized = normalizeUrl(trimmed)
            return if (!requireHttps || validateHttpsServerUrl(normalized) == null) normalized else ""
        }

        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val withScheme = when {
                trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
                trimmed.startsWith("http://", ignoreCase = true) -> "http://" + trimmed.substring(7)
                else -> "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

        fun validateHttpsServerUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return "HTTPS backend URL is not configured. Deploy moviebox-internal-api and set your https:// URL in Settings."
            }
            val normalized = normalizeUrl(trimmed)
            if (normalized.startsWith("http://", ignoreCase = true)) {
                return "Insecure HTTP is disabled. Enter a deployed HTTPS backend URL (https://...)."
            }
            val uri = try {
                URI(normalized)
            } catch (_: Exception) {
                return "Invalid backend URL. Enter an HTTPS URL such as https://your-moviebox-api.example.com/."
            }
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            if (scheme != "https" || host.isBlank()) {
                return "A valid HTTPS backend URL (https://...) is required."
            }
            if (host in LOCAL_OR_EMULATOR_HOSTS || host.endsWith(".local")) {
                return "Localhost and emulator addresses (10.0.2.2) cannot connect from a physical phone. Enter your deployed HTTPS backend URL."
            }
            if (host == "github.com" || host == "www.github.com" || host == "raw.githubusercontent.com") {
                return "GitHub hosts source code, not a running FastAPI server. Deploy moviebox_api_server.py and enter its HTTPS server URL."
            }
            if (host == "unconfigured.abir-movies.invalid") {
                return "HTTPS backend URL is not configured."
            }
            return null
        }

        internal fun retrofitInitUrl(): String = RETROFIT_PLACEHOLDER_BASE_URL
    }
}

class DynamicBaseUrlInterceptor(
    private val config: ApiEndpointConfig
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val validationError = config.validateConfiguredUrl()
        if (validationError != null) {
            throw IOException(validationError)
        }

        val original = chain.request()
        val targetBase = config.getBaseUrl().toHttpUrlOrNull()
            ?: throw IOException("Backend HTTPS URL is invalid or unconfigured.")

        val baseSegments = targetBase.pathSegments.filter { it.isNotEmpty() }
        val reqSegments = original.url.pathSegments.filter { it.isNotEmpty() }
        val builder = original.url.newBuilder()
            .scheme(targetBase.scheme)
            .host(targetBase.host)
            .port(targetBase.port)
        if (baseSegments.isNotEmpty()) {
            builder.encodedPath("/")
            baseSegments.forEach { builder.addPathSegment(it) }
            reqSegments.forEach { builder.addPathSegment(it) }
        }
        val newUrl = builder.build()

        val reqBuilder = original.newBuilder()
            .url(newUrl)
            .header("Accept", "application/json")
        val token = config.getSessionToken()
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        return chain.proceed(reqBuilder.build())
    }
}

object MovieBoxClientFactory {
    const val MAX_API_TIMEOUT_SECONDS = 10L

    fun create(config: ApiEndpointConfig): MovieBoxApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("Cookie")
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(DynamicBaseUrlInterceptor(config))
            .addInterceptor(logging)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .callTimeout(MAX_API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(ApiEndpointConfig.retrofitInitUrl())
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MovieBoxApiService::class.java)
    }
}
