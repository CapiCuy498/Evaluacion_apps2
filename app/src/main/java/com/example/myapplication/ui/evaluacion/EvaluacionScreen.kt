package com.example.myapplication.ui.evaluacion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.CasoAplicado
import com.example.myapplication.data.IntentoEvaluacion
import com.example.myapplication.data.Pregunta

@Composable
fun EvaluacionScreen(
    viewModel: EvaluacionViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val unidades by viewModel.unidades.collectAsState()
    val casos by viewModel.casos.collectAsState()
    val historial by viewModel.historial.collectAsState()

    Surface(modifier = modifier.fillMaxSize()) {
        when (uiState.modo) {
            ModoEvaluacion.MENU -> MenuEvaluacionView(
                unidades = unidades,
                casos = casos,
                historial = historial,
                onIniciarTrivia = { viewModel.iniciarTrivia() },
                onIniciarUnidad = { viewModel.iniciarAutoevaluacion(it) },
                onAbrirCaso = { viewModel.abrirCaso(it) }
            )

            ModoEvaluacion.AUTOEVALUACION, ModoEvaluacion.TRIVIA -> {
                if (uiState.finalizado) {
                    ResultadoFinalView(
                        titulo = uiState.unidadActual,
                        puntaje = uiState.puntaje,
                        total = uiState.preguntas.size,
                        onVolver = { viewModel.volverAlMenu() }
                    )
                } else {
                    uiState.preguntaActual?.let { pregunta ->
                        PreguntaView(
                            titulo = uiState.unidadActual,
                            pregunta = pregunta,
                            numeroActual = uiState.indiceActual + 1,
                            totalPreguntas = uiState.preguntas.size,
                            opcionSeleccionada = uiState.opcionSeleccionada,
                            onSeleccionarOpcion = { viewModel.responderPregunta(it) },
                            onSiguiente = { viewModel.siguientePregunta() },
                            onSalir = { viewModel.volverAlMenu() }
                        )
                    }
                }
            }

            ModoEvaluacion.CASO -> {
                uiState.casoActual?.let { caso ->
                    CasoAplicadoView(
                        caso = caso,
                        opcionSeleccionada = uiState.opcionCasoSeleccionada,
                        onSeleccionarOpcion = { viewModel.responderCaso(it) },
                        onVolver = { viewModel.volverAlMenu() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuEvaluacionView(
    unidades: List<String>,
    casos: List<CasoAplicado>,
    historial: List<IntentoEvaluacion>,
    onIniciarTrivia: () -> Unit,
    onIniciarUnidad: (String) -> Unit,
    onAbrirCaso: (CasoAplicado) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Estudio y Práctica Offline",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onIniciarTrivia,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Iniciar Trivia Rápida (5 preguntas)")
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Autoevaluación por Unidad",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(unidades) { unidad ->
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onIniciarUnidad(unidad) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = unidad, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Práctica con retroalimentación inmediata",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Situaciones Aplicadas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(casos) { caso ->
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAbrirCaso(caso) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = caso.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = caso.unidad,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (historial.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Últimos Intentos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(historial.take(5)) { intento ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = intento.unidad, fontWeight = FontWeight.Medium)
                            Text(
                                text = intento.tipo,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "${intento.puntajeObtenido} / ${intento.puntajeTotal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreguntaView(
    titulo: String,
    pregunta: Pregunta,
    numeroActual: Int,
    totalPreguntas: Int,
    opcionSeleccionada: Int?,
    onSeleccionarOpcion: (Int) -> Unit,
    onSiguiente: () -> Unit,
    onSalir: () -> Unit
) {
    val opciones = listOf(pregunta.opcionA, pregunta.opcionB, pregunta.opcionC, pregunta.opcionD)
    val respondida = opcionSeleccionada != null
    val esCorrecta = opcionSeleccionada == pregunta.respuestaCorrecta

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = onSalir) { Text("Salir") }
        }

        LinearProgressIndicator(
            progress = { numeroActual.toFloat() / totalPreguntas.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Pregunta $numeroActual de $totalPreguntas",
            style = MaterialTheme.typography.labelMedium
        )

        Text(
            text = pregunta.enunciado,
            style = MaterialTheme.typography.titleMedium
        )

        opciones.forEachIndexed { index, texto ->
            val colorBorde = when {
                !respondida -> MaterialTheme.colorScheme.outline
                index == pregunta.respuestaCorrecta -> Color(0xFF2E7D32)
                index == opcionSeleccionada -> Color(0xFFC62828)
                else -> MaterialTheme.colorScheme.outlineVariant
            }

            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !respondida) { onSeleccionarOpcion(index) },
                border = BorderStroke(2.dp, colorBorde)
            ) {
                Text(
                    text = texto,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        if (respondida) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (esCorrecta) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (esCorrecta) "Respuesta correcta" else "Respuesta incorrecta",
                        fontWeight = FontWeight.Bold,
                        color = if (esCorrecta) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = pregunta.retroalimentacion, color = Color.Black)
                }
            }

            Button(
                onClick = onSiguiente,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (numeroActual == totalPreguntas) "Ver Resultado" else "Siguiente")
            }
        }
    }
}

@Composable
private fun CasoAplicadoView(
    caso: CasoAplicado,
    opcionSeleccionada: Int?,
    onSeleccionarOpcion: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val opciones = listOf(caso.opcionA, caso.opcionB, caso.opcionC)
    val respondido = opcionSeleccionada != null
    val esCorrecta = opcionSeleccionada == caso.respuestaCorrecta

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = caso.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onVolver) { Text("Volver") }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(text = caso.escenario, modifier = Modifier.padding(14.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = caso.preguntaDecision, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        items(opciones.indices.toList()) { index ->
            val colorBorde = when {
                !respondido -> MaterialTheme.colorScheme.outline
                index == caso.respuestaCorrecta -> Color(0xFF2E7D32)
                index == opcionSeleccionada -> Color(0xFFC62828)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !respondido) { onSeleccionarOpcion(index) },
                border = BorderStroke(2.dp, colorBorde)
            ) {
                Text(text = opciones[index], modifier = Modifier.padding(14.dp))
            }
        }

        if (respondido) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (esCorrecta) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (esCorrecta) "Criterio procedimental correcto" else "Revisar procedimiento",
                            fontWeight = FontWeight.Bold,
                            color = if (esCorrecta) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = caso.fundamentoTecnico, color = Color.Black)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al menú de estudio")
                }
            }
        }
    }
}

@Composable
private fun ResultadoFinalView(
    titulo: String,
    puntaje: Int,
    total: Int,
    onVolver: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Evaluación completada", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "$puntaje / $total",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al menú")
        }
    }
}