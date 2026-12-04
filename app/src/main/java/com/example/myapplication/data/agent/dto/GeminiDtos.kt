package com.example.myapplication.data.agent.dto

import com.google.gson.annotations.SerializedName

data class GenerateContentRequest(
    @SerializedName("system_instruction")
    val systemInstruction: SystemInstructionDto? = null,
    val contents: List<ContentDto>,
    val tools: List<ToolDeclarationsDto>? = null
)

data class SystemInstructionDto(
    val parts: List<PartDto>
)

data class ToolDeclarationsDto(
    @SerializedName("function_declarations")
    val functionDeclarations: List<FunctionDeclarationDto>
)

data class FunctionDeclarationDto(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>? = null
)

data class ContentDto(
    val role: String, // "user" or "model"
    val parts: List<PartDto>
)

data class PartDto(
    val text: String? = null,
    val functionCall: FunctionCallDto? = null
)

data class FunctionCallDto(
    val name: String,
    val args: Map<String, Any>? = null
)

data class GenerateContentResponse(
    val candidates: List<CandidateDto>?
)

data class CandidateDto(
    val content: ContentDto?
)
