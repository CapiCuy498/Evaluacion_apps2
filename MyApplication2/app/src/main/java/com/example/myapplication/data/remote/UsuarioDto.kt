package com.example.myapplication.data.remote

data class UsuarioDto(
    val id: Long? = null,
    val nombre: String = "",
    val correo: String = "",
    val password: String = ""
)

data class LoginRequest(
    val correo: String,
    val password: String
)