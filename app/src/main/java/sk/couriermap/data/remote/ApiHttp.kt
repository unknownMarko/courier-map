package sk.couriermap.data.remote

import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit

object ApiHttp {
    private const val LOGIN_PATH = "/api/auth/login"

    fun client(
        cookieJar: ApiCookieJar,
        currentUserId: () -> Long?,
        onUnauthorized: (userId: Long) -> Unit,
        debug: Boolean,
    ): OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val userId = currentUserId()
            val request = chain.request().newBuilder()
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json")
                .apply { if (userId != null) header("X-Tms-User", userId.toString()) }
                .build()
            val response = chain.proceed(request)
            if (response.code == 401 && userId != null && request.url.encodedPath != LOGIN_PATH) {
                onUnauthorized(userId)
            }
            response
        })
        .apply {
            if (debug) {
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }
        .build()

    fun api(baseUrl: String, client: OkHttpClient, json: Json): Api = Retrofit.Builder()
        .baseUrl("$baseUrl/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}
