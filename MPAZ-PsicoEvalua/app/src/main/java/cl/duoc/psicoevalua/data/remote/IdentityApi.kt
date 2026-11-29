package cl.duoc.psicoevalua.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface IdentityApi {
    @POST("api/v1/auth/students")
    suspend fun register(@Body request: RegisterStudentRequest): Response<ProfileDto>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponseDto>

    @GET("api/v1/users/me")
    suspend fun profile(): Response<ProfileDto>

    @retrofit2.http.GET("api/v1/users/students")
    suspend fun students(): Response<List<ProfileDto>>
}
