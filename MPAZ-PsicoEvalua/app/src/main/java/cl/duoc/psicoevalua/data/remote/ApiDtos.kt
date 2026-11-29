package cl.duoc.psicoevalua.data.remote

data class RegisterStudentRequest(
    val name: String,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class ProfileDto(
    val id: Long,
    val name: String,
    val email: String,
    val role: String
)

data class AuthResponseDto(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: String,
    val user: ProfileDto
)

data class ApiErrorDto(
    val code: String?,
    val message: String?
)
