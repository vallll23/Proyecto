package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.repository.EvaluationRepository

class CanjearCodigoEvaluacion(private val repository: EvaluationRepository) {
    operator fun invoke(codigo: String, estudianteId: Long): ResultadoCanjeCodigo {
        val aplicacion = repository.buscarAplicacionPorCodigo(codigo)
            ?: return ResultadoCanjeCodigo.Inexistente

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
