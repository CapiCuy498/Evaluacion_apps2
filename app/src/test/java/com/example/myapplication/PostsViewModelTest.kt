package com.example.myapplication

import com.example.myapplication.data.remote.MiApi
import com.example.myapplication.data.remote.PostDto
import com.example.myapplication.data.remote.PostRepository
import com.example.myapplication.ui.externo.PostsViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PostsViewModelTest {

    private val api = mockk<MiApi>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun crearVm() = PostsViewModel(PostRepository(api))

    @Test
    fun carga_exitosa_muestra_los_posts() {
        coEvery { api.getPosts() } returns listOf(PostDto(1, "hola", "texto"), PostDto(2, "chao", "otro"))
        val vm = crearVm()
        val s = vm.uiState.value
        assertEquals(2, s.posts.size)
        assertFalse(s.cargando)
        assertNull(s.error)
    }

    @Test
    fun sin_internet_muestra_mensaje() {
        coEvery { api.getPosts() } throws IOException("sin red")
        assertEquals("Sin conexión a internet", crearVm().uiState.value.error)
    }

    @Test
    fun error_http_muestra_el_codigo() {
        val resp = Response.error<List<PostDto>>(500, "".toResponseBody())
        coEvery { api.getPosts() } throws HttpException(resp)
        assertEquals("Error del servidor (500)", crearVm().uiState.value.error)
    }

    @Test
    fun error_desconocido() {
        coEvery { api.getPosts() } throws IllegalStateException("raro")
        assertEquals("Error inesperado", crearVm().uiState.value.error)
    }

    @Test
    fun reintentar_recupera_los_datos() {
        coEvery { api.getPosts() } throws IOException("sin red")
        val vm = crearVm()
        coEvery { api.getPosts() } returns listOf(PostDto(1, "hola", "texto"))
        vm.cargarPosts()
        assertEquals(1, vm.uiState.value.posts.size)
        assertNull(vm.uiState.value.error)
    }
}