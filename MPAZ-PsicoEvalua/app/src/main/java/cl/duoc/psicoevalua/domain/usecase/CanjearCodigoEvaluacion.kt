package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.repository.RepositorioCanjeCodigo

class CanjearCodigoEvaluacion(
    private val repositorio: RepositorioCanjeCodigo
) {
    operator fun invoke(codigo: String, estudianteId: Long): ResultadoCanjeCodigo {
        val aplicacion = repositorio.buscarAplicacionPorCodigo(codigo)
            ?: return ResultadoCanjeCodigo.NoExiste

        if (aplicacion.estudianteId != estudianteId) {
            return ResultadoCanjeCodigo.NoCorrespondeAlEstudiante
        }

        if (aplicacion.estado != EstadoAplicacion.PENDIENTE &&
            aplicacion.estado != EstadoAplicacion.EN_DESARROLLO
        ) {
            return ResultadoCanjeCodigo.YaUtilizado
        }

        val instrumento = repositorio.obtenerInstrumento(aplicacion.instrumentoId)
        if (instrumento?.estado != EstadoInstrumento.DISPONIBLE) {
            return ResultadoCanjeCodigo.InstrumentoNoDisponible
        }

        if (!repositorio.iniciarAplicacion(aplicacion.id, estudianteId)) {
            return ResultadoCanjeCodigo.YaUtilizado
        }

        return ResultadoCanjeCodigo.Aceptado(aplicacion.id)
    }
}
