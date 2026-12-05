package cl.duoc.psicoevalua.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.EstadoInstrumento
import cl.duoc.psicoevalua.domain.model.Instrumento
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.AuthRepository
import cl.duoc.psicoevalua.domain.repository.EvaluationRepository
import cl.duoc.psicoevalua.domain.repository.InstrumentRepository
import cl.duoc.psicoevalua.ui.theme.GradientePrincipal
import kotlinx.coroutines.launch

@Composable
fun PsiHomeScreen(
    usuario: Usuario,
    evaluationRepository: EvaluationRepository,
    onCatalogo: () -> Unit,
    onNueva: () -> Unit,
    onSupervisar: () -> Unit,
    onRevisar: () -> Unit,
    onHistorial: () -> Unit,
    onPrivacidad: () -> Unit,
    onPerfil: () -> Unit
) {
    val appsLoad = rememberRepositoryLoad(Unit, emptyList<cl.duoc.psicoevalua.domain.model.Aplicacion>()) {
        evaluationRepository.obtenerAplicaciones()
    }
    val apps = appsLoad.value
    val pendientes = apps.count { it.estado == EstadoAplicacion.PENDIENTE }
    val enDesarrollo = apps.count { it.estado == EstadoAplicacion.EN_DESARROLLO }
    val finalizadas = apps.count {
        it.estado == EstadoAplicacion.FINALIZADA || it.estado == EstadoAplicacion.REVISADA
    }

    PantallaBase(
        titulo = "Panel del psicólogo",
        acciones = {
            IconButton(onClick = onPerfil) {
                Icon(Icons.Filled.Person, contentDescription = "Perfil")
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Aparecer(0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(GradientePrincipal)
                        .padding(20.dp)
                ) {
                    Column {
                        Text(
                            "Hola, ${usuario.nombre}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Solo tú puedes ver respuestas y resultados.",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Aparecer(1) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TarjetaContador(pendientes, "Pendientes", Color(0xFFB7791F), Modifier.weight(1f))
                    TarjetaContador(enDesarrollo, "En desarrollo", Color(0xFF2563A8), Modifier.weight(1f))
                    TarjetaContador(finalizadas, "Finalizadas", Color(0xFF2E9E6B), Modifier.weight(1f))
                }
            }

            Aparecer(2) { SeccionTitulo("¿Qué deseas hacer?") }
            appsLoad.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Aparecer(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TarjetaAccion(Icons.Filled.Category, "Catálogo", "Instrumentos autorizados o simulados", onCatalogo, Modifier.weight(1f))
                    TarjetaAccion(Icons.Filled.AddCircle, "Nueva aplicación", "Asignar un instrumento", onNueva, Modifier.weight(1f))
                }
            }
            Aparecer(4) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TarjetaAccion(Icons.Filled.Visibility, "Supervisar", "Progreso en tiempo real", onSupervisar, Modifier.weight(1f))
                    TarjetaAccion(Icons.Filled.Description, "Revisar respuestas", "Respuestas y puntaje de prueba", onRevisar, Modifier.weight(1f))
                }
            }
            Aparecer(5) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TarjetaAccion(Icons.Filled.History, "Historial", "Aplicaciones y trazabilidad", onHistorial, Modifier.weight(1f))
                    TarjetaAccion(Icons.Filled.Security, "Privacidad", "Confidencialidad y alcance", onPrivacidad, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TarjetaContador(valor: Int, etiqueta: String, color: Color, modifier: Modifier = Modifier) {
    var objetivo by remember { mutableIntStateOf(0) }
    LaunchedEffect(valor) { objetivo = valor }
    val mostrado by animateIntAsState(targetValue = objetivo, animationSpec = tween(1100), label = "contador")
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$mostrado", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = color)
            Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = color, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoScreen(
    instrumentRepository: InstrumentRepository,
    onVolver: () -> Unit,
    onAbrir: (Int) -> Unit,
    onNuevo: () -> Unit
) {
    val instrumentosLoad = rememberRepositoryLoad(Unit, emptyList<Instrumento>()) {
        instrumentRepository.obtenerInstrumentos()
    }
    val instrumentos = instrumentosLoad.value

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNuevo,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Crear material")
            }
        }
    ) { innerPad ->
        PantallaBase(titulo = "Catálogo de instrumentos", onVolver = onVolver) { pad ->
            LazyColumn(
                modifier = Modifier
                    .padding(pad)
                    .padding(bottom = innerPad.calculateBottomPadding()),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    instrumentosLoad.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Text(
                        "Solo se listan instrumentos propios, públicos, simulados o con autorización.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                itemsIndexed(instrumentos) { i, inst ->
                    Aparecer(i) {
                        Card(
                            onClick = { onAbrir(inst.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        inst.nombre,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    ChipEstado(inst.estado.etiqueta, colorInstrumento(inst.estado))
                                }
                                Text(inst.tipo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "${inst.rangoEdad} · ${inst.tiempoMin} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetalleInstrumentoScreen(
    id: Int,
    instrumentRepository: InstrumentRepository,
    onVolver: () -> Unit,
    onCrear: (Int) -> Unit,
    onEditar: (Int) -> Unit
) {
    val instrumentLoad = rememberRepositoryLoad(id, null as Instrumento?) {
        instrumentRepository.obtenerInstrumento(id)
    }
    val inst = instrumentLoad.value
    var verPreguntas by remember { mutableStateOf(false) }

    if (instrumentLoad.loading) {
        PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("Cargando instrumento…")
            }
        }
        return
    }
    if (instrumentLoad.error != null) {
        PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(instrumentLoad.error, color = MaterialTheme.colorScheme.error)
            }
        }
        return
    }

    if (inst == null) {
        PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("Instrumento no encontrado.")
            }
        }
        return
    }

    val disponible = inst.estado == EstadoInstrumento.DISPONIBLE

    PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Aparecer(0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(inst.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    ChipEstado(inst.estado.etiqueta, colorInstrumento(inst.estado))
                    Text(inst.descripcion, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Aparecer(1) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        InfoFila("Tipo", inst.tipo)
                        InfoFila("Rango de edad", inst.rangoEdad)
                        InfoFila("Tiempo estimado", "${inst.tiempoMin} min")
                        InfoFila("Preguntas", if (inst.preguntas.isEmpty()) "—" else "${inst.preguntas.size}")
                        InfoFila("Puntaje de prueba", if (inst.puntuable) "Sí (autorizado/simulado)" else "No aplica")
                    }
                }
            }
            Aparecer(2) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeccionTitulo("Instrucciones de aplicación")
                    Text(inst.instrucciones, style = MaterialTheme.typography.bodyMedium)
                    if (inst.escala.isNotEmpty()) {
                        Text(
                            "Escala: " + inst.escala.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            if (inst.preguntas.isNotEmpty()) {
                Aparecer(3) {
                    Column {
                        TextButton(onClick = { verPreguntas = !verPreguntas }) {
                            Text(if (verPreguntas) "Ocultar preguntas" else "Ver preguntas del instrumento")
                        }
                        AnimatedVisibility(visible = verPreguntas) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                inst.preguntas.forEachIndexed { i, p ->
                                    Text("${i + 1}. $p", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            Aparecer(4) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (disponible) {
                        BotonPrincipal(
                            texto = "Crear aplicación con este instrumento",
                            onClick = { onCrear(inst.id) },
                            icono = Icons.Filled.AddCircle
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFB7791F).copy(alpha = 0.12f)
                        ) {
                            Text(
                                "Este instrumento no puede aplicarse todavía: requiere autorización institucional y licencia de uso, reproducción, digitalización y puntuación.",
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onEditar(inst.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Modificar material")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarInstrumentoScreen(
    id: Int,
    instrumentRepository: InstrumentRepository,
    usuario: Usuario,
    onVolver: () -> Unit
) {
    val instrumentLoad = rememberRepositoryLoad(id, null as Instrumento?) {
        if (id != 0) instrumentRepository.obtenerInstrumento(id) else null
    }
    val existente = instrumentLoad.value
    if (instrumentLoad.loading) {
        PantallaBase(titulo = "Cargando material", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("Cargando material…")
            }
        }
        return
    }
    if (instrumentLoad.error != null) {
        PantallaBase(titulo = "Material", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(instrumentLoad.error, color = MaterialTheme.colorScheme.error)
            }
        }
        return
    }

    var nombre by rememberSaveable { mutableStateOf(existente?.nombre ?: "") }
    var tipo by rememberSaveable { mutableStateOf(existente?.tipo ?: "Cuestionario educativo (propio)") }
    var descripcion by rememberSaveable { mutableStateOf(existente?.descripcion ?: "") }
    var rangoEdad by rememberSaveable { mutableStateOf(existente?.rangoEdad ?: "5.º a 8.º básico") }
    var tiempoMin by rememberSaveable { mutableStateOf((existente?.tiempoMin ?: 10).toString()) }
    var instrucciones by rememberSaveable { mutableStateOf(existente?.instrucciones ?: "") }
    var escalaTexto by rememberSaveable {
        mutableStateOf(existente?.escala?.joinToString(", ") ?: "Nunca, A veces, Casi siempre, Siempre")
    }
    var preguntasTexto by rememberSaveable {
        mutableStateOf(existente?.preguntas?.joinToString("\n") ?: "")
    }
    var estadoSel by rememberSaveable { mutableStateOf(existente?.estado ?: EstadoInstrumento.DISPONIBLE) }
    var puntuable by rememberSaveable { mutableStateOf(existente?.puntuable ?: true) }
    var expandidoEstado by remember { mutableStateOf(false) }
    var intento by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var errorGuardado by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val errNombre = if (intento && nombre.isBlank()) "Ingresa el nombre del material." else null
    val errPreguntas = if (intento && estadoSel == EstadoInstrumento.DISPONIBLE && preguntasTexto.isBlank()) {
        "Agrega al menos una pregunta (una por línea)."
    } else null

    PantallaBase(
        titulo = if (id == 0) "Nuevo material" else "Modificar material",
        onVolver = onVolver
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CampoTexto(nombre, { nombre = it }, "Nombre del instrumento", error = errNombre)
            CampoTexto(tipo, { tipo = it }, "Tipo de instrumento")
            CampoTexto(descripcion, { descripcion = it }, "Descripción", lineasMin = 2)
            CampoTexto(rangoEdad, { rangoEdad = it }, "Rango de edad")
            CampoTexto(
                valor = tiempoMin,
                alCambiar = { tiempoMin = it.filter { c -> c.isDigit() } },
                etiqueta = "Tiempo estimado (minutos)",
                teclado = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            ExposedDropdownMenuBox(
                expanded = expandidoEstado,
                onExpandedChange = { expandidoEstado = it }
            ) {
                OutlinedTextField(
                    value = estadoSel.etiqueta,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Estado") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoEstado) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expandidoEstado,
                    onDismissRequest = { expandidoEstado = false }
                ) {
                    EstadoInstrumento.entries.forEach { est ->
                        DropdownMenuItem(
                            text = { Text(est.etiqueta) },
                            onClick = {
                                estadoSel = est
                                expandidoEstado = false
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Calcular puntaje automáticamente", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = puntuable, onCheckedChange = { puntuable = it })
            }
            CampoTexto(instrucciones, { instrucciones = it }, "Instrucciones para el estudiante", lineasMin = 2)
            CampoTexto(
                escalaTexto,
                { escalaTexto = it },
                "Opciones de respuesta (separadas por coma)",
                lineasMin = 2
            )
            CampoTexto(
                preguntasTexto,
                { preguntasTexto = it },
                "Preguntas (una por cada línea)",
                error = errPreguntas,
                lineasMin = 4
            )
            BotonPrincipal(
                texto = if (id == 0) "Guardar material" else "Guardar cambios",
                icono = Icons.Filled.Save,
                cargando = guardando,
                onClick = {
                    intento = true
                    val listaEscala = escalaTexto.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val listaPreguntas = preguntasTexto.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val validoPreguntas = estadoSel != EstadoInstrumento.DISPONIBLE || listaPreguntas.isNotEmpty()

                    if (nombre.isNotBlank() && validoPreguntas) {
                        val nuevoInst = Instrumento(
                            id = id,
                            nombre = nombre,
                            tipo = tipo.ifBlank { "Cuestionario educativo" },
                            descripcion = descripcion.ifBlank { "Material creado por el psicólogo." },
                            rangoEdad = rangoEdad.ifBlank { "General" },
                            tiempoMin = tiempoMin.toIntOrNull() ?: 10,
                            estado = estadoSel,
                            instrucciones = instrucciones.ifBlank { "Responde cada pregunta según corresponda." },
                            escala = listaEscala.ifEmpty { listOf("No", "Sí") },
                            preguntas = listaPreguntas,
                            puntuable = puntuable
                        )
                        if (!guardando) {
                            guardando = true
                            errorGuardado = null
                            scope.launch {
                                val operation = executeRepositoryOperation {
                                    if (id == 0) {
                                        instrumentRepository.crearInstrumento(nuevoInst, usuario.correo)
                                    } else {
                                        instrumentRepository.modificarInstrumento(nuevoInst, usuario.correo)
                                    }
                                }
                                guardando = false
                                when (operation) {
                                    is RepositoryOperationResult.Success -> onVolver()
                                    is RepositoryOperationResult.Failure -> errorGuardado = operation.message
                                }
                            }
                        }
                    }
                }
            )
            errorGuardado?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearAplicacionScreen(
    instrumentoInicial: Int,
    authRepository: AuthRepository,
    instrumentRepository: InstrumentRepository,
    evaluationRepository: EvaluationRepository,
    usuario: Usuario,
    onVolver: () -> Unit,
    onGenerarCodigo: (String) -> Unit
) {
    var estudianteSeleccionado by remember { mutableStateOf<Usuario?>(null) }
    var curso by rememberSaveable { mutableStateOf("") }
    var seleccionado by rememberSaveable { mutableIntStateOf(instrumentoInicial) }
    var expandido by remember { mutableStateOf(false) }
    var cursoExpandido by remember { mutableStateOf(false) }
    var selectorEstudianteExpandido by remember { mutableStateOf(false) }
    var intento by remember { mutableStateOf(false) }
    val cursos = LISTA_CURSOS

    val studentsLoad = rememberRepositoryLoad(Unit, emptyList<Usuario>()) {
        authRepository.obtenerEstudiantes()
    }
    val instrumentsLoad = rememberRepositoryLoad(Unit, emptyList<Instrumento>()) {
        instrumentRepository.obtenerInstrumentos().filter { it.estado == EstadoInstrumento.DISPONIBLE }
    }
    val estudiantes = studentsLoad.value
    val disponibles = instrumentsLoad.value
    val instrumentoSel = disponibles.firstOrNull { it.id == seleccionado }
    var creando by remember { mutableStateOf(false) }
    var errorCreacion by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val errCurso = if (intento && curso.isBlank()) "Selecciona un curso primero." else null
    val errEst = if (intento && estudianteSeleccionado == null) {
        if (curso.isBlank()) "Selecciona primero un curso." else "Selecciona un alumno del curso."
    } else null
    val errInst = if (intento && instrumentoSel == null) "Selecciona un instrumento." else null

    PantallaBase(titulo = "Nueva aplicación", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Aparecer(0) {
                Text(
                    "Selecciona el curso, el alumno correspondiente y el instrumento para generar el código.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            Aparecer(1) {
                ExposedDropdownMenuBox(
                    expanded = cursoExpandido,
                    onExpandedChange = { cursoExpandido = it }
                ) {
                    OutlinedTextField(
                        value = curso,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("1. Seleccionar curso del alumno") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = cursoExpandido)
                        },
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
                        cursos.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    if (curso != opcion) {
                                        curso = opcion
                                        estudianteSeleccionado = null
                                    }
                                    cursoExpandido = false
                                }
                            )
                        }
                    }
                }
            }
            Aparecer(2) {
                studentsLoad.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                val habilitadoEstudiante = curso.isNotBlank()
                val estudiantesFiltrados = if (habilitadoEstudiante) {
                    estudiantes.filter { estudiantePerteneceAlCurso(it, curso) }
                } else emptyList()

                ExposedDropdownMenuBox(
                    expanded = selectorEstudianteExpandido && habilitadoEstudiante,
                    onExpandedChange = {
                        if (habilitadoEstudiante) selectorEstudianteExpandido = it
                    }
                ) {
                    OutlinedTextField(
                        value = estudianteSeleccionado?.let { "${it.nombre} (${it.correo})" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        enabled = habilitadoEstudiante,
                        label = { Text("2. Seleccionar alumno") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = selectorEstudianteExpandido && habilitadoEstudiante)
                        },
                        isError = errEst != null,
                        supportingText = {
                            Text(
                                errEst ?: if (!habilitadoEstudiante) "Primero selecciona un curso arriba."
                                else if (estudiantesFiltrados.isEmpty()) "No hay alumnos registrados en $curso."
                                else "Alumnos registrados en $curso"
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    if (habilitadoEstudiante) {
                        ExposedDropdownMenu(
                            expanded = selectorEstudianteExpandido,
                            onDismissRequest = { selectorEstudianteExpandido = false }
                        ) {
                            estudiantesFiltrados.forEach { estudiante ->
                                DropdownMenuItem(
                                    text = { Text("${estudiante.nombre} (${estudiante.correo})") },
                                    onClick = {
                                        estudianteSeleccionado = estudiante
                                        selectorEstudianteExpandido = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Aparecer(3) {
                instrumentsLoad.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
                    OutlinedTextField(
                        value = instrumentoSel?.nombre ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("3. Seleccionar instrumento") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                        isError = errInst != null,
                        supportingText = if (errInst != null) {
                            { Text(errInst) }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                        disponibles.forEach { inst ->
                            DropdownMenuItem(
                                text = { Text(inst.nombre) },
                                onClick = {
                                    seleccionado = inst.id
                                    expandido = false
                                }
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(visible = instrumentoSel != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(instrumentoSel?.tipo ?: "", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${instrumentoSel?.rangoEdad ?: ""} · ${instrumentoSel?.tiempoMin ?: 0} min",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Aparecer(4) {
                BotonPrincipal(
                    texto = "Crear aplicación y generar código",
                    icono = Icons.Filled.Key,
                    cargando = creando,
                    onClick = {
                        intento = true
                        val cuentaEstudiante = estudianteSeleccionado
                        if (cuentaEstudiante != null && curso.isNotBlank() && instrumentoSel != null && !creando) {
                            creando = true
                            errorCreacion = null
                            scope.launch {
                                when (val operation = executeRepositoryOperation {
                                    evaluationRepository.crearAplicacion(
                                        estudiante = cuentaEstudiante,
                                        curso = curso,
                                        instrumentoId = instrumentoSel.id,
                                        correoPsicologo = usuario.correo
                                    )
                                }) {
                                    is RepositoryOperationResult.Success -> {
                                        creando = false
                                        val codigoGenerado = operation.value.second
                                        if (codigoGenerado.isNotBlank()) onGenerarCodigo(codigoGenerado)
                                        else errorCreacion = "La asignación se creó, pero no se recibió un código válido."
                                    }
                                    is RepositoryOperationResult.Failure -> {
                                        creando = false
                                        errorCreacion = operation.message
                                    }
                                }
                            }
                        }
                    }
                )
            }
            errorCreacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
fun CodigoTemporalScreen(
    codigo: String,
    onVolver: () -> Unit,
    onSupervisar: () -> Unit,
    onPanel: () -> Unit
) {
    val transicion = rememberInfiniteTransition(label = "pulso")
    val pulso by transicion.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulsoEscala"
    )

    PantallaBase(titulo = "Código temporal", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Aparecer(0) {
                Text(
                    "Entrega este código al estudiante. Solo le dará acceso al instrumento asignado, de forma temporal y supervisada.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
            Aparecer(1) {
                Box(
                    modifier = Modifier
                        .scale(pulso)
                        .clip(RoundedCornerShape(24.dp))
                        .background(GradientePrincipal)
                        .padding(horizontal = 36.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(codigo, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Aparecer(2) {
                Text(
                    "Código único activo · válido para una sola aplicación",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            Aparecer(3) {
                BotonPrincipal(texto = "Supervisar progreso", onClick = onSupervisar, icono = Icons.Filled.Visibility)
            }
            Aparecer(4) {
                OutlinedButton(
                    onClick = onPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Volver al panel") }
            }
        }
    }
}

private fun estudiantePerteneceAlCurso(estudiante: Usuario, cursoSeleccionado: String): Boolean {
    if (cursoSeleccionado.isBlank()) return false
    val nombreLower = estudiante.nombre.lowercase(java.util.Locale.ROOT)
    val cursoLower = cursoSeleccionado.lowercase(java.util.Locale.ROOT)

    if (nombreLower.contains(cursoLower)) return true

    val digitoSeleccionado = cursoSeleccionado.firstOrNull { it.isDigit() }
    val digitoEstudiante = estudiante.nombre.firstOrNull { it.isDigit() }

    if (digitoSeleccionado != null && digitoEstudiante != null) {
        return digitoSeleccionado == digitoEstudiante
    }

    return false
}