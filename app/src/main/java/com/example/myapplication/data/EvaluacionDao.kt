package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EvaluacionDao {

    // --- Preguntas y Trivias ---
    @Query("SELECT DISTINCT unidad FROM preguntas ORDER BY unidad ASC")
    fun obtenerUnidades(): Flow<List<String>>

    @Query("SELECT * FROM preguntas WHERE unidad = :unidad")
    suspend fun obtenerPreguntasPorUnidad(unidad: String): List<Pregunta>

    @Query("SELECT * FROM preguntas WHERE esTrivia = 1 ORDER BY RANDOM() LIMIT :limite")
    suspend fun obtenerTriviaAleatoria(limite: Int = 5): List<Pregunta>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPreguntas(preguntas: List<Pregunta>)

    @Query("SELECT COUNT(*) FROM preguntas")
    suspend fun contarPreguntas(): Int

    // --- Casos Aplicados ---
    @Query("SELECT * FROM casos_aplicados ORDER BY unidad ASC")
    fun obtenerTodosLosCasos(): Flow<List<CasoAplicado>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarCasos(casos: List<CasoAplicado>)

    @Query("SELECT COUNT(*) FROM casos_aplicados")
    suspend fun contarCasos(): Int

    // --- Historial de Intentos ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun registrarIntento(intento: IntentoEvaluacion)

    @Query("SELECT * FROM intentos_evaluacion WHERE usuarioId = :usuarioId ORDER BY fechaMillis DESC")
    fun obtenerHistorial(usuarioId: Int): Flow<List<IntentoEvaluacion>>

    @Query("SELECT * FROM intentos_evaluacion WHERE sincronizado = 0")
    suspend fun obtenerPendientesSincronizacion(): List<IntentoEvaluacion>

    @Query("UPDATE intentos_evaluacion SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarComoSincronizado(id: Int)
}