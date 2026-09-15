package com.shadow.storyvault.domain

/**
 * Orden temporal del relato: una sola secuencia por evento, compartida por todas las storylines.
 */
object TemporalOrder {
    fun move(ids: List<String>, eventId: String, toIndex: Int): List<String> {
        val from = ids.indexOf(eventId)
        if (from < 0) return ids
        val next = ids.toMutableList()
        next.removeAt(from)
        next.add(toIndex.coerceIn(0, next.size), eventId)
        return next
    }

    /** Inserta [newId] justo después de [originalId] y deja el resto en el mismo orden. */
    fun insertAfter(ids: List<String>, originalId: String, newId: String): List<String> {
        if (newId in ids) return ids
        val from = ids.indexOf(originalId)
        if (from < 0) return ids + newId
        val next = ids.toMutableList()
        next.add(from + 1, newId)
        return next
    }

    /**
     * Reordena dentro de los eventos visibles y reinyecta ese orden en la secuencia completa.
     * Los ocultos por filtro conservan su hueco relativo.
     */
    fun moveFiltered(
        full: List<String>,
        visible: List<String>,
        eventId: String,
        toVisibleIndex: Int
    ): List<String> {
        if (visible.isEmpty() || eventId !in visible) return full
        val nextVisible = move(visible, eventId, toVisibleIndex)
        if (nextVisible == visible) return full
        val vis = visible.toSet()
        val q = nextVisible.iterator()
        return full.map { id -> if (id in vis) q.next() else id }
    }
}
