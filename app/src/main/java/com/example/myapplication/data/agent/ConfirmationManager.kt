package com.example.myapplication.data.agent

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow


class ConfirmationManager {

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending

    private var waiting: CompletableDeferred<Boolean>? = null

    suspend fun ask(message: String): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        waiting = deferred
        _pending.value = message
        return deferred.await()
    }

    fun answer(yes: Boolean) {
        _pending.value = null
        waiting?.complete(yes)
        waiting = null
    }
}