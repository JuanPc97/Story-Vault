package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.TextMatch
import com.shadow.storyvault.domain.guide.GuideBanks
import com.shadow.storyvault.domain.guide.GuideChoice

/**
 * Banco narrativo compartido. Una sola fuente para Guía, constructor de
 * personajes y herramientas futuras. No genera texto: solo opciones offline.
 */
object NarrativeBank {

    fun all(): Map<String, List<GuideChoice>> = GuideBanks.all()

    fun bank(bankId: String): List<GuideChoice> =
        all()[bankId].orEmpty()

    fun choice(bankId: String, choiceId: String): GuideChoice? =
        bank(bankId).find { it.id == choiceId }

    fun categoriesOf(bankId: String): List<String> =
        bank(bankId).map { it.category }.filter { it.isNotBlank() }.distinct()

    fun grouped(choices: List<GuideChoice>): List<Pair<String, List<GuideChoice>>> {
        if (choices.isEmpty()) return emptyList()
        val order = choices.map { it.category }.distinct()
        return order.map { category ->
            category to choices.filter { it.category == category }
        }
    }

    fun matches(choice: GuideChoice, query: String): Boolean {
        if (query.isBlank()) return true
        val haystacks = buildList {
            add(choice.title)
            add(choice.description)
            add(choice.category)
            addAll(choice.tags)
        }
        return haystacks.any { TextMatch.contains(it, query) }
    }

    fun search(bankId: String, query: String): List<GuideChoice> {
        val options = bank(bankId)
        if (query.isBlank()) return options
        return options.filter { matches(it, query) }
    }

    /**
     * Sugerencias opcionales a partir de relaciones y etiquetas del banco.
     * Nunca se auto-seleccionan ni bloquean combinaciones.
     */
    fun relatedSuggestions(
        selected: Collection<GuideChoice>,
        targetBankId: String,
        excludeIds: Set<String> = emptySet()
    ): List<GuideChoice> {
        if (selected.isEmpty()) return emptyList()
        val target = bank(targetBankId)
        if (target.isEmpty()) return emptyList()
        val relatedIds = selected.flatMap { it.relatedIds }.toSet()
        val tags = selected.flatMap { it.tags }.toSet()
        val byRelation = target.filter { it.id in relatedIds }
        val relatedTitles = byRelation.map { it.id }.toSet()
        val byTag = target.filter { choice ->
            choice.id !in relatedTitles && choice.tags.any { it in tags }
        }
        return (byRelation + byTag)
            .filter { it.id !in excludeIds }
            .distinctBy { it.id }
            .take(6)
    }
}
