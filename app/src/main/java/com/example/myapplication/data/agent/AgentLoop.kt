package com.example.myapplication.data.agent

import android.util.Log
import retrofit2.HttpException
import java.io.IOException

class AgentLoop(
    private val llmClient: LlmClient,
    private val toolExecutor: ToolExecutor,
    private val maxIterations: Int = 5
) {
    companion object {
        private const val TAG = "AgentLoop"
    }

    suspend fun run(
        initialPrompt: String,
        initialHistory: List<LlmMessage> = emptyList()
    ): AgentResponse {
        val history = initialHistory.toMutableList()

        try {
            var iterations = 0
            var currentPrompt = initialPrompt

            while (iterations < maxIterations) {
                iterations++

                val response = try {
                    llmClient.sendMessage(currentPrompt, history)
                } catch (e: HttpException) {
                    val errorType = when (e.code()) {
                        401, 403 -> ErrorType.UNAUTHORIZED
                        429 -> ErrorType.RATE_LIMIT
                        else -> ErrorType.NETWORK_ERROR
                    }
                    return AgentResponse.Error("API HTTP Error ${e.code()}: ${e.message}", errorType)
                } catch (e: IOException) {
                    return AgentResponse.Error("Network or timeout error: ${e.localizedMessage}", ErrorType.NETWORK_ERROR)
                } catch (e: Exception) {
                    return AgentResponse.Error("Unexpected error: ${e.localizedMessage}", ErrorType.UNKNOWN)
                }

                // If the model returned a final text response (and no tool call)
                if (!response.text.isNullOrBlank() && response.functionCallName.isNullOrBlank()) {
                    history.add(LlmMessage(role = "user", text = currentPrompt))
                    history.add(LlmMessage(role = "model", text = response.text))
                    return AgentResponse.Success(replyText = response.text, history = history)
                }

                // If the model requested a tool call
                if (!response.functionCallName.isNullOrBlank()) {
                    val callName = response.functionCallName
                    val callArgs = response.functionCallArgs ?: emptyMap()

                    Log.d(TAG, "Agent executing tool: $callName with args: $callArgs")

                    history.add(LlmMessage(role = "user", text = currentPrompt))
                    if (!response.text.isNullOrBlank()) {
                        history.add(LlmMessage(role = "model", text = response.text))
                    }

                    val toolCall = ToolCall(name = callName, arguments = callArgs)
                    val toolResult = try {
                        toolExecutor.execute(toolCall)
                    } catch (e: Exception) {
                        ToolResult(name = callName, outputJson = "{\"error\": \"${e.localizedMessage}\"}", isError = true)
                    }

                    // Feed tool result back as next prompt / context turn
                    currentPrompt = "Tool execution result for $callName: ${toolResult.outputJson}"
                } else {
                    val fallbackText = response.text ?: "I'm ready to assist you further."
                    history.add(LlmMessage(role = "user", text = currentPrompt))
                    history.add(LlmMessage(role = "model", text = fallbackText))
                    return AgentResponse.Success(replyText = fallbackText, history = history)
                }
            }

            return AgentResponse.Error("Maximum iterations ($maxIterations) exceeded without resolution.", ErrorType.MAX_ITERATIONS_EXCEEDED)

        } catch (e: Exception) {
            return AgentResponse.Error("Agent loop failed: ${e.localizedMessage}", ErrorType.UNKNOWN)
        }
    }
}
