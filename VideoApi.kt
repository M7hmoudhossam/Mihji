package com.videomimic.app.data

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class VideoRequest(
    val model: String,
    val prompt: String,
    val seconds: String = "8",
    val size: String = "720x1280",
)

data class VideoJob(
    val id: String,
    val status: String?,              // queued | in_progress | completed | failed
    val progress: Int? = null,
    val error: ApiError? = null,
    @SerializedName("url") val url: String? = null,
)

data class ApiError(val message: String?)

interface VideoApi {
    @POST("v1/videos")
    suspend fun create(@Body body: VideoRequest): VideoJob

    @GET("v1/videos/{id}")
    suspend fun get(@Path("id") id: String): VideoJob

    @Streaming
    @GET("v1/videos/{id}/content")
    suspend fun content(@Path("id") id: String): ResponseBody

    @Streaming
    @GET
    suspend fun download(@Url url: String): ResponseBody

    companion object {
        fun create(s: ApiSettings): VideoApi {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    chain.proceed(chain.request().newBuilder()
                        .header("Authorization", "Bearer ${s.apiKey}").build())
                }
                .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
                .readTimeout(120, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(s.baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(VideoApi::class.java)
        }
    }
}
