package com.shadow.storyvault.domain

/**
 * Navegación visual del lienzo (pan/zoom). No altera canvasX/canvasY persistidos.
 * El punto del mundo bajo [fromFocal] pasa a quedar bajo [toFocal] tras el cambio de escala.
 */
object CanvasNavTransform {
    data class Pan(val x: Float, val y: Float)

    fun panForZoomAround(
        panX: Float,
        panY: Float,
        scale: Float,
        newScale: Float,
        fromFocalX: Float,
        fromFocalY: Float,
        toFocalX: Float,
        toFocalY: Float
    ): Pan {
        val safeScale = if (scale == 0f) 1f else scale
        val worldX = (fromFocalX - panX) / safeScale
        val worldY = (fromFocalY - panY) / safeScale
        return Pan(
            x = toFocalX - worldX * newScale,
            y = toFocalY - worldY * newScale
        )
    }

    fun worldX(screenX: Float, panX: Float, scale: Float): Float {
        val safeScale = if (scale == 0f) 1f else scale
        return (screenX - panX) / safeScale
    }

    fun worldY(screenY: Float, panY: Float, scale: Float): Float {
        val safeScale = if (scale == 0f) 1f else scale
        return (screenY - panY) / safeScale
    }
}
