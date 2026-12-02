
package com.example.bugtracker.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.DELETE
import retrofit2.http.Path

data class ApiIssue(
    val id: Int? = null,
    val title: String,
    val body: String,
    val userId: Int = 1
)

interface ApiService {

    @GET("posts")
    suspend fun getIssues(): List<ApiIssue>

    @POST("posts")
    suspend fun createIssue(
        @Body issue: ApiIssue
    ): ApiIssue

    @PUT("posts/{id}")
    suspend fun updateIssue(
        @Path("id") id: Int,
        @Body issue: ApiIssue
    ): ApiIssue

    @DELETE("posts/{id}")
    suspend fun deleteIssue(
        @Path("id") id: Int
    )
}