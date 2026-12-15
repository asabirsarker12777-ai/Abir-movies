package com.example.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit contract mirroring the documented FastAPI endpoints in
 * https://github.com/solo12345689/moviebox-internal-api.
 * Returns Response<ResponseBody> so HTTP status codes, empty bodies,
 * envelope payloads, and field type variations are handled without crashing.
 */
interface MovieBoxApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequestDto): Response<ResponseBody>

    @GET("discovery")
    suspend fun getDiscovery(): Response<ResponseBody>

    @GET("search")
    suspend fun search(
        @Query("keyword") keyword: String,
        @Query("type") type: Int = 0,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<ResponseBody>

    @GET("detail/{subject_id}")
    suspend fun getDetail(
        @Path("subject_id") subjectId: String
    ): Response<ResponseBody>

    @GET("episodes/{subject_id}")
    suspend fun getEpisodes(
        @Path("subject_id") subjectId: String,
        @Query("season") season: Int? = null
    ): Response<ResponseBody>

    @GET("stream/{subject_id}")
    suspend fun getStreams(
        @Path("subject_id") subjectId: String,
        @Query("se") season: Int = 0,
        @Query("ep") episode: Int = 0
    ): Response<ResponseBody>

    @GET("subtitles/{subject_id}")
    suspend fun getSubtitles(
        @Path("subject_id") subjectId: String,
        @Query("se") season: Int = 0,
        @Query("ep") episode: Int = 0
    ): Response<ResponseBody>
}
