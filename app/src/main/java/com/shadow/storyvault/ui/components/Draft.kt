package com.shadow.storyvault.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay

/** Borrador de un editor: se guarda solo al dejar de escribir, al salir y al dejar la aplicación. */
@Stable
class Draft<T : Any> internal constructor() {
    var value by mutableStateOf<T?>(null)
        private set
    private var original: T? = null
    private var saved: T? = null
    private var touched = false
    private var discarded = false
    internal var onSave: (T) -> Unit = {}
    internal var onCommit: (T, T) -> Unit = { _, _ -> }

    fun edit(next: T) {
        touched = true
        value = next
    }

    /** Guarda lo pendiente. No hace nada si no hay cambios. */
    fun flush() {
        val current = value ?: return
        if (discarded || current == saved) return
        saved = current
        onSave(current)
    }

    /** El elemento se va a borrar: ya no hay nada que guardar. */
    fun discard() {
        discarded = true
    }

    internal fun receive(source: T, merge: (T, T) -> T) {
        val current = value
        if (current == null || !touched) {
            value = source
            original = source
            saved = source
        } else {
            val merged = merge(current, source)
            if (merged != current) {
                value = merged
                saved?.let { saved = merge(it, source) }
                original?.let { original = merge(it, source) }
            }
        }
    }

    internal fun close() {
        flush()
        val before = original
        val after = value
        if (!discarded && before != null && after != null && before != after) onCommit(before, after)
    }
}

/**
 * @param merge qué parte de lo guardado manda sobre el borrador aunque se esté escribiendo
 * (por ejemplo, la imagen, que se cambia fuera del formulario).
 */
@Composable
fun <T : Any> rememberDraft(
    source: T?,
    onSave: (T) -> Unit,
    onCommit: (T, T) -> Unit = { _, _ -> },
    merge: (draft: T, stored: T) -> T = { draft, _ -> draft }
): Draft<T> {
    val draft = remember { Draft<T>() }
    val save by rememberUpdatedState(onSave)
    val commit by rememberUpdatedState(onCommit)
    draft.onSave = { save(it) }
    draft.onCommit = { a, b -> commit(a, b) }
    LaunchedEffect(source) { source?.let { draft.receive(it, merge) } }
    LaunchedEffect(draft.value) {
        delay(500)
        draft.flush()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { draft.flush() }
    DisposableEffect(Unit) { onDispose { draft.close() } }
    return draft
}
