package cl.duoc.psicoevalua.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.psicoevalua.domain.model.Aplicacion
import cl.duoc.psicoevalua.domain.model.EstadoAplicacion
import cl.duoc.psicoevalua.domain.model.Usuario
import cl.duoc.psicoevalua.domain.repository.PsicoEvaluaRepository
import cl.duoc.psicoevalua.domain.usecase.calcularPuntajeEvaluacion
import cl.duoc.psicoevalua.domain.usecase.puntajeMaximoEvaluacion
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarjetaAplicacion(
    app: Aplicacion,
    repositorio: PsicoEvaluaRepository,
    mostrarProgreso: Boolean,
    onClick: () -> Unit
) {
    val instrumentLoad = rememberRepositoryLoad(app.instrumentoId) {
        app.instrumentoSnapshot ?: repositorio.obtenerInstrumento(app.instrumentoId)
    }
    val inst = instrumentLoad.value
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${app.estudiante} · ${app.curso}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Spacer(Modifier.size(8.dp))
                ChipEstado(app.estado.etiqueta, colorEstado(app.estado))
            }
            Text(
                inst?.nombre ?: instrumentLoad.error ?: "Cargando instrumento…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (mostrarProgreso) {
                ProgresoAnimado(app.progreso)
                Text(
                    "${(app.progreso * 100).toInt()}% completado",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            Text(
                "Inicio: ${app.inicio}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
fun AplicacionesScreen(
    modo: String,
    repositorio: PsicoEvaluaRepository,
    onVolver: () -> Unit,
    onAbrir: (Int) -> Unit
) {
    val supervisar = modo == "supervisar"
    val listLoad = rememberRepositoryLoad(modo) {
        repositorio.obtenerAplicaciones().filter {
            if (supervisar) {
                it.estado == EstadoAplicacion.PENDIENTE || it.estado == EstadoAplicacion.EN_DESARROLLO
            } else {
                it.estado == EstadoAplicacion.FINALIZADA || it.estado == EstadoAplicacion.REVISADA
            }
        }
    }
    val lista = listLoad.value.orEmpty()

    PantallaBase(
        titulo = if (supervisar) "Supervisar progreso" else "Revisar respuestas",
        onVolver = onVolver
    ) { pad ->
        if (listLoad.loading) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator()
            }
        } else if (listLoad.error != null) {
            Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(listLoad.error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        } else if (lista.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("No hay aplicaciones en esta categoría.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        if (supervisar) "Aplicaciones que aún están en curso dentro de la escuela."
                        else "Aplicaciones terminadas. Solo tú puedes ver estas respuestas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                itemsIndexed(lista) { i, app ->
                    Aparecer(i) {
                        TarjetaAplicacion(app, repositorio = repositorio, mostrarProgreso = supervisar, onClick = { onAbrir(app.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun DetalleAplicacionScreen(
    id: Int,
    repositorio: PsicoEvaluaRepository,
    usuario: Usuario,
    onVolver: () -> Unit
) {
    val appLoad = rememberRepositoryLoad(id) { repositorio.obtenerAplicacion(id) }
    var app by remember(id) { mutableStateOf<Aplicacion?>(null) }
    LaunchedEffect(appLoad.value) {
        if (appLoad.value != null) app = appLoad.value
    }
    val actual = app

    if (actual == null) {
        PantallaBase(titulo = "Aplicación #$id", onVolver = onVolver) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                if (appLoad.loading) androidx.compose.material3.CircularProgressIndicator()
                else Text(appLoad.error ?: "Aplicación no encontrada.")
            }
        }
        return
    }

    val instrumentLoad = rememberRepositoryLoad(actual.instrumentoId) {
        actual.instrumentoSnapshot ?: repositorio.obtenerInstrumento(actual.instrumentoId)
    }
    val inst = instrumentLoad.value
    val terminada = actual.estado == EstadoAplicacion.FINALIZADA || actual.estado == EstadoAplicacion.REVISADA
    val puntaje = remember(actual, inst) {
        inst?.let { calcularPuntajeEvaluacion(actual, it) }
    }

    var observacion by rememberSaveable { mutableStateOf(actual.observacion) }
    var mensajeGuardado by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var errorGuardado by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    PantallaBase(titulo = "Aplicación #${actual.id}", onVolver = onVolver) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Aparecer(0) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Datos de la aplicación", fontWeight = FontWeight.Bold)
                            ChipEstado(actual.estado.etiqueta, colorEstado(actual.estado))
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoFila("Estudiante", actual.estudiante)
                        InfoFila("Curso", actual.curso)
                        InfoFila("Instrumento", inst?.nombre ?: "—")
                        InfoFila("Inicio", actual.inicio)
                        InfoFila("Finalización", actual.fin ?: "—")
                        InfoFila("Responsable", usuario.correo)
                    }
                }
            }

            Aparecer(1) { SeccionTitulo("Respuestas") }

            if (terminada && inst != null) {
                inst.preguntas.forEachIndexed { i, pregunta ->
                    Aparecer(2 + i) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${i + 1}. $pregunta", style = MaterialTheme.typography.bodyMedium)
                                val r = actual.respuestas.getOrNull(i)
                                val textoRespuesta = r?.let { inst.escala.getOrNull(it) } ?: "—"
                                Text(
                                    "Respuesta: $textoRespuesta",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            } else {
                Aparecer(2) {
                    Text(
                        "Las respuestas estarán disponibles cuando el estudiante finalice la aplicación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            if (terminada && inst != null) {
                Aparecer(10) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeccionTitulo("Puntaje de prueba")
                        if (puntaje != null) {
                            PuntajeAnimado(puntaje, puntajeMaximoEvaluacion(inst))
                        } else {
                            Text(
                                "Este instrumento no contempla cálculo de puntaje.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Aparecer(11) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SeccionTitulo("Observación profesional")
                        CampoTexto(
                            valor = observacion,
                            alCambiar = {
                                observacion = it
                                mensajeGuardado = null
                            },
                            etiqueta = "Observación",
                            lineasMin = 3
                        )
                        if (mensajeGuardado != null) {
                            Text(
                                mensajeGuardado!!,
                                color = Color(0xFF2E9E6B),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        BotonPrincipal(
                            texto = "Guardar observación",
                            icono = Icons.Filled.Edit,
                            onClick = {
                                guardando = true
                                errorGuardado = null
                                scope.launch {
                                    try {
                                        repositorio.guardarObservacion(id, observacion, marcarRevisada = false, usuario.correo)
                                        app = repositorio.obtenerAplicacion(id)
                                        mensajeGuardado = "Observación guardada en la base de datos."
                                    } catch (exception: Exception) {
                                        errorGuardado = exception.message ?: "No se pudo guardar la observación."
                                    } finally {
                                        guardando = false
                                    }
                                }
                            },
                            cargando = guardando
                        )
                        if (actual.estado == EstadoAplicacion.FINALIZADA) {
                            OutlinedButton(
                                onClick = {
                                    guardando = true
                                    errorGuardado = null
                                    scope.launch {
                                        try {
                                            repositorio.guardarObservacion(id, observacion, marcarRevisada = true, usuario.correo)
                                            app = repositorio.obtenerAplicacion(id)
                                            mensajeGuardado = "Aplicación marcada como revisada."
                                        } catch (exception: Exception) {
                                            errorGuardado = exception.message ?: "No se pudo marcar como revisada."
                                        } finally {
                                            guardando = false
                                        }
                                    }
                                },
                                enabled = !guardando,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Marcar como revisada")
                            }
                        }
                        if (errorGuardado != null) {
                            Text(errorGuardado ?: "", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PuntajeAnimado(puntaje: Int, maximo: Int) {
    var objetivo by remember { mutableIntStateOf(0) }
    LaunchedEffect(puntaje) { objetivo = puntaje }
    val mostrado by animateIntAsState(targetValue = objetivo, animationSpec = tween(1200), label = "puntaje")
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$mostrado / $maximo", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(
                "Puntaje de prueba calculado automáticamente. No es una interpretación ni un diagnóstico: la interpretación es exclusiva del psicólogo.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HistorialScreen(
    repositorio: PsicoEvaluaRepository,
    onVolver: () -> Unit,
    onAbrir: (Int) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val historyLoad = rememberRepositoryLoad(Unit) {
        repositorio.obtenerAplicaciones() to repositorio.obtenerTrazabilidad()
    }
    val aplicaciones = historyLoad.value?.first.orEmpty()
    val trazabilidad = historyLoad.value?.second.orEmpty()

    PantallaBase(titulo = "Historial", onVolver = onVolver) { pad ->
        if (historyLoad.loading) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator()
            }
        } else if (historyLoad.error != null) {
            Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(historyLoad.error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        } else Column(Modifier.padding(pad)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = Color.White,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Aplicaciones") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Trazabilidad") })
            }
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "historialTab"
            ) { actual ->
                if (actual == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(aplicaciones) { i, app ->
                            Aparecer(i) {
                                TarjetaAplicacion(app, repositorio = repositorio, mostrarProgreso = false, onClick = { onAbrir(app.id) })
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text(
                                "Registro de fecha, hora, usuario responsable y acción realizada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        itemsIndexed(trazabilidad) { i, reg ->
                            Aparecer(i) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(12.dp)
                                            .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                    )
                                    Spacer(Modifier.size(12.dp))
                                    Column {
                                        Text(reg.accion, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${reg.fechaHora} · ${reg.usuario}",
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
    }
}