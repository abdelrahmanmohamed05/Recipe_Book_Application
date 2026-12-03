package com.example.myapplication.data.agent

import com.example.myapplication.data.agent.dto.InteractionRequest
import com.example.myapplication.data.agent.dto.InteractionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface GeminiApiService {
    @POST("v1beta/interactions")
    suspend fun interact(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: InteractionRequest
    ): Response<InteractionResponse>
}
