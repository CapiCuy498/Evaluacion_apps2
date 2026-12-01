package com.example.myapplication.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    private const val URL_EXTERNA = "https://jsonplaceholder.typicode.com/"
    private const val URL_USUARIOS = "http://10.0.2.2:8081/"
    private const val URL_DOCUMENTOS = "http://10.0.2.2:8082/"

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(
            HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        )
        .build()

    private fun retrofit(baseUrl: String) = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: MiApi by lazy { retrofit(URL_EXTERNA).create(MiApi::class.java) }

    val usuariosApi: UsuariosApi by lazy { retrofit(URL_USUARIOS).create(UsuariosApi::class.java) }

    val documentosApi: DocumentosApi by lazy { retrofit(URL_DOCUMENTOS).create(DocumentosApi::class.java) }
}