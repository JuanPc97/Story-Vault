package com.shadow.storyvault.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Guardados de los editores, en orden y fuera de la vida de cada pantalla. Antes se lanzaban en el
 * ViewModel, que se cancela al volver atrás: lo último que se había escrito podía perderse.
 */
class SaveQueue {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _failed = MutableStateFlow(false)

    /** Algo no se pudo guardar y quien escribe todavía no lo sabe. */
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    fun failureSeen() { _failed.value = false }

    private val pending = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (save in pending) {
                try {
                    save()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("SaveQueue", "No se pudo guardar", e)
                    _failed.value = true
                }
            }
        }
    }

    fun submit(save: suspend () -> Unit) {
        pending.trySend(save)
    }

    /** Espera a que se haya escrito todo lo enviado hasta ahora. */
    suspend fun drain() {
        val reached = CompletableDeferred<Unit>()
        submit { reached.complete(Unit) }
        reached.await()
    }
}
