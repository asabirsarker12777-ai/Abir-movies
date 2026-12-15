package com.example

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.api.ApiDiagnosticsTracker
import com.example.api.ApiEndpointConfig
import com.example.api.MovieBoxClientFactory
import com.example.database.UserDataRepository
import com.example.database.UserPreferencesStore
import com.example.repository.MediaCatalogRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val preferencesLoadedDeferred = CompletableDeferred<Unit>()

    val preferencesStore = UserPreferencesStore(appContext)
    val endpointConfig = ApiEndpointConfig()
    val diagnosticsTracker = ApiDiagnosticsTracker()
    private val apiService = MovieBoxClientFactory.create(endpointConfig)

    val catalogRepository = MediaCatalogRepository(
        apiService = apiService,
        endpointConfig = endpointConfig,
        diagnosticsTracker = diagnosticsTracker
    )

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    val userDataRepository: UserDataRepository by lazy {
        UserDataRepository(firestore)
    }

    val imageLoader: ImageLoader by lazy {
        val imageOkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val original = chain.request()
                val reqBuilder = original.newBuilder()
                    .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                    .header("User-Agent", "ABIR-MOVIES-Android/1.0")

                val serverHost = endpointConfig.getBaseUrl().toHttpUrlOrNull()?.host
                val token = endpointConfig.getSessionToken()
                if (!serverHost.isNullOrBlank() &&
                    original.url.host.equals(serverHost, ignoreCase = true) &&
                    !token.isNullOrBlank()
                ) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }

                chain.proceed(reqBuilder.build())
            }
            .build()

        ImageLoader.Builder(appContext)
            .okHttpClient(imageOkHttpClient)
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("poster_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    init {
        diagnosticsTracker.updateStartupStatus("Loading preferences...")
        scope.launch {
            try {
                val prefs = withTimeoutOrNull(1_500L) {
                    preferencesStore.preferencesFlow.first()
                }
                if (prefs != null) {
                    endpointConfig.setBaseUrl(prefs.apiBaseUrl)
                    diagnosticsTracker.updateServerUrl(endpointConfig.getBaseUrl())
                }
                diagnosticsTracker.updateStartupStatus("App initialized")
            } catch (_: Exception) {
                diagnosticsTracker.updateStartupStatus("App initialized (default config)")
            } finally {
                preferencesLoadedDeferred.complete(Unit)
            }
        }
    }

    suspend fun awaitInitialPreferences() {
        withTimeoutOrNull(1_500L) {
            preferencesLoadedDeferred.await()
        }
    }
}
