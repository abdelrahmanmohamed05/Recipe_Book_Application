package com.example.myapplication.data.agent

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AgentRepositoryTest {

    private val agentLoop: AgentLoop = mock()

    // The repository passes its own mutable list to the loop, so we copy it at call time.
    private val promptsSeen = mutableListOf<String>()
    private val historiesSeen = mutableListOf<List<LlmMessage>>()

    private suspend fun stubLoop(vararg responses: AgentResponse) {
        var call = 0
        whenever(agentLoop.run(any(), any())).thenAnswer { invocation ->
            promptsSeen += invocation.getArgument<String>(0)
            historiesSeen += invocation.getArgument<List<LlmMessage>>(1).toList()
            responses[minOf(call++, responses.size - 1)]
        }
    }

    private fun success(vararg messages: LlmMessage) =
        AgentResponse.Success(replyText = "reply", history = messages.toList())

    private val a = LlmMessage("user", "a")
    private val b = LlmMessage("model", "b")

    @Test
    fun blankMessage_returnsErrorWithoutCallingTheLoop() = runTest {
        val repo = AgentRepository(agentLoop)

        val result = repo.sendMessage("   ")

        assertTrue(result is AgentResponse.Error)
        assertEquals("Message cannot be blank", (result as AgentResponse.Error).message)
        verify(agentLoop, never()).run(any(), any())
    }

    @Test
    fun message_isTrimmedBeforeGoingToTheLoop() = runTest {
        stubLoop(success(a, b))
        AgentRepository(agentLoop).sendMessage("  hello  ")
        assertEquals(listOf("hello"), promptsSeen)
    }

    @Test
    fun firstMessage_startsWithEmptyHistory() = runTest {
        stubLoop(success(a, b))
        AgentRepository(agentLoop).sendMessage("hello")
        assertEquals(listOf(emptyList<LlmMessage>()), historiesSeen)
    }

    @Test
    fun successfulReply_isStoredAsHistory() = runTest {
        stubLoop(success(a, b))
        val repo = AgentRepository(agentLoop)

        repo.sendMessage("hello")

        assertEquals(listOf(a, b), repo.getHistory())
    }

    @Test
    fun secondMessage_sendsThePreviousHistory() = runTest {
        val c = LlmMessage("user", "c")
        val d = LlmMessage("model", "d")
        stubLoop(success(a, b), success(a, b, c, d))
        val repo = AgentRepository(agentLoop)

        repo.sendMessage("first")
        repo.sendMessage("second")

        assertEquals(listOf(a, b), historiesSeen[1])
        assertEquals(listOf(a, b, c, d), repo.getHistory())
    }

    @Test
    fun errorResponse_doesNotChangeHistory() = runTest {
        stubLoop(
            success(a, b),
            AgentResponse.Error("boom", ErrorType.NETWORK_ERROR)
        )
        val repo = AgentRepository(agentLoop)
        repo.sendMessage("first")

        val result = repo.sendMessage("second")

        assertTrue(result is AgentResponse.Error)
        assertEquals(listOf(a, b), repo.getHistory())
    }

    @Test
    fun history_isTrimmedToTheLastMaxHistorySizeMessages() = runTest {
        val six = (1..6).map { LlmMessage("user", "m$it") }
        stubLoop(success(*six.toTypedArray()))
        val repo = AgentRepository(agentLoop, maxHistorySize = 4)

        repo.sendMessage("hello")

        assertEquals(six.takeLast(4), repo.getHistory())
    }

    @Test
    fun clearHistory_emptiesTheHistory() = runTest {
        stubLoop(success(a, b))
        val repo = AgentRepository(agentLoop)
        repo.sendMessage("hello")

        repo.clearHistory()

        assertTrue(repo.getHistory().isEmpty())
    }

    @Test
    fun getHistory_returnsACopy() = runTest {
        stubLoop(success(a, b))
        val repo = AgentRepository(agentLoop)
        repo.sendMessage("hello")

        val copy = repo.getHistory()
        repo.clearHistory()

        assertEquals(2, copy.size)
    }
}
