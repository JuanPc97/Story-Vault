package com.shadow.storyvault.domain

/**
 * Velocidad de auto-scroll horizontal mientras se arrastra un evento en la línea temporal.
 * Zona central: 0. Cerca del borde: lenta. En el extremo: más rápida. Continua, sin saltos.
 */
object TimelineAutoScroll {
    fun speedPxPerSec(
        pointerX: Float,
        viewportWidth: Float,
        edgePx: Float,
        minSpeed: Float,
        maxSpeed: Float
    ): Float {
        if (viewportWidth <= 0f || edgePx <= 0f || minSpeed < 0f || maxSpeed < minSpeed) return 0f
        val leftDist = pointerX
        val rightDist = viewportWidth - pointerX
        val towardLeft = leftDist <= rightDist
        val inward = if (towardLeft) leftDist else rightDist
        if (inward >= edgePx) return 0f
        val t = (1f - (inward / edgePx).coerceIn(0f, 1f))
        val magnitude = minSpeed + (maxSpeed - minSpeed) * t * t
        return if (towardLeft) -magnitude else magnitude
    }
}
