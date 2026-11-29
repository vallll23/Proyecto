package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object RetrofitProvider {
    fun create(sessionStore: SessionStore): Retrofit {
        val baseUrl = BuildConfig.PSICOEVALUA_API_BASE_URL
        check(baseUrl.isNotBlank()) {
            "Configura psicoevaluaApiBaseUrl antes de crear un cliente REST."
        }
        val authInterceptor = okhttp3.Interceptor { chain ->
            val original = chain.request()
            val token = sessionStore.token()
            val request = if (!token.isNullOrBlank()) {
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                original
            }
            chain.proceed(request)
        }
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
