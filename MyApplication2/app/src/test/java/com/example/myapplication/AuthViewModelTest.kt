package com.example.myapplication

import com.example.myapplication.data.AuthRepository
import com.example.myapplication.data.ResultadoRegistro
import com.example.myapplication.ui.auth.AuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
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
class AuthViewModelTest {

    private val repo = mockk<AuthRepository>(relaxed = true)
    private lateinit var vm: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repo.usuarioActual } returns flowOf(null)
        vm = AuthViewModel(repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun llenarRegistro() {
        vm.onRegNombreChange("María López")
        vm.onRegCorreoChange("maria@correo.cl")
        vm.onRegContrasenaChange("clave1234")
        vm.onRegConfirmacionChange("clave1234")
        vm.onRegTerminosChange(true)
    }

    // ---------- Login ----------
    @Test
    fun login_con_correo_invalido_muestra_error_y_no_llama_al_repo() {
        vm.onLoginCorreoChange("abc")
        vm.onLoginContrasenaChange("clave1234")
        vm.iniciarSesion {}
        assertNotNull(vm.login.value.errorCorreo)
        coVerify(exactly = 0) { repo.iniciarSesion(any(), any()) }
    }

    @Test
    fun login_con_contrasena_vacia_muestra_error() {
        vm.onLoginCorreoChange("ana@correo.cl")
        vm.iniciarSesion {}
        assertEquals("Ingresa tu contraseña", vm.login.value.errorContrasena)
    }

    @Test
    fun login_exitoso_llama_onExito_y_limpia_el_formulario() {
        coEvery { repo.iniciarSesion("ana@correo.cl", "clave1234") } returns true
        var llamado = false
        vm.onLoginCorreoChange("ana@correo.cl")
        vm.onLoginContrasenaChange("clave1234")
        vm.iniciarSesion { llamado = true }
        assertTrue(llamado)
        assertEquals("", vm.login.value.correo)
    }

    @Test
    fun login_fallido_muestra_error_general() {
        coEvery { repo.iniciarSesion(any(), any()) } returns false
        var llamado = false
        vm.onLoginCorreoChange("ana@correo.cl")
        vm.onLoginContrasenaChange("clave1234")
        vm.iniciarSesion { llamado = true }
        assertFalse(llamado)
        assertEquals("Correo o contraseña incorrectos", vm.login.value.errorGeneral)
        assertFalse(vm.login.value.cargando)
    }

    @Test
    fun alternar_visibilidad_login() {
        assertFalse(vm.login.value.mostrarContrasena)
        vm.alternarVisibilidadLogin()
        assertTrue(vm.login.value.mostrarContrasena)
    }

    // ---------- Registro ----------
    @Test
    fun registro_vacio_marca_todos_los_errores() {
        vm.registrar {}
        val s = vm.registro.value
        assertNotNull(s.errorNombre)
        assertNotNull(s.errorCorreo)
        assertNotNull(s.errorContrasena)
        assertNotNull(s.errorConfirmacion)
        assertNotNull(s.errorTerminos)
        coVerify(exactly = 0) { repo.registrar(any(), any(), any()) }
    }

    @Test
    fun registro_exitoso_prepara_el_login() {
        coEvery { repo.registrar(any(), any(), any()) } returns ResultadoRegistro.EXITO
        var llamado = false
        llenarRegistro()
        vm.registrar { llamado = true }
        assertTrue(llamado)
        assertEquals("maria@correo.cl", vm.login.value.correo)
        assertNotNull(vm.login.value.mensajeExito)
        assertEquals("", vm.registro.value.nombre)
    }

    @Test
    fun registro_correo_existente() {
        coEvery { repo.registrar(any(), any(), any()) } returns ResultadoRegistro.CORREO_EXISTENTE
        llenarRegistro()
        vm.registrar {}
        assertEquals("Este correo ya está registrado", vm.registro.value.errorCorreo)
    }

    @Test
    fun registro_error_de_red() {
        coEvery { repo.registrar(any(), any(), any()) } returns ResultadoRegistro.ERROR_RED
        llenarRegistro()
        vm.registrar {}
        assertEquals("No se pudo conectar con el servidor", vm.registro.value.errorGeneral)
        assertFalse(vm.registro.value.cargando)
    }

    @Test
    fun limpiar_registro_reinicia_el_estado() {
        llenarRegistro()
        vm.limpiarRegistro()
        assertEquals("", vm.registro.value.correo)
        assertFalse(vm.registro.value.aceptaTerminos)
    }

    // ---------- Sesión ----------
    @Test
    fun cerrar_sesion_llama_al_repo_y_limpia_login() {
        vm.onLoginCorreoChange("ana@correo.cl")
        vm.cerrarSesion()
        verify { repo.cerrarSesion() }
        assertEquals("", vm.login.value.correo)
        assertNull(vm.login.value.errorGeneral)
    }
}