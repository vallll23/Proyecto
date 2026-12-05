package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.Usuario

interface AuthRepository {
    suspend fun registrarEstudiante(nombre: String, correo: String, clave: String, curso: String = ""): ResultadoRegistro
    suspend fun autenticar(correo: String, clave: String): Usuario?
    suspend fun restaurarSesion(): Usuario?
    suspend fun obtenerEstudiantes(): List<Usuario>
    fun cerrarSesion()
}

interface InstrumentRepository {
    suspend fun obtenerInstrumentos(): List<Instrumento>
    suspend fun obtenerInstrumento(id: Int): Instrumento?
    suspend fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String): Long
    suspend fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String): Long
}

interface EvaluationRepository {
    suspend fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String,
        codigoForzado: String? = null
    ): Pair<Long, String>

    suspend fun buscarAplicacionPorCodigo(codigo: String): Aplicacion?
    suspend fun canjearCodigo(codigo: String, estudianteId: Long): ResultadoCanjeCodigo
    suspend fun obtenerAplicaciones(): List<Aplicacion>
    suspend fun obtenerAplicacion(id: Int): Aplicacion?
    suspend fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long): Aplicacion?
    suspend fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long): Boolean
    suspend fun registrarRespuestasAlumno(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>): Boolean
    suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ): Boolean

    suspend fun reasignarEstudiante(
        aplicacionId: Int,
        estudianteId: Long,
        psicologoId: Long
    ): Boolean

}

interface AuditRepository {
    suspend fun registrarTraza(usuario: String, accion: String)
    suspend fun obtenerTrazabilidad(): List<RegistroTraza>
}

interface PsicoEvaluaRepository :
    AuthRepository,
    InstrumentRepository,
    EvaluationRepository,
    AuditRepository
