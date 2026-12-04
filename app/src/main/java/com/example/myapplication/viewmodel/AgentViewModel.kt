package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.agent.AgentRepository
import com.example.myapplication.data.agent.AgentResponse
import com.example.myapplication.data.agent.ConfirmationManager
import com.example.myapplication.data.agent.ErrorType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val role: String, // "user" or "model"
    val text: String
)

data class AgentUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val errorType: ErrorType? = null
)

class AgentViewModel(
    private val agentRepository: AgentRepository = AgentRepository(),
    val confirmation: ConfirmationManager = ConfirmationManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentUiState())
    val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

    fun sendMessage(userInput: String) {
        val trimmed = userInput.trim()
        if (trimmed.isEmpty()) return

        // Cap excessively long inputs (e.g., > 2,000 chars)
        val sanitizedInput = if (trimmed.length > 2000) trimmed.substring(0, 2000) else trimmed

        val userMsg = ChatMessage(role = "user", text = sanitizedInput)
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                isLoading = true,
                errorMessage = null,
                errorType = null
            )
        }

        viewModelScope.launch {
            when (val response = agentRepository.sendMessage(sanitizedInput)) {
                is AgentResponse.Success -> {
                    val modelMsg = ChatMessage(role = "model", text = response.replyText)
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + modelMsg,
                            isLoading = false
                        )
                    }
                }
                is AgentResponse.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = response.message,
                            errorType = response.exceptionType
                        )
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, errorType = null) }
    }

    fun resetChat() {
        agentRepository.clearHistory()
        _uiState.update { AgentUiState() }
    }
}