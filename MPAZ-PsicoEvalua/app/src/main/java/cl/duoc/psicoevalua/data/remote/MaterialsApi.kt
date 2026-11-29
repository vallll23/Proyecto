package cl.duoc.psicoevalua.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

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
