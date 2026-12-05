package cl.duoc.psicoevalua.data

import android.content.Context
import android.database.sqlite.SQLiteException
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import cl.duoc.psicoevalua.domain.rule.ReglaCanjeEvaluacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalPsicoEvaluaRepository(
    context: Context,
    databaseName: String = DatabaseHelper.NOMBRE_DB
) : PsicoEvaluaRepository {
    private val sqlite = DatabaseHelper(context.applicationContext, databaseName)

    fun close() = sqlite.close()

    override suspend fun registrarEstudiante(nombre: String, correo: String, clave: String, curso: String) =
        io { sqlite.registrarEstudiante(nombre, correo, clave, curso) }

    override suspend fun autenticar(correo: String, clave: String) =
        io { sqlite.autenticar(correo, clave) }

    override suspend fun restaurarSesion(): Usuario? = null

    override suspend fun obtenerEstudiantes() = io { sqlite.obtenerEstudiantes() }

    override suspend fun obtenerInstrumentos() = io { sqlite.obtenerInstrumentos() }

    override suspend fun obtenerInstrumento(id: Int) = io { sqlite.obtenerInstrumento(id) }

    override suspend fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String) =
        io { sqlite.crearInstrumento(instrumento, correoPsicologo) }

    override suspend fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String) =
        io { sqlite.modificarInstrumento(instrumento, correoPsicologo) }

    override suspend fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String,
        codigoForzado: String?
    ) = io { sqlite.crearAplicacion(estudiante.id, curso, instrumentoId, correoPsicologo, codigoForzado, null, estudiante.nombre) }

    fun crearAplicacionConCodigo(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String,
        codigo: String? = null,
        idForzado: Int? = null
    ) = sqlite.crearAplicacion(estudiante.id, curso, instrumentoId, correoPsicologo, codigo, idForzado, estudiante.nombre)

    override suspend fun buscarAplicacionPorCodigo(codigo: String) =
        io { sqlite.buscarAplicacionPorCodigo(codigo) }

    override suspend fun canjearCodigo(codigo: String, estudianteId: Long) =
        io { ReglaCanjeEvaluacion.validar(sqlite.buscarAplicacionPorCodigo(codigo), estudianteId) }

    override suspend fun obtenerAplicaciones() = io { sqlite.obtenerAplicaciones() }

    override suspend fun obtenerAplicacion(id: Int) = io { sqlite.obtenerAplicacion(id) }

    override suspend fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long) =
        io { sqlite.obtenerAplicacionDeEstudiante(id, estudianteId) }

    override suspend fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long) =
        io { sqlite.iniciarAplicacion(aplicacionId, estudianteId) }

    override suspend fun registrarRespuestasAlumno(aplicacionId: Int, estudianteId: Long, respuestas: List<Int>) =
        io { sqlite.registrarRespuestasAlumno(aplicacionId, estudianteId, respuestas) }

    override suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ) = io { sqlite.guardarObservacion(aplicacionId, observacion, marcarRevisada, correoPsicologo) }

    override suspend fun reasignarEstudiante(aplicacionId: Int, estudianteId: Long, psicologoId: Long) =
        io { sqlite.reasignarEstudiante(aplicacionId, estudianteId, psicologoId) }

    override suspend fun registrarTraza(usuario: String, accion: String) =
        io { sqlite.registrarTraza(usuario, accion) }

    override suspend fun obtenerTrazabilidad(): List<RegistroTraza> = io { sqlite.obtenerTrazabilidad() }

    override fun cerrarSesion() = Unit

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (error: SQLiteException) {
            throw RepositoryException("No se pudo acceder a los datos locales.", error)
        }
    }
}
