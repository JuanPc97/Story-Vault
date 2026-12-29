package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.narrative.ChoiceLink
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.domain.narrative.NarrativeSignal

enum class GuideStage(
    val id: String,
    val emoji: String,
    val label: String
) {
    IDEA("idea", "💡", "Idea"),
    PROTAGONIST("protagonist", "👤", "Protagonista"),
    WORLD("world", "🌎", "Mundo"),
    CONFLICT("conflict", "⚔️", "Conflicto"),
    CHARACTERS("characters", "🎭", "Personajes"),
    PLOT("plot", "📖", "Trama"),
    CLIMAX("climax", "⚡", "Clímax"),
    ENDING("ending", "🏁", "Final"),
    SUMMARY("summary", "📋", "Resumen");

    val number: Int get() = ordinal + 1

    val isSummary: Boolean get() = this == SUMMARY

    companion object {
        val COUNT = entries.size
        fun fromId(id: String): GuideStage =
            entries.find { it.id == id } ?: IDEA
    }
}

enum class GuideFieldType {
    SINGLE_SELECT,
    MULTI_SELECT,
    FREE_TEXT,
    SELECT_PLUS_TEXT
}

fun GuideFieldType.selectionModeHint(): String? = when (this) {
    GuideFieldType.SINGLE_SELECT,
    GuideFieldType.SELECT_PLUS_TEXT -> "Elige una opción"
    GuideFieldType.MULTI_SELECT -> "Puedes elegir varias"
    GuideFieldType.FREE_TEXT -> null
}

/**
 * Opción narrativa reutilizable. Inspiración, no respuesta obligatoria.
 * [relatedIds], [requiresIds] y [unlocksIds] se conservan como legado;
 * el ranking adaptativo usa [signals], [links] y [seats], no bloquea
 * combinaciones ni trata [relatedIds] como grafo global.
 */
data class GuideChoice(
    val id: String,
    val icon: String,
    val title: String,
    val description: String,
    val category: String = "",
    val tags: List<String> = emptyList(),
    val relatedIds: List<String> = emptyList(),
    val relatedBanks: List<String> = emptyList(),
    val requiresIds: List<String> = emptyList(),
    val unlocksIds: List<String> = emptyList(),
    val custom: Boolean = false,
    val signals: List<NarrativeSignal> = emptyList(),
    val links: List<ChoiceLink> = emptyList(),
    val seats: List<NarrativeSeat> = emptyList()
)

data class GuideFieldDef(
    val id: String,
    val stage: GuideStage,
    val type: GuideFieldType,
    val label: String,
    val hint: String = "",
    val helper: String = "",
    val bankId: String? = null,
    val customAllowed: Boolean = false,
    val customTitle: String = "Escribir mi propia opción",
    val customHint: String = "Un título para tu opción",
    val customDescriptionHint: String = "Si quieres, añade una nota",
    val maxSelect: Int? = null,
    val minLines: Int = 1,
    val referenceFieldId: String? = null,
    val searchHint: String = "",
    val searchFrom: Int = 8,
    val helperQuestions: List<String> = emptyList(),
    val optional: Boolean = true
) {
    val selectionModeHint: String? get() = type.selectionModeHint()
}

data class GuideAnswer(
    val selectedIds: Set<String> = emptySet(),
    val usesCustom: Boolean = false,
    val customText: String = "",
    val customDescription: String = "",
    val text: String = ""
) {
    val selectionCount: Int
        get() = selectedIds.size + if (usesCustom) 1 else 0

    fun hasContent(): Boolean =
        selectedIds.isNotEmpty() ||
            usesCustom ||
            customText.isNotBlank() ||
            customDescription.isNotBlank() ||
            text.isNotBlank()
}

enum class GuideCharacterRole(val id: String, val label: String) {
    PROTAGONIST("protagonist", "Protagonista"),
    ANTAGONIST("antagonist", "Antagonista"),
    ALLY("ally", "Aliado / compañero"),
    OTHER("other", "Personaje")
}

data class GuideCharacterDraft(
    val id: String,
    val role: GuideCharacterRole,
    val name: String = "",
    val functionId: String = "",
    val functionLabel: String = "",
    val description: String = "",
    val goal: String = "",
    val motivation: String = "",
    val personality: String = "",
    val relationToProtagonist: String = "",
    val possibleArc: String = ""
) {
    fun hasContent(): Boolean =
        name.isNotBlank() ||
            functionLabel.isNotBlank() ||
            functionId.isNotBlank() ||
            description.isNotBlank() ||
            goal.isNotBlank() ||
            motivation.isNotBlank() ||
            personality.isNotBlank() ||
            relationToProtagonist.isNotBlank() ||
            possibleArc.isNotBlank()
}

enum class GuidePlotSlot(val id: String, val label: String, val actName: String) {
    OPENING("opening", "Inicio", "Inicio"),
    DEVELOPMENT("development", "Desarrollo", "Desarrollo"),
    TURNING_POINT("turning", "Punto de giro", "Desarrollo"),
    CRISIS("crisis", "Crisis", "Desarrollo"),
    CLIMAX("climax", "Clímax", "Clímax"),
    ENDING("ending", "Final", "Final")
}

data class GuidePlotBeat(
    val id: String,
    val slot: GuidePlotSlot,
    val title: String = "",
    val summary: String = "",
    val choiceId: String = "",
    val custom: Boolean = false
) {
    fun hasContent(): Boolean = title.isNotBlank() || summary.isNotBlank()
}

data class SnapshotChip(
    val icon: String,
    val label: String
)

data class SummaryRow(
    val label: String,
    val value: String,
    val stage: GuideStage
)

data class ThemeReminder(
    val titles: List<String>
) {
    val label: String
        get() = when (titles.size) {
            0 -> ""
            1 -> "Tema elegido: ${titles.first()}"
            else -> "Temas elegidos: ${titles.joinToString(" · ")}"
        }
}

/**
 * Punto de espina aceptado. El orden es el de [GuideSession.history].
 * No guarda ledger, effects ni assertions.
 */
data class HistoryEntry(
    val plotPointId: String,
    val boundSlots: Map<String, String> = emptyMap(),
    val needsReview: Boolean = false,
    val customPrompt: String? = null
)

data class GuideSession(
    val started: Boolean = false,
    val current: GuideStage = GuideStage.IDEA,
    val currentStepId: String = GuideIds.IDEA_TITLE,
    val answers: Map<String, GuideAnswer> = emptyMap(),
    val characters: List<GuideCharacterDraft> = emptyList(),
    val plotBeats: List<GuidePlotBeat> = emptyList(),
    val snapshotExpanded: Boolean = false,
    val nextId: Int = 1,
    val history: List<HistoryEntry> = emptyList(),
    val spineClosed: Boolean = false
) {
    val progressNumber: Int get() = LaboratoryFlow.index(this) + 1
    val progressTotal: Int get() = LaboratoryFlow.steps().size
    val progressFraction: Float get() = progressNumber / progressTotal.toFloat()
    val canGoBack: Boolean get() = started
    val canContinue: Boolean get() = started && LaboratoryFlow.next(this) != null
}

object GuideIds {
    const val CUSTOM = "__custom__"

    const val IDEA_TITLE = "idea.title"
    const val IDEA_TYPE = "idea.storyType"
    const val IDEA_NUCLEUS = "idea.nucleus"
    const val IDEA_THEMES = "idea.themes"
    const val IDEA_PREMISE = "idea.premise"

    const val PROTAGONIST_ARCHETYPE = "protagonist.archetype"
    const val PROTAGONIST_GOAL = "protagonist.goal"
    const val PROTAGONIST_MOTIVATION = "protagonist.motivation"
    const val PROTAGONIST_WEAKNESS = "protagonist.weakness"
    const val PROTAGONIST_INNER = "protagonist.innerConflict"
    const val PROTAGONIST_ARC = "protagonist.arc"

    const val WORLD_TYPE = "world.type"
    const val WORLD_SCALE = "world.scale"
    const val WORLD_PLACE = "world.place"
    const val WORLD_ELEMENTS = "world.elements"
    const val WORLD_RULES = "world.rules"

    const val CONFLICT_MAIN = "conflict.main"
    const val CONFLICT_WANT = "conflict.want"
    const val CONFLICT_BLOCK = "conflict.block"
    const val CONFLICT_STAKES = "conflict.stakes"
    const val CONFLICT_ANTAGONIST_MODEL = "conflict.antagonistModel"
    const val CONFLICT_ANTAGONIST_NAME = "conflict.antagonistName"
    const val CONFLICT_ANTAGONIST_GOAL = "conflict.antagonistGoal"
    const val CONFLICT_ANTAGONIST_MOTIVATION = "conflict.antagonistMotivation"
    const val CONFLICT_ANTAGONIST_METHOD = "conflict.antagonistMethod"
    const val CONFLICT_ANTAGONIST_RELATION = "conflict.antagonistRelation"

    const val CHARACTERS_NEEDED = "characters.needed"

    const val PLOT_TRIGGER = "plot.trigger"
    const val PLOT_INCIDENT = "plot.incident"
    const val PLOT_TURNING = "plot.turning"
    const val PLOT_CRISIS = "plot.crisis"

    const val CLIMAX_MOMENT = "climax.moment"
    const val CLIMAX_STAKES = "climax.stakes"
    const val CLIMAX_DECISION = "climax.decision"
    const val CLIMAX_PROVES = "climax.proves"
    const val CLIMAX_OUTCOME = "climax.outcome"

    const val ENDING_TYPE = "ending.type"
    const val ENDING_STATE = "ending.protagonistState"
    const val ENDING_CONFLICT = "ending.conflictResult"
    const val ENDING_ARC = "ending.arc"
    const val ENDING_CONSEQUENCES = "ending.consequences"
    const val ENDING_OPEN = "ending.open"

    const val BANK_STORY_TYPE = "storyType"
    const val BANK_NUCLEUS = "nucleus"
    const val BANK_THEME = "theme"
    const val BANK_ARCHETYPE = "archetype"
    const val BANK_GOAL = "goal"
    const val BANK_MOTIVATION = "motivation"
    const val BANK_WEAKNESS = "weakness"
    const val BANK_INNER = "innerConflict"
    const val BANK_ARC = "characterArc"
    const val BANK_WORLD = "worldType"
    const val BANK_SCALE = "worldScale"
    const val BANK_ELEMENTS = "worldElements"
    const val BANK_CONFLICT = "conflictMain"
    const val BANK_BLOCK = "conflictBlock"
    const val BANK_STAKES = "stakes"
    const val BANK_ANTAGONIST = "antagonistModel"
    const val BANK_NEEDED = "characterNeeded"
    const val BANK_TRIGGER = "plotTrigger"
    const val BANK_INCIDENT = "incitingIncident"
    const val BANK_TURNING = "turningPoint"
    const val BANK_CRISIS = "crisis"
    const val BANK_CLIMAX = "climaxMoment"
    const val BANK_ENDING = "endingType"
    const val BANK_ENDING_STATE = "endingState"
    const val BANK_FUNCTION = "narrativeFunction"
    const val BANK_PERSONALITY = "personalityTrait"
}
