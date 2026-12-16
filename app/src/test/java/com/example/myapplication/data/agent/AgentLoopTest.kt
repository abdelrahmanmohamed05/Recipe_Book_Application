package com.example.myapplication.data.agent

import android.util.Log
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AgentLoopTest {

    private val llm: LlmClient = mock()
    private val tools: ToolExecutor = mock()

    // AgentLoop calls android.util.Log.d(...) when it runs a tool. In a plain JVM test that
    // throws "Method d in android.util.Log not mocked", AgentLoop's outer catch turns it into
    // an Error response, and the test fails. Mocking Log here makes this file pass even
    // without `unitTests.isReturnDefaultValues = true` in build.gradle.kts.
    private lateinit var logMock: MockedStatic<Log>

    @Before
    fun setUp() {
        logMock = mockStatic(Log::class.java)
    }

    @After
    fun tearDown() {
        logMock.close()
    }

    private fun loop(maxIterations: Int = 5) = AgentLoop(llm, tools, maxIterations)

    private fun text(value: String) = LlmResponse(text = value)

    private fun toolCall(name: String, args: Map<String, Any>? = null) =
        LlmResponse(text = null, functionCallName = name, functionCallArgs = args)

    private fun AgentResponse.success() = this as AgentResponse.Success
    private fun AgentResponse.error() = this as AgentResponse.Error

    // ---------- happy paths ----------

    @Test
    fun plainTextAnswer_returnsSuccessWithoutCallingTools() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(text("Hello!"))

        val result = loop().run("hi").success()

        assertEquals("Hello!", result.replyText)
        assertEquals(
            listOf(LlmMessage("user", "hi"), LlmMessage("model", "Hello!")),
            result.history
        )
        verify(llm, times(1)).sendMessage(any(), any())
        verify(tools, never()).execute(any())
    }

    @Test
    fun toolCall_isExecutedAndItsResultIsSentBackToTheModel() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(
            toolCall("search_recipes", mapOf("query" to "pasta")),
            text("I found 1 recipe.")
        )
        whenever(tools.execute(any())).thenReturn(ToolResult("search_recipes", "[{\"id\":1}]"))

        val result = loop().run("find pasta").success()

        // the executor got the parsed name and arguments
        verify(tools).execute(ToolCall("search_recipes", mapOf("query" to "pasta")))

        // the second LLM call received the tool result as its prompt
        val prompts = argumentCaptor<String>()
        verify(llm, times(2)).sendMessage(prompts.capture(), any())
        assertEquals(
            listOf("find pasta", "Tool execution result for search_recipes: [{\"id\":1}]"),
            prompts.allValues
        )

        assertEquals("I found 1 recipe.", result.replyText)
        assertEquals(
            listOf(
                LlmMessage("user", "find pasta"),
                LlmMessage("user", "Tool execution result for search_recipes: [{\"id\":1}]"),
                LlmMessage("model", "I found 1 recipe.")
            ),
            result.history
        )
    }

    @Test
    fun toolCallWithoutArguments_usesEmptyMap() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(toolCall("search_recipes", null), text("ok"))
        whenever(tools.execute(any())).thenReturn(ToolResult("search_recipes", "[]"))

        loop().run("list everything")

        verify(tools).execute(ToolCall("search_recipes", emptyMap()))
    }

    @Test
    fun textSentTogetherWithToolCall_isKeptInHistory() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(
            LlmResponse(text = "Let me check.", functionCallName = "get_recipe", functionCallArgs = mapOf("recipeId" to 1)),
            text("Done")
        )
        whenever(tools.execute(any())).thenReturn(ToolResult("get_recipe", "{}"))

        val history = loop().run("show recipe 1").success().history

        assertEquals(LlmMessage("user", "show recipe 1"), history[0])
        assertEquals(LlmMessage("model", "Let me check."), history[1])
    }

    @Test
    fun twoToolCallsInARow_areBothExecuted() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(
            toolCall("search_recipes", mapOf("query" to "koshari")),
            toolCall("toggle_favorite", mapOf("recipeId" to 1)),
            text("Added to favorites")
        )
        whenever(tools.execute(any())).thenReturn(ToolResult("x", "{}"))

        val result = loop().run("favorite the koshari").success()

        assertEquals("Added to favorites", result.replyText)
        verify(tools, times(2)).execute(any())
    }

    @Test
    fun previousHistory_isPassedToTheModel_andTheCallersListIsNotModified() = runTest {
        var historySeenByModel: List<LlmMessage> = emptyList()
        whenever(llm.sendMessage(any(), any())).thenAnswer { invocation ->
            historySeenByModel = invocation.getArgument<List<LlmMessage>>(1).toList()
            text("ok")
        }
        val previous = listOf(LlmMessage("user", "a"), LlmMessage("model", "b"))

        val result = loop().run("c", previous).success()

        assertEquals(previous, historySeenByModel)
        assertEquals(2, previous.size) // original list untouched
        assertEquals(4, result.history.size)
    }

    @Test
    fun emptyResponse_returnsDefaultReply() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(LlmResponse(text = null))

        val result = loop().run("hi").success()

        assertEquals("I'm ready to assist you further.", result.replyText)
    }

    // ---------- max iterations ----------

    @Test
    fun endlessToolCalls_stopAtMaxIterations() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(toolCall("search_recipes"))
        whenever(tools.execute(any())).thenReturn(ToolResult("search_recipes", "[]"))

        val result = loop(maxIterations = 3).run("loop forever").error()

        assertEquals(ErrorType.MAX_ITERATIONS_EXCEEDED, result.exceptionType)
        assertTrue(result.message.contains("3"))
        verify(llm, times(3)).sendMessage(any(), any())
        verify(tools, times(3)).execute(any())
    }

    @Test
    fun defaultMaxIterations_isFive() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(toolCall("search_recipes"))
        whenever(tools.execute(any())).thenReturn(ToolResult("search_recipes", "[]"))

        val result = loop().run("loop forever").error()

        assertEquals(ErrorType.MAX_ITERATIONS_EXCEEDED, result.exceptionType)
        verify(llm, times(5)).sendMessage(any(), any())
    }

    // ---------- tool failures ----------

    @Test
    fun toolThrowing_isReportedToTheModel_andLoopContinues() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(toolCall("delete_recipe"), text("Sorry, that failed."))
        whenever(tools.execute(any())).thenAnswer { throw IllegalStateException("db down") }

        val result = loop().run("delete it").success()

        val prompts = argumentCaptor<String>()
        verify(llm, times(2)).sendMessage(prompts.capture(), any())
        assertEquals("Tool execution result for delete_recipe: {\"error\": \"db down\"}", prompts.secondValue)
        assertEquals("Sorry, that failed.", result.replyText)
    }

    @Test
    fun toolResultMarkedAsError_isStillSentBackToTheModel() = runTest {
        whenever(llm.sendMessage(any(), any())).thenReturn(toolCall("get_recipe"), text("Not found."))
        whenever(tools.execute(any())).thenReturn(
            ToolResult("get_recipe", "{\"success\":false}", isError = true)
        )

        val result = loop().run("show recipe 99").success()

        assertEquals("Not found.", result.replyText)
    }

    // ---------- LLM client errors ----------

    private suspend fun assertHttpError(code: Int, expected: ErrorType) {
        val exception = HttpException(Response.error<String>(code, "".toResponseBody(null)))
        whenever(llm.sendMessage(any(), any())).thenAnswer { throw exception }

        val result = loop().run("hi").error()

        assertEquals(expected, result.exceptionType)
        assertTrue(result.message.contains(code.toString()))
    }

    @Test
    fun http401_isUnauthorized() = runTest { assertHttpError(401, ErrorType.UNAUTHORIZED) }

    @Test
    fun http403_isUnauthorized() = runTest { assertHttpError(403, ErrorType.UNAUTHORIZED) }

    @Test
    fun http429_isRateLimit() = runTest { assertHttpError(429, ErrorType.RATE_LIMIT) }

    @Test
    fun http500_isNetworkError() = runTest { assertHttpError(500, ErrorType.NETWORK_ERROR) }

    @Test
    fun ioException_isNetworkError() = runTest {
        whenever(llm.sendMessage(any(), any())).thenAnswer { throw IOException("timeout") }

        val result = loop().run("hi").error()

        assertEquals(ErrorType.NETWORK_ERROR, result.exceptionType)
        assertTrue(result.message.contains("timeout"))
    }

    @Test
    fun unexpectedException_isUnknown() = runTest {
        whenever(llm.sendMessage(any(), any())).thenAnswer { throw IllegalArgumentException("bad json") }

        val result = loop().run("hi").error()

        assertEquals(ErrorType.UNKNOWN, result.exceptionType)
        assertTrue(result.message.contains("bad json"))
    }

    @Test
    fun errorAfterAToolCall_stillReturnsError() = runTest {
        whenever(llm.sendMessage(any(), any()))
            .thenReturn(toolCall("search_recipes"))
            .thenAnswer { throw IOException("connection lost") }
        whenever(tools.execute(any())).thenReturn(ToolResult("search_recipes", "[]"))

        val result = loop().run("find").error()

        assertEquals(ErrorType.NETWORK_ERROR, result.exceptionType)
    }
}

