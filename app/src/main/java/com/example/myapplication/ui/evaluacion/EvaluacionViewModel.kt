package com.example.myapplication.ui.evaluacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.CasoAplicado
import com.example.myapplication.data.EvaluacionRepository
import com.example.myapplication.data.IntentoEvaluacion
import com.example.myapplication.data.Pregunta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

enum class ModoEvaluacion { MENU, AUTOEVALUACION, TRIVIA, CASO }

data class EstadisticasEvaluacion(
    val totalTests: Int = 0,
    val totalCorrectas: Int = 0,
    val totalIncorrectas: Int = 0,
    val pendientesSincronizar: Int = 0
) {
    val porcentajeAcierto: Int
        get() = if (totalCorrectas + totalIncorrectas == 0) 0
        else (totalCorrectas * 100) / (totalCorrectas + totalIncorrectas)
}
data class EvaluacionUiState(
    val modo: ModoEvaluacion = ModoEvaluacion.MENU,
    val unidadActual: String = "",
    val preguntas: List<Pregunta> = emptyList(),
    val indiceActual: Int = 0,
    val opcionSeleccionada: Int? = null,
    val puntaje: Int = 0,
    val finalizado: Boolean = false,
    val casoActual: CasoAplicado? = null,
    val opcionCasoSeleccionada: Int? = null
) {
    val preguntaActual: Pregunta?
        get() = preguntas.getOrNull(indiceActual)

    val respondioPreguntaActual: Boolean
        get() = opcionSeleccionada != null
}

class EvaluacionViewModel(
    private val repository: EvaluacionRepository,
    private val usuarioId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(EvaluacionUiState())
    val uiState: StateFlow<EvaluacionUiState> = _uiState.asStateFlow()

    val unidades: StateFlow<List<String>> = repository.unidades.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val casos: StateFlow<List<CasoAplicado>> = repository.casos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val historial: StateFlow<List<IntentoEvaluacion>> = repository.obtenerHistorial(usuarioId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val estadisticas: StateFlow<EstadisticasEvaluacion> = historial
        .map { lista ->
            val correctas = lista.sumOf { it.puntajeObtenido }
            val totalPreguntas = lista.sumOf { it.puntajeTotal }
            EstadisticasEvaluacion(
                totalTests = lista.size,
                totalCorrectas = correctas,
                totalIncorrectas = (totalPreguntas - correctas).coerceAtLeast(0),
                pendientesSincronizar = lista.count { !it.sincronizado }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EstadisticasEvaluacion()
        )

    suspend fun sincronizarPendientes(): Int {
        return repository.sincronizarPendientes()
    }

    init {
        viewModelScope.launch {
            repository.inicializarDatosOfflineSiEsNecesario()
        }
    }

    fun iniciarAutoevaluacion(unidad: String) {
        viewModelScope.launch {
            val lista = repository.obtenerPreguntasPorUnidad(unidad)
            _uiState.value = EvaluacionUiState(
                modo = ModoEvaluacion.AUTOEVALUACION,
                unidadActual = unidad,
                preguntas = lista
            )
        }
    }

    fun iniciarTrivia(limite: Int = 5) {
        viewModelScope.launch {
            val lista = repository.obtenerTrivia(limite)
            _uiState.value = EvaluacionUiState(
                modo = ModoEvaluacion.TRIVIA,
                unidadActual = "Trivia Rápida",
                preguntas = lista
            )
        }
    }

    fun responderPregunta(indiceOpcion: Int) {
        val state = _uiState.value
        val pregunta = state.preguntaActual ?: return
        if (state.respondioPreguntaActual) return // Bloquea cambios tras ver la retroalimentación

        val esCorrecta = indiceOpcion == pregunta.respuestaCorrecta
        _uiState.update {
            it.copy(
                opcionSeleccionada = indiceOpcion,
                puntaje = if (esCorrecta) it.puntaje + 1 else it.puntaje
            )
        }
    }

    fun siguientePregunta() {
        val state = _uiState.value
        val siguienteIndice = state.indiceActual + 1

        if (siguienteIndice < state.preguntas.size) {
            _uiState.update {
                it.copy(
                    indiceActual = siguienteIndice,
                    opcionSeleccionada = null
                )
            }
        } else {
            _uiState.update { it.copy(finalizado = true) }
            guardarIntento(
                tipo = if (state.modo == ModoEvaluacion.TRIVIA) "TRIVIA" else "AUTOEVALUACION",
                unidad = state.unidadActual,
                puntajeObtenido = state.puntaje,
                puntajeTotal = state.preguntas.size
            )
        }
    }

    fun abrirCaso(caso: CasoAplicado) {
        _uiState.value = EvaluacionUiState(
            modo = ModoEvaluacion.CASO,
            unidadActual = caso.unidad,
            casoActual = caso
        )
    }

    fun responderCaso(indiceOpcion: Int) {
        val state = _uiState.value
        val caso = state.casoActual ?: return
        if (state.opcionCasoSeleccionada != null) return

        val acierto = if (indiceOpcion == caso.respuestaCorrecta) 1 else 0
        _uiState.update { it.copy(opcionCasoSeleccionada = indiceOpcion) }
        guardarIntento(
            tipo = "CASO",
            unidad = caso.unidad,
            puntajeObtenido = acierto,
            puntajeTotal = 1
        )
    }

    fun volverAlMenu() {
        _uiState.value = EvaluacionUiState(modo = ModoEvaluacion.MENU)
    }

    private fun guardarIntento(
        tipo: String,
        unidad: String,
        puntajeObtenido: Int,
        puntajeTotal: Int
    ) {
        viewModelScope.launch {
            repository.registrarIntento(
                IntentoEvaluacion(
                    usuarioId = usuarioId,
                    tipo = tipo,
                    unidad = unidad,
                    puntajeObtenido = puntajeObtenido,
                    puntajeTotal = puntajeTotal,
                    sincronizado = false
                )
            )
        }
    }
}

class EvaluacionViewModelFactory(
    private val repository: EvaluacionRepository,
    private val usuarioId: Int
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EvaluacionViewModel::class.java)) {
            return EvaluacionViewModel(repository, usuarioId) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}