package com.cgc.aistudyassistant.data

import com.cgc.aistudyassistant.BuildConfig
import com.google.gson.FieldNamingPolicy
import com.google.gson.GsonBuilder
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface ApiService {
    @POST("auth/login") suspend fun login(@Body request: LoginRequest): TokenResponse
    @POST("auth/register") suspend fun register(@Body request: RegisterRequest): TokenResponse
    @GET("materials") suspend fun materials(): List<MaterialDto>
    @Multipart @POST("materials") suspend fun upload(@Part file: MultipartBody.Part, @Part("title") title: RequestBody): MaterialDto
    @POST("study/ask") suspend fun ask(@Body request: AskRequest): StudyResponse
    @POST("study/summarize") suspend fun summarize(@Body request: SummaryRequest): StudyResponse
    @POST("quizzes/generate") suspend fun generateQuiz(@Body request: QuizRequest): QuizDto
    @POST("quizzes/{id}/submit") suspend fun submitQuiz(@retrofit2.http.Path("id") id: Long, @Body request: QuizSubmission): QuizResult
    @GET("analytics/overview") suspend fun overview(): OverviewDto
}

object ApiFactory {
    fun create(session: Session): ApiService {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = session.token
                val original = chain.request()
                // Resolve the API host at request time so the user can configure a
                // phone-accessible FastAPI server rather than emulator-only 10.0.2.2.
                val configured = session.serverUrl.toHttpUrlOrNull()
                val routedUrl = configured?.newBuilder()
                    ?.encodedPath(original.url.encodedPath)
                    ?.encodedQuery(original.url.encodedQuery)
                    ?.build() ?: original.url
                val request = original.newBuilder().url(routedUrl).apply {
                    if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
                }.build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(240, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val gson = GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build().create(ApiService::class.java)
    }
}
