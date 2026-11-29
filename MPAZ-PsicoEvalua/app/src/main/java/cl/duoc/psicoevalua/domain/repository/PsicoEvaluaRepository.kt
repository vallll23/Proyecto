package cl.duoc.psicoevalua.domain.repository

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario

interface PsicoEvaluaRepository : RepositorioCanjeCodigo {
    fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro
    fun autenticar(correo: String, clave: String): Usuario?
    fun obtenerEstudiantes(): List<Usuario>
    fun obtenerInstrumentos(): List<Instrumento>
    override fun obtenerInstrumento(id: Int): Instrumento?
    fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long
    fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String>
    fun obtenerAplicaciones(): List<Aplicacion>
    fun obtenerAplicacion(id: Int): Aplicacion?
    fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion?
    fun registrarRespuestasAlumno(aplicacionId: Int, respuestas: List<Int>, estudianteId: Long): Boolean
    fun guardarObservacion(aplicacionId: Int, observacion: String, marcarRevisada: Boolean, correoPsicologo: String)
    fun obtenerTrazabilidad(): List<RegistroTraza>
}
