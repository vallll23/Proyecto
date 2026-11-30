package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

interface SessionTokenStore {
    fun currentAccessToken(): String?
    fun saveAccessToken(token: String)
    fun clear()
}

class InMemorySessionTokenStore : SessionTokenStore {
    @Volatile
    private var accessToken: String? = null

    override fun currentAccessToken(): String? = accessToken

    override fun saveAccessToken(token: String) {
        require(token.isNotBlank()) { "El token de sesión no puede estar vacío." }
        accessToken = token
    }

    override fun clear() {
        accessToken = null
    }
}

data class ApiServices(
    val identity: IdentityApi,
    val materials: MaterialsApi,
    val evaluations: EvaluationsApi
)

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class HttpFailure(
        val status: Int,
        val error: ApiErrorResponseDto?,
        val errorBody: String?
    ) : ApiResult<Nothing>
    data class EmptyBodyFailure(val status: Int) : ApiResult<Nothing>
    data class NetworkFailure(val cause: IOException) : ApiResult<Nothing>
    data class InvalidResponseFailure(val cause: Exception) : ApiResult<Nothing>
}

private val apiErrorJsonParser = Gson()

object ApiClient {
    fun createFromBuildConfiguration(tokenStore: SessionTokenStore): ApiServices {
        val baseUrl = BuildConfig.API_BASE_URL
        require(baseUrl.isNotBlank()) {
            "Configura psicoevaluaApiBaseUrl para crear un cliente remoto."
        }
        return create(baseUrl, tokenStore)
    }

    fun create(baseUrl: String, tokenStore: SessionTokenStore): ApiServices {
        require(baseUrl.isNotBlank() && baseUrl.endsWith("/")) {
            "La URL base de la API debe configurarse explícitamente y terminar en '/'."
        }

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                val token = tokenStore.currentAccessToken()
                if (!token.isNullOrBlank() && chain.request().header("Authorization") == null) {
                    request.header("Authorization", "Bearer $token")
                }
                chain.proceed(request.build())
            }
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return ApiServices(
            identity = retrofit.create(IdentityApi::class.java),
            materials = retrofit.create(MaterialsApi::class.java),
            evaluations = retrofit.create(EvaluationsApi::class.java)
        )
    }
}

suspend fun <T : Any> executeApiCall(call: suspend () -> Response<T>): ApiResult<T> =
    try {
        val response = call()
        if (!response.isSuccessful) {
            val errorBody = response.errorBody()?.string()
            val error = errorBody?.let {
                try {
                    apiErrorJsonParser.fromJson(it, ApiErrorResponseDto::class.java)
                } catch (_: JsonParseException) {
                    null
                } catch (_: IllegalStateException) {
                    null
                }
            }
            ApiResult.HttpFailure(response.code(), error, errorBody)
        } else {
            val body = response.body()
            if (body == null) ApiResult.EmptyBodyFailure(response.code()) else ApiResult.Success(body)
        }
    } catch (error: IOException) {
        ApiResult.NetworkFailure(error)
    } catch (error: JsonParseException) {
        ApiResult.InvalidResponseFailure(error)
    } catch (error: IllegalStateException) {
        ApiResult.InvalidResponseFailure(error)
    }
