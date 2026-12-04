package com.example.myapplication.data.agent

import com.example.myapplication.BuildConfig
import com.example.myapplication.data.agent.dto.ContentDto
import com.example.myapplication.data.agent.dto.FunctionDeclarationDto
import com.example.myapplication.data.agent.dto.GenerateContentRequest
import com.example.myapplication.data.agent.dto.PartDto
import com.example.myapplication.data.agent.dto.SystemInstructionDto
import com.example.myapplication.data.agent.dto.ToolDeclarationsDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class GeminiLlmClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) : LlmClient {

    private val apiService: GeminiApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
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
        if (apiKey.isBlank()) {
            throw IllegalStateException("GEMINI_API_KEY is missing in local.properties")
        }

        val contentsList = history.map { msg ->
            ContentDto(
                role = if (msg.role == "model") "model" else "user",
                parts = listOf(PartDto(text = msg.text))
            )
        } + ContentDto(
            role = "user",
            parts = listOf(PartDto(text = prompt))
        )

        val toolDeclarations = ToolDeclarationsDto(
            functionDeclarations = RecipeToolDefinitions.allTools.map { tool ->
                FunctionDeclarationDto(
                    name = tool.name,
                    description = tool.description,
                    parameters = tool.parameters
                )
            }
        )

        val request = GenerateContentRequest(
            systemInstruction = SystemInstructionDto(
                parts = listOf(PartDto(text = RecipeAgentPrompt.SYSTEM_PROMPT))
            ),
            contents = contentsList,
            tools = listOf(toolDeclarations)
        )

        // Primary model: gemini-3.5-flash-lite, with gemini-3.8-flash as fallback
        val modelsToTry = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")
        var lastError: String? = null

        for (model in modelsToTry) {
            val response = apiService.generateContent(model = model, apiKey = apiKey, request = request)
            if (response.isSuccessful) {
                val body = response.body()
                val parts = body?.candidates?.firstOrNull()?.content?.parts.orEmpty()
                val text = parts.mapNotNull { it.text }.joinToString("").takeIf { it.isNotBlank() }
                val functionCall = parts.firstNotNullOfOrNull { it.functionCall }

                return LlmResponse(
                    text = text,
                    functionCallName = functionCall?.name,
                    functionCallArgs = functionCall?.args
                )
            } else {
                lastError = response.errorBody()?.string() ?: response.message()
            }
        }

        throw RuntimeException("Gemini API error across all models: $lastError")
    }
}
