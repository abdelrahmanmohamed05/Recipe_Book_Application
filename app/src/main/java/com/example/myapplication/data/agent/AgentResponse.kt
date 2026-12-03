package com.example.myapplication.data.agent

sealed class AgentResponse {
    data class Success(val replyText: String, val history: List<LlmMessage>) : AgentResponse()
    data class Error(val message: String, val exceptionType: ErrorType) : AgentResponse()
}

enum class ErrorType {
    NETWORK_ERROR,
    UNAUTHORIZED,         // 401 / 403
    RATE_LIMIT,           // 429
    TOOL_EXECUTION_ERROR,
    MAX_ITERATIONS_EXCEEDED,
    UNKNOWN
}
