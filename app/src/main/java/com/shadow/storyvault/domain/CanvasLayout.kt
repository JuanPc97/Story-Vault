package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event
import kotlin.math.min

/** Operaciones sobre el tablero completo: ordenar cartas, encuadrar y decidir qué se dibuja. */
object CanvasLayout {
    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        fun intersects(o: Box) = left < o.right && right > o.left && top < o.bottom && bottom > o.top
    }

    data class View(val scale: Float, val panX: Float, val panY: Float)

    fun box(x: Float, y: Float, w: Float, h: Float) = Box(x, y, x + w, y + h)

    fun bounds(boxes: List<Box>): Box? = if (boxes.isEmpty()) null else Box(
        boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom }
    )

    /** Escala y desplazamiento para que [content] quepa entero, sin ampliar más allá del 100 %. */
    fun fit(content: Box, viewW: Float, viewH: Float, margin: Float, minScale: Float, maxScale: Float = 1f): View {
        val w = content.width.coerceAtLeast(1f)
        val h = content.height.coerceAtLeast(1f)
        val scale = min((viewW - margin * 2) / w, (viewH - margin * 2) / h).coerceIn(minScale, maxScale)
        return View(
            scale,
            viewW / 2f - (content.left + w / 2f) * scale,
            viewH / 2f - (content.top + h / 2f) * scale
        )
    }

    /** Un bloque por acto, de arriba abajo; dentro, los acontecimientos en orden cronológico. */
    fun arrangeByAct(
        events: List<Event>,
        acts: List<Act>,
        cardW: Float,
        cardH: Float,
        gapX: Float,
        gapY: Float,
        columns: Int = 4
    ): List<Pair<String, Pair<Float, Float>>> {
        val rank = acts.sortedBy { it.order }.withIndex().associate { it.value.id to it.index }
        val groups = events.sortedWith(Event.NarrativeOrder)
            .groupBy { rank[it.actId] ?: Int.MAX_VALUE }
            .toSortedMap()
        var top = 0f
        return groups.values.flatMap { group ->
            val placed = group.mapIndexed { i, event ->
                event.id to ((i % columns) * (cardW + gapX) to top + (i / columns) * (cardH + gapY))
            }
            val rows = (group.size + columns - 1) / columns
            top += rows * (cardH + gapY) + gapY * 1.5f
            placed
        }
    }
}
