package cl.duoc.psicoevalua.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class RegisterStudentRequestDto(val name: String, val email: String, val password: String)
data class LoginRequestDto(val email: String, val password: String)
data class ProfileResponseDto(val id: Long, val name: String, val email: String, val role: String)
data class AuthResponseDto(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: String,
    val user: ProfileResponseDto
)
data class ApiErrorResponseDto(
    val timestamp: String? = null,
    val status: Int,
    val code: String,
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
)

data class InstrumentRequestDto(
    val name: String,
    val type: String,
    val description: String,
    val ageRange: String,
    val timeMinutes: Int,
    val status: String,
    val instructions: String,
    val scale: List<String>,
    val questions: List<String>,
    val scoreable: Boolean
)
data class InstrumentResponseDto(
    val id: Long,
    val name: String,
    val type: String,
    val description: String,
    val ageRange: String,
    val timeMinutes: Int,
    val status: String,
    val instructions: String,
    val scale: List<String>,
    val questions: List<String>,
    val scoreable: Boolean
)

data class CreateAssignmentRequestDto(
    val studentId: Long,
    val studentName: String,
    val course: String,
    val instrumentId: Long
)
data class RedeemCodeRequestDto(val code: String)
data class SubmitResponsesRequestDto(val responses: List<Int>)
data class ObservationRequestDto(val observation: String, val markReviewed: Boolean)
data class TraceEventRequestDto(val action: String)
data class TraceEventResponseDto(val eventTime: String, val username: String, val action: String)
data class AssignmentResponseDto(
    val id: Long,
    val code: String,
    val studentId: Long,
    val studentName: String,
    val course: String,
    val instrumentId: Long,
    val psychologistId: Long,
    val instrumentQuestions: List<String>,
    val instrumentScale: List<String>,
    val responses: List<Int>,
    val status: String,
    val progress: Float,
    val startedAt: String,
    val finishedAt: String?,
    val observation: String,
    val reviewed: Boolean
)

interface IdentityApi {
    @POST("api/v1/auth/students")
    suspend fun registerStudent(@Body request: RegisterStudentRequestDto): Response<ProfileResponseDto>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthResponseDto>

    @GET("api/v1/users/me")
    suspend fun profile(): Response<ProfileResponseDto>

    @GET("api/v1/users/students")
    suspend fun students(): Response<List<ProfileResponseDto>>
}

interface MaterialsApi {
    @GET("api/v1/materials")
    suspend fun listMaterials(): Response<List<InstrumentResponseDto>>

    @GET("api/v1/materials/{id}")
    suspend fun getMaterial(@Path("id") id: Long): Response<InstrumentResponseDto>

    @POST("api/v1/materials")
    suspend fun createMaterial(@Body request: InstrumentRequestDto): Response<InstrumentResponseDto>

    @PUT("api/v1/materials/{id}")
    suspend fun updateMaterial(
        @Path("id") id: Long,
        @Body request: InstrumentRequestDto
    ): Response<InstrumentResponseDto>
}

interface EvaluationsApi {
    @POST("api/v1/assignments/audit")
    suspend fun recordTrace(@Body request: TraceEventRequestDto): Response<TraceEventResponseDto>

    @GET("api/v1/assignments/audit")
    suspend fun listTraceability(): Response<List<TraceEventResponseDto>>

    @POST("api/v1/assignments")
    suspend fun createAssignment(@Body request: CreateAssignmentRequestDto): Response<AssignmentResponseDto>

    @GET("api/v1/assignments")
    suspend fun listAssignments(): Response<List<AssignmentResponseDto>>

    @GET("api/v1/assignments/{id}")
    suspend fun getAssignment(@Path("id") id: Long): Response<AssignmentResponseDto>

    @POST("api/v1/assignments/redeem")
    suspend fun redeemCode(@Body request: RedeemCodeRequestDto): Response<AssignmentResponseDto>

    @POST("api/v1/assignments/{id}/responses")
    suspend fun submitResponses(
        @Path("id") id: Long,
        @Body request: SubmitResponsesRequestDto
    ): Response<AssignmentResponseDto>

    @POST("api/v1/assignments/{id}/observation")
    suspend fun saveObservation(
        @Path("id") id: Long,
        @Body request: ObservationRequestDto
    ): Response<AssignmentResponseDto>
}
