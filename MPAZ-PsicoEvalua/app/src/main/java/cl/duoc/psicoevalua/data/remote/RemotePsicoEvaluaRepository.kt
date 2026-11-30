package cl.duoc.psicoevalua.data.remote

import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.RegistroTraza
import cl.duoc.psicoevalua.domain.model.ResultadoCanjeCodigo
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RemotePsicoEvaluaRepository(
    private val local: PsicoEvaluaRepository?,
    private val services: ApiServices?,
    private val tokenStore: SessionTokenStore,
    private val allowLocalFallback: Boolean = local != null
) : PsicoEvaluaRepository {
    private enum class SessionMode { LOCAL, REMOTE, SIGNED_OUT }

    private val sessionMutex = Mutex()
    @Volatile
    private var sessionMode = if (allowLocalFallback) SessionMode.LOCAL else SessionMode.SIGNED_OUT
    @Volatile
    private var authenticatedUser: Usuario? = null

    override suspend fun restaurarSesion(): Usuario? {
        val api = services ?: run {
            sessionMode = SessionMode.SIGNED_OUT
            return null
        }
        if (tokenStore.currentAccessToken() == null) return null
        return when (val result = executeApiCall { api.identity.profile() }) {
            is ApiResult.Success -> {
                val user = result.value.toDomain()
                sessionMutex.withLock {
                    authenticatedUser = user
                    sessionMode = SessionMode.REMOTE
                }
                user
            }
            is ApiResult.HttpFailure -> {
                if (result.status == 401 || result.status == 403) {
                    tokenStore.clear()
                    sessionMode = SessionMode.SIGNED_OUT
                    authenticatedUser = null
                    null
                } else {
                    throw repositoryFailure(result, "No se pudo validar la sesión.")
                }
            }
            is ApiResult.NetworkFailure -> throw repositoryFailure(
                result,
                "No se pudo validar la sesión guardada."
            )
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, "El servidor devolvió una sesión inválida.")
        }
    }

    override suspend fun registrarEstudiante(nombre: String, correo: String, clave: String): ResultadoRegistro {
        val api = services ?: if (allowLocalFallback) {
            return localRepository().registrarEstudiante(nombre, correo, clave)
        } else {
            return ResultadoRegistro.Error("El backend no está configurado; no se guardó la cuenta en el dispositivo.")
        }
        return when (val result = executeApiCall {
            api.identity.registerStudent(RegisterStudentRequestDto(nombre.trim(), correo.trim(), clave))
        }) {
            is ApiResult.Success -> {
                if (result.value.toDomain().rol != Rol.ESTUDIANTE) {
                    throw RepositoryException("El servicio de registro devolvió una cuenta que no es estudiante.")
                }
                ResultadoRegistro.Exito
            }
            is ApiResult.NetworkFailure -> if (allowLocalFallback) {
                localRepository().registrarEstudiante(nombre, correo, clave)
            } else {
                throw repositoryFailure(
                    result,
                    "No se pudo registrar la cuenta; no se guardó localmente."
                )
            }
            is ApiResult.HttpFailure -> ResultadoRegistro.Error(
                result.error?.message ?: "No se pudo registrar la cuenta de estudiante."
            )
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(
                result,
                "El servidor devolvió una respuesta inválida al registrar la cuenta."
            )
        }
    }

    override suspend fun autenticar(correo: String, clave: String): Usuario? {
        val api = services
        if (api == null) {
            if (!allowLocalFallback) {
                throw RepositoryException("El backend no está configurado; el acceso local está deshabilitado.")
            }
            val localUser = localRepository().autenticar(correo, clave)
            sessionMode = if (localUser == null) SessionMode.SIGNED_OUT else SessionMode.LOCAL
            authenticatedUser = localUser
            tokenStore.clear()
            return localUser
        }

        return when (val result = executeApiCall {
            api.identity.login(LoginRequestDto(correo.trim(), clave))
        }) {
            is ApiResult.Success -> {
                if (!result.value.tokenType.equals("Bearer", ignoreCase = true)) {
                    throw RepositoryException("El servidor devolvió un tipo de token no compatible.")
                }
                val user = result.value.user.toDomain()
                tokenStore.saveAccessToken(result.value.accessToken)
                sessionMutex.withLock {
                    authenticatedUser = user
                    sessionMode = SessionMode.REMOTE
                }
                user
            }
            is ApiResult.HttpFailure -> {
                if (result.status == 401 || result.status == 403) {
                    tokenStore.clear()
                    authenticatedUser = null
                    sessionMode = SessionMode.SIGNED_OUT
                    null
                } else {
                    throw repositoryFailure(result, "No se pudo iniciar sesión.")
                }
            }
            is ApiResult.NetworkFailure -> {
                if (!allowLocalFallback) {
                    throw repositoryFailure(
                        result,
                        "No se pudo conectar con el backend; no se inició una sesión local."
                    )
                }
                val localUser = localRepository().autenticar(correo, clave)
                if (localUser == null) {
                    throw repositoryFailure(
                        result,
                        "No hay conexión con el servidor y no existe una sesión local válida."
                    )
                }
                tokenStore.clear()
                authenticatedUser = localUser
                sessionMode = SessionMode.LOCAL
                localUser
            }
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(
                result,
                "El servidor devolvió una respuesta inválida al iniciar sesión."
            )
        }
    }

    override suspend fun obtenerEstudiantes(): List<Usuario> {
        val api = remoteOrNull() ?: return localRepository().obtenerEstudiantes()
        return requireSuccess(executeApiCall { api.identity.students() }, "No se pudieron cargar los estudiantes.")
            .map(ProfileResponseDto::toDomain)
    }

    override suspend fun obtenerInstrumentos(): List<Instrumento> {
        val api = remoteOrNull() ?: return localRepository().obtenerInstrumentos()
        return requireSuccess(executeApiCall { api.materials.listMaterials() }, "No se pudieron cargar los materiales.")
            .map(InstrumentResponseDto::toDomain)
    }

    override suspend fun obtenerInstrumento(id: Int): Instrumento? {
        val api = remoteOrNull() ?: return localRepository().obtenerInstrumento(id)
        return when (val result = executeApiCall { api.materials.getMaterial(id.toLong()) }) {
            is ApiResult.Success -> result.value.toDomain()
            is ApiResult.HttpFailure -> if (result.status == 404) null else throw repositoryFailure(
                result,
                "No se pudo cargar el material."
            )
            is ApiResult.NetworkFailure,
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, "No se pudo cargar el material.")
        }
    }

    override suspend fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String): Long {
        val api = remoteOrNull() ?: return localRepository().crearInstrumento(instrumento, correoPsicologo)
        requirePsychologist(correoPsicologo)
        val created = requireSuccess(
            executeApiCall { api.materials.createMaterial(instrumento.toRequestDto()) },
            "No se pudo crear el material."
        )
        recordTrace(api, "Creación de material #${created.id}")
        return created.id
    }

    override suspend fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String): Long {
        val api = remoteOrNull() ?: return localRepository().modificarInstrumento(instrumento, correoPsicologo)
        requirePsychologist(correoPsicologo)
        val updated = requireSuccess(
            executeApiCall {
                api.materials.updateMaterial(instrumento.id.toLong(), instrumento.toRequestDto())
            },
            "No se pudo modificar el material."
        )
        recordTrace(api, "Modificación de material #${updated.id}")
        return updated.id
    }

    override suspend fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String
    ): Pair<Long, String> {
        val api = remoteOrNull()
            ?: return localRepository().crearAplicacion(estudiante, curso, instrumentoId, correoPsicologo)
        requirePsychologist(correoPsicologo)
        val created = requireSuccess(
            executeApiCall {
                api.evaluations.createAssignment(
                    CreateAssignmentRequestDto(
                        studentId = estudiante.id,
                        studentName = estudiante.nombre,
                        course = curso,
                        instrumentId = instrumentoId.toLong()
                    )
                )
            },
            "No se pudo crear la asignación."
        )
        recordTrace(api, "Creación de asignación #${created.id}")
        return created.id to created.code
    }

    override suspend fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? {
        val api = remoteOrNull() ?: return localRepository().buscarAplicacionPorCodigo(codigo)
        return requireSuccess(
            executeApiCall { api.evaluations.listAssignments() },
            "No se pudieron consultar las evaluaciones."
        ).firstOrNull { it.code.equals(codigo.trim(), ignoreCase = true) }?.toDomain()
    }

    override suspend fun canjearCodigo(codigo: String, estudianteId: Long): ResultadoCanjeCodigo {
        val api = remoteOrNull() ?: return localRepository().canjearCodigo(codigo, estudianteId)
        if (!isCurrentStudent(estudianteId)) return ResultadoCanjeCodigo.NoPerteneceAlEstudiante

        return when (val result = executeApiCall {
            api.evaluations.redeemCode(RedeemCodeRequestDto(codigo.trim()))
        }) {
            is ApiResult.Success -> {
                if (result.value.status == EstadoAplicacion.EN_DESARROLLO.name) {
                    recordTrace(api, "Canje de código para evaluación #${result.value.id}")
                    ResultadoCanjeCodigo.Aceptado(result.value.id.toLocalId("evaluación"))
                } else {
                    ResultadoCanjeCodigo.NoDisponible
                }
            }
            is ApiResult.HttpFailure -> when {
                result.status == 404 -> ResultadoCanjeCodigo.Inexistente
                result.status == 403 -> ResultadoCanjeCodigo.NoPerteneceAlEstudiante
                result.status == 400 && result.error?.code == "INVALID_ASSIGNMENT" ->
                    ResultadoCanjeCodigo.NoDisponible
                else -> throw repositoryFailure(result, "No se pudo validar el código.")
            }
            is ApiResult.NetworkFailure,
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, "No se pudo validar el código.")
        }
    }

    override suspend fun obtenerAplicaciones(): List<Aplicacion> {
        val api = remoteOrNull() ?: return localRepository().obtenerAplicaciones()
        return requireSuccess(
            executeApiCall { api.evaluations.listAssignments() },
            "No se pudieron cargar las evaluaciones."
        ).map(AssignmentResponseDto::toDomain)
    }

    override suspend fun obtenerAplicacion(id: Int): Aplicacion? {
        val api = remoteOrNull() ?: return localRepository().obtenerAplicacion(id)
        return when (val result = executeApiCall { api.evaluations.getAssignment(id.toLong()) }) {
            is ApiResult.Success -> result.value.toDomain()
            is ApiResult.HttpFailure -> if (result.status == 404 || result.status == 403) null else throw repositoryFailure(
                result,
                "No se pudo cargar la evaluación."
            )
            is ApiResult.NetworkFailure,
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, "No se pudo cargar la evaluación.")
        }
    }

    override suspend fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long): Aplicacion? {
        if (remoteOrNull() == null) return localRepository().obtenerAplicacionDeEstudiante(id, estudianteId)
        if (!isCurrentStudent(estudianteId)) return null
        return obtenerAplicacion(id)?.takeIf { it.studentId == estudianteId }
    }

    override suspend fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long): Boolean {
        if (remoteOrNull() == null) return localRepository().iniciarAplicacion(aplicacionId, estudianteId)
        if (!isCurrentStudent(estudianteId)) return false
        return obtenerAplicacionDeEstudiante(aplicacionId, estudianteId)?.estado ==
            EstadoAplicacion.EN_DESARROLLO
    }

    override suspend fun registrarRespuestasAlumno(
        aplicacionId: Int,
        estudianteId: Long,
        respuestas: List<Int>
    ): Boolean {
        val api = remoteOrNull()
            ?: return localRepository().registrarRespuestasAlumno(aplicacionId, estudianteId, respuestas)
        if (!isCurrentStudent(estudianteId)) return false
        val result = executeApiCall {
            api.evaluations.submitResponses(aplicacionId.toLong(), SubmitResponsesRequestDto(respuestas))
        }
        return when (result) {
            is ApiResult.Success -> {
                val finalizada = result.value.status == EstadoAplicacion.FINALIZADA.name ||
                    result.value.status == EstadoAplicacion.REVISADA.name
                if (finalizada) recordTrace(api, "Envío de respuestas para evaluación #${result.value.id}")
                finalizada
            }
            is ApiResult.HttpFailure -> if (result.status == 403 || result.status == 404) false else throw repositoryFailure(
                result,
                "No se pudieron registrar las respuestas."
            )
            is ApiResult.NetworkFailure,
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, "No se pudieron registrar las respuestas.")
        }
    }

    override suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ): Boolean {
        val api = remoteOrNull() ?: return localRepository().guardarObservacion(
            aplicacionId,
            observacion,
            marcarRevisada,
            correoPsicologo
        )
        requirePsychologist(correoPsicologo)
        requireSuccess(
            executeApiCall {
                api.evaluations.saveObservation(
                    aplicacionId.toLong(),
                    ObservationRequestDto(observacion, marcarRevisada)
                )
            },
            "No se pudo guardar la observación."
        )
        recordTrace(api, "Observación guardada para evaluación #$aplicacionId")
        return true
    }

    override suspend fun reasignarEstudiante(
        aplicacionId: Int,
        estudianteId: Long,
        psicologoId: Long
    ): Boolean {
        if (remoteOrNull() == null) {
            return localRepository().reasignarEstudiante(aplicacionId, estudianteId, psicologoId)
        }
        throw RepositoryException(
            "El servicio remoto no ofrece reasignación. El historial archivado sigue sin estudiante y no fue modificado."
        )
    }

    override suspend fun registrarTraza(usuario: String, accion: String) {
        val api = remoteOrNull() ?: return localRepository().registrarTraza(usuario, accion)
        recordTrace(api, accion)
    }

    override suspend fun obtenerTrazabilidad(): List<RegistroTraza> {
        val api = remoteOrNull() ?: return localRepository().obtenerTrazabilidad()
        return requireSuccess(
            executeApiCall { api.evaluations.listTraceability() },
            "No se pudo cargar la trazabilidad."
        ).map { RegistroTraza(it.eventTime, it.username, it.action) }
    }

    override fun cerrarSesion() {
        tokenStore.clear()
        authenticatedUser = null
        sessionMode = SessionMode.SIGNED_OUT
        local?.cerrarSesion()
    }

    private fun remoteOrNull(): ApiServices? = when (sessionMode) {
        SessionMode.LOCAL -> if (allowLocalFallback) null else {
            throw RepositoryException("El acceso local está deshabilitado. Inicia sesión con el backend.")
        }
        SessionMode.REMOTE -> services
            ?: throw RepositoryException("La configuración remota de la sesión ya no está disponible.")
        SessionMode.SIGNED_OUT -> throw RepositoryException("La sesión terminó. Inicia sesión nuevamente.")
    }

    private fun requirePsychologist(email: String) {
        val user = authenticatedUser
        if (user?.rol != Rol.PSICOLOGO || !user.correo.equals(email, ignoreCase = true)) {
            throw RepositoryException("Esta operación requiere la sesión autenticada de un psicólogo.")
        }
    }

    private fun isCurrentStudent(studentId: Long): Boolean {
        val user = authenticatedUser
        return user?.rol == Rol.ESTUDIANTE && user.id == studentId
    }

    private fun <T : Any> requireSuccess(result: ApiResult<T>, fallbackMessage: String): T =
        when (result) {
            is ApiResult.Success -> result.value
            is ApiResult.HttpFailure -> throw repositoryFailure(result, fallbackMessage)
            is ApiResult.NetworkFailure -> throw repositoryFailure(result, fallbackMessage)
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> throw repositoryFailure(result, fallbackMessage)
        }

    private fun repositoryFailure(result: ApiResult<*>, fallbackMessage: String): RepositoryException =
        when (result) {
            is ApiResult.HttpFailure -> {
                if (result.status == 401) {
                    tokenStore.clear()
                    authenticatedUser = null
                    sessionMode = SessionMode.SIGNED_OUT
                }
                RepositoryException(
                    result.error?.message?.takeIf(String::isNotBlank)
                        ?: "$fallbackMessage (HTTP ${result.status})."
                )
            }
            is ApiResult.NetworkFailure ->
                RepositoryException("No se pudo conectar con el servidor. $fallbackMessage", result.cause)
            is ApiResult.EmptyBodyFailure -> RepositoryException(fallbackMessage)
            is ApiResult.InvalidResponseFailure ->
                RepositoryException("La respuesta del servidor no tiene el formato esperado.", result.cause)
            is ApiResult.Success -> RepositoryException(fallbackMessage)
        }

    private suspend fun recordTrace(api: ApiServices, action: String) {
        when (val result = executeApiCall {
            api.evaluations.recordTrace(TraceEventRequestDto(action))
        }) {
            is ApiResult.Success -> Unit
            else -> throw repositoryFailure(
                result,
                "La operación se completó, pero no se pudo guardar la trazabilidad; no la repitas."
            )
        }
    }

    private fun localRepository(): PsicoEvaluaRepository =
        local ?: throw RepositoryException("El acceso local está deshabilitado.")
}
