package com.shadow.storyvault.domain

import kotlin.math.roundToInt

/**
 * Duración narrativa: no son minutos ni fechas.
 * Instantáneo = un punto. Con duración = un tramo relativo en la historia.
 * En datos se guardan [durationStart] y [durationEnd]; la longitud visual es (end - start).
 */
object NarrativeDuration {
    const val MIN_SPAN = 0.5f
    const val MAX_SPAN = 8f
    const val DEFAULT_SPAN = 2f
    const val SPAN_STEP = 0.5f

    fun spanOf(start: Float?, end: Float?): Float {
        if (start == null || end == null) return 0f
        return (end - start).coerceAtLeast(0f)
    }

    fun snapToStep(value: Float, step: Float = SPAN_STEP): Float {
        if (step <= 0f) return value
        return (value / step).roundToInt() * step
    }

    fun snapSpan(span: Float): Float {
        return snapToStep(span.coerceIn(MIN_SPAN, MAX_SPAN)).coerceIn(MIN_SPAN, MAX_SPAN)
    }

    /** Texto de UI: 6.0 / 7.5, sin residuo tipo 5.999999. */
    fun formatSpan(span: Float): String {
        val snapped = snapSpan(span)
        val tenths = (snapped * 10f).roundToInt()
        val whole = tenths / 10
        val frac = kotlin.math.abs(tenths % 10)
        return "$whole.$frac"
    }

    fun showsAsDuration(type: DurationKind, start: Float?, end: Float?): Boolean {
        return type == DurationKind.SPAN && spanOf(start, end) > 0f
    }

    fun sanitize(
        type: DurationKind,
        start: Float?,
        end: Float?
    ): Triple<DurationKind, Float?, Float?> {
        if (type != DurationKind.SPAN) {
            return Triple(DurationKind.INSTANT, null, null)
        }
        val safeStart = (start ?: 0f).coerceAtLeast(0f)
        val safeEnd = (end ?: safeStart).coerceAtLeast(0f)
        if (safeEnd < safeStart || safeEnd == safeStart) {
            return Triple(DurationKind.INSTANT, null, null)
        }
        return Triple(DurationKind.SPAN, safeStart, safeEnd)
    }

    fun withSpan(currentStart: Float?, span: Float): Pair<Float, Float> {
        val start = snapToStep((currentStart ?: 0f).coerceAtLeast(0f)).coerceAtLeast(0f)
        val clamped = snapSpan(span)
        return start to snapToStep(start + clamped)
    }
}
