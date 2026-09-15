package com.shadow.storyvault.domain

/**
 * Un arrastre completo de varios eventos: misma delta, mismas posiciones relativas.
 */
object CanvasMultiMove {
    data class Pos(val id: String, val x: Float, val y: Float)

    fun apply(
        positions: List<Pos>,
        draggedId: String,
        toX: Float,
        toY: Float,
        selectedIds: Set<String>
    ): List<Pos> {
        val dragged = positions.find { it.id == draggedId } ?: return positions
        val moving = if (draggedId in selectedIds && selectedIds.size > 1) {
            selectedIds
        } else {
            setOf(draggedId)
        }
        val dx = toX - dragged.x
        val dy = toY - dragged.y
        if (dx == 0f && dy == 0f) return positions
        return positions.map { pos ->
            if (pos.id in moving) pos.copy(x = pos.x + dx, y = pos.y + dy) else pos
        }
    }

    fun translate(positions: List<Pos>, ids: Set<String>, dx: Float, dy: Float): List<Pos> {
        if (dx == 0f && dy == 0f || ids.isEmpty()) return positions
        return positions.map { pos ->
            if (pos.id in ids) pos.copy(x = pos.x + dx, y = pos.y + dy) else pos
        }
    }
}
