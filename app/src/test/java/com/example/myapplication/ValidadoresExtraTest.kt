package com.example.myapplication

import com.example.myapplication.util.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresExtraTest {

    @Test
    fun nombre_mensajes() {
        assertEquals("Ingresa tu nombre", Validadores.validarNombre("  "))
        assertEquals("Debe tener al menos 3 caracteres", Validadores.validarNombre("ab"))
        assertEquals("Máximo 50 caracteres", Validadores.validarNombre("a".repeat(51)))
        assertEquals("Solo letras y espacios", Validadores.validarNombre("Juan123"))
        assertNull(Validadores.validarNombre("Ana López"))
    }

    @Test
    fun correo_mensajes() {
        assertEquals("Ingresa tu correo", Validadores.validarCorreo(""))
        assertEquals("Correo no válido (ej: nombre@correo.cl)", Validadores.validarCorreo("abc"))
        assertNull(Validadores.validarCorreo("  ana@correo.cl  "))
    }

    @Test
    fun contrasena_mensajes() {
        assertEquals("Ingresa una contraseña", Validadores.validarContrasena(""))
        assertEquals("Mínimo 8 caracteres", Validadores.validarContrasena("abc12"))
        assertEquals("Debe incluir al menos una letra", Validadores.validarContrasena("12345678"))
        assertEquals("Debe incluir al menos un número", Validadores.validarContrasena("abcdefgh"))
        assertNull(Validadores.validarContrasena("clave1234"))
    }

    @Test
    fun confirmacion_mensajes() {
        assertEquals("Repite la contraseña", Validadores.validarConfirmacion("clave1234", ""))
        assertEquals("Las contraseñas no coinciden", Validadores.validarConfirmacion("clave1234", "otra1234"))
        assertNull(Validadores.validarConfirmacion("clave1234", "clave1234"))
    }

    @Test
    fun nombre_documento_mensajes() {
        assertEquals("Ingresa un nombre para el documento", Validadores.validarNombreDocumento(""))
        assertEquals("Debe tener al menos 3 caracteres", Validadores.validarNombreDocumento("ab"))
        assertEquals("Máximo 60 caracteres", Validadores.validarNombreDocumento("a".repeat(61)))
        assertNull(Validadores.validarNombreDocumento("Apuntes"))
    }

    @Test
    fun fuerza_valores_exactos() {
        assertEquals(0.5f, Validadores.fuerzaContrasena("clave1234"), 0.001f)
        assertEquals(1f, Validadores.fuerzaContrasena("Clave12345678"), 0.001f)
    }
}