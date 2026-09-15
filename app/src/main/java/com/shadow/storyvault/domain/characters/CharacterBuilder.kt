package com.shadow.storyvault.domain.characters

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.narrative.NarrativeBank
import kotlin.random.Random

object CharacterCreateGate {
    fun accept(creating: Boolean): Boolean = !creating
}

object CharacterBuilder {

    const val UNNAMED = "Personaje sin nombre"
    const val SEARCH_FROM = 8

    fun start(): CharacterBuilderDraft = CharacterBuilderDraft()

    fun setName(draft: CharacterBuilderDraft, name: String): CharacterBuilderDraft =
        draft.copy(name = name)

    fun goNext(draft: CharacterBuilderDraft): CharacterBuilderDraft {
        if (draft.showingResult) return draft
        val next = CharacterBuilderStep.entries.getOrNull(draft.step.ordinal + 1)
        return if (next == null) draft.copy(showingResult = true) else draft.copy(step = next)
    }

    fun goBack(draft: CharacterBuilderDraft): CharacterBuilderDraft {
        if (draft.showingResult) return draft.copy(showingResult = false)
        val previous = CharacterBuilderStep.entries.getOrNull(draft.step.ordinal - 1) ?: return draft
        return draft.copy(step = previous)
    }

    fun goTo(draft: CharacterBuilderDraft, step: CharacterBuilderStep): CharacterBuilderDraft =
        draft.copy(step = step, showingResult = false)

    fun skip(draft: CharacterBuilderDraft): CharacterBuilderDraft = goNext(draft)

    fun continueEditing(draft: CharacterBuilderDraft): CharacterBuilderDraft =
        draft.copy(showingResult = false)

    fun showResult(draft: CharacterBuilderDraft): CharacterBuilderDraft =
        draft.copy(showingResult = true)

    fun toggleFunction(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(function = toggleMulti(draft.function, choiceId))

    fun setCustomFunction(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(function = draft.function.copy(customText = text, usesCustom = true))

    fun selectArchetype(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(archetype = selectSingle(draft.archetype, choiceId))

    fun setCustomArchetype(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(archetype = draft.archetype.copy(customText = text, usesCustom = true))

    fun setCustomArchetypeDescription(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(archetype = draft.archetype.copy(customDescription = text, usesCustom = true))

    fun selectGoal(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(goal = selectKeepCustom(draft.goal, choiceId))

    fun setCustomGoal(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(goal = draft.goal.copy(customText = text, usesCustom = true))

    fun selectMotivation(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(motivation = selectKeepCustom(draft.motivation, choiceId))

    fun setCustomMotivation(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(motivation = draft.motivation.copy(customText = text, usesCustom = true))

    fun togglePersonality(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft {
        if (choiceId == CharacterBuilderIds.CUSTOM) {
            val current = draft.personality
            return draft.copy(
                personality = current.copy(
                    usesCustom = !current.usesCustom,
                    customText = if (current.usesCustom) "" else current.customText
                )
            )
        }
        return draft.copy(personality = toggleMulti(draft.personality, choiceId, allowCustomTogether = true))
    }

    fun setCustomPersonality(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(personality = draft.personality.copy(customText = text, usesCustom = true))

    fun selectWeakness(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(weakness = selectKeepCustom(draft.weakness, choiceId))

    fun setCustomWeakness(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(weakness = draft.weakness.copy(customText = text, usesCustom = true))

    fun selectInner(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft =
        draft.copy(innerConflict = selectKeepCustom(draft.innerConflict, choiceId))

    fun setCustomInner(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(innerConflict = draft.innerConflict.copy(customText = text, usesCustom = true))

    fun selectArc(draft: CharacterBuilderDraft, choiceId: String): CharacterBuilderDraft {
        if (choiceId == CharacterBuilderIds.NO_ARC) {
            val clearing = draft.noArc
            return draft.copy(
                noArc = !clearing,
                arc = if (clearing) draft.arc else CharacterBuilderPick()
            )
        }
        return draft.copy(arc = selectSingle(draft.arc, choiceId), noArc = false)
    }

    fun setCustomArc(draft: CharacterBuilderDraft, text: String): CharacterBuilderDraft =
        draft.copy(arc = draft.arc.copy(customText = text, usesCustom = true), noArc = false)

    fun rollSurprise(random: Random = Random.Default): CharacterBuilderSurprise {
        val functions = NarrativeBank.bank(GuideIds.BANK_FUNCTION)
        val archetypes = NarrativeBank.bank(GuideIds.BANK_ARCHETYPE)
        val goals = NarrativeBank.bank(GuideIds.BANK_GOAL)
        val motivations = NarrativeBank.bank(GuideIds.BANK_MOTIVATION)
        val traits = NarrativeBank.bank(GuideIds.BANK_PERSONALITY)
        val weaknesses = NarrativeBank.bank(GuideIds.BANK_WEAKNESS)
        val inners = NarrativeBank.bank(GuideIds.BANK_INNER)
        val arcs = NarrativeBank.bank(GuideIds.BANK_ARC)
        val traitCount = random.nextInt(2, 4).coerceAtMost(traits.size)
        return CharacterBuilderSurprise(
            functionIds = setOf(functions.random(random).id),
            archetypeId = archetypes.random(random).id,
            goalId = goals.random(random).id,
            motivationId = motivations.random(random).id,
            personalityIds = traits.shuffled(random).take(traitCount).map { it.id }.toSet(),
            weaknessId = weaknesses.random(random).id,
            innerId = inners.random(random).id,
            arcId = arcs.random(random).id
        )
    }

    fun previewSurprise(draft: CharacterBuilderDraft, surprise: CharacterBuilderSurprise): CharacterBuilderDraft =
        draft.copy(surprise = surprise)

    fun dismissSurprise(draft: CharacterBuilderDraft): CharacterBuilderDraft =
        draft.copy(surprise = null)

    fun applySurprise(
        draft: CharacterBuilderDraft,
        surprise: CharacterBuilderSurprise? = draft.surprise
    ): CharacterBuilderDraft {
        val roll = surprise ?: return draft
        return draft.copy(
            surprise = null,
            function = CharacterBuilderPick(ids = roll.functionIds),
            archetype = CharacterBuilderPick(ids = setOf(roll.archetypeId)),
            goal = CharacterBuilderPick(ids = setOf(roll.goalId)),
            motivation = CharacterBuilderPick(ids = setOf(roll.motivationId)),
            personality = CharacterBuilderPick(ids = roll.personalityIds),
            weakness = CharacterBuilderPick(ids = setOf(roll.weaknessId)),
            innerConflict = CharacterBuilderPick(ids = setOf(roll.innerId)),
            arc = CharacterBuilderPick(ids = setOf(roll.arcId)),
            noArc = false
        )
    }

    fun surpriseUsesOnlyBank(surprise: CharacterBuilderSurprise): Boolean {
        fun exists(bankId: String, id: String) = NarrativeBank.choice(bankId, id) != null
        return surprise.functionIds.all { exists(GuideIds.BANK_FUNCTION, it) } &&
            exists(GuideIds.BANK_ARCHETYPE, surprise.archetypeId) &&
            exists(GuideIds.BANK_GOAL, surprise.goalId) &&
            exists(GuideIds.BANK_MOTIVATION, surprise.motivationId) &&
            surprise.personalityIds.all { exists(GuideIds.BANK_PERSONALITY, it) } &&
            exists(GuideIds.BANK_WEAKNESS, surprise.weaknessId) &&
            exists(GuideIds.BANK_INNER, surprise.innerId) &&
            exists(GuideIds.BANK_ARC, surprise.arcId)
    }

    fun suggestions(draft: CharacterBuilderDraft, targetBankId: String): List<GuideChoice> {
        val selected = selectedChoices(draft)
        val exclude = when (targetBankId) {
            GuideIds.BANK_FUNCTION -> draft.function.ids
            GuideIds.BANK_ARCHETYPE -> draft.archetype.ids
            GuideIds.BANK_GOAL -> draft.goal.ids
            GuideIds.BANK_MOTIVATION -> draft.motivation.ids
            GuideIds.BANK_PERSONALITY -> draft.personality.ids
            GuideIds.BANK_WEAKNESS -> draft.weakness.ids
            GuideIds.BANK_INNER -> draft.innerConflict.ids
            GuideIds.BANK_ARC -> draft.arc.ids
            else -> emptySet()
        }
        return NarrativeBank.relatedSuggestions(selected, targetBankId, exclude)
    }

    fun snapshot(draft: CharacterBuilderDraft): CharacterBuilderSnapshot =
        CharacterBuilderSnapshot(
            name = draft.displayName,
            role = draft.function.display(::functionOf),
            archetype = draft.archetype.display(::archetypeOf),
            goal = draft.goal.display(::goalOf),
            motivation = draft.motivation.display(::motivationOf),
            weakness = draft.weakness.display(::weaknessOf),
            traits = draft.personality.display(::traitOf)
        )

    fun resultCard(draft: CharacterBuilderDraft): CharacterBuilderCard =
        CharacterBuilderCard(
            name = draft.displayName,
            role = draft.function.display(::functionOf),
            archetype = archetypeLine(draft),
            goal = draft.goal.display(::goalOf),
            motivation = draft.motivation.display(::motivationOf),
            personality = draft.personality.display(::traitOf),
            weakness = draft.weakness.display(::weaknessOf),
            innerConflict = draft.innerConflict.display(::innerOf),
            arc = arcLine(draft)
        )

    /**
     * Convierte el borrador a un [Character] existente. Solo campos actuales.
     * Sin migración Room. Lo que no cabe va a descripción o notas.
     */
    fun toCharacter(draft: CharacterBuilderDraft, projectId: String, id: String): Character {
        val card = resultCard(draft)
        val notes = buildList {
            card.innerConflict.takeIf { it.isNotBlank() }?.let { add("Conflicto interno: $it") }
        }.joinToString("\n")
        return Character(
            id = id,
            projectId = projectId,
            name = card.name,
            imagePath = null,
            age = null,
            role = card.role.ifBlank { null },
            description = card.archetype,
            personality = card.personality,
            goal = card.goal,
            motivation = card.motivation,
            fear = card.weakness,
            arc = if (draft.noArc) "" else card.arc,
            notes = notes
        )
    }

    /**
     * Preparado para un futuro «Editar con ayuda». No se usa aún:
     * rellena texto libre porque los ids del banco no se persisten.
     */
    fun fromExisting(character: Character): CharacterBuilderDraft =
        CharacterBuilderDraft(
            name = character.name,
            function = pickFromText(character.role.orEmpty()),
            archetype = pickFromText(character.description),
            goal = pickFromText(character.goal),
            motivation = pickFromText(character.motivation),
            personality = pickFromText(character.personality),
            weakness = pickFromText(character.fear),
            innerConflict = pickFromText(innerFromNotes(character.notes)),
            arc = pickFromText(character.arc),
            noArc = character.arc.isBlank(),
            sourceCharacterId = character.id
        )

    private fun pickFromText(text: String): CharacterBuilderPick {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return CharacterBuilderPick()
        return CharacterBuilderPick(usesCustom = true, customText = trimmed)
    }

    private fun innerFromNotes(notes: String): String {
        val prefix = "Conflicto interno:"
        return notes.lineSequence()
            .firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.trim()
            .orEmpty()
    }

    private fun selectedChoices(draft: CharacterBuilderDraft): List<GuideChoice> =
        buildList {
            draft.function.ids.forEach { functionOf(it)?.let(::add) }
            draft.archetype.ids.forEach { archetypeOf(it)?.let(::add) }
            draft.goal.ids.forEach { goalOf(it)?.let(::add) }
            draft.motivation.ids.forEach { motivationOf(it)?.let(::add) }
            draft.personality.ids.forEach { traitOf(it)?.let(::add) }
            draft.weakness.ids.forEach { weaknessOf(it)?.let(::add) }
            draft.innerConflict.ids.forEach { innerOf(it)?.let(::add) }
            draft.arc.ids.forEach { arcOf(it)?.let(::add) }
        }

    private fun archetypeLine(draft: CharacterBuilderDraft): String {
        val choice = draft.archetype.ids.firstOrNull()?.let(::archetypeOf)
        val bank = if (choice != null) {
            listOf(choice.title, choice.description).filter { it.isNotBlank() }.joinToString(". ")
        } else {
            ""
        }
        val custom = draft.archetype.customLabel().orEmpty()
        return listOf(bank, custom).filter { it.isNotBlank() }.joinToString(" · ")
    }

    private fun arcLine(draft: CharacterBuilderDraft): String =
        if (draft.noArc) "Sin arco definido todavía" else draft.arc.display(::arcOf)

    private fun functionOf(id: String) = NarrativeBank.choice(GuideIds.BANK_FUNCTION, id)
    private fun archetypeOf(id: String) = NarrativeBank.choice(GuideIds.BANK_ARCHETYPE, id)
    private fun goalOf(id: String) = NarrativeBank.choice(GuideIds.BANK_GOAL, id)
    private fun motivationOf(id: String) = NarrativeBank.choice(GuideIds.BANK_MOTIVATION, id)
    private fun traitOf(id: String) = NarrativeBank.choice(GuideIds.BANK_PERSONALITY, id)
    private fun weaknessOf(id: String) = NarrativeBank.choice(GuideIds.BANK_WEAKNESS, id)
    private fun innerOf(id: String) = NarrativeBank.choice(GuideIds.BANK_INNER, id)
    private fun arcOf(id: String) = NarrativeBank.choice(GuideIds.BANK_ARC, id)

    private fun selectSingle(pick: CharacterBuilderPick, choiceId: String): CharacterBuilderPick =
        when {
            choiceId == CharacterBuilderIds.CUSTOM -> {
                if (pick.usesCustom && pick.ids.isEmpty()) {
                    pick.copy(usesCustom = false)
                } else {
                    pick.copy(usesCustom = true, ids = emptySet())
                }
            }
            choiceId in pick.ids && !pick.usesCustom -> pick.copy(ids = emptySet())
            else -> pick.copy(ids = setOf(choiceId), usesCustom = false)
        }

    private fun selectKeepCustom(pick: CharacterBuilderPick, choiceId: String): CharacterBuilderPick =
        when {
            choiceId == CharacterBuilderIds.CUSTOM -> pick.copy(usesCustom = !pick.usesCustom)
            choiceId in pick.ids -> pick.copy(ids = emptySet())
            else -> pick.copy(ids = setOf(choiceId))
        }

    private fun toggleMulti(
        pick: CharacterBuilderPick,
        choiceId: String,
        allowCustomTogether: Boolean = false
    ): CharacterBuilderPick =
        if (choiceId == CharacterBuilderIds.CUSTOM) {
            pick.copy(usesCustom = !pick.usesCustom)
        } else {
            val ids = if (choiceId in pick.ids) pick.ids - choiceId else pick.ids + choiceId
            if (allowCustomTogether) pick.copy(ids = ids) else pick.copy(ids = ids)
        }
}
