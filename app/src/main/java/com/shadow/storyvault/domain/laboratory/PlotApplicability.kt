package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeContext

/**
 * Encaje del PlotPoint con el espacio narrativo del usuario.
 * No es validez, no es ranking y no es un sistema de géneros.
 */
enum class PlotApplicability {
    PRIMARY,
    SECONDARY,
    OTHER
}

/**
 * Compara las señales del PlotPoint con las del [NarrativeContext].
 * Contexto débil o sin señales: no oculta. OTHER no alimenta al Suggester.
 */
object PlotApplicabilityJudge {

    fun of(point: PlotPoint, context: NarrativeContext): PlotApplicability {
        val active = context.signalWeights.keys
        if (active.isEmpty() || context.isThin) return PlotApplicability.PRIMARY
        val declared = point.signals.distinct()
        if (declared.isEmpty()) return PlotApplicability.PRIMARY
        val overlap = declared.count { it in active }
        return when {
            overlap == 0 -> PlotApplicability.OTHER
            overlap == declared.size -> PlotApplicability.PRIMARY
            else -> PlotApplicability.SECONDARY
        }
    }

    fun suggestable(point: PlotPoint, context: NarrativeContext): Boolean =
        of(point, context) != PlotApplicability.OTHER
}
