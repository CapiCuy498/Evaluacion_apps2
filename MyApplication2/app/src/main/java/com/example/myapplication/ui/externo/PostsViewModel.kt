package com.example.myapplication.ui.externo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.remote.PostExterno
import com.example.myapplication.data.remote.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class PostsUiState(
    val cargando: Boolean = false,
    val posts: List<PostExterno> = emptyList(),
    val error: String? = null
)

class PostsViewModel(private val repository: PostRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PostsUiState())
    val uiState: StateFlow<PostsUiState> = _uiState.asStateFlow()

    init { cargarPosts() }

    fun cargarPosts() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            repository.obtenerPosts()
                .onSuccess { posts ->
                    _uiState.update { it.copy(cargando = false, posts = posts) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(cargando = false, error = mensajeDeError(e)) }
                }
        }
    }

    private fun mensajeDeError(e: Throwable): String = when (e) {
        is IOException -> "Sin conexión a internet"
        is HttpException -> "Error del servidor (${e.code()})"
        else -> "Error inesperado"
    }
}

class PostsViewModelFactory(private val repository: PostRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = PostsViewModel(repository) as T
}