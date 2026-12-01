package com.example.myapplication.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.evaluacion.EstadisticasEvaluacion

private enum class DestinoModulo { DOCUMENTOS, EVALUACION, NINGUNO }

private data class Modulo(
    val titulo: String,
    val descripcion: String,
    val disponible: Boolean,
    val destino: DestinoModulo
)

private val modulos = listOf(
    Modulo(
        titulo = "Mis documentos",
        descripcion = "Sube y consulta tus apuntes en PDF o Word, incluso sin internet.",
        disponible = true,
        destino = DestinoModulo.DOCUMENTOS
    ),
    Modulo(
        titulo = "Trivias y autoevaluación",
        descripcion = "Preguntas por unidad y rondas rápidas con retroalimentación inmediata.",
        disponible = true,
        destino = DestinoModulo.EVALUACION
    ),
    Modulo(
        titulo = "Análisis de casos",
        descripcion = "Situaciones operativas simuladas con alternativas de actuación.",
        disponible = true,
        destino = DestinoModulo.EVALUACION
    ),
    Modulo(
        titulo = "Rúbricas",
        descripcion = "Consulta de rúbricas de evaluación.",
        disponible = false,
        destino = DestinoModulo.NINGUNO
    )
)

@Composable
fun InicioScreen(
    nombre: String,
    totalDocumentos: Int,
    estadisticas: EstadisticasEvaluacion,
    onIrADocumentos: () -> Unit,
    onIrAEvaluacion: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Tarjeta de bienvenida y contador de documentos
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "Hola, ${nombre.substringBefore(' ')}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Bienvenido/a a tu espacio de estudio y repaso.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(
                        targetState = totalDocumentos,
                        transitionSpec = {
                            (slideInVertically { it } + fadeIn()) togetherWith
                                    (slideOutVertically { -it } + fadeOut())
                        },
                        label = "contadorDocs"
                    ) { total ->
                        Text(
                            "$total",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        if (totalDocumentos == 1) "  documento guardado" else "  documentos guardados",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Tarjeta de progreso en prácticas y acceso directo
        ElevatedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Progreso en Prácticas y Tests",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${estadisticas.totalTests}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Tests hechos", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${estadisticas.totalCorrectas}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                        Text("Correctas", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${estadisticas.totalIncorrectas}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828)
                        )
                        Text("Erróneas", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Text(
                    text = if (estadisticas.pendientesSincronizar == 0)
                        "Efectividad: ${estadisticas.porcentajeAcierto}% • Todo sincronizado"
                    else
                        "Efectividad: ${estadisticas.porcentajeAcierto}% • ${estadisticas.pendientesSincronizar} pendiente(s) de subir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onIrAEvaluacion,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ir a Prácticas y Evaluaciones")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Módulos", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))

        modulos.forEachIndexed { indice, modulo ->
            val accion = when (modulo.destino) {
                DestinoModulo.DOCUMENTOS -> onIrADocumentos
                DestinoModulo.EVALUACION -> onIrAEvaluacion
                DestinoModulo.NINGUNO -> ({})
            }

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400, delayMillis = indice * 120)) +
                        slideInVertically(tween(400, delayMillis = indice * 120)) { it / 3 }
            ) {
                ModuloCard(
                    modulo = modulo,
                    onClick = accion,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ModuloCard(modulo: Modulo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ElevatedCard(
        onClick = onClick,
        enabled = modulo.disponible,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(modulo.titulo, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    modulo.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!modulo.disponible) {
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = { Text("Próximamente") },
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}