package com.example.myapplication.data.remote

import retrofit2.http.GET

interface MiApi {
    @GET("posts")
    suspend fun getPosts(): List<PostDto>
}