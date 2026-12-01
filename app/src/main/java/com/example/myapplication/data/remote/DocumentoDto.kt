package com.example.myapplication.data.remote

data class DocumentoDto(
    val id: Long? = null,
    val titulo: String = "",
    val descripcion: String? = null,
    val tipo: String? = null,
    val usuarioId: Long? = null
)
