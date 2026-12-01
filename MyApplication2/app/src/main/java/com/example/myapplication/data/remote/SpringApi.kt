package com.example.myapplication.data.remote

import retrofit2.http.GET

interface SpringApi {
    @GET("api/posts")
    suspend fun getPosts(): List<PostDto>
}