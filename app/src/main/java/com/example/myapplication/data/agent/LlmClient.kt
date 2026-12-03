package com.example.myapplication.data.agent

data class LlmMessage(
    val role: String, // "user" or "model"
    val text: String
)

data class LlmResponse(
    val text: String?,
    val functionCallName: String? = null,
    val functionCallArgs: Map<String, Any>? = null
)

interface LlmClient {
    suspend fun sendMessage(prompt: String, history: List<LlmMessage> = emptyList()): LlmResponse
}
