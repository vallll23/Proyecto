package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.EvaluationRepository

class CanjearCodigoEvaluacion(private val repository: EvaluationRepository) {
    operator fun invoke(codigo: String, estudianteId: Long): ResultadoCanjeCodigo {
        val aplicacion = repository.buscarAplicacionPorCodigo(codigo)
        return ReglaCanjeEvaluacion.validar(aplicacion, estudianteId)
    }
}

object ReglaCanjeEvaluacion {
    fun validar(
        aplicacion: cl.duoc.psicoevalua.domain.model.Aplicacion?,
        estudianteId: Long
    ): ResultadoCanjeCodigo {
        if (aplicacion == null) return ResultadoCanjeCodigo.Inexistente
        if (aplicacion.studentId == null) return ResultadoCanjeCodigo.SinEstudianteAsignado
        if (aplicacion.studentId != estudianteId) return ResultadoCanjeCodigo.NoPerteneceAlEstudiante
        if (aplicacion.estado != EstadoAplicacion.PENDIENTE &&
            aplicacion.estado != EstadoAplicacion.EN_DESARROLLO
        ) {
            return ResultadoCanjeCodigo.NoDisponible
        }

        return ResultadoCanjeCodigo.Aceptado(aplicacion.id)
    }
}

class ObtenerEvaluacionEstudiante(private val repository: EvaluationRepository) {
    operator fun invoke(aplicacionId: Int, estudianteId: Long) =
        repository.obtenerAplicacionDeEstudiante(aplicacionId, estudianteId)
}

class EnviarRespuestasEstudiante(private val repository: EvaluationRepository) {
    operator fun invoke(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>): Boolean {
        val aplicacion = repository.obtenerAplicacionDeEstudiante(aplicacionId, estudianteId) ?: return false
        if (aplicacion.estado != EstadoAplicacion.PENDIENTE &&
            aplicacion.estado != EstadoAplicacion.EN_DESARROLLO
        ) {
            return false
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
