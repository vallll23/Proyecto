package cl.duoc.psicoevalua.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.psicoevalua.domain.model.ResultadoRegistro
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.AuthRepository
import cl.duoc.psicoevalua.domain.repository.EvaluationRepository
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import cl.duoc.psicoevalua.ui.theme.GradientePrincipal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt


@Composable
fun SplashScreen(onTerminar: () -> Unit) {
    val escala = remember { Animatable(0.4f) }
    val alfa = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            escala.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch { alfa.animateTo(1f, tween(900)) }
        delay(2400)
        onTerminar()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientePrincipal),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = alfa.value
                scaleX = escala.value
                scaleY = escala.value
            }
        ) {
            LogoAnimado()
            Spacer(Modifier.height(20.dp))
            Text(
                "MPAZ PsicoEvalúa",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Escuela Escritora Marcela Paz",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}


@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    evaluationRepository: EvaluationRepository,
    onExito: (Usuario) -> Unit,
    onIrRegistro: () -> Unit,
    onIniciarCuestionarioCodigo: (Int) -> Unit,
    errorInicial: String? = null
) {
    var codigoEstudiante by rememberSaveable { mutableStateOf("") }
    var errorCodigo by remember { mutableStateOf<String?>(null) }
    var verificandoCodigo by remember { mutableStateOf(false) }

    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var verClave by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf(errorInicial) }
    var cargando by remember { mutableStateOf(false) }
    var intentosFallidos by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(errorInicial) {
        if (errorInicial != null) error = errorInicial
    }

    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(intentosFallidos) {
        if (intentosFallidos > 0) {
            repeat(3) {
                sacudida.animateTo(14f, tween(50))
                sacudida.animateTo(-14f, tween(50))
            }
            sacudida.animateTo(0f, tween(50))
        }
    }

    fun validarEIngresarCodigo() {
        if (codigoEstudiante.isBlank()) {
            errorCodigo = "Ingresa el código entregado por tu psicólogo."
        } else if (!verificandoCodigo) {
            verificandoCodigo = true
            errorCodigo = null
            scope.launch {
                when (val operation = executeRepositoryOperation {
                    evaluationRepository.buscarAplicacionPorCodigo(codigoEstudiante.trim())
                }) {
                    is RepositoryOperationResult.Success -> {
                        verificandoCodigo = false
                        val app = operation.value
                        if (app != null) {
                            onIniciarCuestionarioCodigo(app.id)
                        } else {
                            errorCodigo = "Código no encontrado. Solicítalo a tu psicólogo."
                        }
                    }
                    is RepositoryOperationResult.Failure -> {
                        verificandoCodigo = false
                        errorCodigo = operation.message
                    }
                }
            }
        }
    }

    fun iniciarSesion() {
        if (correo.isBlank() || clave.isBlank()) {
            error = "Completa tu correo y contraseña."
            intentosFallidos++
        } else {
            cargando = true
            error = null
            scope.launch {
                try {
                    val usuario = withContext(Dispatchers.IO) {
                        authRepository.autenticar(correo, clave)
                    }
                    withContext(Dispatchers.Main.immediate) {
                        cargando = false
                        if (usuario != null) {
                            onExito(usuario)
                        } else {
                            error = "Correo o contraseña incorrectos."
                            intentosFallidos++
                        }
                    }
                } catch (exception: RepositoryException) {
                    withContext(Dispatchers.Main.immediate) {
                        cargando = false
                        error = exception.message ?: "No se pudo iniciar sesión."
                        intentosFallidos++
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientePrincipal)
    ) {
        BotonTema(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            tint = Color.White
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Aparecer(0) { LogoAnimado() }
            Spacer(Modifier.height(12.dp))
            Aparecer(1) {
                Text(
                    "MPAZ PsicoEvalúa",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))

            // 1. SECCIÓN PSICÓLOGO (ARRIBA)
            Aparecer(2) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { androidx.compose.ui.unit.IntOffset(sacudida.value.roundToInt(), 0) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Acceso Psicólogo PIE",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        CampoTexto(
                            valor = correo,
                            alCambiar = { correo = it; error = null },
                            etiqueta = "Correo psicólogo",
                            icono = Icons.Filled.Email,
                            teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                        CampoTexto(
                            valor = clave,
                            alCambiar = { clave = it; error = null },
                            etiqueta = "Contraseña",
                            icono = Icons.Filled.Lock,
                            teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visual = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                            trailing = {
                                IconButton(onClick = { verClave = !verClave }) {
                                    Icon(
                                        if (verClave) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Mostrar u ocultar contraseña"
                                    )
                                }
                            }
                        )
                        AnimatedVisibility(visible = error != null) {
                            Text(
                                error ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        BotonPrincipal(
                            texto = "Ingresar al Panel",
                            onClick = { iniciarSesion() },
                            icono = Icons.AutoMirrored.Filled.Login,
                            cargando = cargando
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2. SECCIÓN ESTUDIANTES: INGRESO CON CÓDIGO DE CUESTIONARIO (ABAJO)
            Aparecer(3) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Ingreso Estudiantes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Ingresa el código entregado por tu psicólogo para iniciar tu cuestionario.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        CampoTexto(
                            valor = codigoEstudiante,
                            alCambiar = {
                                codigoEstudiante = it.uppercase()
                                errorCodigo = null
                            },
                            etiqueta = "Código de evaluación (ej. PSI-1001)",
                            icono = Icons.Filled.Key,
                            error = errorCodigo,
                            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                        )
                        BotonPrincipal(
                            texto = "Iniciar Cuestionario",
                            onClick = { validarEIngresarCodigo() },
                            icono = Icons.AutoMirrored.Filled.ArrowForward,
                            cargando = verificandoCodigo
                        )
                        TextButton(
                            onClick = onIrRegistro,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("¿No estás registrado? Regístrate en tu curso")
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    authRepository: AuthRepository,
    onVolver: () -> Unit,
    onRegistrado: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var curso by rememberSaveable { mutableStateOf("") }
    var cursoExpandido by remember { mutableStateOf(false) }
    var intento by remember { mutableStateOf(false) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }
    var exito by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val cursosDisponibles = LISTA_CURSOS

    val errNombre = if (intento && nombre.isBlank()) "Ingresa tu nombre." else null
    val errCurso = if (intento && curso.isBlank()) "Selecciona tu curso." else null

    fun registrar() {
        intento = true
        errorGeneral = null
        val valido = errNombre == null && errCurso == null && nombre.isNotBlank() && curso.isNotBlank()
        if (valido) {
            cargando = true
            val correoAuto = "estudiante_${System.currentTimeMillis()}@mpaz.cl"
            val claveAuto = "123456"
            scope.launch {
                try {
                    val resultado = withContext(Dispatchers.IO) {
                        authRepository.registrarEstudiante(nombre, correoAuto, claveAuto, curso)
                    }
                    cargando = false
                    when (resultado) {
                        is ResultadoRegistro.Exito -> exito = true
                        is ResultadoRegistro.Error -> errorGeneral = resultado.mensaje
                    }
                } catch (exception: RepositoryException) {
                    cargando = false
                    errorGeneral = exception.message ?: "No se pudo crear la cuenta."
                }
            }
        }
    }

    PantallaBase(titulo = "Registro de Estudiante", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Aparecer(0) {
                Text(
                    "Ingresa tu nombre completo y curso para quedar registrado en el sistema.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            Aparecer(1) {
                CampoTexto(nombre, { nombre = it }, "Nombre completo", icono = Icons.Filled.Person, error = errNombre)
            }
            Aparecer(2) {
                ExposedDropdownMenuBox(
                    expanded = cursoExpandido,
                    onExpandedChange = { cursoExpandido = it }
                ) {
                    OutlinedTextField(
                        value = curso,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso") },
                        leadingIcon = { Icon(Icons.Filled.School, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cursoExpandido) },
                        isError = errCurso != null,
                        supportingText = errCurso?.let { error -> ({ Text(error) }) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = cursoExpandido,
                        onDismissRequest = { cursoExpandido = false }
                    ) {
                        cursosDisponibles.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    curso = opcion
                                    cursoExpandido = false
                                }
                            )
                        }
                    }
                }
            }
            Aparecer(3) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "No necesitas correo ni contraseña. Accederás a tus cuestionarios directamente con el código que te entregue tu psicólogo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            AnimatedVisibility(visible = errorGeneral != null) {
                Text(errorGeneral ?: "", color = MaterialTheme.colorScheme.error)
            }
            Aparecer(4) {
                BotonPrincipal(
                    texto = "Registrarme en mi curso",
                    onClick = { registrar() },
                    icono = Icons.Filled.PersonAdd,
                    cargando = cargando
                )
            }
        }
    }

    if (exito) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¡Registro Exitoso!") },
            text = { Text("Quedaste registrado en $curso. Tu psicólogo te entregará el código para iniciar tu cuestionario.") },
            confirmButton = {
                TextButton(onClick = onRegistrado) { Text("Entendido") }
            }
        )
    }
}
