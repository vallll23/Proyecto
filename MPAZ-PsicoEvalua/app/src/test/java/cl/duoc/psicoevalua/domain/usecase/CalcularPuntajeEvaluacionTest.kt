package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalcularPuntajeEvaluacionTest {
    @Test
    fun calculatesScoreForCompletedScoredInstrument() {
        val puntaje = calcularPuntajeEvaluacion(
            aplicacion(EstadoAplicacion.FINALIZADA, listOf(2, 0, 3)),
            instrumento(puntuable = true)
        )

        assertEquals(8, puntaje)
    }

    @Test
    fun doesNotCalculateScoreForUnfinishedOrNonScoredApplications() {
        assertNull(
            calcularPuntajeEvaluacion(
                aplicacion(EstadoAplicacion.EN_DESARROLLO, listOf(2)),
                instrumento(puntuable = true)
            )
        )
        assertNull(
            calcularPuntajeEvaluacion(
                aplicacion(EstadoAplicacion.REVISADA, listOf(2)),
                instrumento(puntuable = false)
            )
        )
    }

    private fun aplicacion(estado: EstadoAplicacion, respuestas: List<Int>) = Aplicacion(
        id = 1,
        estudiante = "Estudiante",
        curso = "5.º A",
        instrumentoId = 1,
        estado = estado,
        progreso = 1f,
        inicio = "",
        fin = "",
        respuestas = respuestas,
        observacion = ""
    )

    private fun instrumento(puntuable: Boolean) = Instrumento(
        id = 1,
        nombre = "Instrumento",
        tipo = "",
        descripcion = "",
        rangoEdad = "",
        tiempoMin = 10,
        estado = EstadoInstrumento.DISPONIBLE,
        instrucciones = "",
        escala = listOf("0", "1", "2", "3"),
        preguntas = listOf("1", "2", "3"),
        puntuable = puntuable
    )
}
