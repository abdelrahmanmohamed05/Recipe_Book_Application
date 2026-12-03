package com.example.myapplication.data.agent

class MockLlmClient : LlmClient {
    override suspend fun sendMessage(prompt: String, history: List<LlmMessage>): LlmResponse {
        val lower = prompt.lowercase()
        val responseText = when {
            lower.contains("recipe") || lower.contains("cook") -> "Here is a great recipe suggestion: Try making Koshari or Pancakes! You can view them in the Home tab."
            lower.contains("hello") || lower.contains("hi") -> "Hello! I am your AI Recipe Assistant. How can I help you in the kitchen today?"
            else -> "I received your message: '$prompt'. How can I help you with your recipes?"
        }
        return LlmResponse(text = responseText)
    }
}
