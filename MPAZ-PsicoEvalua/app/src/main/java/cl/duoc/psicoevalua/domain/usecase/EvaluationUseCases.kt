package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.EvaluationRepository
import cl.duoc.psicoevalua.domain.rule.ReglaCanjeEvaluacion

class CanjearCodigoEvaluacion(private val repository: EvaluationRepository) {
    suspend operator fun invoke(codigo: String, estudianteId: Long) =
        repository.canjearCodigo(codigo, estudianteId)
}

class ObtenerEvaluacionEstudiante(private val repository: EvaluationRepository) {
    suspend operator fun invoke(aplicacionId: Int, estudianteId: Long): Aplicacion? {
        val app = if (estudianteId > 0L) {
            repository.obtenerAplicacionDeEstudiante(aplicacionId, estudianteId)
        } else null
        return app ?: repository.obtenerAplicacion(aplicacionId)
    }
}

class IniciarEvaluacionEstudiante(private val repository: EvaluationRepository) {
    suspend operator fun invoke(aplicacionId: Int, estudianteId: Long): Boolean {
        val aplicacion = repository.obtenerAplicacion(aplicacionId) ?: return false
        return when (aplicacion.estado) {
            EstadoAplicacion.PENDIENTE -> repository.iniciarAplicacion(aplicacionId, estudianteId)
            EstadoAplicacion.EN_DESARROLLO -> true
            EstadoAplicacion.FINALIZADA, EstadoAplicacion.REVISADA -> false
        }
    }
}

class EnviarRespuestasEstudiante(private val repository: EvaluationRepository) {
    suspend operator fun invoke(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>): Boolean {
        val aplicacion = repository.obtenerAplicacion(aplicacionId) ?: return false
        if (aplicacion.estado == EstadoAplicacion.FINALIZADA || aplicacion.estado == EstadoAplicacion.REVISADA) {
            return true
        }
        return repository.registrarRespuestasAlumno(aplicacionId, estudianteId, respuestas)
    }
}

object CalcularPuntajeEvaluacion {
    fun calcular(aplicacion: Aplicacion, instrumento: Instrumento): Int? {
        val terminada = aplicacion.estado == EstadoAplicacion.FINALIZADA ||
            aplicacion.estado == EstadoAplicacion.REVISADA
        if (!instrumento.puntuable || !terminada || aplicacion.respuestas.isEmpty()) return null
        return aplicacion.respuestas.sumOf { it + 1 }
    }

    fun maximo(instrumento: Instrumento): Int =
        instrumento.preguntas.size * instrumento.escala.size
}

object AutorizacionPorRol {
    fun permite(usuario: Usuario?, rolRequerido: Rol): Boolean =
        usuario != null && usuario.rol == rolRequerido
}
