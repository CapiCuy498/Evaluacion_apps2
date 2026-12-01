package com.example.myapplication.data

import kotlinx.coroutines.flow.Flow

class EvaluacionRepository(
    private val evaluacionDao: EvaluacionDao
) {
    val unidades: Flow<List<String>> = evaluacionDao.obtenerUnidades()
    val casos: Flow<List<CasoAplicado>> = evaluacionDao.obtenerTodosLosCasos()

    fun obtenerHistorial(usuarioId: Int): Flow<List<IntentoEvaluacion>> =
        evaluacionDao.obtenerHistorial(usuarioId)

    suspend fun obtenerPreguntasPorUnidad(unidad: String): List<Pregunta> =
        evaluacionDao.obtenerPreguntasPorUnidad(unidad)

    suspend fun obtenerTrivia(limite: Int = 5): List<Pregunta> =
        evaluacionDao.obtenerTriviaAleatoria(limite)

    suspend fun registrarIntento(intento: IntentoEvaluacion) {
        evaluacionDao.registrarIntento(intento)
    }

    /**
     * Precarga banco inicial de preguntas y casos para operar 100% offline.
     */
    suspend fun inicializarDatosOfflineSiEsNecesario() {
        if (evaluacionDao.contarPreguntas() == 0) {
            evaluacionDao.insertarPreguntas(preguntasIniciales())
        }
        if (evaluacionDao.contarCasos() == 0) {
            evaluacionDao.insertarCasos(casosIniciales())
        }
    }

    /**
     * Sube los intentos pendientes cuando hay conexión y los marca como sincronizados.
     * Retorna la cantidad de registros sincronizados.
     */
    suspend fun sincronizarPendientes(
        enviarAlServidor: suspend (IntentoEvaluacion) -> Boolean = { true }
    ): Int {
        val pendientes = evaluacionDao.obtenerPendientesSincronizacion()
        var subidos = 0
        for (intento in pendientes) {
            val exito = runCatching { enviarAlServidor(intento) }.getOrDefault(false)
            if (exito) {
                evaluacionDao.marcarComoSincronizado(intento.id)
                subidos++
            }
        }
        return subidos
    }

    private fun preguntasIniciales(): List<Pregunta> = listOf(
        Pregunta(
            unidad = "Derechos Humanos",
            enunciado = "¿Cuál es el principio que exige emplear el nivel de fuerza estrictamente necesario frente a la resistencia encontrada?",
            opcionA = "Principio de oportunidad",
            opcionB = "Principio de proporcionalidad",
            opcionC = "Principio de discrecionalidad",
            opcionD = "Principio de territorialidad",
            respuestaCorrecta = 1,
            retroalimentacion = "La proporcionalidad exige que el nivel de fuerza aplicado corresponda a la gravedad de la amenaza o resistencia.",
            esTrivia = true
        ),
        Pregunta(
            unidad = "Derechos Humanos",
            enunciado = "Al momento de practicar una detención, ¿qué deber tiene el funcionario respecto de la persona detenida?",
            opcionA = "Informar el motivo de la detención y sus derechos de manera clara",
            opcionB = "Esperar a llegar a la unidad para informar el motivo",
            opcionC = "Informar solo si el detenido lo solicita por escrito",
            opcionD = "Comunicar únicamente a un testigo presente",
            respuestaCorrecta = 0,
            retroalimentacion = "Toda persona detenida debe ser informada de inmediato y en lenguaje comprensible del motivo de su detención y de los derechos que le asisten.",
            esTrivia = true
        ),
        Pregunta(
            unidad = "Procedimientos Policiales",
            enunciado = "¿Cuál es la primera acción prioritaria al llegar a un sitio del suceso abierto?",
            opcionA = "Interrogar a todos los curiosos sin resguardar el área",
            opcionB = "Trasladar los indicios manualmente a la patrulla",
            opcionC = "Aislar y proteger el sitio del suceso para evitar contaminación",
            opcionD = "Emitir un comunicado inmediato a prensa",
            respuestaCorrecta = 2,
            retroalimentacion = "Aislar y resguardar el sitio del suceso preserva la integridad de los indicios y asegura la cadena de custodia.",
            esTrivia = true
        ),
        Pregunta(
            unidad = "Procedimientos Policiales",
            enunciado = "¿Qué finalidad cumple la cadena de custodia?",
            opcionA = "Acelerar la entrega del turno",
            opcionB = "Garantizar la autenticidad e integridad de la evidencia desde su hallazgo hasta el juicio",
            opcionC = "Reemplazar el parte policial",
            opcionD = "Registrar únicamente el horario de patrullaje",
            respuestaCorrecta = 1,
            retroalimentacion = "La cadena de custodia documenta cada traspaso y resguardo de un indicio para asegurar que no haya sido alterado.",
            esTrivia = true
        )
    )

    private fun casosIniciales(): List<CasoAplicado> = listOf(
        CasoAplicado(
            titulo = "Control preventivo en vía pública",
            unidad = "Procedimientos Policiales",
            escenario = "Durante un patrullaje nocturno recibes un aviso de robo reciente en un local cercano. A dos cuadras observas a una persona que coincide con la descripción y porta una mochila abultada.",
            preguntaDecision = "¿Cuál es el curso de acción procedimental correcto?",
            opcionA = "Aplicar fuerza física de inmediato sin identificarse",
            opcionB = "Identificarse claramente, mantener distancia de seguridad, solicitar identificación y explicar el motivo del control",
            opcionC = "Revisar la mochila sin informar el motivo ni verificar antecedentes",
            respuestaCorrecta = 1,
            fundamentoTecnico = "El procedimiento exige identificación del funcionario, comunicación clara del motivo del control y resguardo de la seguridad propia y de terceros bajo criterios de legalidad y proporcionalidad."
        ),
        CasoAplicado(
            titulo = "Resguardo en accidente de tránsito",
            unidad = "Procedimientos Policiales",
            escenario = "Llegas como primera unidad a una colisión en avenida de alto flujo. Hay un lesionado consciente dentro de un vehículo y combustible derramado en la calzada.",
            preguntaDecision = "¿Qué prioridad debes ejecutar primero?",
            opcionA = "Tomar declaración detallada a los conductores antes de señalizar",
            opcionB = "Asegurar y señalizar el perímetro, solicitar equipos de emergencia (SAMU/Bomberos) y evitar fuentes de ignición",
            opcionC = "Mover de inmediato al lesionado sin evaluar riesgos cervicales",
            respuestaCorrecta = 1,
            fundamentoTecnico = "La seguridad de la escena (aislamiento, señalización y control de riesgo de incendio) y la activación oportuna de equipos de emergencia preceden al levantamiento de antecedentes."
        )
    )
}