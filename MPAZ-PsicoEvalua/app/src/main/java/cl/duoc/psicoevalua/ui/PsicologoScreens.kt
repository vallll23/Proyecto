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
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import cl.duoc.psicoevalua.ui.theme.GradientePrincipal
import kotlinx.coroutines.launch

private val cursosBasicos = (1..8).map { "$it.º básico" }

@Composable
fun PsiHomeScreen(
    usuario: Usuario,
    repositorio: PsicoEvaluaRepository,
    onCatalogo: () -> Unit,
    onNueva: () -> Unit,
    onSupervisar: () -> Unit,
    onRevisar: () -> Unit,
    onHistorial: () -> Unit,
    onPrivacidad: () -> Unit,
    onPerfil: () -> Unit
) {
    val appsLoad = rememberRepositoryLoad(usuario.id) { repositorio.obtenerAplicaciones() }
    val apps = appsLoad.value.orEmpty()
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

            Aparecer(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TarjetaAccion(Icons.Filled.Category, "Catálogo", "Instrumentos y materiales disponibles", onCatalogo, Modifier.weight(1f))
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
    repositorio: PsicoEvaluaRepository,
    onVolver: () -> Unit,
    onAbrir: (Int) -> Unit,
    onNuevo: () -> Unit
) {
    val instrumentsLoad = rememberRepositoryLoad(Unit) { repositorio.obtenerInstrumentos() }
    val instrumentos = instrumentsLoad.value.orEmpty()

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
                    Text(
                        "Revisa la autorización y disponibilidad de cada material antes de asignarlo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                if (instrumentsLoad.error != null) {
                    item { Text(instrumentsLoad.error, color = MaterialTheme.colorScheme.error) }
                } else if (instrumentsLoad.loading) {
                    item { androidx.compose.material3.CircularProgressIndicator() }
                }
                itemsIndexed(instrumentos) { i, inst ->
                    Aparecer(i) {
                        Card(
                            onClick = { onAbrir(inst.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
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
    repositorio: PsicoEvaluaRepository,
    onVolver: () -> Unit,
    onCrear: (Int) -> Unit,
    onEditar: (Int) -> Unit
) {
    val instrumentLoad = rememberRepositoryLoad(id) { repositorio.obtenerInstrumento(id) }
    val inst = instrumentLoad.value
    var verPreguntas by remember { mutableStateOf(false) }

    if (instrumentLoad.loading) {
        PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator()
            }
        }
        return
    }
    if (inst == null) {
        PantallaBase(titulo = "Detalle del instrumento", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text(instrumentLoad.error ?: "Instrumento no encontrado.")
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
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        InfoFila("Tipo", inst.tipo)
                        InfoFila("Rango de edad", inst.rangoEdad)
                        InfoFila("Tiempo estimado", "${inst.tiempoMin} min")
                        InfoFila("Preguntas", if (inst.preguntas.isEmpty()) "—" else "${inst.preguntas.size}")
                        InfoFila("Puntaje", if (inst.puntuable) "Sí" else "No aplica")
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
    repositorio: PsicoEvaluaRepository,
    usuario: Usuario,
    onVolver: () -> Unit
) {
    val existingLoad = rememberRepositoryLoad(id) {
        if (id != 0) repositorio.obtenerInstrumento(id) else null
    }
    val existente = existingLoad.value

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

    LaunchedEffect(existente) {
        if (existente != null) {
            nombre = existente.nombre
            tipo = existente.tipo
            descripcion = existente.descripcion
            rangoEdad = existente.rangoEdad
            tiempoMin = existente.tiempoMin.toString()
            instrucciones = existente.instrucciones
            escalaTexto = existente.escala.joinToString(", ")
            preguntasTexto = existente.preguntas.joinToString("\n")
            estadoSel = existente.estado
            puntuable = existente.puntuable
        }
    }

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
            if (existingLoad.error != null) {
                Text(existingLoad.error, color = MaterialTheme.colorScheme.error)
            }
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
                        guardando = true
                        errorGuardado = null
                        scope.launch {
                            try {
                                repositorio.guardarInstrumento(nuevoInst, usuario.correo)
                                onVolver()
                            } catch (exception: Exception) {
                                errorGuardado = exception.message ?: "No se pudo guardar el material."
                            } finally {
                                guardando = false
                            }
                        }
                    }
                },
                cargando = guardando,
                enabled = !guardando && !existingLoad.loading && existingLoad.error == null
            )
            if (errorGuardado != null) {
                Text(errorGuardado ?: "", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearAplicacionScreen(
    instrumentoInicial: Int,
    repositorio: PsicoEvaluaRepository,
    usuario: Usuario,
    onVolver: () -> Unit,
    onGenerarCodigo: (String) -> Unit
) {
    var estudianteId by rememberSaveable { mutableStateOf(0L) }
    var curso by rememberSaveable { mutableStateOf("") }
    var seleccionado by rememberSaveable { mutableIntStateOf(instrumentoInicial) }
    var expandido by remember { mutableStateOf(false) }
    var cursoExpandido by remember { mutableStateOf(false) }
    var intento by remember { mutableStateOf(false) }
    var creando by remember { mutableStateOf(false) }
    var errorCreacion by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val studentsLoad = rememberRepositoryLoad(Unit) { repositorio.obtenerEstudiantes() }
    val estudiantes = studentsLoad.value.orEmpty()
    val estudianteSel = estudiantes.firstOrNull { it.id == estudianteId }
    val materialsLoad = rememberRepositoryLoad(Unit) {
        repositorio.obtenerInstrumentos().filter { it.estado == EstadoInstrumento.DISPONIBLE }
    }
    val disponibles = materialsLoad.value.orEmpty()
    val instrumentoSel = disponibles.firstOrNull { it.id == seleccionado }

    val errEst = if (intento && estudianteSel == null) {
        if (estudiantes.isEmpty()) "No hay cuentas de estudiante disponibles."
        else "Selecciona la cuenta del estudiante."
    } else null
    val errCurso = if (intento && curso.isBlank()) "Ingresa un curso." else null
    val errInst = if (intento && instrumentoSel == null) "Selecciona un instrumento." else null

    PantallaBase(titulo = "Nueva aplicación", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (studentsLoad.error != null || materialsLoad.error != null) {
                Text(
                    studentsLoad.error ?: materialsLoad.error.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
            }
            Aparecer(0) {
                Text(
                    "Selecciona la cuenta institucional del estudiante y registra su curso. No ingreses su RUT.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            Aparecer(1) {
                var expandidoEstudiante by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandidoEstudiante,
                    onExpandedChange = { expandidoEstudiante = it }
                ) {
                    OutlinedTextField(
                        value = estudianteSel?.let { "${it.nombre} · ${it.correo}" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cuenta del estudiante") },
                        isError = errEst != null,
                        supportingText = if (errEst != null) ({ Text(errEst) }) else null,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoEstudiante) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandidoEstudiante,
                        onDismissRequest = { expandidoEstudiante = false }
                    ) {
                        estudiantes.forEach { estudiante ->
                            DropdownMenuItem(
                                text = { Text("${estudiante.nombre} · ${estudiante.correo}") },
                                onClick = {
                                    estudianteId = estudiante.id
                                    expandidoEstudiante = false
                                }
                            )
                        }
                    }
                }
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
                        isError = errCurso != null,
                        supportingText = if (errCurso != null) ({ Text(errCurso) }) else null,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = cursoExpandido)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = cursoExpandido,
                        onDismissRequest = { cursoExpandido = false }
                    ) {
                        cursosBasicos.forEach { cursoDisponible ->
                            DropdownMenuItem(
                                text = { Text(cursoDisponible) },
                                onClick = {
                                    curso = cursoDisponible
                                    cursoExpandido = false
                                }
                            )
                        }
                    }
                }
            }
            Aparecer(3) {
                ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
                    OutlinedTextField(
                        value = instrumentoSel?.nombre ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Instrumento") },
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
                    enabled = !creando && !studentsLoad.loading && !materialsLoad.loading,
                    onClick = {
                        intento = true
                        if (estudianteSel != null && curso.isNotBlank() && instrumentoSel != null) {
                            creando = true
                            errorCreacion = null
                            scope.launch {
                                try {
                                    val (_, codigoGenerado) = repositorio.crearAplicacion(
                                        estudianteId = estudianteSel.id,
                                        estudiante = estudianteSel.nombre,
                                        curso = curso,
                                        instrumentoId = instrumentoSel.id,
                                        correoPsicologo = usuario.correo
                                    )
                                    onGenerarCodigo(codigoGenerado)
                                } catch (exception: Exception) {
                                    errorCreacion = exception.message ?: "No se pudo crear la asignación."
                                } finally {
                                    creando = false
                                }
                            }
                        }
                    }
                )
            }
            if (errorCreacion != null) {
                Text(errorCreacion ?: "", color = MaterialTheme.colorScheme.error)
            }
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