package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento

interface RepositorioCanjeCodigo {
    fun buscarAplicacionPorCodigo(codigo: String): Aplicacion?
    fun obtenerInstrumento(id: Int): Instrumento?
    fun iniciarAplicacion(id: Int, estudianteId: Long): Boolean
}
