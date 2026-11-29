package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo

interface RepositorioCanjeCodigo {
    suspend fun canjearCodigo(codigo: String, estudianteId: Long): ResultadoCanjeCodigo
}
