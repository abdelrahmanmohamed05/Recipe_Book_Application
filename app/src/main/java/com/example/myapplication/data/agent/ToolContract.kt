package com.example.myapplication.data.agent

data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>? = null
)

data class ToolCall(
    val name: String,
    val arguments: Map<String, Any>
)

data class ToolResult(
    val name: String,
    val outputJson: String,
    val isError: Boolean = false
)

interface ToolExecutor {
    suspend fun execute(toolCall: ToolCall): ToolResult
}
