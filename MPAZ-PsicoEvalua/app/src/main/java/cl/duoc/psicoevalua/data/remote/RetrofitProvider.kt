package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.BuildConfig
import retrofit2.Retrofit

object RetrofitProvider {
    fun create(): Retrofit {
        val baseUrl = BuildConfig.PSICOEVALUA_API_BASE_URL
        check(baseUrl.isNotBlank()) {
            "Configura psicoevaluaApiBaseUrl antes de crear un cliente REST."
        }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .build()
    }
}
