package com.shadow.storyvault.domain.narrative

/**
 * Presentación del ranking para la Guía. No recalcula scores:
 * solo agrupa [RankedChoice] y traduce [ScoreReason] a una línea corta.
 */
data class RankedSections(
    val showRecommendations: Boolean,
    val priority: List<RankedChoice>,
    val secondary: List<RankedChoice>,
    val rest: List<RankedChoice>
) {
    fun contains(choiceId: String): Boolean =
        priority.any { it.choice.id == choiceId } ||
            secondary.any { it.choice.id == choiceId } ||
            rest.any { it.choice.id == choiceId }
}

object GuideChoicePresentation {

    fun sections(ranked: List<RankedChoice>, context: NarrativeContext): RankedSections {
        val seen = mutableSetOf<String>()
        fun band(target: RecommendBand) = ranked.filter { row ->
            row.band == target && seen.add(row.choice.id)
        }
        val priority = band(RecommendBand.PRIORITY)
        val secondary = band(RecommendBand.SECONDARY)
        val rest = band(RecommendBand.REST)
        val leftover = ranked.filter { seen.add(it.choice.id) }
        return RankedSections(
            showRecommendations = !context.isThin &&
                priority.any { it.score > 0 },
            priority = priority,
            secondary = secondary,
            rest = rest + leftover
        )
    }

    fun minusSelected(section: List<RankedChoice>, selectedIds: Set<String>): List<RankedChoice> =
        section.filter { it.choice.id !in selectedIds }

    /**
     * Primeras opciones que la UI debe mostrar antes de «Ver más».
     * No cambia el ranking: solo recorta la presentación.
     */
    fun collapsedVisibleIds(
        ranked: List<RankedChoice>,
        sections: RankedSections,
        selectedIds: Collection<String>,
        expanded: Boolean,
        limit: Int = 5
    ): List<String> {
        val selectedSet = selectedIds.toSet()
        val pinned = selectedRows(ranked, selectedIds).map { it.choice.id }
        if (expanded) {
            val catalog = visibleCatalogIds(ranked, sections, selectedIds)
            return (pinned + catalog.filter { it !in selectedSet }).distinct()
        }
        val pool = if (sections.showRecommendations) {
            minusSelected(sections.priority, selectedSet) +
                minusSelected(sections.secondary, selectedSet) +
                minusSelected(sections.rest, selectedSet)
        } else {
            ranked.filter { it.choice.id !in selectedSet }
        }
        return (pinned + pool.map { it.choice.id }.take(limit)).distinct()
    }

    /**
     * Opciones que la UI debe pintar sin colapsar bandas:
     * elegidas + priority + secondary + rest, sin duplicados.
     */
    fun visibleCatalogIds(
        ranked: List<RankedChoice>,
        sections: RankedSections,
        selectedIds: Collection<String>
    ): Set<String> {
        val selectedSet = selectedIds.toSet()
        val pinned = selectedRows(ranked, selectedIds).map { it.choice.id }
        val unselected = minusSelected(sections.priority, selectedSet) +
            minusSelected(sections.secondary, selectedSet) +
            minusSelected(sections.rest, selectedSet)
        return (pinned + unselected.map { it.choice.id }).toSet()
    }

    fun selectedRows(ranked: List<RankedChoice>, selectedIds: Collection<String>): List<RankedChoice> {
        val byId = ranked.associateBy { it.choice.id }
        return selectedIds.mapNotNull { byId[it] }
    }

    fun reasonLine(reasons: List<ScoreReason>): String? {
        val link = reasons.firstOrNull { it.kind == ScoreReasonKind.LINK && it.fit != null }
        if (link != null) {
            return when (link.fit) {
                FitKind.NATURAL -> "Encaja con una elección anterior."
                FitKind.INTERESTING -> "Relacionada con una elección anterior."
                FitKind.CONTRAST -> "Contrasta con una elección anterior."
                null -> null
            }
        }
        val signal = reasons.firstOrNull { it.kind == ScoreReasonKind.SIGNAL }?.signal ?: return null
        return when (signal) {
            NarrativeSignal.TRUTH -> "Encaja con la verdad."
            NarrativeSignal.INVESTIGATION -> "Encaja con investigación."
            NarrativeSignal.SECRET -> "Encaja con un secreto."
            NarrativeSignal.DISCOVERY -> "Encaja con un descubrimiento."
            NarrativeSignal.RIVALRY -> "Encaja con rivalidad."
            else -> null
        }
    }
}
