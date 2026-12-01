package com.example.myapplication

import android.net.Uri
import app.cash.turbine.test
import com.example.myapplication.data.ArchivoPendiente
import com.example.myapplication.data.Documento
import com.example.myapplication.data.DocumentoRepository
import com.example.myapplication.data.TipoDocumento
import com.example.myapplication.ui.documentos.DocumentosViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentosViewModelTest {

    private val repo = mockk<DocumentoRepository>(relaxed = true)
    private lateinit var vm: DocumentosViewModel

    private val doc = Documento(
        id = 1, usuarioId = 1, nombre = "Apuntes", nombreArchivo = "apuntes.pdf",
        tipo = "pdf", mimeType = "application/pdf", tamano = 10L,
        rutaInterna = "", fechaCarga = 0L, remoteId = 9L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repo.observar(1) } returns flowOf(emptyList())
        vm = DocumentosViewModel(repo, 1)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun al_iniciar_sincroniza_con_el_servidor() {
        coVerify { repo.sincronizar(1) }
    }

    // ---------- Cargar ----------
    @Test
    fun archivo_seleccionado_propone_el_nombre_sin_extension() {
        val uri = mockk<Uri>()
        coEvery { repo.leerMetadatos(uri) } returns ArchivoPendiente(uri, "apuntes.pdf", TipoDocumento.PDF, 100L)
        vm.onArchivoSeleccionado(uri)
        assertNotNull(vm.ui.value.pendiente)
        assertEquals("apuntes", vm.ui.value.nombreEditado)
    }

    @Test
    fun archivo_invalido_notifica_el_error() = runTest {
        val uri = mockk<Uri>()
        coEvery { repo.leerMetadatos(uri) } throws IllegalArgumentException("Formato no permitido")
        vm.mensajes.test {
            vm.onArchivoSeleccionado(uri)
            assertEquals("Formato no permitido", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertNull(vm.ui.value.pendiente)
    }

    @Test
    fun confirmar_carga_con_nombre_invalido_muestra_error() {
        val uri = mockk<Uri>()
        coEvery { repo.leerMetadatos(uri) } returns ArchivoPendiente(uri, "a.pdf", TipoDocumento.PDF, 1L)
        vm.onArchivoSeleccionado(uri)
        vm.onNombreChange("  ")
        vm.confirmarCarga()
        assertNotNull(vm.ui.value.errorNombre)
        coVerify(exactly = 0) { repo.guardar(any(), any(), any()) }
    }

    @Test
    fun confirmar_carga_valida_guarda_y_cierra_el_dialogo() {
        val uri = mockk<Uri>()
        val archivo = ArchivoPendiente(uri, "apuntes.pdf", TipoDocumento.PDF, 100L)
        coEvery { repo.leerMetadatos(uri) } returns archivo
        coEvery { repo.guardar(1, archivo, "Mis apuntes") } returns true
        vm.onArchivoSeleccionado(uri)
        vm.onNombreChange("Mis apuntes")
        vm.confirmarCarga()
        coVerify { repo.guardar(1, archivo, "Mis apuntes") }
        assertNull(vm.ui.value.pendiente)
    }

    @Test
    fun cancelar_carga_limpia_el_estado() {
        val uri = mockk<Uri>()
        coEvery { repo.leerMetadatos(uri) } returns ArchivoPendiente(uri, "a.pdf", TipoDocumento.PDF, 1L)
        vm.onArchivoSeleccionado(uri)
        vm.cancelarCarga()
        assertNull(vm.ui.value.pendiente)
        assertEquals("", vm.ui.value.nombreEditado)
    }

    // ---------- Editar ----------
    @Test
    fun pedir_editar_carga_el_nombre_actual() {
        vm.pedirEditar(doc)
        assertEquals(doc, vm.ui.value.documentoAEditar)
        assertEquals("Apuntes", vm.ui.value.nombreEdicion)
    }

    @Test
    fun editar_con_nombre_invalido_muestra_error() {
        vm.pedirEditar(doc)
        vm.onNombreEdicionChange("a")
        vm.confirmarEditar()
        assertNotNull(vm.ui.value.errorEdicion)
        coVerify(exactly = 0) { repo.renombrar(any(), any()) }
    }

    @Test
    fun editar_valido_renombra_y_notifica() = runTest {
        coEvery { repo.renombrar(any(), any()) } returns true
        vm.mensajes.test {
            vm.pedirEditar(doc)
            vm.onNombreEdicionChange("Nuevo nombre")
            vm.confirmarEditar()
            assertEquals("Documento actualizado", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repo.renombrar(doc, "Nuevo nombre") }
        assertNull(vm.ui.value.documentoAEditar)
    }

    @Test
    fun editar_sin_conexion_avisa_que_solo_se_guardo_local() = runTest {
        coEvery { repo.renombrar(any(), any()) } returns false
        vm.mensajes.test {
            vm.pedirEditar(doc)
            vm.onNombreEdicionChange("Otro nombre")
            vm.confirmarEditar()
            assertEquals("Actualizado en el celular (sin conexión al servidor)", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun cancelar_editar_limpia_el_estado() {
        vm.pedirEditar(doc)
        vm.cancelarEditar()
        assertNull(vm.ui.value.documentoAEditar)
    }

    // ---------- Eliminar ----------
    @Test
    fun pedir_y_cancelar_eliminar() {
        vm.pedirEliminar(doc)
        assertEquals(doc, vm.ui.value.documentoAEliminar)
        vm.cancelarEliminar()
        assertNull(vm.ui.value.documentoAEliminar)
    }

    @Test
    fun confirmar_eliminar_borra_y_notifica() = runTest {
        coEvery { repo.eliminar(doc) } returns true
        vm.mensajes.test {
            vm.pedirEliminar(doc)
            vm.confirmarEliminar()
            assertEquals("Documento eliminado", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { repo.eliminar(doc) }
        assertNull(vm.ui.value.documentoAEliminar)
    }
}