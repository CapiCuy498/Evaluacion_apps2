package com.example.myapplication.data.remote

import kotlin.coroutines.cancellation.CancellationException

data class PostExterno(
    val id: Int,
    val titulo: String,
    val resumen: String
)

class PostRepository(private val api: MiApi) {

    suspend fun obtenerPosts(): Result<List<PostExterno>> = try {
        val posts = api.getPosts()
            .filter { it.title.isNotBlank() }
            .map {
                PostExterno(
                    id = it.id,
                    titulo = it.title.replaceFirstChar { c -> c.uppercase() },
                    resumen = it.body.replace("\n", " ").take(100)
                )
            }
        Result.success(posts)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}