package cl.duoc.psicoevalua.data

import android.content.Context
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository

class LocalPsicoEvaluaRepository(context: Context) : PsicoEvaluaRepository {
    private val database = DatabaseHelper(context.applicationContext)

    override fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro =
        database.registrarUsuario(nombre, correo, clave)

    override fun autenticar(correo: String, clave: String): Usuario? =
        database.autenticar(correo, clave)

    override fun obtenerEstudiantes(): List<Usuario> = database.obtenerEstudiantes()

    override fun obtenerInstrumentos(): List<Instrumento> = database.obtenerInstrumentos()

    override fun obtenerInstrumento(id: Int): Instrumento? = database.obtenerInstrumento(id)

    override fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long =
        database.guardarInstrumento(inst, correoPsicologo)

    override fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String> = database.crearAplicacion(
        estudianteId,
        estudiante,
        curso,
        instrumentoId,
        correoPsicologo
    )

    override fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? =
        database.buscarAplicacionPorCodigo(codigo)

    override fun obtenerAplicaciones(): List<Aplicacion> = database.obtenerAplicaciones()

    override fun obtenerAplicacion(id: Int): Aplicacion? = database.obtenerAplicacion(id)

    override fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion? =
        database.obtenerAplicacionEstudiante(id, estudianteId)

    override fun iniciarAplicacion(id: Int, estudianteId: Long): Boolean =
        database.iniciarAplicacion(id, estudianteId)

    override fun registrarRespuestasAlumno(
        aplicacionId: Int,
        respuestas: List<Int>,
        estudianteId: Long
    ): Boolean = database.registrarRespuestasAlumno(aplicacionId, respuestas, estudianteId)

    override fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ) = database.guardarObservacion(aplicacionId, observacion, marcarRevisada, correoPsicologo)

    override fun obtenerTrazabilidad(): List<RegistroTraza> = database.obtenerTrazabilidad()
}
