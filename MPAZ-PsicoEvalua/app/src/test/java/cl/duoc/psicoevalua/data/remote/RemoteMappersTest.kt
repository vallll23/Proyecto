package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteMappersTest {
    @Test
    fun mapsIdentityAndInstrumentContractsToDomainModels() {
        val psychologist = ProfileResponseDto(31L, "Psicóloga", "psi@example.test", "PSYCHOLOGIST").toDomain()
        val student = ProfileResponseDto(42L, "Estudiante", "student@example.test", "STUDENT").toDomain()
        val material = InstrumentResponseDto(
            id = 5L,
            name = "Instrumento",
            type = "Escala",
            description = "Descripción",
            ageRange = "8-12",
            timeMinutes = 20,
            status = "DISPONIBLE",
            instructions = "Instrucciones",
            scale = listOf("Nunca", "Siempre"),
            questions = listOf("Pregunta"),
            scoreable = true
        ).toDomain()

        assertEquals(Rol.PSICOLOGO, psychologist.rol)
        assertEquals(Rol.ESTUDIANTE, student.rol)
        assertEquals(EstadoInstrumento.DISPONIBLE, material.estado)
        assertEquals(listOf("Pregunta"), material.preguntas)
        assertTrue(material.toRequestDto().scoreable)
    }

    @Test
    fun mapsAssignmentStateAndRejectsUnsupportedRemoteIdentifiersAndRoles() {
        val assignment = AssignmentResponseDto(
            id = 19L,
            code = "PSI-ABCDEFGH",
            studentId = 42L,
            studentName = "Estudiante",
            course = "5A",
            instrumentId = 5L,
            psychologistId = 31L,
            instrumentQuestions = listOf("Pregunta"),
            instrumentScale = listOf("No", "Sí"),
            responses = listOf(1),
            status = "FINALIZADA",
            progress = 1f,
            startedAt = "2026-11-29T12:00:00Z",
            finishedAt = "2026-11-29T12:10:00Z",
            observation = "",
            reviewed = false
        ).toDomain()

        assertEquals(EstadoAplicacion.FINALIZADA, assignment.estado)
        assertEquals(42L, assignment.studentId)
        assertEquals(listOf(1), assignment.respuestas)
        assertEquals("", assignment.observacion)
        assertThrows(RepositoryException::class.java) {
            ProfileResponseDto(1L, "Unknown", "unknown@example.test", "ADMIN").toDomain()
        }
        assertThrows(RepositoryException::class.java) {
            InstrumentResponseDto(
                id = Int.MAX_VALUE.toLong() + 1,
                name = "Instrumento",
                type = "Tipo",
                description = "",
                ageRange = "",
                timeMinutes = 1,
                status = "DISPONIBLE",
                instructions = "",
                scale = emptyList(),
                questions = emptyList(),
                scoreable = false
            ).toDomain()
        }
    }
}
