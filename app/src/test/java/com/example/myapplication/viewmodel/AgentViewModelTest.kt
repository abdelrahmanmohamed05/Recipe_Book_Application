package com.example.myapplication.viewmodel

import app.cash.turbine.test
import com.example.myapplication.data.agent.AgentLoop
import com.example.myapplication.data.agent.AgentRepository
import com.example.myapplication.data.agent.AgentResponse
import com.example.myapplication.data.agent.ErrorType
import com.example.myapplication.data.agent.LlmClient
import com.example.myapplication.data.agent.LlmMessage
import com.example.myapplication.data.agent.LlmResponse
import com.example.myapplication.data.agent.ToolCall
import com.example.myapplication.data.agent.ToolExecutor
import com.example.myapplication.data.agent.ToolResult
import com.example.myapplication.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

@OptIn(ExperimentalCoroutinesApi::class)
class AgentViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun repositoryReturning(response: AgentResponse): AgentRepository = mock {
        onBlocking { sendMessage(any()) } doReturn response
    }

    private val success = AgentResponse.Success("Hi, I am your recipe assistant", emptyList())
    private val failure = AgentResponse.Error("Too many requests", ErrorType.RATE_LIMIT)

    @Test
    fun initialState_isEmpty() {
        val state = AgentViewModel(repositoryReturning(success)).uiState.value
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun sendMessage_blankInput_isIgnored() = runTest {
        val repo = repositoryReturning(success)
        val vm = AgentViewModel(repo)

        vm.sendMessage("   ")

        verify(repo, never()).sendMessage(any())
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun sendMessage_success_addsUserAndModelMessages() = runTest {
        val vm = AgentViewModel(repositoryReturning(success))

        vm.sendMessage("Add a pasta recipe")

        val state = vm.uiState.value
        assertEquals(
            listOf(
                ChatMessage("user", "Add a pasta recipe"),
                ChatMessage("model", "Hi, I am your recipe assistant")
            ),
            state.messages
        )
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun sendMessage_trimsWhitespaceBeforeSending() = runTest {
        val repo = repositoryReturning(success)
        val vm = AgentViewModel(repo)

        vm.sendMessage("  hello  ")

        verify(repo).sendMessage("hello")
        assertEquals("hello", vm.uiState.value.messages.first().text)
    }

    @Test
    fun sendMessage_longInput_isCutTo2000Characters() = runTest {
        val repo = repositoryReturning(success)
        val vm = AgentViewModel(repo)

        vm.sendMessage("a".repeat(2500))

        verify(repo).sendMessage("a".repeat(2000))
        assertEquals(2000, vm.uiState.value.messages.first().text.length)
    }

    @Test
    fun sendMessage_error_setsErrorStateAndKeepsUserMessage() = runTest {
        val vm = AgentViewModel(repositoryReturning(failure))

        vm.sendMessage("hello")

        val state = vm.uiState.value
        assertEquals("Too many requests", state.errorMessage)
        assertEquals(ErrorType.RATE_LIMIT, state.errorType)
        assertFalse(state.isLoading)
        assertEquals(listOf(ChatMessage("user", "hello")), state.messages)
    }

    @Test
    fun clearError_removesErrorFields() = runTest {
        val vm = AgentViewModel(repositoryReturning(failure))
        vm.sendMessage("hello")

        vm.clearError()

        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.errorType)
    }

    @Test
    fun resetChat_clearsRepositoryHistoryAndState() = runTest {
        val repo = repositoryReturning(success)
        val vm = AgentViewModel(repo)
        vm.sendMessage("hello")

        vm.resetChat()

        verify(repo).clearHistory()
        assertEquals(AgentUiState(), vm.uiState.value)
    }

    @Test
    fun sendMessage_showsLoadingWhileWaitingForTheAgent() = runTest {
        // Real repository + fake LLM that waits until we release it,
        // so we can observe the loading state in the middle of a request.
        val gate = CompletableDeferred<Unit>()
        val llm = object : LlmClient {
            override suspend fun sendMessage(prompt: String, history: List<LlmMessage>): LlmResponse {
                gate.await()
                return LlmResponse(text = "done")
            }
        }
        val noTools = object : ToolExecutor {
            override suspend fun execute(toolCall: ToolCall) = ToolResult(toolCall.name, "{}")
        }
        val vm = AgentViewModel(AgentRepository(AgentLoop(llm, noTools)))

        vm.uiState.test {
            awaitItem() // initial empty state

            vm.sendMessage("hi")
            val loading = awaitItem()
            assertTrue(loading.isLoading)
            assertEquals(listOf(ChatMessage("user", "hi")), loading.messages)

            gate.complete(Unit)
            val finished = awaitItem()
            assertFalse(finished.isLoading)
            assertEquals(ChatMessage("model", "done"), finished.messages.last())
        }
    }
}
