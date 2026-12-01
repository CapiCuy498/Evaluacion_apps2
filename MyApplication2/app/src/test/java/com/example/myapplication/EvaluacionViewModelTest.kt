package com.example.myapplication

import com.example.myapplication.data.CasoAplicado
import com.example.myapplication.data.EvaluacionDao
import com.example.myapplication.data.EvaluacionRepository
import com.example.myapplication.data.IntentoEvaluacion
import com.example.myapplication.data.Pregunta
import com.example.myapplication.ui.evaluacion.EvaluacionViewModel
import com.example.myapplication.ui.evaluacion.ModoEvaluacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EvaluacionViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDao: FakeEvaluacionDao
    private lateinit var repository: EvaluacionRepository
    private lateinit var viewModel: EvaluacionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeEvaluacionDao()
        repository = EvaluacionRepository(fakeDao)
        viewModel = EvaluacionViewModel(repository = repository, usuarioId = 7)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun inicializacionPrecargaPreguntasYCasosOffline() = runTest {
        assertTrue(fakeDao.contarPreguntas() > 0)
        assertTrue(fakeDao.contarCasos() > 0)
    }

    @Test
    fun autoevaluacionCalculaPuntajeYGuardaIntentoAlFinalizar() = runTest {
        viewModel.iniciarAutoevaluacion("Derechos Humanos")

        val estadoInicial = viewModel.uiState.value
        assertEquals(ModoEvaluacion.AUTOEVALUACION, estadoInicial.modo)
        assertEquals(2, estadoInicial.preguntas.size)

        // Primera pregunta: responder correctamente (índice 1)
        val correcta1 = estadoInicial.preguntaActual!!.respuestaCorrecta
        viewModel.responderPregunta(correcta1)
        assertTrue(viewModel.uiState.value.respondioPreguntaActual)
        assertEquals(1, viewModel.uiState.value.puntaje)

        // Intentar cambiar respuesta después de ver retroalimentación no debe alterar el puntaje
        val incorrecta1 = (correcta1 + 1) % 4
        viewModel.responderPregunta(incorrecta1)
        assertEquals(correcta1, viewModel.uiState.value.opcionSeleccionada)
        assertEquals(1, viewModel.uiState.value.puntaje)

        // Avanzar a la segunda pregunta y responder incorrectamente
        viewModel.siguientePregunta()
        val correcta2 = viewModel.uiState.value.preguntaActual!!.respuestaCorrecta
        viewModel.responderPregunta((correcta2 + 1) % 4)
        assertEquals(1, viewModel.uiState.value.puntaje)

        // Finalizar cuestionario y verificar persistencia offline
        viewModel.siguientePregunta()
        assertTrue(viewModel.uiState.value.finalizado)

        val historial = fakeDao.obtenerHistorial(7).first()
        assertEquals(1, historial.size)
        assertEquals("AUTOEVALUACION", historial[0].tipo)
        assertEquals("Derechos Humanos", historial[0].unidad)
        assertEquals(1, historial[0].puntajeObtenido)
        assertEquals(2, historial[0].puntajeTotal)
        assertFalse(historial[0].sincronizado)
    }

    @Test
    fun triviaRapidaCargaLimiteYRegistraResultado() = runTest {
        viewModel.iniciarTrivia(limite = 2)

        assertEquals(ModoEvaluacion.TRIVIA, viewModel.uiState.value.modo)
        assertEquals(2, viewModel.uiState.value.preguntas.size)

        // Responder ambas preguntas correctamente
        repeat(2) {
            val correcta = viewModel.uiState.value.preguntaActual!!.respuestaCorrecta
            viewModel.responderPregunta(correcta)
            viewModel.siguientePregunta()
        }

        val historial = fakeDao.obtenerHistorial(7).first()
        assertEquals(1, historial.size)
        assertEquals("TRIVIA", historial[0].tipo)
        assertEquals(2, historial[0].puntajeObtenido)
    }

    @Test
    fun casoAplicadoEvaluaDecisionYGuardaIntento() = runTest {
        val caso = fakeDao.obtenerTodosLosCasos().first().first()
        viewModel.abrirCaso(caso)

        assertEquals(ModoEvaluacion.CASO, viewModel.uiState.value.modo)
        assertNotNull(viewModel.uiState.value.casoActual)

        viewModel.responderCaso(caso.respuestaCorrecta)
        assertEquals(caso.respuestaCorrecta, viewModel.uiState.value.opcionCasoSeleccionada)

        val historial = fakeDao.obtenerHistorial(7).first()
        assertEquals(1, historial.size)
        assertEquals("CASO", historial[0].tipo)
        assertEquals(1, historial[0].puntajeObtenido)
        assertEquals(1, historial[0].puntajeTotal)
    }

    @Test
    fun volverAlMenuReiniciaEstado() = runTest {
        viewModel.iniciarTrivia(limite = 2)
        viewModel.volverAlMenu()

        assertEquals(ModoEvaluacion.MENU, viewModel.uiState.value.modo)
        assertTrue(viewModel.uiState.value.preguntas.isEmpty())
        assertNull(viewModel.uiState.value.casoActual)
    }
}

/**
 * Implementación en memoria de EvaluacionDao para pruebas unitarias rápidas sin Android/Room.
 */
private class FakeEvaluacionDao : EvaluacionDao {

    private val preguntas = MutableStateFlow<List<Pregunta>>(emptyList())
    private val casos = MutableStateFlow<List<CasoAplicado>>(emptyList())
    private val intentos = MutableStateFlow<List<IntentoEvaluacion>>(emptyList())

    override fun obtenerUnidades(): Flow<List<String>> =
        preguntas.map { lista -> lista.map { it.unidad }.distinct().sorted() }

    override suspend fun obtenerPreguntasPorUnidad(unidad: String): List<Pregunta> =
        preguntas.value.filter { it.unidad == unidad }

    override suspend fun obtenerTriviaAleatoria(limite: Int): List<Pregunta> =
        preguntas.value.filter { it.esTrivia }.take(limite)

    override suspend fun insertarPreguntas(preguntas: List<Pregunta>) {
        this.preguntas.value = this.preguntas.value + preguntas.mapIndexed { idx, p ->
            if (p.id == 0) p.copy(id = this.preguntas.value.size + idx + 1) else p
        }
    }

    override suspend fun contarPreguntas(): Int = preguntas.value.size

    override fun obtenerTodosLosCasos(): Flow<List<CasoAplicado>> = casos

    override suspend fun insertarCasos(casos: List<CasoAplicado>) {
        this.casos.value = this.casos.value + casos.mapIndexed { idx, c ->
            if (c.id == 0) c.copy(id = this.casos.value.size + idx + 1) else c
        }
    }

    override suspend fun contarCasos(): Int = casos.value.size

    override suspend fun registrarIntento(intento: IntentoEvaluacion) {
        val nuevo = if (intento.id == 0) intento.copy(id = intentos.value.size + 1) else intento
        intentos.value = listOf(nuevo) + intentos.value
    }

    override fun obtenerHistorial(usuarioId: Int): Flow<List<IntentoEvaluacion>> =
        intentos.map { lista -> lista.filter { it.usuarioId == usuarioId } }

    override suspend fun obtenerPendientesSincronizacion(): List<IntentoEvaluacion> =
        intentos.value.filter { !it.sincronizado }

    override suspend fun marcarComoSincronizado(id: Int) {
        intentos.value = intentos.value.map {
            if (it.id == id) it.copy(sincronizado = true) else it
        }
    }
}