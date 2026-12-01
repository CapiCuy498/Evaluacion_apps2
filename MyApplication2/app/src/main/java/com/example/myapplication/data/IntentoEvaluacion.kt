package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intentos_evaluacion")
data class IntentoEvaluacion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val usuarioId: Int,
    val tipo: String,                // "AUTOEVALUACION", "TRIVIA", "CASO"
    val unidad: String,
    val puntajeObtenido: Int,
    val puntajeTotal: Int,
    val fechaMillis: Long = System.currentTimeMillis(),
    val sincronizado: Boolean = false // Permite subir resultados cuando vuelva la conexión
)