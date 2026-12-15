package com.example

import com.example.api.ApiConnectionStatus
import com.example.api.ApiDiagnosticsTracker
import com.example.api.ApiEndpointConfig
import com.example.api.ImageUrlSanitizer
import com.example.api.MovieBoxApiService
import com.example.api.MovieBoxJsonParser
import com.example.model.MediaType
import com.example.model.SectionLoadState
import com.example.repository.MediaCatalogRepository
import com.example.viewmodel.CatalogViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class StartupAndApiIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildService(handler: (String) -> Response): MovieBoxApiService {
        val directExecutor = object : java.util.concurrent.AbstractExecutorService() {
            override fun shutdown() {}
            override fun shutdownNow(): MutableList<Runnable> = mutableListOf()
            override fun isShutdown(): Boolean = false
            override fun isTerminated(): Boolean = false
            override fun awaitTermination(timeout: Long, unit: java.util.concurrent.TimeUnit): Boolean = true
            override fun execute(command: Runnable) = command.run()
        }
        val client = OkHttpClient.Builder()
            .dispatcher(okhttp3.Dispatcher(directExecutor))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath + (req.url.encodedQuery?.let { "?$it" } ?: "")
                handler(path)
            })
            .build()
        return Retrofit.Builder()
            .baseUrl("http://localhost:8000/")
            .client(client)
            .build()
            .create(MovieBoxApiService::class.java)
    }

    private fun jsonResponse(requestPath: String, code: Int, body: String): Response {
        val req = okhttp3.Request.Builder().url("http://localhost:8000$requestPath").build()
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    @Test
    fun `json parser handles envelope numeric ids string ratings cover objects and bad image urls`() {
        val payload = """
            {
              "code": 0,
              "message": "ok",
              "data": {
                "trending": [
                  {
                    "subjectId": 98765,
                    "subjectType": 1,
                    "title": "Interstellar Orbit",
                    "cover": {"url": "//cdn.example.com/posters/interstellar.jpg"},
                    "backdrop": "/images/backdrop.jpg",
                    "year": 2024,
                    "imdbRatingValue": "8.9",
                    "genre": "Sci-Fi, Drama",
                    "duration": 7200
                  },
                  {
                    "id": "bad_img_1",
                    "title": null,
                    "poster": "not-a-valid-url",
                    "rating": null
                  }
                ]
              }
            }
        """.trimIndent()

        val catalog = MovieBoxJsonParser.parseDiscovery(payload, "http://api.example.com:8000/", 45L)
        assertEquals(1, catalog.sections.size)
        val items = catalog.sections.first().items
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("98765", first.id)
        assertEquals(MediaType.MOVIE, first.mediaType)
        assertEquals("Interstellar Orbit", first.title)
        assertEquals("https://cdn.example.com/posters/interstellar.jpg", first.posterUrl)
        assertEquals("http://api.example.com:8000/images/backdrop.jpg", first.backdropUrl)
        assertEquals("2024", first.releaseYear)
        assertEquals(8.9, first.rating, 0.01)
        assertEquals(120, first.durationMinutes)
        assertEquals(listOf("Sci-Fi", "Drama"), first.genres)

        val second = items[1]
        assertEquals("bad_img_1", second.id)
        assertEquals("Untitled", second.title)
        assertEquals("", second.posterUrl)
        assertEquals("", ImageUrlSanitizer.sanitize("javascript:alert(1)", "http://api.example.com:8000/"))
        assertEquals(
            "http://api.example.com:8000/covers/relative.jpg",
            ImageUrlSanitizer.sanitize("covers/relative.jpg", "http://api.example.com:8000/")
        )
    }

    @Test
    fun `json parser unwraps real moviebox BFF operatingList banner customData and subject wrappers`() {
        val bffPayload = """
            {
              "code": 0,
              "data": {
                "operatingList": [
                  {
                    "type": "BANNER",
                    "title": "Featured Banner",
                    "banner": {
                      "items": [
                        {
                          "id": "b1",
                          "image": {"url": "https://cdn.example.com/banner/dune.jpg"},
                          "subject": {
                            "subjectId": 5511,
                            "subjectType": 1,
                            "title": "Dune Part Two",
                            "cover": {"url": "https://cdn.example.com/posters/dune.jpg"},
                            "releaseTime": "2024-03-01",
                            "imdbRatingValue": "8.7",
                            "synopsis": "Paul Atreides unites with the Fremen.",
                            "tags": [{"name": "Sci-Fi"}, {"name": "Adventure"}],
                            "runtime": 166
                          }
                        }
                      ]
                    }
                  },
                  {
                    "title": "Trending Now",
                    "customData": {
                      "items": [
                        {
                          "subjectId": 7788,
                          "subjectType": 2,
                          "title": "Severance",
                          "stills": [{"url": "https://cdn.example.com/stills/severance.jpg"}],
                          "releaseDate": "2022-02-18",
                          "score": 8.8
                        }
                      ]
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val catalog = MovieBoxJsonParser.parseDiscovery(bffPayload, "http://api.example.com:8000/", 32L)
        assertEquals(1, catalog.heroItems.size)
        val hero = catalog.heroItems.first()
        assertEquals("5511", hero.id)
        assertEquals("Dune Part Two", hero.title)
        assertEquals("https://cdn.example.com/posters/dune.jpg", hero.posterUrl)
        assertEquals("https://cdn.example.com/banner/dune.jpg", hero.backdropUrl)
        assertEquals("2024", hero.releaseYear)
        assertEquals(listOf("Sci-Fi", "Adventure"), hero.genres)
        assertEquals(166, hero.durationMinutes)

        val trendingSection = catalog.sections.first { it.key == "trending" }
        assertEquals("Severance", trendingSection.items.first().title)
        assertEquals(MediaType.TV_SERIES, trendingSection.items.first().mediaType)
        assertEquals("https://cdn.example.com/stills/severance.jpg", trendingSection.items.first().posterUrl)
    }

    @Test
    fun `repository records requested endpoint raw preview poster stats and json parse errors safely`() = runBlocking {
        val service = buildService { path ->
            when {
                path.startsWith("/discovery") -> jsonResponse(
                    path,
                    200,
                    """{"token":"top_secret_jwt","trending":[{"id":"m1","title":"Blade Runner","poster":"https://cdn.example.com/br.jpg"},{"id":"m2","title":"Missing Poster"}]}"""
                )
                else -> jsonResponse(path, 200, """{not_valid_json""")
            }
        }
        val config = ApiEndpointConfig("https://api.abir-movies.example/")
        val tracker = ApiDiagnosticsTracker()
        val repo = MediaCatalogRepository(service, config, tracker, requestTimeoutMs = 2_000L)

        val okRes = repo.fetchDiscovery()
        assertTrue(okRes.isSuccess)
        val okDiag = tracker.state.value
        assertEquals("GET /discovery", okDiag.requestedEndpoint)
        assertEquals(200, okDiag.httpStatusCode)
        assertEquals(2, okDiag.movieCountReceived)
        assertEquals(1, okDiag.validPosterCount)
        assertEquals(2, okDiag.totalItemsChecked)
        assertTrue(okDiag.posterValidationStatus.contains("1 / 2"))
        assertFalse(okDiag.rawResponsePreview.orEmpty().contains("top_secret_jwt"))
        assertTrue(okDiag.rawResponsePreview.orEmpty().contains("[REDACTED]"))

        val parseErrRes = repo.search("test")
        assertTrue(parseErrRes.isFailure)
        val errDiag = tracker.state.value
        assertEquals(ApiConnectionStatus.PARSE_ERROR, errDiag.connectionStatus)
        assertEquals(1, errDiag.jsonParseErrorCount)
        assertNotNull(errDiag.lastJsonParseError)
    }

    @Test
    fun `repository rejects HTML responses and unconfigured or github or localhost urls`() = runBlocking {
        assertNotNull(ApiEndpointConfig.validateHttpsServerUrl(""))
        assertNotNull(ApiEndpointConfig.validateHttpsServerUrl("http://10.0.2.2:8000/"))
        assertNotNull(ApiEndpointConfig.validateHttpsServerUrl("http://localhost:8000/"))
        assertNotNull(ApiEndpointConfig.validateHttpsServerUrl("https://github.com/solo12345689/moviebox-internal-api"))
        assertNotNull(ApiEndpointConfig.validateHttpsServerUrl("http://api.abir-movies.example/"))
        assertNull(ApiEndpointConfig.validateHttpsServerUrl("https://moviebox-api.example.com/"))

        val service = buildService { path ->
            jsonResponse(path, 200, "<!DOCTYPE html><html><body>GitHub Repo Page</body></html>")
        }

        val unconfiguredConfig = ApiEndpointConfig("")
        val unconfiguredTracker = ApiDiagnosticsTracker()
        val unconfiguredRepo = MediaCatalogRepository(service, unconfiguredConfig, unconfiguredTracker)
        val unconfiguredRes = unconfiguredRepo.fetchDiscovery()
        assertTrue(unconfiguredRes.isFailure)
        assertEquals(ApiConnectionStatus.UNCONFIGURED, unconfiguredTracker.state.value.connectionStatus)

        val htmlConfig = ApiEndpointConfig("https://moviebox-api.example.com/")
        val htmlTracker = ApiDiagnosticsTracker()
        val htmlRepo = MediaCatalogRepository(service, htmlConfig, htmlTracker)
        val htmlRes = htmlRepo.fetchDiscovery()
        assertTrue(htmlRes.isFailure)
        assertEquals(ApiConnectionStatus.PARSE_ERROR, htmlTracker.state.value.connectionStatus)
        assertTrue(htmlTracker.state.value.lastJsonParseError.orEmpty().contains("HTML"))
    }

    @Test
    fun `repository enforces bounded timeout and records TIMEOUT diagnostics`() = runBlocking {
        val service = buildService { path ->
            Thread.sleep(500)
            jsonResponse(path, 200, """{"trending":[]}""")
        }
        val config = ApiEndpointConfig("https://api.abir-movies.example/")
        val tracker = ApiDiagnosticsTracker()
        val repo = MediaCatalogRepository(
            apiService = service,
            endpointConfig = config,
            diagnosticsTracker = tracker,
            requestTimeoutMs = 120L
        )

        val res = repo.fetchDiscovery()
        assertTrue(res.isFailure)
        val diag = tracker.state.value
        assertEquals(ApiConnectionStatus.TIMEOUT, diag.connectionStatus)
        assertEquals("GET /discovery", diag.failedEndpoint)
        assertNull(diag.httpStatusCode)
    }

    @Test
    fun `repository redacts sensitive tokens from diagnostics error messages`() = runBlocking {
        val service = buildService { _ ->
            throw IOException("Failed with Authorization Bearer super_secret_token_123 and token=xyz789")
        }
        val config = ApiEndpointConfig("https://user:pass@api.abir-movies.example/")
        val tracker = ApiDiagnosticsTracker()
        val repo = MediaCatalogRepository(service, config, tracker, requestTimeoutMs = 2_000L)

        val res = repo.fetchDiscovery()
        assertTrue(res.isFailure)
        val diag = tracker.state.value
        assertFalse(diag.serverUrl.contains("pass"))
        assertFalse(diag.lastErrorMessage.orEmpty().contains("super_secret_token_123"))
        assertFalse(diag.lastErrorMessage.orEmpty().contains("xyz789"))
    }

    @Test
    fun `home screen loads independent sections without stuck loading even when discovery fails`() = runTest(testDispatcher) {
        val animeAttempts = AtomicInteger(0)
        val service = buildService { path ->
            when {
                path.startsWith("/discovery") -> jsonResponse(path, 503, """{"error":"service unavailable"}""")
                path.startsWith("/search") && path.contains("type=1") -> jsonResponse(
                    path,
                    200,
                    """{"items":[{"id":"m1","title":"Inception","subjectType":"MOVIE","poster":"https://cdn.example.com/m1.jpg","rating":8.8,"year":"2010"}]}"""
                )
                path.startsWith("/search") && path.contains("type=2") -> jsonResponse(
                    path,
                    200,
                    """{"items":[{"id":"t1","title":"Dark","subjectType":"TV_SERIES","poster":"https://cdn.example.com/t1.jpg","rating":8.7,"year":"2017"}]}"""
                )
                path.startsWith("/search") && path.contains("type=3") -> {
                    if (animeAttempts.incrementAndGet() == 1) {
                        jsonResponse(path, 200, """{"items":[]}""")
                    } else {
                        jsonResponse(
                            path,
                            200,
                            """{"items":[{"id":"a1","title":"Spirited Away","subjectType":"ANIME","poster":"https://cdn.example.com/a1.jpg","rating":9.0,"year":"2001"}]}"""
                        )
                    }
                }
                else -> jsonResponse(path, 200, """{"items":[]}""")
            }
        }
        val config = ApiEndpointConfig("https://api.abir-movies.example/")
        val tracker = ApiDiagnosticsTracker()
        val repo = MediaCatalogRepository(
            apiService = service,
            endpointConfig = config,
            diagnosticsTracker = tracker,
            requestTimeoutMs = 3_000L,
            ioDispatcher = testDispatcher
        )

        val vm = CatalogViewModel(repo)
        advanceUntilIdle()

        val home = vm.homeState.value
        assertFalse(home.allRequestsFailed)
        // Zero sections or hero should remain stuck in Loading
        assertFalse(home.heroState is SectionLoadState.Loading)
        assertTrue(home.sections.none { it.state is SectionLoadState.Loading })

        val popularSec = home.sections.first { it.key == "popular" }
        assertTrue(popularSec.state is SectionLoadState.Ready)
        assertEquals("Inception", (popularSec.state as SectionLoadState.Ready).items.first().title)

        val tvSec = home.sections.first { it.key == "tv_series" }
        assertTrue(tvSec.state is SectionLoadState.Ready)
        assertEquals("Dark", (tvSec.state as SectionLoadState.Ready).items.first().title)

        val latestSec = home.sections.first { it.key == "latest" }
        assertTrue(latestSec.state is SectionLoadState.Ready)

        val topRatedSec = home.sections.first { it.key == "top_rated" }
        assertTrue(topRatedSec.state is SectionLoadState.Ready)

        val trendingSec = home.sections.first { it.key == "trending" }
        assertTrue(trendingSec.state is SectionLoadState.Failed)

        val animeBeforeRetry = home.sections.first { it.key == "anime" }
        assertTrue(animeBeforeRetry.state is SectionLoadState.Failed)

        // Retrying an individual failed section recovers just that section
        vm.retrySection("anime")
        advanceUntilIdle()
        val animeAfterRetry = vm.homeState.value.sections.first { it.key == "anime" }
        assertTrue(animeAfterRetry.state is SectionLoadState.Ready)
        assertEquals("Spirited Away", (animeAfterRetry.state as SectionLoadState.Ready).items.first().title)
    }

    @Test
    fun `home screen reaches non-blocking error state when all api endpoints fail`() = runTest(testDispatcher) {
        val service = buildService { _ ->
            throw IOException("No internet connection")
        }
        val neverCompletingPrefs = CompletableDeferred<Unit>()
        val config = ApiEndpointConfig("https://api.abir-movies.example/")
        val tracker = ApiDiagnosticsTracker()
        val repo = MediaCatalogRepository(
            apiService = service,
            endpointConfig = config,
            diagnosticsTracker = tracker,
            requestTimeoutMs = 1_500L,
            ioDispatcher = testDispatcher
        )

        val vm = CatalogViewModel(
            catalogRepository = repo,
            awaitPreferences = {
                // Simulate stuck DataStore preference read -> bounded by 1.5s timeout
                neverCompletingPrefs.await()
            }
        )
        // Advance past 1.5s preference timeout + retry delays
        testScheduler.advanceTimeBy(5_000L)
        advanceUntilIdle()

        val home = vm.homeState.value
        assertTrue(home.allRequestsFailed)
        assertFalse(home.errorBannerDismissed)
        assertTrue(home.sections.none { it.state is SectionLoadState.Loading })

        vm.dismissConnectionError()
        assertTrue(vm.homeState.value.errorBannerDismissed)
        assertNotNull(tracker.state.value.failedEndpoint)
    }
}
