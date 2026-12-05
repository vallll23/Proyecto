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
import java.util.Locale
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

    override suspend fun registrarEstudiante(
        nombre: String,
        correo: String,
        clave: String,
        curso: String
    ): ResultadoRegistro {
        val nombreConCurso = if (curso.isNotBlank() && !nombre.contains("(")) "${nombre.trim()} (${curso.trim()})" else nombre.trim()
        val api = services ?: if (allowLocalFallback) {
            return localRepository().registrarEstudiante(nombreConCurso, correo, clave, curso)
        } else {
            return ResultadoRegistro.Error("El backend no está configurado; no se guardó la cuenta en el dispositivo.")
        }
        return when (val result = executeApiCall {
            api.identity.registerStudent(RegisterStudentRequestDto(nombreConCurso, correo.trim(), clave))
        }) {
            is ApiResult.Success -> {
                if (result.value.toDomain().rol != Rol.ESTUDIANTE) {
                    throw RepositoryException("El servicio de registro devolvió una cuenta que no es estudiante.")
                }
                ResultadoRegistro.Exito
            }
            is ApiResult.NetworkFailure -> if (allowLocalFallback) {
                localRepository().registrarEstudiante(nombreConCurso, correo, clave, curso)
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
        val locales = try { localRepository().obtenerInstrumentos() } catch (_: Exception) { emptyList() }
        if (locales.isNotEmpty()) return locales

        val api = remoteOrNull() ?: return emptyList()
        return try {
            val result = executeApiCall { api.materials.listMaterials() }
            if (result is ApiResult.Success) result.value.map(InstrumentResponseDto::toDomain) else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun obtenerInstrumento(id: Int): Instrumento? {
        val localInst = try { localRepository().obtenerInstrumento(id) } catch (_: Exception) { null }
        if (localInst != null) return localInst

        val api = remoteOrNull() ?: return null
        return try {
            when (val result = executeApiCall { api.materials.getMaterial(id.toLong()) }) {
                is ApiResult.Success -> result.value.toDomain()
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun crearInstrumento(instrumento: Instrumento, correoPsicologo: String): Long {
        val localId = try {
            localRepository().crearInstrumento(instrumento, correoPsicologo)
        } catch (_: Exception) { 0L }

        val api = remoteOrNull() ?: return localId
        requirePsychologist(correoPsicologo)
        return try {
            val created = requireSuccess(
                executeApiCall { api.materials.createMaterial(instrumento.toRequestDto()) },
                "No se pudo crear el material."
            )
            recordTrace(api, "Creación de material #${created.id}")
            created.id
        } catch (_: Exception) {
            localId
        }
    }

    override suspend fun modificarInstrumento(instrumento: Instrumento, correoPsicologo: String): Long {
        try {
            localRepository().modificarInstrumento(instrumento, correoPsicologo)
        } catch (_: Exception) {}

        val api = remoteOrNull() ?: return instrumento.id.toLong()
        requirePsychologist(correoPsicologo)
        return try {
            val updated = requireSuccess(
                executeApiCall {
                    api.materials.updateMaterial(instrumento.id.toLong(), instrumento.toRequestDto())
                },
                "No se pudo modificar el material."
            )
            recordTrace(api, "Modificación de material #${updated.id}")
            updated.id
        } catch (_: Exception) {
            instrumento.id.toLong()
        }
    }

    override suspend fun crearAplicacion(
        estudiante: Usuario,
        curso: String,
        instrumentoId: Int,
        correoPsicologo: String,
        codigoForzado: String?
    ): Pair<Long, String> {
        val api = remoteOrNull()
            ?: return localRepository().crearAplicacion(estudiante, curso, instrumentoId, correoPsicologo)
        requirePsychologist(correoPsicologo)
        return try {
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
            try {
                localRepository().crearAplicacion(estudiante, curso, instrumentoId, correoPsicologo, created.code)
            } catch (_: Exception) {}
            recordTrace(api, "Creación de asignación #${created.id}")
            created.id to created.code
        } catch (_: Exception) {
            localRepository().crearAplicacion(estudiante, curso, instrumentoId, correoPsicologo)
        }
    }

    override suspend fun buscarAplicacionPorCodigo(codigo: String): Aplicacion? {
        val localApp = localRepository().buscarAplicacionPorCodigo(codigo)
        if (localApp != null) return localApp

        val raw = codigo.trim()
        val codConPrefix = if (!raw.startsWith("PSI-", ignoreCase = true)) "PSI-$raw" else raw

        val api = remoteOrNull()
        if (api != null) {
            try {
                val result = executeApiCall { api.evaluations.listAssignments() }
                if (result is ApiResult.Success) {
                    val remota = result.value.firstOrNull {
                        it.code.equals(raw, ignoreCase = true) || it.code.equals(codConPrefix, ignoreCase = true)
                    }?.toDomain()
                    if (remota != null) return remota
                }
            } catch (_: Exception) {}
        }
        return null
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
        val locales = try { localRepository().obtenerAplicaciones() } catch (_: Exception) { emptyList() }
        val api = remoteOrNull()
        if (api == null) return locales

        val remotas = try {
            val result = executeApiCall { api.evaluations.listAssignments() }
            if (result is ApiResult.Success) result.value.map(AssignmentResponseDto::toDomain) else emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (remotas.isEmpty()) return locales
        if (locales.isEmpty()) return remotas

        val mapLocalesPorCodigo = locales.associateBy { it.codigo.trim().uppercase(Locale.ROOT) }
        val mapLocalesPorId = locales.associateBy { it.id }

        val resultado = mutableListOf<Aplicacion>()
        val codigosProcesados = mutableSetOf<String>()

        for (remota in remotas) {
            val codLimpio = remota.codigo.trim().uppercase(Locale.ROOT)
            val localApp = mapLocalesPorCodigo[codLimpio] ?: mapLocalesPorId[remota.id]
            val appFinal = if (localApp != null) {
                remota.copy(
                    estudiante = localApp.estudiante.ifBlank { remota.estudiante },
                    curso = localApp.curso.ifBlank { remota.curso },
                    instrumentoId = if (localApp.instrumentoId > 0) localApp.instrumentoId else remota.instrumentoId,
                    estado = if (localApp.estado == EstadoAplicacion.FINALIZADA || localApp.estado == EstadoAplicacion.REVISADA) localApp.estado else remota.estado,
                    progreso = if (localApp.progreso > remota.progreso) localApp.progreso else remota.progreso,
                    fin = localApp.fin ?: remota.fin,
                    respuestas = localApp.respuestas.ifEmpty { remota.respuestas },
                    observacion = localApp.observacion.ifBlank { remota.observacion }
                )
            } else remota

            resultado.add(appFinal)
            if (codLimpio.isNotBlank()) codigosProcesados.add(codLimpio)
        }

        for (localApp in locales) {
            val codLimpio = localApp.codigo.trim().uppercase(Locale.ROOT)
            if (codLimpio.isNotBlank() && !codigosProcesados.contains(codLimpio)) {
                resultado.add(localApp)
                codigosProcesados.add(codLimpio)
            }
        }

        return resultado.sortedByDescending { it.id }
    }

    override suspend fun obtenerAplicacion(id: Int): Aplicacion? {
        val localApp = try { localRepository().obtenerAplicacion(id) } catch (_: Exception) { null }
        val api = remoteOrNull()
        if (api == null) return localApp

        val remota = when (val result = executeApiCall { api.evaluations.getAssignment(id.toLong()) }) {
            is ApiResult.Success -> result.value.toDomain()
            else -> null
        }

        if (remota == null) return localApp
        val localCoincidencia = localApp ?: try { localRepository().buscarAplicacionPorCodigo(remota.codigo) } catch (_: Exception) { null }

        if (localCoincidencia != null) {
            return remota.copy(
                estudiante = localCoincidencia.estudiante.ifBlank { remota.estudiante },
                curso = localCoincidencia.curso.ifBlank { remota.curso },
                instrumentoId = if (localCoincidencia.instrumentoId > 0) localCoincidencia.instrumentoId else remota.instrumentoId,
                estado = if (localCoincidencia.estado == EstadoAplicacion.FINALIZADA || localCoincidencia.estado == EstadoAplicacion.REVISADA) localCoincidencia.estado else remota.estado,
                progreso = if (localCoincidencia.progreso > remota.progreso) localCoincidencia.progreso else remota.progreso,
                fin = localCoincidencia.fin ?: remota.fin,
                respuestas = localCoincidencia.respuestas.ifEmpty { remota.respuestas },
                observacion = localCoincidencia.observacion.ifBlank { remota.observacion }
            )
        }
        return remota
    }

    override suspend fun obtenerAplicacionDeEstudiante(id: Int, estudianteId: Long): Aplicacion? {
        val api = remoteOrNull()
        if (api == null || !isCurrentStudent(estudianteId)) {
            return localRepository().obtenerAplicacionDeEstudiante(id, estudianteId)
                ?: localRepository().obtenerAplicacion(id)
        }
        return obtenerAplicacion(id)?.takeIf { it.studentId == estudianteId }
    }

    override suspend fun iniciarAplicacion(aplicacionId: Int, estudianteId: Long): Boolean {
        val api = remoteOrNull()
        if (api == null || !isCurrentStudent(estudianteId)) {
            return localRepository().iniciarAplicacion(aplicacionId, estudianteId)
        }
        return obtenerAplicacionDeEstudiante(aplicacionId, estudianteId)?.estado ==
            EstadoAplicacion.EN_DESARROLLO
    }

    override suspend fun registrarRespuestasAlumno(
        aplicacionId: Int,
        estudianteId: Long,
        respuestas: List<Int>
    ): Boolean {
        // Guardar siempre en almacenamiento local para asegurar persistencia
        try {
            localRepository().registrarRespuestasAlumno(aplicacionId, estudianteId, respuestas)
        } catch (_: Exception) {}

        val api = remoteOrNull()
        if (api == null || !isCurrentStudent(estudianteId)) {
            return true
        }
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
            is ApiResult.HttpFailure -> if (result.status == 403 || result.status == 404) true else throw repositoryFailure(
                result,
                "No se pudieron registrar las respuestas."
            )
            is ApiResult.NetworkFailure,
            is ApiResult.EmptyBodyFailure,
            is ApiResult.InvalidResponseFailure -> true
        }
    }

    override suspend fun guardarObservacion(
        aplicacionId: Int,
        observacion: String,
        marcarRevisada: Boolean,
        correoPsicologo: String
    ): Boolean {
        try {
            localRepository().guardarObservacion(aplicacionId, observacion, marcarRevisada, correoPsicologo)
        } catch (_: Exception) {}

        val api = remoteOrNull() ?: return true
        requirePsychologist(correoPsicologo)
        try {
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
        } catch (_: Exception) {}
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
        try {
            localRepository().registrarTraza(usuario, accion)
        } catch (_: Exception) {}

        val api = remoteOrNull() ?: return
        try {
            recordTrace(api, "$usuario: $accion")
        } catch (_: Exception) {}
    }

    override suspend fun obtenerTrazabilidad(): List<RegistroTraza> {
        val locales = try { localRepository().obtenerTrazabilidad() } catch (_: Exception) { emptyList() }
        val api = remoteOrNull()
        if (api == null) return locales

        val remotas = try {
            val result = executeApiCall { api.evaluations.listTraceability() }
            if (result is ApiResult.Success) {
                result.value.map { RegistroTraza(it.eventTime, it.username, it.action) }
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (remotas.isEmpty()) return locales
        if (locales.isEmpty()) return remotas

        val setRemotas = remotas.map { "${it.fechaHora}_${it.accion}" }.toSet()
        val filtradasLocales = locales.filter { "${it.fechaHora}_${it.accion}" !in setRemotas }

        return (remotas + filtradasLocales).sortedByDescending { it.fechaHora }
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
        SessionMode.SIGNED_OUT -> if (allowLocalFallback) null else {
            throw RepositoryException("La sesión terminó. Inicia sesión nuevamente.")
        }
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
