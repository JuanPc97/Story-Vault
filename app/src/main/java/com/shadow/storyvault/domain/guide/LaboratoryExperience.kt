package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.OfferedPlotPoint
import com.shadow.storyvault.domain.laboratory.OpportunityKind
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.PlotStage
import com.shadow.storyvault.domain.laboratory.SuggesterResult
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.domain.narrative.RankedChoice
import com.shadow.storyvault.domain.narrative.RankedSections
import com.shadow.storyvault.domain.narrative.RecommendBand

enum class LaboratoryMode {
    FOUNDATION,
    CONSTRUCTION,
    REVIEW
}

data class ConstructionPrompt(
    val question: String,
    val why: String
)

data class FoundationLine(
    val label: String,
    val value: String
)

data class ReviewBeat(
    val label: String,
    val text: String?,
    val historyIndex: Int?,
    val missing: Boolean = false,
    val stage: PlotStage? = null
)

data class ReviewAct(
    val title: String,
    val beats: List<ReviewBeat>
)

data class ReviewOutline(
    val foundation: List<FoundationLine>,
    val acts: List<ReviewAct>,
    val warnings: List<String>
)

enum class ConstructionReveal {
    PRIMARY,
    MORE,
    ALL
}

data class ConstructionOption(
    val id: String,
    val title: String,
    val explanation: String,
    val offer: OfferedPlotPoint
)

data class SeatSupport(
    val suggestion: SuggesterResult,
    val title: String,
    val body: String
)

data class ConstructionDecision(
    val prompt: ConstructionPrompt,
    val recentThread: List<String>,
    val fullThread: List<String>,
    val primary: List<ConstructionOption>,
    val more: List<ConstructionOption>,
    val rest: List<ConstructionOption>,
    val seats: List<SeatSupport>,
    val lastAdded: String? = null,
    val causedByLast: Boolean = false,
    val openPaths: Boolean = false
) {
    val allOptions: List<ConstructionOption> = (primary + more + rest).distinctBy { it.id }

    fun visible(reveal: ConstructionReveal): List<ConstructionOption> = when (reveal) {
        ConstructionReveal.PRIMARY -> primary
        ConstructionReveal.MORE -> (primary + more).distinctBy { it.id }
        ConstructionReveal.ALL -> allOptions
    }

    fun hiddenCount(reveal: ConstructionReveal): Int =
        (allOptions.size - visible(reveal).size).coerceAtLeast(0)
}

/**
 * Representación de UI derivada de [GuideSession] + History.
 * No es una segunda sesión ni un segundo motor causal.
 */
object LaboratoryExperience {

    const val PRIMARY_LIMIT = 5

    val relationOptions: List<String> = listOf(
        "Antagonismo",
        "Rivalidad",
        "Admiración",
        "Protección",
        "Miedo"
    )

    val wantOptions: List<String> = listOf(
        "Superarlo",
        "Detenerlo",
        "Protegerlo",
        "Utilizarlo",
        "Otro"
    )

    fun modeOf(session: GuideSession): LaboratoryMode =
        modeOf(session.currentStepId)

    fun modeOf(stepId: String): LaboratoryMode = when (stepId) {
        LaboratoryFlow.STEP_CONSTRUCTION,
        LaboratoryFlow.STEP_CHARACTERS -> LaboratoryMode.CONSTRUCTION
        LaboratoryFlow.STEP_REVIEW -> LaboratoryMode.REVIEW
        else -> LaboratoryMode.FOUNDATION
    }

    fun isOptionalField(fieldId: String?): Boolean = when (fieldId) {
        GuideIds.IDEA_THEMES, GuideIds.WORLD_TYPE -> true
        else -> false
    }

    fun foundationSummary(session: GuideSession): List<FoundationLine> {
        val lines = mutableListOf<FoundationLine>()
        fun add(label: String, fieldId: String) {
            val value = ScriptGuide.displayValue(session, fieldId)
            if (value.isNotBlank()) lines += FoundationLine(label, value)
        }
        add("Título", GuideIds.IDEA_TITLE)
        add("Protagonista", GuideIds.PROTAGONIST_ARCHETYPE)
        add("Objetivo", GuideIds.PROTAGONIST_GOAL)
        add("Núcleo", GuideIds.IDEA_NUCLEUS)
        add("Género / tono", GuideIds.IDEA_TYPE)
        add("Temas", GuideIds.IDEA_THEMES)
        add("Mundo", GuideIds.WORLD_TYPE)
        return lines
    }

    fun storyTitle(session: GuideSession): String =
        ScriptGuide.displayValue(session, GuideIds.IDEA_TITLE).ifBlank { "Sin título" }

    fun constructionPrompt(
        session: GuideSession,
        kind: OpportunityKind? = leadingOpportunity(session)
    ): ConstructionPrompt {
        val goal = ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_GOAL)
            .ifBlank { "eso que persigue" }
        val last = session.history.lastOrNull()?.let { LaboratorySpine.historyPrompt(it) }
        return when (kind) {
            OpportunityKind.SECRET_UNSUSPECTED -> ConstructionPrompt(
                question = "¿Qué sale a la luz?",
                why = "Hay algo que el protagonista aún no sospecha."
            )
            OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN -> ConstructionPrompt(
                question = "¿Qué sale a la luz?",
                why = "La sospecha del protagonista deja de ser una intuición."
            )
            OpportunityKind.RELATION_UNTESTED -> ConstructionPrompt(
                question = "¿Qué cambia entre ellos?",
                why = "Una relación importante todavía no se ha puesto a prueba."
            )
            OpportunityKind.RELATION_STRAINED -> ConstructionPrompt(
                question = "¿Qué cambia entre ellos?",
                why = "El roce ya está en marcha y pide una consecuencia."
            )
            OpportunityKind.CHARACTER_KNOWS_MORE -> ConstructionPrompt(
                question = "¿Qué descubre?",
                why = "Alguien sabe más de lo que dice."
            )
            OpportunityKind.OPPOSITION_UNRESOLVED -> ConstructionPrompt(
                question = "¿Quién se interpone?",
                why = "La oposición sigue en pie y el protagonista tiene que enfrentarse a ella."
            )
            OpportunityKind.CONSEQUENCE_OPEN -> ConstructionPrompt(
                question = "¿Qué consecuencia deja esta decisión?",
                why = "Lo que acaba de ocurrir todavía no ha cobrado su precio."
            )
            OpportunityKind.GOAL_WITHOUT_OBSTACLE -> ConstructionPrompt(
                question = "¿Qué obliga al protagonista a actuar?",
                why = "El protagonista quiere $goal, pero todavía no hay un obstáculo claro."
            )
            null -> if (session.history.isEmpty()) {
                ConstructionPrompt(
                    question = "¿Qué pone la historia en movimiento?",
                    why = "La primera decisión convierte la fundación en un acontecimiento."
                )
            } else {
                ConstructionPrompt(
                    question = "¿Qué ocurre ahora?",
                    why = last?.let { "Viene de lo último que aceptaste." }
                        ?: "Sigue a partir de lo que ya has construido."
                )
            }
        }
    }

    fun leadingOpportunity(session: GuideSession): OpportunityKind? =
        ConstructionProgression.need(session).kind

    fun constructionNeed(session: GuideSession): ConstructionNeed =
        ConstructionProgression.need(session)

    fun storyThread(session: GuideSession): List<String> =
        session.history.map { LaboratorySpine.historyPrompt(it) }

    fun eventTitle(prompt: String): String {
        val sentence = prompt.trim().trimEnd('.', ' ', '\n')
        if (sentence.length <= 42) return sentence
        val beforeQue = Regex("""^(.*?)(?:,?\s+que\s)""", RegexOption.IGNORE_CASE)
            .find(sentence)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
        if (beforeQue != null && beforeQue.length in 10..48) return beforeQue
        val words = sentence.split(' ')
        val acc = StringBuilder()
        for (word in words) {
            if (acc.isNotEmpty() && acc.length + word.length + 1 > 40) break
            if (acc.isNotEmpty()) acc.append(' ')
            acc.append(word)
        }
        return acc.toString().ifBlank { sentence.take(42).trim() }
    }

    fun constructionDecision(
        session: GuideSession,
        focusKind: OpportunityKind? = ConstructionProgression.need(session).kind
    ): ConstructionDecision {
        val need = ConstructionProgression.need(session)
        val offers = Laboratory.offeredPlotPoints(session)
        val options = offers.map { offer ->
            val promptText = offer.point.beatLabel?.takeIf { it.isNotBlank() } ?: offer.point.prompt
            ConstructionOption(
                id = offer.point.id,
                title = eventTitle(promptText),
                explanation = offer.point.prompt,
                offer = offer
            )
        }
        val matching = if (focusKind == null) {
            emptyList()
        } else {
            options.filter { option ->
                focusKind in option.offer.point.opportunityKinds ||
                    option.offer.opportunityAffinity > 0
            }
        }
        val remainingPool = options.filter { option -> matching.none { it.id == option.id } }
        val primarySource = matching.ifEmpty { options }
        val filledPrimary = fillPrimary(primarySource, remainingPool)
        val leftover = options.filter { option -> filledPrimary.none { it.id == option.id } }
        val secondary = leftover.filter { bandOf(it) != RecommendBand.REST }
        val more: List<ConstructionOption>
        val rest: List<ConstructionOption>
        if (secondary.isNotEmpty()) {
            more = secondary
            rest = leftover.filter { bandOf(it) == RecommendBand.REST }
        } else {
            more = leftover.take(PRIMARY_LIMIT)
            rest = leftover.drop(more.size)
        }
        return ConstructionDecision(
            prompt = if (focusKind == need.kind) need.prompt else constructionPrompt(session, focusKind),
            recentThread = storyThread(session).takeLast(3),
            fullThread = storyThread(session),
            primary = filledPrimary,
            more = more,
            rest = rest,
            seats = Laboratory.suggest(session).map { seatSupport(it) },
            lastAdded = need.lastAdded,
            causedByLast = need.causedByLast,
            openPaths = need.openPaths
        )
    }

    fun visibleConstructionOptions(
        decision: ConstructionDecision,
        reveal: ConstructionReveal
    ): List<ConstructionOption> = decision.visible(reveal)

    private fun fillPrimary(
        preferred: List<ConstructionOption>,
        fallback: List<ConstructionOption>
    ): List<ConstructionOption> {
        if (preferred.isEmpty()) return fallback.take(PRIMARY_LIMIT)
        if (preferred.size >= 3 || fallback.isEmpty()) return preferred.take(PRIMARY_LIMIT)
        val needed = (3 - preferred.size).coerceAtLeast(0)
        return (preferred + fallback.take(needed)).distinctBy { it.id }.take(PRIMARY_LIMIT)
    }

    private fun bandOf(option: ConstructionOption): RecommendBand =
        option.offer.ranked?.band ?: RecommendBand.REST

    fun seatSupport(result: SuggesterResult): SeatSupport {
        val role = seatRoleLabel(result.seat)
        return SeatSupport(
            suggestion = result,
            title = "Puede ayudarte un $role",
            body = "Esta decisión tendría más sentido si existe alguien que ocupe ese papel junto al protagonista."
        )
    }

    fun seatRoleLabel(seat: NarrativeSeat?): String = when (seat) {
        NarrativeSeat.PROTAGONIST -> "protagonista"
        NarrativeSeat.MENTOR -> "mentor"
        NarrativeSeat.RIVAL -> "rival"
        NarrativeSeat.FRIEND -> "amigo"
        NarrativeSeat.ANTAGONIST -> "antagonista"
        NarrativeSeat.LOVE_INTEREST -> "interés romántico"
        NarrativeSeat.FAMILY -> "familiar"
        NarrativeSeat.AUTHORITY -> "figura de autoridad"
        null -> "personaje"
    }

    fun visibleChoiceIds(
        choices: List<GuideChoice>,
        ranked: List<RankedChoice>,
        sections: RankedSections,
        selectedIds: Collection<String>,
        expanded: Boolean,
        limit: Int = PRIMARY_LIMIT
    ): List<String> {
        val available = choices.map { it.id }.toSet()
        val selected = selectedIds.filter { it in available }
        if (expanded) {
            val rest = ranked.map { it.choice.id }.filter { it in available && it !in selected }
            val leftover = choices.map { it.id }.filter { it !in selected && it !in rest }
            return (selected + rest + leftover).distinct()
        }
        val rankedIds = if (sections.showRecommendations) {
            (sections.priority + sections.secondary + sections.rest).map { it.choice.id }
        } else {
            ranked.map { it.choice.id }.ifEmpty { choices.map { it.id } }
        }
        val primary = rankedIds.filter { it in available && it !in selected }.take(limit)
        return (selected + primary).distinct()
    }

    fun hiddenChoiceCount(
        choices: List<GuideChoice>,
        visibleIds: Collection<String>
    ): Int = (choices.map { it.id }.toSet() - visibleIds.toSet()).size

    fun visibleOffers(
        offers: List<OfferedPlotPoint>,
        expanded: Boolean,
        limit: Int = PRIMARY_LIMIT
    ): List<OfferedPlotPoint> = if (expanded) offers else offers.take(limit)

    fun storyOutline(session: GuideSession): StoryOutline =
        StoryOutlineBuilder.build(session)

    fun reviewOutline(session: GuideSession): ReviewOutline {
        val story = storyOutline(session)
        return ReviewOutline(
            foundation = foundationSummary(session),
            acts = story.acts.map { act ->
                ReviewAct(
                    title = act.title,
                    beats = act.entries.map { entry ->
                        ReviewBeat(
                            label = StoryOutlineBuilder.roleLabel(entry.role),
                            text = entry.title,
                            historyIndex = entry.historyIndex,
                            missing = false,
                            stage = null
                        )
                    }
                )
            },
            warnings = story.structuralNotes
                .filter { it.kind == StructuralNoteKind.MISSING }
                .map { it.text }
        )
    }

    fun rewindTo(session: GuideSession, keep: Int): GuideSession {
        var next = session
        val target = keep.coerceAtLeast(0)
        while (next.history.size > target) {
            next = Laboratory.dropLast(next)
        }
        return ScriptGuide.goToStep(next, LaboratoryFlow.STEP_CONSTRUCTION)
    }

    fun neededChoicesFor(seat: NarrativeSeat): List<GuideChoice> {
        val matches = GuideContent.bank(GuideIds.BANK_NEEDED).filter { seat in it.seats }
        return matches.ifEmpty { GuideContent.bank(GuideIds.BANK_NEEDED).take(PRIMARY_LIMIT) }
    }

    fun applySeatCharacter(
        session: GuideSession,
        choiceId: String,
        relation: String = "",
        want: String = ""
    ): GuideSession {
        var next = session
        if (choiceId != GuideIds.CUSTOM) {
            val needed = ScriptGuide.answerOf(next, GuideIds.CHARACTERS_NEEDED)
            if (choiceId !in needed.selectedIds) {
                next = ScriptGuide.toggleMulti(next, GuideIds.CHARACTERS_NEEDED, choiceId)
            }
        }
        next = ScriptGuide.addCharacterFromNeed(next, choiceId)
        val created = next.characters.lastOrNull { it.functionId == choiceId }
            ?: next.characters.lastOrNull()
        if (created != null && (relation.isNotBlank() || want.isNotBlank())) {
            next = ScriptGuide.updateCharacter(next, created.id) { character ->
                character.copy(
                    relationToProtagonist = relation.ifBlank { character.relationToProtagonist },
                    goal = want.ifBlank { character.goal }
                )
            }
        }
        return ScriptGuide.goToStep(next, LaboratoryFlow.STEP_CONSTRUCTION)
    }
}
