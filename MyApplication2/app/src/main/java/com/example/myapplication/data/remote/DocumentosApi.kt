package com.example.myapplication.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface DocumentosApi {

    @GET("api/documentos")
    suspend fun listar(@Query("usuarioId") usuarioId: Long? = null): List<DocumentoDto>

    @POST("api/documentos")
    suspend fun crear(@Body documento: DocumentoDto): DocumentoDto

    @PUT("api/documentos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body documento: DocumentoDto): DocumentoDto

    @DELETE("api/documentos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}