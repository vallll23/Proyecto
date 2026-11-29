package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.rule.ReglaCanjeEvaluacion
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglaCanjeEvaluacionTest {
    @Test
    fun rejectsMissingAssignment() {
        assertEquals(
            ResultadoCanjeCodigo.Inexistente,
            ReglaCanjeEvaluacion.validar(null, estudianteId = 12L)
        )
    }

    @Test
    fun rejectsLegacyAssignmentWithoutStudentLink() {
        assertEquals(
            ResultadoCanjeCodigo.SinEstudianteAsignado,
            ReglaCanjeEvaluacion.validar(aplicacion(studentId = null), estudianteId = 12L)
        )
    }

    @Test
    fun rejectsAssignmentOwnedByAnotherStudent() {
        assertEquals(
            ResultadoCanjeCodigo.NoPerteneceAlEstudiante,
            ReglaCanjeEvaluacion.validar(aplicacion(studentId = 13L), estudianteId = 12L)
        )
    }

    @Test
    fun acceptsOwnedPendingAssignmentAndRejectsCompletedOne() {
        assertEquals(
            ResultadoCanjeCodigo.Aceptado(7),
            ReglaCanjeEvaluacion.validar(aplicacion(studentId = 12L), estudianteId = 12L)
        )
        assertEquals(
            ResultadoCanjeCodigo.NoDisponible,
            ReglaCanjeEvaluacion.validar(
                aplicacion(studentId = 12L, estado = EstadoAplicacion.FINALIZADA),
                estudianteId = 12L
            )
        )
    }

    private fun aplicacion(
        studentId: Long?,
        estado: EstadoAplicacion = EstadoAplicacion.PENDIENTE
    ) = Aplicacion(
        id = 7,
        estudiante = "EST-LEGACY",
        curso = "5A",
        instrumentoId = 1,
        estado = estado,
        progreso = 0f,
        inicio = "2026-10-20",
        fin = null,
        respuestas = emptyList(),
        observacion = "",
        studentId = studentId
    )
}
