package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento

fun calcularPuntajeEvaluacion(aplicacion: Aplicacion, instrumento: Instrumento): Int? {
    val terminada = aplicacion.estado == EstadoAplicacion.FINALIZADA ||
        aplicacion.estado == EstadoAplicacion.REVISADA
    if (!instrumento.puntuable || !terminada || aplicacion.respuestas.isEmpty()) return null
    return aplicacion.respuestas.sumOf { it + 1 }
}

fun puntajeMaximoEvaluacion(instrumento: Instrumento): Int =
    instrumento.preguntas.size * instrumento.escala.size
