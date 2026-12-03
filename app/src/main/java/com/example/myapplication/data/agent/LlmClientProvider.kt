package com.example.myapplication.data.agent

import com.example.myapplication.BuildConfig

object LlmClientProvider {
    fun getClient(): LlmClient {
        return if (BuildConfig.GEMINI_API_KEY.isNotBlank()) {
            GeminiLlmClient()
        } else {
            MockLlmClient()
        }
    }
}
