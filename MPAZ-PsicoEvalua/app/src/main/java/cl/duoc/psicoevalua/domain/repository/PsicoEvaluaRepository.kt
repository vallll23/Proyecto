package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario

interface PsicoEvaluaRepository : RepositorioCanjeCodigo {
    suspend fun restaurarSesion(): Usuario?
    fun cerrarSesion()
    suspend fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro
    suspend fun autenticar(correo: String, clave: String): Usuario?
    suspend fun obtenerEstudiantes(): List<Usuario>
    suspend fun obtenerInstrumentos(): List<Instrumento>
    suspend fun obtenerInstrumento(id: Int): Instrumento?
    suspend fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long
    suspend fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String>
    suspend fun obtenerAplicaciones(): List<Aplicacion>
    suspend fun obtenerAplicacion(id: Int): Aplicacion?
    suspend fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion?
    suspend fun registrarRespuestasAlumno(aplicacionId: Int, respuestas: List<Int>, estudianteId: Long): Boolean
    suspend fun guardarObservacion(aplicacionId: Int, observacion: String, marcarRevisada: Boolean, correoPsicologo: String)
    suspend fun obtenerTrazabilidad(): List<RegistroTraza>
}
