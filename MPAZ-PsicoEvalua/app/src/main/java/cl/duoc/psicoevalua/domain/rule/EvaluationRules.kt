package cl.duoc.psicoevalua.domain.rule

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo

object ReglaCanjeEvaluacion {
    fun validar(aplicacion: Aplicacion?, estudianteId: Long): ResultadoCanjeCodigo {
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
