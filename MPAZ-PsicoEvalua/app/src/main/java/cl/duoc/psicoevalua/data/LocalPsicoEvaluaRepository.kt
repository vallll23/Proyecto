package cl.duoc.psicoevalua.data

import android.content.Context
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalPsicoEvaluaRepository(context: Context) : PsicoEvaluaRepository {
    private val database = DatabaseHelper(context.applicationContext)

    override suspend fun restaurarSesion(): Usuario? = null

    override fun cerrarSesion() = Unit

    override suspend fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro =
        withContext(Dispatchers.IO) { database.registrarUsuario(nombre, correo, clave) }

    override suspend fun autenticar(correo: String, clave: String): Usuario? =
        withContext(Dispatchers.IO) { database.autenticar(correo, clave) }

    override suspend fun obtenerEstudiantes(): List<Usuario> =
        withContext(Dispatchers.IO) { database.obtenerEstudiantes() }

    override suspend fun obtenerInstrumentos(): List<Instrumento> =
        withContext(Dispatchers.IO) { database.obtenerInstrumentos() }

    override suspend fun obtenerInstrumento(id: Int): Instrumento? =
        withContext(Dispatchers.IO) { database.obtenerInstrumento(id) }

    override suspend fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long =
        withContext(Dispatchers.IO) { database.guardarInstrumento(inst, correoPsicologo) }

    override suspend fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String> = withContext(Dispatchers.IO) {
        database.crearAplicacion(estudianteId, estudiante, curso, instrumentoId, correoPsicologo)
    }

    override suspend fun canjearCodigo(codigo: String, estudianteId: Long): ResultadoCanjeCodigo =
        withContext(Dispatchers.IO) {
            val aplicacion = database.buscarAplicacionPorCodigo(codigo)
                ?: return@withContext ResultadoCanjeCodigo.NoExiste
            if (aplicacion.estudianteId != estudianteId) {
                return@withContext ResultadoCanjeCodigo.NoCorrespondeAlEstudiante
            }
            if (aplicacion.estado != EstadoAplicacion.PENDIENTE &&
                aplicacion.estado != EstadoAplicacion.EN_DESARROLLO
            ) {
                return@withContext ResultadoCanjeCodigo.YaUtilizado
            }
            val instrumento = database.obtenerInstrumento(aplicacion.instrumentoId)
            if (instrumento?.estado != EstadoInstrumento.DISPONIBLE) {
                return@withContext ResultadoCanjeCodigo.InstrumentoNoDisponible
            }
            if (!database.iniciarAplicacion(aplicacion.id, aplicacion.estudianteId)) {
                return@withContext ResultadoCanjeCodigo.YaUtilizado
            }
            ResultadoCanjeCodigo.Aceptado(aplicacion.id)
        }

    override suspend fun obtenerAplicaciones(): List<Aplicacion> =
        withContext(Dispatchers.IO) { database.obtenerAplicaciones() }

    override suspend fun obtenerAplicacion(id: Int): Aplicacion? =
        withContext(Dispatchers.IO) { database.obtenerAplicacion(id) }

    override suspend fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion? =
        withContext(Dispatchers.IO) { database.obtenerAplicacionEstudiante(id, estudianteId) }

    override suspend fun registrarRespuestasAlumno(
        aplicacionId: Int,
        respuestas: List<Int>,
        estudianteId: Long
    ): Boolean = withContext(Dispatchers.IO) {
        database.registrarRespuestasAlumno(aplicacionId, respuestas, estudianteId)
    }

    override suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ) = withContext(Dispatchers.IO) {
        database.guardarObservacion(aplicacionId, observacion, marcarRevisada, correoPsicologo)
    }

    override suspend fun obtenerTrazabilidad(): List<RegistroTraza> =
        withContext(Dispatchers.IO) { database.obtenerTrazabilidad() }
}
