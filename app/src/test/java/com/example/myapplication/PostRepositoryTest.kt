package com.example.myapplication

import com.example.myapplication.data.remote.MiApi
import com.example.myapplication.data.remote.PostDto
import com.example.myapplication.data.remote.PostRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PostRepositoryTest {

    private val api = mockk<MiApi>()
    private val repo = PostRepository(api)

    @Test
    fun `convierte los posts y capitaliza el titulo`() = runTest {
        coEvery { api.getPosts() } returns listOf(PostDto(1, "hola mundo", "linea1\nlinea2"))

        val resultado = repo.obtenerPosts()

        assertTrue(resultado.isSuccess)
        val post = resultado.getOrThrow().first()
        assertEquals("Hola mundo", post.titulo)
        assertEquals("linea1 linea2", post.resumen)
    }

    @Test
    fun `filtra posts con titulo vacio`() = runTest {
        coEvery { api.getPosts() } returns listOf(
            PostDto(1, "  ", "x"),
            PostDto(2, "ok", "y")
        )

        val lista = repo.obtenerPosts().getOrThrow()

        assertEquals(1, lista.size)
        assertEquals(2, lista.first().id)
    }

    @Test
    fun `devuelve failure si la red falla`() = runTest {
        coEvery { api.getPosts() } throws IOException("sin red")

        assertTrue(repo.obtenerPosts().isFailure)
    }
}