package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "casos_aplicados")
data class CasoAplicado(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titulo: String,
    val unidad: String,
    val escenario: String,           // Descripción de la situación operativa/académica
    val preguntaDecision: String,    // "¿Cuál es el procedimiento correcto?"
    val opcionA: String,
    val opcionB: String,
    val opcionC: String,
    val respuestaCorrecta: Int,      // 0 = A, 1 = B, 2 = C
    val fundamentoTecnico: String,   // Justificación normativa o doctrinaria
    val documentoRelacionadoId: Int? = null // Vínculo opcional con tabla de Documentos
)