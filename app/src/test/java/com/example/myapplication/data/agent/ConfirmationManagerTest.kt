package com.example.myapplication.data.agent

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The confirmation dialog is what protects the user from destructive agent actions. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConfirmationManagerTest {

    @Test
    fun noPendingQuestion_atStart() {
        assertNull(ConfirmationManager().pending.value)
    }

    @Test
    fun ask_publishesTheMessageAndWaits() = runTest {
        val manager = ConfirmationManager()

        val answer = async { manager.ask("Delete Koshari?") }
        runCurrent()

        assertEquals("Delete Koshari?", manager.pending.value)
        assertFalse(answer.isCompleted)

        manager.answer(true) // finish the coroutine so the test can end
        answer.await()
    }

    @Test
    fun answerYes_returnsTrueAndClearsPending() = runTest {
        val manager = ConfirmationManager()
        val answer = async { manager.ask("Delete?") }
        runCurrent()

        manager.answer(true)

        assertTrue(answer.await())
        assertNull(manager.pending.value)
    }

    @Test
    fun answerNo_returnsFalseAndClearsPending() = runTest {
        val manager = ConfirmationManager()
        val answer = async { manager.ask("Delete?") }
        runCurrent()

        manager.answer(false)

        assertFalse(answer.await())
        assertNull(manager.pending.value)
    }

    @Test
    fun answerWithoutQuestion_doesNotCrash() {
        val manager = ConfirmationManager()
        manager.answer(true)
        assertNull(manager.pending.value)
    }

    @Test
    fun canAskAgainAfterAnAnswer() = runTest {
        val manager = ConfirmationManager()

        val first = async { manager.ask("First?") }
        runCurrent()
        manager.answer(true)
        first.await()

        val second = async { manager.ask("Second?") }
        runCurrent()
        assertEquals("Second?", manager.pending.value)
        manager.answer(false)
        assertFalse(second.await())
    }
}
