package cl.duoc.psicoevalua.data

import android.content.Context
import cl.duoc.psicoevalua.data.remote.ApiErrorDto
import cl.duoc.psicoevalua.data.remote.AssignmentResponseDto
import cl.duoc.psicoevalua.data.remote.AuthResponseDto
import cl.duoc.psicoevalua.data.remote.AuditEventDto
import cl.duoc.psicoevalua.data.remote.CreateAssignmentRequestDto
import cl.duoc.psicoevalua.data.remote.EvaluationsApi
import cl.duoc.psicoevalua.data.remote.IdentityApi
import cl.duoc.psicoevalua.data.remote.InstrumentRequestDto
import cl.duoc.psicoevalua.data.remote.InstrumentResponseDto
import cl.duoc.psicoevalua.data.remote.LoginRequest
import cl.duoc.psicoevalua.data.remote.MaterialsApi
import cl.duoc.psicoevalua.data.remote.ObservationRequestDto
import cl.duoc.psicoevalua.data.remote.ProfileDto
import cl.duoc.psicoevalua.data.remote.RedeemCodeRequestDto
import cl.duoc.psicoevalua.data.remote.RegisterStudentRequest
import cl.duoc.psicoevalua.data.remote.RepositoryException
import cl.duoc.psicoevalua.data.remote.SessionStore
import cl.duoc.psicoevalua.data.remote.SubmitResponsesRequestDto
import cl.duoc.psicoevalua.data.remote.RetrofitProvider
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import java.util.Locale

class RemotePsicoEvaluaRepository(context: Context) : PsicoEvaluaRepository {
    private val appContext = context.applicationContext
    private val sessionStore = SessionStore(appContext)
    private val retrofit = RetrofitProvider.create(sessionStore)
    private val identityApi = retrofit.create(IdentityApi::class.java)
    private val materialsApi = retrofit.create(MaterialsApi::class.java)
    private val evaluationsApi = retrofit.create(EvaluationsApi::class.java)
    private val gson = Gson()

    private val legacyDatabase: DatabaseHelper? by lazy {
        val file = appContext.getDatabasePath(DatabaseHelper.NOMBRE_DB)
        if (file.isFile) DatabaseHelper(appContext) else null
    }

    override suspend fun restaurarSesion(): Usuario? {
        if (sessionStore.token() == null) return null
        val response = identityApi.profile()
        if (response.code() == 401) {
            sessionStore.clear()
            return null
        }
        return mapUser(requireBody(response))
    }

    override fun cerrarSesion() {
        sessionStore.clear()
    }

    override suspend fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro {
        val response = identityApi.register(
            RegisterStudentRequest(nombre.trim(), correo.trim(), clave)
        )
        if (response.isSuccessful) return ResultadoRegistro.Exito
        val exception = failure(response)
        if (exception.code == "EMAIL_ALREADY_REGISTERED") {
            return ResultadoRegistro.Error("Ya existe una cuenta con ese correo.")
        }
        throw exception
    }

    override suspend fun autenticar(correo: String, clave: String): Usuario? {
        val response = identityApi.login(LoginRequest(correo.trim(), clave))
        if (response.isSuccessful) {
            return saveAuthenticatedUser(requireBody(response))
        }
        val remoteFailure = failure(response)
        if (remoteFailure.statusCode != 401) throw remoteFailure

        val legacyUser = legacyDatabase?.let { database ->
            withContext(Dispatchers.IO) { database.autenticar(correo, clave) }
        } ?: return null

        if (legacyUser.rol != Rol.ESTUDIANTE) {
            throw RepositoryException(
                401,
                remoteFailure.code,
                "La cuenta de psicólogo todavía debe habilitarse en el backend. Configura su cuenta inicial y vuelve a iniciar sesión."
            )
        }

        val registration = identityApi.register(
            RegisterStudentRequest(legacyUser.nombre, legacyUser.correo, clave)
        )
        if (!registration.isSuccessful && registration.code() != 409) {
            throw failure(registration)
        }

        val migratedLogin = identityApi.login(LoginRequest(legacyUser.correo, clave))
        return if (migratedLogin.isSuccessful) {
            saveAuthenticatedUser(requireBody(migratedLogin))
        } else {
            throw failure(migratedLogin)
        }
    }

    override suspend fun obtenerEstudiantes(): List<Usuario> =
        requireBody(identityApi.students()).map(::mapUser)

    override suspend fun obtenerInstrumentos(): List<Instrumento> =
        requireBody(materialsApi.listMaterials()).map(::mapInstrument)

    override suspend fun obtenerInstrumento(id: Int): Instrumento? {
        val response = materialsApi.getMaterial(id.toLong())
        if (response.code() == 404) return null
        return mapInstrument(requireBody(response))
    }

    override suspend fun guardarInstrumento(inst: Instrumento, correoPsicologo: String): Long {
        val request = inst.toRequest()
        val response = if (inst.id == 0) {
            materialsApi.createMaterial(request)
        } else {
            materialsApi.updateMaterial(inst.id.toLong(), request)
        }
        return requireBody(response).id
    }

    override suspend fun crearAplicacion(
        estudianteId: Long,
        estudiante: String,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String> {
        val response = evaluationsApi.createAssignment(
            CreateAssignmentRequestDto(
                studentId = estudianteId,
                studentName = estudiante,
                course = curso,
                instrumentId = instrumentoId.toLong()
            )
        )
        val assignment = requireBody(response)
        return assignment.id to assignment.code
    }

    override suspend fun canjearCodigo(codigo: String, estudianteId: Long): ResultadoCanjeCodigo {
        val response = evaluationsApi.redeemCode(RedeemCodeRequestDto(codigo.trim()))
        if (response.isSuccessful) {
            return ResultadoCanjeCodigo.Aceptado(requireBody(response).id.toInt())
        }
        val error = failure(response)
        return when {
            error.code == "CODE_NOT_FOUND" -> ResultadoCanjeCodigo.NoExiste
            error.code == "ASSIGNMENT_OWNER_MISMATCH" -> ResultadoCanjeCodigo.NoCorrespondeAlEstudiante
            error.code == "INVALID_INSTRUMENT" -> ResultadoCanjeCodigo.InstrumentoNoDisponible
            error.code == "INVALID_ASSIGNMENT" &&
                error.message.contains("utilizada", ignoreCase = true) -> ResultadoCanjeCodigo.YaUtilizado
            else -> throw error
        }
    }

    override suspend fun obtenerAplicaciones(): List<Aplicacion> =
        requireBody(evaluationsApi.listAssignments()).map(::mapAssignment)

    override suspend fun obtenerAplicacion(id: Int): Aplicacion? {
        val response = evaluationsApi.getAssignment(id.toLong())
        if (response.code() == 404) return null
        return mapAssignment(requireBody(response))
    }

    override suspend fun obtenerAplicacionEstudiante(id: Int, estudianteId: Long): Aplicacion? =
        obtenerAplicacion(id)?.takeIf { it.estudianteId == estudianteId }

    override suspend fun registrarRespuestasAlumno(
        aplicacionId: Int,
        respuestas: List<Int>,
        estudianteId: Long
    ): Boolean {
        val response = evaluationsApi.submitResponses(
            aplicacionId.toLong(),
            SubmitResponsesRequestDto(respuestas)
        )
        if (response.isSuccessful) return true
        val error = failure(response)
        if (error.code == "ASSIGNMENT_OWNER_MISMATCH" ||
            error.code == "INVALID_ASSIGNMENT" ||
            error.code == "ASSIGNMENT_NOT_FOUND"
        ) return false
        throw error
    }

    override suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ) {
        val response = evaluationsApi.saveObservation(
            aplicacionId.toLong(),
            ObservationRequestDto(observacion, marcarRevisada)
        )
        requireBody(response)
    }

    override suspend fun obtenerTrazabilidad(): List<RegistroTraza> =
        requireBody(evaluationsApi.auditHistory()).map(::mapAudit)

    private fun saveAuthenticatedUser(auth: AuthResponseDto): Usuario {
        sessionStore.saveToken(auth.accessToken)
        return mapUser(auth.user)
    }

    private fun mapUser(dto: ProfileDto): Usuario = Usuario(
        id = dto.id,
        nombre = dto.name,
        correo = dto.email,
        rol = when (dto.role.uppercase(Locale.ROOT)) {
            "PSYCHOLOGIST" -> Rol.PSICOLOGO
            "STUDENT" -> Rol.ESTUDIANTE
            else -> throw IllegalStateException("El backend devolvió un rol desconocido: ${dto.role}")
        }
    )

    private fun mapInstrument(dto: InstrumentResponseDto): Instrumento = Instrumento(
        id = dto.id.toInt(),
        nombre = dto.name,
        tipo = dto.type,
        descripcion = dto.description,
        rangoEdad = dto.ageRange,
        tiempoMin = dto.timeMinutes,
        estado = EstadoInstrumento.valueOf(dto.status),
        instrucciones = dto.instructions,
        escala = dto.scale,
        preguntas = dto.questions,
        puntuable = dto.scoreable
    )

    private fun Instrumento.toRequest() = InstrumentRequestDto(
        name = nombre,
        type = tipo,
        description = descripcion,
        ageRange = rangoEdad,
        timeMinutes = tiempoMin,
        status = estado.name,
        instructions = instrucciones,
        scale = escala,
        questions = preguntas,
        scoreable = puntuable
    )

    private fun mapAssignment(dto: AssignmentResponseDto): Aplicacion {
        val snapshot = dto.instrumentName?.let { name ->
            Instrumento(
                id = dto.instrumentId.toInt(),
                nombre = name,
                tipo = dto.instrumentType.orEmpty(),
                descripcion = dto.instrumentDescription.orEmpty(),
                rangoEdad = dto.instrumentAgeRange.orEmpty(),
                tiempoMin = dto.instrumentTimeMinutes ?: 0,
                estado = EstadoInstrumento.DISPONIBLE,
                instrucciones = dto.instrumentInstructions.orEmpty(),
                escala = dto.instrumentScale,
                preguntas = dto.instrumentQuestions,
                puntuable = dto.instrumentScoreable == true
            )
        }
        return Aplicacion(
            id = dto.id.toInt(),
            estudiante = dto.studentName,
            curso = dto.course,
            instrumentoId = dto.instrumentId.toInt(),
            estado = EstadoAplicacion.valueOf(dto.status),
            progreso = dto.progress,
            inicio = dto.startedAt,
            fin = dto.finishedAt,
            respuestas = dto.responses,
            observacion = dto.observation,
            estudianteId = dto.studentId,
            instrumentoSnapshot = snapshot
        )
    }

    private fun mapAudit(dto: AuditEventDto) = RegistroTraza(
        fechaHora = dto.occurredAt,
        usuario = dto.actorId.toString(),
        accion = "${dto.action} (Aplicación #${dto.assignmentId})"
    )

    private fun <T> requireBody(response: Response<T>): T {
        if (!response.isSuccessful) throw failure(response)
        return response.body() ?: throw IOException("El backend respondió sin contenido.")
    }

    private fun failure(response: Response<*>): RepositoryException {
        val rawError = response.errorBody()?.string()
        val error = rawError?.let {
            runCatching { gson.fromJson(it, ApiErrorDto::class.java) }.getOrNull()
        }
        return RepositoryException(
            statusCode = response.code(),
            code = error?.code,
            message = error?.message ?: "La solicitud falló (HTTP ${response.code()})."
        )
    }
}
