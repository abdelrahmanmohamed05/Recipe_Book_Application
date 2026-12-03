package com.example.myapplication.data.agent.dto

data class InteractionRequest(
    val model: String = "gemini-3.5-flash-lite",
    val input: List<ContentDto>,
    val tools: List<ToolDto>? = null
)

data class ContentDto(
    val role: String, // "user" or "model"
    val parts: List<PartDto>
)

data class PartDto(
    val text: String? = null,
    val functionCall: FunctionCallDto? = null,
    val functionResponse: FunctionResponseDto? = null
)

data class FunctionCallDto(
    val name: String,
    val args: Map<String, Any>? = null
)

data class FunctionResponseDto(
    val name: String,
    val response: Map<String, Any>? = null
)

data class ToolDto(
    val functionDeclarations: List<FunctionDeclarationDto>
)

data class FunctionDeclarationDto(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>? = null
)

data class InteractionResponse(
    val output: List<ContentDto>? = null,
    val error: ErrorDto? = null
)

data class ErrorDto(
    val message: String
)
