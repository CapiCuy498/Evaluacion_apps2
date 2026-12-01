package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "preguntas")
data class Pregunta(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unidad: String,              // Ej: "Derechos Humanos", "Procedimientos Policiales"
    val enunciado: String,
    val opcionA: String,
    val opcionB: String,
    val opcionC: String,
    val opcionD: String,
    val respuestaCorrecta: Int,      // 0 = A, 1 = B, 2 = C, 3 = D
    val retroalimentacion: String,   // Explicación inmediata al responder
    val esTrivia: Boolean = false    // true para modo trivia rápida
)