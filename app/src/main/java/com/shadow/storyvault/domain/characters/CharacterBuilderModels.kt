package com.shadow.storyvault.domain.characters

import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideIds

enum class CharacterBuilderStep(
    val number: Int,
    val emoji: String,
    val label: String,
    val prompt: String
) {
    FUNCTION(1, "🎭", "Función", "¿Qué papel tiene este personaje en la historia?"),
    ARCHETYPE(2, "🧭", "Arquetipo", "¿Qué tipo de tensión suele generar?"),
    GOAL(3, "🎯", "Objetivo", "¿Qué quiere conseguir, de forma visible?"),
    MOTIVATION(4, "💗", "Motivación", "¿Por qué le importa tanto?"),
    PERSONALITY(5, "✨", "Personalidad", "¿Cómo se mueve entre la gente?"),
    LIMITS(6, "🪨", "Límites", "¿Qué lo limita y qué conflicto lleva dentro?"),
    ARC(7, "🌱", "Arco", "¿Cómo podría cambiar —o no cambiar?")
}

data class CharacterBuilderPick(
    val ids: Set<String> = emptySet(),
    val usesCustom: Boolean = false,
    val customText: String = "",
    val customDescription: String = ""
) {
    fun hasContent(): Boolean =
        ids.isNotEmpty() ||
            usesCustom ||
            customText.isNotBlank() ||
            customDescription.isNotBlank()

    fun labels(resolve: (String) -> GuideChoice?): List<String> {
        val fromBank = ids.mapNotNull { id -> resolve(id)?.title }
        val custom = customLabel()
        return if (custom != null) fromBank + custom else fromBank
    }

    fun display(resolve: (String) -> GuideChoice?): String =
        labels(resolve).joinToString(" · ")

    fun customLabel(): String? {
        val title = customText.trim()
        val note = customDescription.trim()
        return when {
            title.isNotBlank() && note.isNotBlank() -> "$title. $note"
            title.isNotBlank() -> title
            note.isNotBlank() -> note
            else -> null
        }
    }
}

data class CharacterBuilderSurprise(
    val functionIds: Set<String>,
    val archetypeId: String,
    val goalId: String,
    val motivationId: String,
    val personalityIds: Set<String>,
    val weaknessId: String,
    val innerId: String,
    val arcId: String
)

data class CharacterBuilderSnapshot(
    val name: String,
    val role: String,
    val archetype: String,
    val goal: String,
    val motivation: String,
    val weakness: String,
    val traits: String
)

data class CharacterBuilderCard(
    val name: String,
    val role: String,
    val archetype: String,
    val goal: String,
    val motivation: String,
    val personality: String,
    val weakness: String,
    val innerConflict: String,
    val arc: String
)

/**
 * Borrador en memoria. No toca Room hasta [CharacterBuilder.toCharacter].
 * [sourceCharacterId] queda listo para un futuro «Editar con ayuda».
 */
data class CharacterBuilderDraft(
    val name: String = "",
    val step: CharacterBuilderStep = CharacterBuilderStep.FUNCTION,
    val showingResult: Boolean = false,
    val surprise: CharacterBuilderSurprise? = null,
    val function: CharacterBuilderPick = CharacterBuilderPick(),
    val archetype: CharacterBuilderPick = CharacterBuilderPick(),
    val goal: CharacterBuilderPick = CharacterBuilderPick(),
    val motivation: CharacterBuilderPick = CharacterBuilderPick(),
    val personality: CharacterBuilderPick = CharacterBuilderPick(),
    val weakness: CharacterBuilderPick = CharacterBuilderPick(),
    val innerConflict: CharacterBuilderPick = CharacterBuilderPick(),
    val arc: CharacterBuilderPick = CharacterBuilderPick(),
    val noArc: Boolean = false,
    val sourceCharacterId: String? = null
) {
    val displayName: String
        get() = name.trim().ifBlank { CharacterBuilder.UNNAMED }

    val progressNumber: Int get() = step.number
    val progressTotal: Int get() = CharacterBuilderStep.entries.size
    val progressFraction: Float get() = progressNumber / progressTotal.toFloat()

    fun hasDecisions(): Boolean =
        name.isNotBlank() ||
            function.hasContent() ||
            archetype.hasContent() ||
            goal.hasContent() ||
            motivation.hasContent() ||
            personality.hasContent() ||
            weakness.hasContent() ||
            innerConflict.hasContent() ||
            arc.hasContent() ||
            noArc ||
            surprise != null
}

object CharacterBuilderIds {
    const val CUSTOM = GuideIds.CUSTOM
    const val NO_ARC = "__no_arc__"
}
