package com.example.myapplication.data.agent

import com.example.myapplication.BuildConfig
import com.example.myapplication.data.agent.dto.ContentDto
import com.example.myapplication.data.agent.dto.InteractionRequest
import com.example.myapplication.data.agent.dto.PartDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class GeminiLlmClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) : LlmClient {

    private val apiService: GeminiApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC // Avoid logging sensitive query/header payloads in production/release
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }

    override suspend fun sendMessage(prompt: String, history: List<LlmMessage>): LlmResponse {
        val inputList = history.map { msg ->
            ContentDto(
                role = msg.role,
                parts = listOf(PartDto(text = msg.text))
            )
        } + ContentDto(
            role = "user",
            parts = listOf(PartDto(text = prompt))
        )

        val request = InteractionRequest(
            model = "gemini-3.5-flash-lite",
            input = inputList
        )

        val response = apiService.interact(apiKey = apiKey, request = request)
        if (response.isSuccessful) {
            val body = response.body()
            val firstOutput = body?.output?.firstOrNull()
            val firstPart = firstOutput?.parts?.firstOrNull()

            val text = firstPart?.text
            val functionCall = firstPart?.functionCall

            return LlmResponse(
                text = text,
                functionCallName = functionCall?.name,
                functionCallArgs = functionCall?.args
            )
        } else {
            throw RuntimeException("Gemini API error: ${response.errorBody()?.string() ?: response.message()}")
        }
    }
}
