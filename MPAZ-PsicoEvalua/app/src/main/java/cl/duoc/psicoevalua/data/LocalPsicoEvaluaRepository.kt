package cl.duoc.psicoevalua.data

import android.content.Context
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository

class LocalPsicoEvaluaRepository(
    context: Context,
    databaseName: String = DatabaseHelper.NOMBRE_DB
) : PsicoEvaluaRepository {
    private val sqlite = DatabaseHelper(context.applicationContext, databaseName)

    fun close() = sqlite.close()

    override fun registrarEstudiante(nombre: String, correo: String, clave: String) =
        sqlite.registrarEstudiante(nombre, correo, clave)

    override fun autenticar(correo: String, clave: String) = sqlite.autenticar(correo, clave)

    override fun obtenerEstudiantes() = sqlite.obtenerEstudiantes()

    override fun obtenerInstrumentos() = sqlite.obtenerInstrumentos()

    override fun obtenerInstrumento(id: Int) = sqlite.obtenerInstrumento(id)

    override fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String) =
        sqlite.crearInstrumento(instrumento, correoPsicologo)

    override fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String) =
        sqlite.modificarInstrumento(instrumento, correoPsicologo)

    override fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ) = sqlite.crearAplicacion(estudiante.id, curso, instrumentoId, correoPsicologo)

    override fun buscarAplicacionPorCodigo(codigo: String) = sqlite.buscarAplicacionPorCodigo(codigo)

    override fun obtenerAplicaciones() = sqlite.obtenerAplicaciones()

    override fun obtenerAplicacion(id: Int) = sqlite.obtenerAplicacion(id)

    override fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long) =
        sqlite.obtenerAplicacionDeEstudiante(id, estudianteId)

    override fun registrarRespuestasAlumno(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>) =
        sqlite.registrarRespuestasAlumno(aplicacionId, estudianteId, respuestas)

    override fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ) = sqlite.guardarObservacion(aplicacionId, observacion, marcarRevisada, correoPsicologo)

    override fun reasignarEstudiante(aplicacionId: Int, estudianteId: Long, psicologoId: Long) =
        sqlite.reasignarEstudiante(aplicacionId, estudianteId, psicologoId)

    override fun registrarTraza(usuario: String, accion: String) = sqlite.registrarTraza(usuario, accion)

    override fun obtenerTrazabilidad(): List<RegistroTraza> = sqlite.obtenerTrazabilidad()
}
