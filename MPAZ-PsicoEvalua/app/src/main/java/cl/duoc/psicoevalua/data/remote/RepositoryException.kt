package cl.duoc.psicoevalua.data.remote

class RepositoryException(
    val statusCode: Int,
    val code: String?,
    override val message: String
) : RuntimeException(message)
