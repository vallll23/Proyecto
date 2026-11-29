package cl.duoc.psicoevalua.domain.usecase

import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.repository.RepositorioCanjeCodigo

class CanjearCodigoEvaluacion(
    private val repositorio: RepositorioCanjeCodigo
) {
    suspend operator fun invoke(codigo: String, estudianteId: Long): ResultadoCanjeCodigo =
        repositorio.canjearCodigo(codigo, estudianteId)
}
