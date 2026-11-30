package cl.duoc.psicoevalua.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.psicoevalua.BuildConfig
import cl.duoc.psicoevalua.data.remote.ApiClient
import cl.duoc.psicoevalua.data.remote.EncryptedSessionTokenStore
import cl.duoc.psicoevalua.data.LocalPsicoEvaluaRepository
import cl.duoc.psicoevalua.data.remote.RemotePsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import cl.duoc.psicoevalua.domain.usecase.AutorizacionPorRol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Rutas {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTRO = "registro"

    const val PSI_HOME = "psi_home"
    const val CATALOGO = "catalogo"
    const val DETALLE_INSTRUMENTO = "instrumento/{id}"
    const val EDITAR_INSTRUMENTO = "editar_instrumento/{id}"
    const val CREAR = "crear/{instId}"
    const val CODIGO = "codigo/{cod}"
    const val APLICACIONES = "aplicaciones/{modo}"
    const val DETALLE_APLICACION = "aplicacion/{id}"
    const val HISTORIAL = "historial"

    const val PRIVACIDAD = "privacidad"
    const val PERFIL = "perfil"

    const val EST_CODIGO = "est_codigo"
    const val EST_INSTRUCCIONES = "est_instrucciones/{id}"
    const val EST_CUESTIONARIO = "est_cuestionario/{id}"
    const val EST_CONFIRMACION = "est_confirmacion"

    fun instrumento(id: Int) = "instrumento/$id"
    fun editarInstrumento(id: Int) = "editar_instrumento/$id"
    fun crear(instId: Int) = "crear/$instId"
    fun codigo(cod: String) = "codigo/$cod"
    fun aplicaciones(modo: String) = "aplicaciones/$modo"
    fun aplicacion(id: Int) = "aplicacion/$id"
    fun estInstrucciones(id: Int) = "est_instrucciones/$id"
    fun estCuestionario(id: Int) = "est_cuestionario/$id"
}

@Composable
private fun RutaProtegida(
    usuario: Usuario?,
    rolRequerido: Rol,
    alDenegar: () -> Unit,
    contenido: @Composable (Usuario) -> Unit
) {
    val usuarioAutenticado = usuario
    if (usuarioAutenticado != null &&
        AutorizacionPorRol.permite(usuarioAutenticado, rolRequerido)
    ) {
        contenido(usuarioAutenticado)
    } else {
        LaunchedEffect(Unit) { alDenegar() }
    }
}

@Composable
fun AppNav(repositoryOverride: PsicoEvaluaRepository? = null) {
    val contexto = LocalContext.current
    val repository = remember(repositoryOverride, contexto.applicationContext) {
        repositoryOverride ?: run {
            val tokenStore = EncryptedSessionTokenStore(contexto.applicationContext)
            val apiServices = BuildConfig.API_BASE_URL.takeIf { it.isNotBlank() }?.let {
                ApiClient.create(it, tokenStore)
            }
            RemotePsicoEvaluaRepository(
                local = LocalPsicoEvaluaRepository(contexto.applicationContext),
                services = apiServices,
                tokenStore = tokenStore
            )
        }
    }
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    var usuario by remember { mutableStateOf<Usuario?>(null) }
    var errorInicioSesion by remember { mutableStateOf<String?>(null) }

    val entradaActual by nav.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val rutasConNavbar = listOf(Rutas.PSI_HOME, Rutas.CATALOGO, Rutas.HISTORIAL, Rutas.PERFIL)
    val mostrarNavbar = usuario != null && (rutaActual in rutasConNavbar || rutaActual == Rutas.EST_CODIGO)

    fun irALogin() {
        repository.cerrarSesion()
        usuario = null
        nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
    }

    Scaffold(
        bottomBar = {
            if (mostrarNavbar) {
                BarraNavegacionInferior(
                    rol = usuario?.rol ?: Rol.ESTUDIANTE,
                    rutaActual = rutaActual,
                    alSeleccionar = { rutaDestino ->
                        nav.navigate(rutaDestino) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValores ->
        NavHost(
            navController = nav,
            startDestination = Rutas.SPLASH,
            modifier = Modifier.padding(paddingValores),
            enterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(350)) + fadeIn(tween(350))
            },
            exitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(350)) + fadeOut(tween(250))
            },
            popEnterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(350)) + fadeIn(tween(350))
            },
            popExitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(350)) + fadeOut(tween(250))
            }
        ) {
            composable(Rutas.SPLASH) {
                SplashScreen(onTerminar = {
                    scope.launch {
                        val restoration = try {
                            withContext(Dispatchers.IO) { repository.restaurarSesion() } to null
                        } catch (exception: RepositoryException) {
                            null to (exception.message ?: "No se pudo recuperar la sesión.")
                        }
                        withContext(Dispatchers.Main.immediate) {
                            restoration.second?.let { errorInicioSesion = it }
                            val restoredUser = restoration.first
                            usuario = restoredUser
                            val destination = when (restoredUser?.rol) {
                                Rol.PSICOLOGO -> Rutas.PSI_HOME
                                Rol.ESTUDIANTE -> Rutas.EST_CODIGO
                                null -> Rutas.LOGIN
                            }
                            nav.navigate(destination) {
                                popUpTo(Rutas.SPLASH) { inclusive = true }
                            }
                        }
                    }
                })
            }
            composable(Rutas.LOGIN) {
                LoginScreen(
                    authRepository = repository,
                    onExito = { u ->
                        usuario = u
                        val destino = if (u.rol == Rol.PSICOLOGO) Rutas.PSI_HOME else Rutas.EST_CODIGO
                        nav.navigate(destino) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onIrRegistro = { nav.navigate(Rutas.REGISTRO) },
                    errorInicial = errorInicioSesion
                )
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    authRepository = repository,
                    onVolver = { nav.popBackStack() },
                    onRegistrado = { nav.popBackStack() }
                )
            }

            composable(Rutas.PSI_HOME) {
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) { u ->
                    PsiHomeScreen(
                        usuario = u,
                        evaluationRepository = repository,
                        onCatalogo = { nav.navigate(Rutas.CATALOGO) },
                        onNueva = { nav.navigate(Rutas.crear(0)) },
                        onSupervisar = { nav.navigate(Rutas.aplicaciones("supervisar")) },
                        onRevisar = { nav.navigate(Rutas.aplicaciones("revisar")) },
                        onHistorial = { nav.navigate(Rutas.HISTORIAL) },
                        onPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) },
                        onPerfil = { nav.navigate(Rutas.PERFIL) }
                    )
                }
            }
            composable(Rutas.CATALOGO) {
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    CatalogoScreen(
                        instrumentRepository = repository,
                        onVolver = { nav.popBackStack() },
                        onAbrir = { nav.navigate(Rutas.instrumento(it)) },
                        onNuevo = { nav.navigate(Rutas.editarInstrumento(0)) }
                    )
                }
            }
            composable(
                Rutas.DETALLE_INSTRUMENTO,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 1
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    DetalleInstrumentoScreen(
                        id = id,
                        instrumentRepository = repository,
                        onVolver = { nav.popBackStack() },
                        onCrear = { nav.navigate(Rutas.crear(it)) },
                        onEditar = { nav.navigate(Rutas.editarInstrumento(it)) }
                    )
                }
            }
            composable(
                Rutas.EDITAR_INSTRUMENTO,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 0
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) { u ->
                    EditarInstrumentoScreen(
                        id = id,
                        instrumentRepository = repository,
                        usuario = u,
                        onVolver = { nav.popBackStack() }
                    )
                }
            }
            composable(
                Rutas.CREAR,
                arguments = listOf(navArgument("instId") { type = NavType.IntType })
            ) { entrada ->
                val instId = entrada.arguments?.getInt("instId") ?: 0
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) { u ->
                    CrearAplicacionScreen(
                        instrumentoInicial = instId,
                        authRepository = repository,
                        instrumentRepository = repository,
                        evaluationRepository = repository,
                        usuario = u,
                        onVolver = { nav.popBackStack() },
                        onGenerarCodigo = { cod -> nav.navigate(Rutas.codigo(cod)) }
                    )
                }
            }
            composable(
                Rutas.CODIGO,
                arguments = listOf(navArgument("cod") { type = NavType.StringType })
            ) { entrada ->
                val cod = entrada.arguments?.getString("cod") ?: ""
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    CodigoTemporalScreen(
                        codigo = cod,
                        onVolver = { nav.popBackStack() },
                        onSupervisar = { nav.navigate(Rutas.aplicaciones("supervisar")) },
                        onPanel = { nav.popBackStack(Rutas.PSI_HOME, inclusive = false) }
                    )
                }
            }
            composable(
                Rutas.APLICACIONES,
                arguments = listOf(navArgument("modo") { type = NavType.StringType })
            ) { entrada ->
                val modo = entrada.arguments?.getString("modo") ?: "supervisar"
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    AplicacionesScreen(
                        modo = modo,
                        evaluationRepository = repository,
                        instrumentRepository = repository,
                        onVolver = { nav.popBackStack() },
                        onAbrir = { nav.navigate(Rutas.aplicacion(it)) }
                    )
                }
            }
            composable(
                Rutas.DETALLE_APLICACION,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 1
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) { u ->
                    DetalleAplicacionScreen(
                        id = id,
                        evaluationRepository = repository,
                        instrumentRepository = repository,
                        authRepository = repository,
                        usuario = u,
                        onVolver = { nav.popBackStack() }
                    )
                }
            }
            composable(Rutas.HISTORIAL) {
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    HistorialScreen(
                        evaluationRepository = repository,
                        instrumentRepository = repository,
                        auditRepository = repository,
                        onVolver = { nav.popBackStack() },
                        onAbrir = { nav.navigate(Rutas.aplicacion(it)) }
                    )
                }
            }

            composable(Rutas.PRIVACIDAD) {
                PrivacidadScreen(onVolver = { nav.popBackStack() })
            }
            composable(Rutas.PERFIL) {
                val u = usuario
                if (u != null) {
                    PerfilScreen(
                        usuario = u,
                        onVolver = { nav.popBackStack() },
                        onCerrarSesion = { irALogin() }
                    )
                } else {
                    LaunchedEffect(Unit) { irALogin() }
                }
            }

            composable(Rutas.EST_CODIGO) {
                RutaProtegida(usuario, Rol.ESTUDIANTE, { irALogin() }) { u ->
                    EstCodigoScreen(
                        nombre = u.nombre,
                        estudianteId = u.id,
                        evaluationRepository = repository,
                        onContinuar = { appId -> nav.navigate(Rutas.estInstrucciones(appId)) },
                        onPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) },
                        onSalir = { irALogin() }
                    )
                }
            }
            composable(
                Rutas.EST_INSTRUCCIONES,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 1
                RutaProtegida(usuario, Rol.ESTUDIANTE, { irALogin() }) { u ->
                    EstInstruccionesScreen(
                        id = id,
                        estudianteId = u.id,
                        evaluationRepository = repository,
                        instrumentRepository = repository,
                        onVolver = { nav.popBackStack() },
                        onComenzar = { nav.navigate(Rutas.estCuestionario(id)) }
                    )
                }
            }
            composable(
                Rutas.EST_CUESTIONARIO,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 1
                RutaProtegida(usuario, Rol.ESTUDIANTE, { irALogin() }) { u ->
                    EstCuestionarioScreen(
                        id = id,
                        estudianteId = u.id,
                        evaluationRepository = repository,
                        instrumentRepository = repository,
                        onFinalizar = {
                            nav.navigate(Rutas.EST_CONFIRMACION) {
                                popUpTo(Rutas.EST_CODIGO) { inclusive = false }
                            }
                        },
                        onSalir = { nav.popBackStack(Rutas.EST_CODIGO, inclusive = false) }
                    )
                }
            }
            composable(Rutas.EST_CONFIRMACION) {
                RutaProtegida(usuario, Rol.ESTUDIANTE, { irALogin() }) {
                    EstConfirmacionScreen(onSalir = { irALogin() })
                }
            }
        }
    }
}