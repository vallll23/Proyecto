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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.psicoevalua.data.RemotePsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.model.Rol
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.usecase.CanjearCodigoEvaluacion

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
    val autenticado = usuario
    if (autenticado != null && autenticado.rol == rolRequerido) {
        contenido(autenticado)
    } else {
        LaunchedEffect(usuario?.id, rolRequerido) { alDenegar() }
    }
}

@Composable
fun AppNav() {
    val contexto = LocalContext.current
    val repositorio = remember { RemotePsicoEvaluaRepository(contexto.applicationContext) }
    val canjearCodigo = remember(repositorio) { CanjearCodigoEvaluacion(repositorio) }
    val nav = rememberNavController()
    var usuario by remember { mutableStateOf<Usuario?>(null) }
    var sesionRestaurada by remember { mutableStateOf(false) }
    var splashTerminado by remember { mutableStateOf(false) }

    LaunchedEffect(repositorio) {
        try {
            usuario = repositorio.restaurarSesion()
        } catch (_: java.io.IOException) {
            // The token remains stored; the login screen can report the network failure.
        } finally {
            sesionRestaurada = true
        }
    }

    LaunchedEffect(sesionRestaurada, splashTerminado) {
        if (sesionRestaurada && splashTerminado) {
            val destino = when (usuario?.rol) {
                Rol.PSICOLOGO -> Rutas.PSI_HOME
                Rol.ESTUDIANTE -> Rutas.EST_CODIGO
                null -> Rutas.LOGIN
            }
            nav.navigate(destino) { popUpTo(Rutas.SPLASH) { inclusive = true } }
        }
    }

    val entradaActual by nav.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val rutasConNavbar = listOf(Rutas.PSI_HOME, Rutas.CATALOGO, Rutas.HISTORIAL, Rutas.PERFIL)
    val mostrarNavbar = rutaActual in rutasConNavbar ||
        (usuario?.rol == Rol.ESTUDIANTE && rutaActual == Rutas.EST_CODIGO) ||
        (usuario?.rol == Rol.ESTUDIANTE && rutaActual == Rutas.PERFIL)

    fun irALogin() {
        repositorio.cerrarSesion()
        usuario = null
        nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
    }

    Scaffold(
        bottomBar = {
            if (mostrarNavbar) {
                BarraNavegacionInferior(
                    rol = usuario?.rol,
                    rutaActual = rutaActual,
                    alSeleccionar = { rutaDestino ->
                        val inicioAutenticado = if (usuario?.rol == Rol.ESTUDIANTE) {
                            Rutas.EST_CODIGO
                        } else {
                            Rutas.PSI_HOME
                        }
                        nav.navigate(rutaDestino) {
                            popUpTo(inicioAutenticado) { saveState = true }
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
                SplashScreen(onTerminar = { splashTerminado = true })
            }
            composable(Rutas.LOGIN) {
                LoginScreen(
                    repositorio = repositorio,
                    onExito = { u ->
                        usuario = u
                        val destino = if (u.rol == Rol.PSICOLOGO) Rutas.PSI_HOME else Rutas.EST_CODIGO
                        nav.navigate(destino) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onIrRegistro = { nav.navigate(Rutas.REGISTRO) }
                )
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    repositorio = repositorio,
                    onVolver = { nav.popBackStack() },
                    onRegistrado = { nav.popBackStack() }
                )
            }

            composable(Rutas.PSI_HOME) {
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) { u ->
                    PsiHomeScreen(
                        usuario = u,
                        repositorio = repositorio,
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
                        repositorio = repositorio,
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
                        repositorio = repositorio,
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
                        repositorio = repositorio,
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
                        repositorio = repositorio,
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
                        repositorio = repositorio,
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
                        repositorio = repositorio,
                        usuario = u,
                        onVolver = { nav.popBackStack() }
                    )
                }
            }
            composable(Rutas.HISTORIAL) {
                RutaProtegida(usuario, Rol.PSICOLOGO, { irALogin() }) {
                    HistorialScreen(
                        repositorio = repositorio,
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
                        canjearCodigo = canjearCodigo,
                        estudianteId = u.id,
                        onContinuar = { appId -> nav.navigate(Rutas.estInstrucciones(appId)) },
                        onPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) },
                        onPerfil = { nav.navigate(Rutas.PERFIL) },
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
                        repositorio = repositorio,
                        estudianteId = u.id,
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
                        repositorio = repositorio,
                        estudianteId = u.id,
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