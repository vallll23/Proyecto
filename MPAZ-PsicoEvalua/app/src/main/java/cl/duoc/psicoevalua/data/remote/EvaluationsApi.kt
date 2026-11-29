package cl.duoc.psicoevalua.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class CreateAssignmentRequestDto(
    val studentId: Long,
    val studentName: String,
    val course: String,
    val instrumentId: Long
)

data class AssignmentResponseDto(
    val id: Long,
    val code: String,
    val studentId: Long,
    val studentName: String,
    val course: String,
    val instrumentId: Long,
    val psychologistId: Long,
    val instrumentName: String?,
    val instrumentType: String?,
    val instrumentDescription: String?,
    val instrumentAgeRange: String?,
    val instrumentTimeMinutes: Int?,
    val instrumentInstructions: String?,
    val instrumentScoreable: Boolean?,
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

data class RedeemCodeRequestDto(val code: String)
data class SubmitResponsesRequestDto(val responses: List<Int>)
data class ObservationRequestDto(val observation: String, val markReviewed: Boolean)

data class AuditEventDto(
    val id: Long,
    val occurredAt: String,
    val actorId: Long,
    val action: String,
    val assignmentId: Long
)

interface EvaluationsApi {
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

    @GET("api/v1/assignments/audit")
    suspend fun auditHistory(): Response<List<AuditEventDto>>
}
