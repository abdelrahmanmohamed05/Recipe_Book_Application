package com.example.myapplication.data.agent

class AgentRepository(
    private val agentLoop: AgentLoop = AgentLoop(
        llmClient = LlmClientProvider.getClient(),
        toolExecutor = StubToolExecutor()
    ),
    private val maxHistorySize: Int = 20
) {
    private val history = mutableListOf<LlmMessage>()

    suspend fun sendMessage(userInput: String): AgentResponse {
        val sanitizedInput = userInput.trim()
        if (sanitizedInput.isBlank()) {
            return AgentResponse.Error("Message cannot be blank", ErrorType.UNKNOWN)
        }

        val response = agentLoop.run(initialPrompt = sanitizedInput, initialHistory = history)

        if (response is AgentResponse.Success) {
            history.clear()
            history.addAll(response.history)
            trimHistory()
        }

        return response
    }

    fun getHistory(): List<LlmMessage> = history.toList()

    fun clearHistory() {
        history.clear()
    }

    private fun trimHistory() {
        if (history.size > maxHistorySize) {
            val trimmed = history.takeLast(maxHistorySize)
            history.clear()
            history.addAll(trimmed)
        }
    }
}
