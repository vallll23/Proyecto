package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario

interface AuthRepository {
    fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro
    fun autenticar(correo: String, clave: String): Usuario?
    fun obtenerEstudiantes(): List<Usuario>
}

interface InstrumentRepository {
    fun obtenerInstrumentos(): List<Instrumento>
    fun obtenerInstrumento(id: Int): Instrumento?
    fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String): Long
    fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String): Long
}

interface EvaluationRepository {
    fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String>

    fun buscarAplicacionPorCodigo(codigo: String): Aplicacion?
    fun obtenerAplicaciones(): List<Aplicacion>
    fun obtenerAplicacion(id: Int): Aplicacion?
    fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long): Aplicacion?
    fun registrarRespuestasAlumno(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>): Boolean
    fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ): Boolean

    fun reasignarEstudiante(
        aplicacionId: Int,
        estudianteId: Long,
        psicologoId: Long
    ): Boolean

}

interface AuditRepository {
    fun registrarTraza(usuario: String, accion: String)
    fun obtenerTrazabilidad(): List<RegistroTraza>
}

interface PsicoEvaluaRepository :
    AuthRepository,
    InstrumentRepository,
    EvaluationRepository,
    AuditRepository
