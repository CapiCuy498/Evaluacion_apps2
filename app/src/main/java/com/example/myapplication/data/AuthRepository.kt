package com.example.myapplication.data

import com.example.myapplication.data.remote.LoginRequest
import com.example.myapplication.data.remote.UsuarioDto
import com.example.myapplication.data.remote.UsuariosApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlin.coroutines.cancellation.CancellationException

enum class ResultadoRegistro { EXITO, CORREO_EXISTENTE, ERROR_RED }

class AuthRepository(
    private val dao: UsuarioDao,
    private val session: SessionManager,
    private val api: UsuariosApi
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val usuarioActual: Flow<Usuario?> = session.userIdFlow.flatMapLatest { id ->
        if (id == SessionManager.SIN_SESION) flowOf(null) else dao.observarPorId(id)
    }

    suspend fun registrar(nombre: String, correo: String, contrasena: String): ResultadoRegistro {
        val correoNormalizado = correo.trim().lowercase()
        return try {
            val resp = api.crear(
                UsuarioDto(nombre = nombre.trim(), correo = correoNormalizado, password = contrasena)
            )
            when {
                resp.isSuccessful -> ResultadoRegistro.EXITO
                resp.code() == 409 -> ResultadoRegistro.CORREO_EXISTENTE
                else -> ResultadoRegistro.ERROR_RED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ResultadoRegistro.ERROR_RED
        }
    }

    suspend fun iniciarSesion(correo: String, contrasena: String): Boolean {
        val correoNormalizado = correo.trim().lowercase()
        return try {
            val resp = api.login(LoginRequest(correoNormalizado, contrasena))
            val remoto = resp.body()
            if (!resp.isSuccessful || remoto?.id == null) return false

            val idRemoto = remoto.id.toInt()
            val local = dao.buscarPorCorreo(correoNormalizado)
            if (local == null) {
                dao.insertar(
                    Usuario(
                        id = idRemoto,
                        nombre = remoto.nombre,
                        correo = correoNormalizado,
                        salt = "",
                        contrasenaHash = ""
                    )
                )
            }
            session.iniciar(local?.id ?: idRemoto)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    fun cerrarSesion() = session.cerrar()
}