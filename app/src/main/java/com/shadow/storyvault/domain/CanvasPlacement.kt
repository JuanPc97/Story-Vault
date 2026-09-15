package com.shadow.storyvault.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Colocación inicial de un evento en el lienzo. Solo en el momento de crear:
 * si la zona preferida ya está ocupada, busca un hueco cercano. Sin física ni re-layout.
 */
object CanvasPlacement {
    data class Rect(val x: Float, val y: Float, val width: Float, val height: Float)

    /** Solape suficiente para considerar apilado completo (no un roce lateral). */
    const val STACK_OVERLAP = 0.72f

    fun findFree(
        preferredX: Float,
        preferredY: Float,
        cardWidth: Float,
        cardHeight: Float,
        occupied: List<Rect>,
        maxRings: Int = 12
    ): Pair<Float, Float> {
        if (cardWidth <= 0f || cardHeight <= 0f) return preferredX to preferredY
        val stepX = cardWidth * 0.45f
        val stepY = cardHeight * 0.45f
        var last = preferredX to preferredY
        nearbyCandidates(preferredX, preferredY, stepX, stepY, maxRings).forEach { (x, y) ->
            last = x to y
            if (!isStacked(x, y, cardWidth, cardHeight, occupied)) return x to y
        }
        return last
    }

    fun isStacked(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        occupied: List<Rect>
    ): Boolean {
        val area = width * height
        if (area <= 0f) return false
        occupied.forEach { other ->
            val overlapW = min(x + width, other.x + other.width) - max(x, other.x)
            val overlapH = min(y + height, other.y + other.height) - max(y, other.y)
            if (overlapW > 0f && overlapH > 0f && overlapW * overlapH >= area * STACK_OVERLAP) {
                return true
            }
        }
        return false
    }

    fun nearbyCandidates(
        originX: Float,
        originY: Float,
        stepX: Float,
        stepY: Float,
        maxRings: Int
    ): Sequence<Pair<Float, Float>> = sequence {
        yield(originX to originY)
        for (ring in 1..maxRings) {
            yield(originX + stepX * ring to originY)
            yield(originX to originY + stepY * ring)
            yield(originX - stepX * ring to originY)
            yield(originX to originY - stepY * ring)
            for (k in 1 until ring) {
                yield(originX + stepX * ring to originY + stepY * k)
                yield(originX + stepX * ring to originY - stepY * k)
                yield(originX - stepX * ring to originY + stepY * k)
                yield(originX - stepX * ring to originY - stepY * k)
                yield(originX + stepX * k to originY + stepY * ring)
                yield(originX - stepX * k to originY + stepY * ring)
                yield(originX + stepX * k to originY - stepY * ring)
                yield(originX - stepX * k to originY - stepY * ring)
            }
            yield(originX + stepX * ring to originY + stepY * ring)
            yield(originX + stepX * ring to originY - stepY * ring)
            yield(originX - stepX * ring to originY + stepY * ring)
            yield(originX - stepX * ring to originY - stepY * ring)
        }
    }
}
