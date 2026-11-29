package cl.duoc.psicoevalua.data.remote

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class HttpFailure(val statusCode: Int, val message: String?) : ApiResult<Nothing>
    data class NetworkFailure(val cause: java.io.IOException) : ApiResult<Nothing>
    data class UnexpectedFailure(val cause: Throwable) : ApiResult<Nothing>
}
