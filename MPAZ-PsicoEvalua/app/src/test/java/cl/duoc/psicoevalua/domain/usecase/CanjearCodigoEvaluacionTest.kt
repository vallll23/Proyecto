package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.repository.RepositorioCanjeCodigo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanjearCodigoEvaluacionTest {
    @Test
    fun rejectsCodeAssignedToAnotherStudent() {
        val repositorio = RepositorioFalso(
            aplicacion = aplicacion(estudianteId = 12L),
            instrumento = instrumento()
        )

        val resultado = CanjearCodigoEvaluacion(repositorio)("PSI-ABCD", estudianteId = 34L)

        assertEquals(ResultadoCanjeCodigo.NoCorrespondeAlEstudiante, resultado)
        assertFalse(repositorio.inicioIntentado)
    }

    @Test
    fun rejectsLegacyCodeWithoutAccountOwner() {
        val repositorio = RepositorioFalso(
            aplicacion = aplicacion(estudianteId = null),
            instrumento = instrumento()
        )

        val resultado = CanjearCodigoEvaluacion(repositorio)("PSI-ABCD", estudianteId = 34L)

        assertEquals(ResultadoCanjeCodigo.NoCorrespondeAlEstudiante, resultado)
        assertFalse(repositorio.inicioIntentado)
    }

    @Test
    fun startsEvaluationForAssignedStudentWhenInstrumentIsAvailable() {
        val repositorio = RepositorioFalso(
            aplicacion = aplicacion(estudianteId = 34L),
            instrumento = instrumento(EstadoInstrumento.DISPONIBLE)
        )

        val resultado = CanjearCodigoEvaluacion(repositorio)("PSI-ABCD", estudianteId = 34L)

        assertEquals(ResultadoCanjeCodigo.Aceptado(7), resultado)
        assertTrue(repositorio.inicioIntentado)
    }

    @Test
    fun rejectsEvaluationWhenInstrumentIsUnavailable() {
        val repositorio = RepositorioFalso(
            aplicacion = aplicacion(estudianteId = 34L),
            instrumento = instrumento(EstadoInstrumento.NO_DISPONIBLE)
        )

        val resultado = CanjearCodigoEvaluacion(repositorio)("PSI-ABCD", estudianteId = 34L)

        assertEquals(ResultadoCanjeCodigo.InstrumentoNoDisponible, resultado)
        assertFalse(repositorio.inicioIntentado)
    }

    @Test
    fun rejectsCompletedEvaluation() {
        val repositorio = RepositorioFalso(
            aplicacion = aplicacion(estudianteId = 34L, estado = EstadoAplicacion.FINALIZADA),
            instrumento = instrumento()
        )

        val resultado = CanjearCodigoEvaluacion(repositorio)("PSI-ABCD", estudianteId = 34L)

        assertEquals(ResultadoCanjeCodigo.YaUtilizado, resultado)
        assertFalse(repositorio.inicioIntentado)
    }

    private class RepositorioFalso(
        private val aplicacion: Aplicacion?,
        private val instrumento: Instrumento?
    ) : RepositorioCanjeCodigo {
        var inicioIntentado = false

        override fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? = aplicacion

        override fun obtenerInstrumento(id: Int): Instrumento? = instrumento

        override fun iniciarAplicacion(id: Int, estudianteId: Long): Boolean {
            inicioIntentado = true
            return true
        }
    }

    companion object {
        private fun aplicacion(
            estudianteId: Long?,
            estado: EstadoAplicacion = EstadoAplicacion.PENDIENTE
        ) = Aplicacion(
            id = 7,
            estudiante = "Estudiante",
            curso = "5.º A",
            instrumentoId = 2,
            estado = estado,
            progreso = 0f,
            inicio = "",
            fin = null,
            respuestas = emptyList(),
            observacion = "",
            estudianteId = estudianteId
        )

        private fun instrumento(estado: EstadoInstrumento = EstadoInstrumento.DISPONIBLE) = Instrumento(
            id = 2,
            nombre = "Instrumento",
            tipo = "",
            descripcion = "",
            rangoEdad = "",
            tiempoMin = 10,
            estado = estado,
            instrucciones = "",
            escala = listOf("Sí", "No"),
            preguntas = listOf("Pregunta"),
            puntuable = false
        )
    }
}
