package com.example.myapplication

import android.content.Context
import com.example.myapplication.data.Documento
import com.example.myapplication.data.DocumentoDao
import com.example.myapplication.data.DocumentoRepository
import com.example.myapplication.data.remote.DocumentoDto
import com.example.myapplication.data.remote.DocumentosApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class DocumentoRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val dao = mockk<DocumentoDao>(relaxed = true)
    private val api = mockk<DocumentosApi>()
    private val repo = DocumentoRepository(context, dao, api)

    private fun doc(remoteId: Long? = 9L) = Documento(
        id = 1, usuarioId = 1, nombre = "Apuntes", nombreArchivo = "apuntes.pdf",
        tipo = "pdf", mimeType = "application/pdf", tamano = 10L,
        rutaInterna = "", fechaCarga = 0L, remoteId = remoteId
    )

    // ---------- renombrar ----------
    @Test
    fun renombrar_actualiza_local_y_servidor() = runTest {
        coEvery { api.actualizar(any(), any()) } returns DocumentoDto(id = 9)
        assertTrue(repo.renombrar(doc(), "  Nuevo  "))
        coVerify { dao.actualizar(match { it.nombre == "Nuevo" }) }
        coVerify { api.actualizar(9L, match { it.titulo == "Nuevo" }) }
    }

    @Test
    fun renombrar_sin_remoteId_solo_actualiza_local() = runTest {
        assertFalse(repo.renombrar(doc(remoteId = null), "Nuevo"))
        coVerify { dao.actualizar(any()) }
        coVerify(exactly = 0) { api.actualizar(any(), any()) }
    }

    @Test
    fun renombrar_sin_red_devuelve_false() = runTest {
        coEvery { api.actualizar(any(), any()) } throws IOException("sin red")
        assertFalse(repo.renombrar(doc(), "Nuevo"))
    }

    // ---------- eliminar ----------
    @Test
    fun eliminar_borra_local_y_servidor() = runTest {
        coEvery { api.eliminar(9L) } returns Response.success(Unit)
        assertTrue(repo.eliminar(doc()))
        coVerify { dao.eliminar(any()) }
        coVerify { api.eliminar(9L) }
    }

    @Test
    fun eliminar_sin_remoteId_no_llama_al_servidor() = runTest {
        assertFalse(repo.eliminar(doc(remoteId = null)))
        coVerify(exactly = 0) { api.eliminar(any()) }
    }

    @Test
    fun eliminar_sin_red_devuelve_false() = runTest {
        coEvery { api.eliminar(any()) } throws IOException("sin red")
        assertFalse(repo.eliminar(doc()))
    }

    // ---------- sincronizar ----------
    @Test
    fun sincronizar_inserta_los_documentos_nuevos() = runTest {
        coEvery { api.listar(1L) } returns listOf(
            DocumentoDto(id = 10, titulo = "Nuevo", descripcion = "n.pdf", tipo = "pdf")
        )
        coEvery { dao.buscarPorRemoteId(10L) } returns null
        repo.sincronizar(1)
        coVerify { dao.insertar(match { it.remoteId == 10L && it.nombre == "Nuevo" }) }
    }

    @Test
    fun sincronizar_actualiza_el_nombre_si_cambio() = runTest {
        coEvery { api.listar(1L) } returns listOf(
            DocumentoDto(id = 9, titulo = "Nombre del servidor", tipo = "pdf")
        )
        coEvery { dao.buscarPorRemoteId(9L) } returns doc()
        repo.sincronizar(1)
        coVerify { dao.actualizar(match { it.nombre == "Nombre del servidor" }) }
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun sincronizar_sin_red_no_falla_ni_inserta() = runTest {
        coEvery { api.listar(any()) } throws IOException("sin red")
        repo.sincronizar(1)
        coVerify(exactly = 0) { dao.insertar(any()) }
    }
}