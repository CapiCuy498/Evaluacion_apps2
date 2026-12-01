package com.example.myapplication

import com.example.myapplication.data.AuthRepository
import com.example.myapplication.data.ResultadoRegistro
import com.example.myapplication.data.SessionManager
import com.example.myapplication.data.Usuario
import com.example.myapplication.data.UsuarioDao
import com.example.myapplication.data.remote.UsuarioDto
import com.example.myapplication.data.remote.UsuariosApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class AuthRepositoryTest {

    private val dao = mockk<UsuarioDao>(relaxed = true)
    private val session = mockk<SessionManager>(relaxed = true)
    private val api = mockk<UsuariosApi>()
    private lateinit var repo: AuthRepository

    @Before
    fun setUp() {
        every { session.userIdFlow } returns MutableStateFlow(SessionManager.SIN_SESION)
        repo = AuthRepository(dao, session, api)
    }

    private fun error(codigo: Int) = Response.error<UsuarioDto>(codigo, "".toResponseBody())

    // ---------- registrar ----------
    @Test
    fun registrar_exito() = runTest {
        coEvery { api.crear(any()) } returns Response.success(UsuarioDto(id = 1))
        assertEquals(ResultadoRegistro.EXITO, repo.registrar("Ana", "ana@correo.cl", "clave1234"))
    }

    @Test
    fun registrar_normaliza_el_correo() = runTest {
        coEvery { api.crear(any()) } returns Response.success(UsuarioDto(id = 1))
        repo.registrar("  Ana ", "  ANA@Correo.CL ", "clave1234")
        coVerify { api.crear(match { it.correo == "ana@correo.cl" && it.nombre == "Ana" }) }
    }

    @Test
    fun registrar_correo_duplicado() = runTest {
        coEvery { api.crear(any()) } returns error(409)
        assertEquals(ResultadoRegistro.CORREO_EXISTENTE, repo.registrar("Ana", "ana@correo.cl", "clave1234"))
    }

    @Test
    fun registrar_error_del_servidor() = runTest {
        coEvery { api.crear(any()) } returns error(500)
        assertEquals(ResultadoRegistro.ERROR_RED, repo.registrar("Ana", "ana@correo.cl", "clave1234"))
    }

    @Test
    fun registrar_sin_red() = runTest {
        coEvery { api.crear(any()) } throws IOException("sin red")
        assertEquals(ResultadoRegistro.ERROR_RED, repo.registrar("Ana", "ana@correo.cl", "clave1234"))
    }

    // ---------- iniciarSesion ----------
    @Test
    fun login_usuario_nuevo_se_guarda_local_y_abre_sesion() = runTest {
        coEvery { api.login(any()) } returns Response.success(UsuarioDto(id = 5, nombre = "Ana"))
        coEvery { dao.buscarPorCorreo("ana@correo.cl") } returns null

        assertTrue(repo.iniciarSesion("ANA@correo.cl", "clave1234"))

        coVerify { dao.insertar(match { it.id == 5 && it.nombre == "Ana" }) }
        verify { session.iniciar(5) }
    }

    @Test
    fun login_usuario_existente_no_se_duplica() = runTest {
        val local = Usuario(id = 7, nombre = "Ana", correo = "ana@correo.cl", salt = "", contrasenaHash = "")
        coEvery { api.login(any()) } returns Response.success(UsuarioDto(id = 7, nombre = "Ana"))
        coEvery { dao.buscarPorCorreo("ana@correo.cl") } returns local

        assertTrue(repo.iniciarSesion("ana@correo.cl", "clave1234"))

        coVerify(exactly = 0) { dao.insertar(any()) }
        verify { session.iniciar(7) }
    }

    @Test
    fun login_credenciales_incorrectas() = runTest {
        coEvery { api.login(any()) } returns error(401)
        assertFalse(repo.iniciarSesion("ana@correo.cl", "mala"))
        verify(exactly = 0) { session.iniciar(any()) }
    }

    @Test
    fun login_sin_red() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        assertFalse(repo.iniciarSesion("ana@correo.cl", "clave1234"))
    }

    @Test
    fun cerrar_sesion_delega_en_session() {
        repo.cerrarSesion()
        verify { session.cerrar() }
    }
}