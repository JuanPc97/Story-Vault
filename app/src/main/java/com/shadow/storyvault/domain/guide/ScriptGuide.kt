package com.shadow.storyvault.domain.guide

object ScriptGuide {

    fun start(): GuideSession = GuideSession()

    fun begin(session: GuideSession): GuideSession {
        val first = LaboratoryFlow.first()
        return applyStep(session.copy(started = true), first)
    }

    fun backToIntro(session: GuideSession): GuideSession {
        val first = LaboratoryFlow.first()
        return session.copy(
            started = false,
            current = GuideStage.IDEA,
            currentStepId = first.id
        )
    }

    fun goNext(session: GuideSession): GuideSession {
        if (!session.started) return session
        val next = LaboratoryFlow.next(session) ?: return session
        return applyStep(session, next)
    }

    fun goBack(session: GuideSession): GuideSession {
        if (!session.started) return session
        val previous = LaboratoryFlow.previous(session) ?: return backToIntro(session)
        return applyStep(session, previous)
    }

    fun goTo(session: GuideSession, stage: GuideStage): GuideSession =
        applyStep(session.copy(started = true), LaboratoryFlow.firstOfStage(stage))

    fun goToStep(session: GuideSession, stepId: String): GuideSession {
        val step = LaboratoryFlow.stepOf(stepId) ?: return session
        return applyStep(session.copy(started = true), step)
    }

    private fun applyStep(session: GuideSession, step: LaboratoryStep): GuideSession =
        prepareStage(
            session.copy(
                currentStepId = step.id,
                current = LaboratoryFlow.stageOf(step)
            )
        )

    fun answerOf(session: GuideSession, fieldId: String): GuideAnswer =
        session.answers[fieldId] ?: GuideAnswer()

    fun selectSingle(session: GuideSession, fieldId: String, choiceId: String): GuideSession {
        val current = answerOf(session, fieldId)
        val next = when {
            choiceId == GuideIds.CUSTOM -> {
                if (current.usesCustom && current.selectedIds.isEmpty()) {
                    current.copy(usesCustom = false)
                } else {
                    current.copy(usesCustom = true, selectedIds = emptySet())
                }
            }
            choiceId in current.selectedIds && !current.usesCustom ->
                current.copy(selectedIds = emptySet())
            else -> current.copy(selectedIds = setOf(choiceId), usesCustom = false)
        }
        return writeAnswer(session, fieldId, next)
    }

    fun toggleMulti(
        session: GuideSession,
        fieldId: String,
        choiceId: String,
        max: Int? = GuideContent.field(fieldId)?.maxSelect
    ): GuideSession {
        val current = answerOf(session, fieldId)
        val next = if (choiceId == GuideIds.CUSTOM) {
            when {
                current.usesCustom -> current.copy(usesCustom = false)
                max != null && current.selectionCount >= max -> current
                else -> current.copy(usesCustom = true)
            }
        } else {
            val selected = current.selectedIds
            if (choiceId in selected) {
                current.copy(selectedIds = selected - choiceId)
            } else {
                val atMax = max != null && current.selectionCount >= max
                if (atMax) current else current.copy(selectedIds = selected + choiceId)
            }
        }
        return writeAnswer(session, fieldId, next)
    }

    fun setCustomText(session: GuideSession, fieldId: String, text: String): GuideSession {
        val current = answerOf(session, fieldId)
        return writeAnswer(session, fieldId, current.copy(customText = text, usesCustom = true))
    }

    fun setCustomDescription(session: GuideSession, fieldId: String, text: String): GuideSession {
        val current = answerOf(session, fieldId)
        return writeAnswer(session, fieldId, current.copy(customDescription = text, usesCustom = true))
    }

    fun setText(session: GuideSession, fieldId: String, text: String): GuideSession =
        writeAnswer(session, fieldId, answerOf(session, fieldId).copy(text = text))

    fun setFreeText(session: GuideSession, fieldId: String, text: String): GuideSession =
        setText(session, fieldId, text)

    fun updateCharacter(
        session: GuideSession,
        id: String,
        transform: (GuideCharacterDraft) -> GuideCharacterDraft
    ): GuideSession = session.copy(
        characters = session.characters.map { if (it.id == id) transform(it) else it }
    )

    fun addCharacter(session: GuideSession, role: GuideCharacterRole): GuideSession {
        val (next, id) = takeId(session)
        return next.copy(
            characters = next.characters + GuideCharacterDraft(id = id, role = role)
        )
    }

    fun addCharacterFromNeed(session: GuideSession, choiceId: String): GuideSession {
        if (choiceId == GuideIds.CUSTOM) return addCharacter(session, GuideCharacterRole.OTHER)
        if (session.characters.any { it.functionId == choiceId }) return session
        val choice = GuideContent.choice(GuideIds.BANK_NEEDED, choiceId) ?: return session
        val role = when (choiceId) {
            "protagonistNeed" -> GuideCharacterRole.PROTAGONIST
            "antagonistNeed" -> GuideCharacterRole.ANTAGONIST
            "bestFriend", "companion", "mentor", "unexpectedAlly", "allyNeed" -> GuideCharacterRole.ALLY
            else -> GuideCharacterRole.OTHER
        }
        if (role == GuideCharacterRole.PROTAGONIST) {
            val existing = session.characters.find { it.role == GuideCharacterRole.PROTAGONIST }
            if (existing != null) {
                return updateCharacter(session, existing.id) {
                    it.copy(
                        functionId = it.functionId.ifBlank { choice.id },
                        functionLabel = it.functionLabel.ifBlank { choice.title },
                        description = it.description.ifBlank { choice.description }
                    )
                }
            }
        }
        if (role == GuideCharacterRole.ANTAGONIST &&
            session.characters.any { it.role == GuideCharacterRole.ANTAGONIST }
        ) {
            val (next, id) = takeId(session)
            return next.copy(
                characters = next.characters + GuideCharacterDraft(
                    id = id,
                    role = GuideCharacterRole.OTHER,
                    functionId = choice.id,
                    functionLabel = choice.title,
                    description = choice.description
                )
            )
        }
        val existing = session.characters.find {
            it.role == role && role == GuideCharacterRole.ANTAGONIST && !it.hasContent()
        }
        if (existing != null) {
            return updateCharacter(session, existing.id) {
                it.copy(
                    functionId = choice.id,
                    functionLabel = choice.title,
                    description = it.description.ifBlank { choice.description }
                )
            }
        }
        val (next, id) = takeId(session)
        return next.copy(
            characters = next.characters + GuideCharacterDraft(
                id = id,
                role = role,
                functionId = choice.id,
                functionLabel = choice.title,
                description = choice.description
            )
        )
    }

    fun removeCharacter(session: GuideSession, id: String): GuideSession {
        val target = session.characters.find { it.id == id } ?: return session
        if (target.role == GuideCharacterRole.PROTAGONIST) return session
        return session.copy(characters = session.characters.filter { it.id != id })
    }

    fun updatePlotBeat(
        session: GuideSession,
        id: String,
        transform: (GuidePlotBeat) -> GuidePlotBeat
    ): GuideSession = session.copy(
        plotBeats = session.plotBeats.map { if (it.id == id) transform(it) else it }
    )

    fun addDevelopment(session: GuideSession): GuideSession {
        val (next, id) = takeId(session)
        return next.copy(
            plotBeats = next.plotBeats + GuidePlotBeat(id = id, slot = GuidePlotSlot.DEVELOPMENT)
        )
    }

    fun addDevelopmentFromChoice(session: GuideSession, choiceId: String): GuideSession {
        val choice = GuideContent.choice(GuideIds.BANK_BLOCK, choiceId) ?: return addDevelopment(session)
        val (next, id) = takeId(session)
        return next.copy(
            plotBeats = next.plotBeats + GuidePlotBeat(
                id = id,
                slot = GuidePlotSlot.DEVELOPMENT,
                title = choice.title,
                summary = choice.description,
                choiceId = choice.id
            )
        )
    }

    fun applyBeatSuggestion(
        session: GuideSession,
        slot: GuidePlotSlot,
        bankId: String,
        choiceId: String
    ): GuideSession {
        val choice = GuideContent.choice(bankId, choiceId) ?: return session
        val target = session.plotBeats.find { it.slot == slot } ?: return session
        if (target.hasContent()) return session
        return updatePlotBeat(session, target.id) {
            it.copy(title = choice.title, summary = choice.description, choiceId = choice.id)
        }
    }

    fun removePlotBeat(session: GuideSession, id: String): GuideSession {
        val target = session.plotBeats.find { it.id == id } ?: return session
        if (target.slot != GuidePlotSlot.DEVELOPMENT) return session
        return session.copy(plotBeats = session.plotBeats.filter { it.id != id })
    }

    fun setSnapshotExpanded(session: GuideSession, expanded: Boolean): GuideSession =
        session.copy(snapshotExpanded = expanded)

    fun resolvedChoiceLabel(session: GuideSession, fieldId: String): String {
        val field = GuideContent.field(fieldId) ?: return ""
        val answer = answerOf(session, fieldId)
        val fromBank = field.bankId
            ?.let { bankId ->
                answer.selectedIds.mapNotNull { GuideContent.choice(bankId, it) }
            }
            .orEmpty()
        val bankText = fromBank.joinToString(" · ") { it.title }
        val custom = answer.customText.trim()
        val customNote = answer.customDescription.trim()
        val customLabel = when {
            custom.isNotBlank() && customNote.isNotBlank() -> "$custom. $customNote"
            custom.isNotBlank() -> custom
            customNote.isNotBlank() -> customNote
            else -> ""
        }
        return when {
            answer.usesCustom && customLabel.isNotBlank() && bankText.isNotBlank() ->
                "$bankText · $customLabel"
            answer.usesCustom && customLabel.isNotBlank() -> customLabel
            answer.usesCustom -> "Mi opción"
            bankText.isNotBlank() -> bankText
            else -> ""
        }
    }

    fun themeReminder(session: GuideSession): ThemeReminder {
        val answer = answerOf(session, GuideIds.IDEA_THEMES)
        val titles = answer.selectedIds.mapNotNull { id ->
            GuideContent.choice(GuideIds.BANK_THEME, id)?.title
        } + listOfNotNull(
            answer.customText.trim().takeIf { answer.usesCustom && it.isNotBlank() }
        )
        return ThemeReminder(titles)
    }

    fun resolvedChoiceIcon(session: GuideSession, fieldId: String): String {
        val field = GuideContent.field(fieldId) ?: return ""
        val answer = answerOf(session, fieldId)
        if (answer.usesCustom && answer.selectedIds.isEmpty()) return "✏️"
        val first = field.bankId?.let { bankId ->
            answer.selectedIds.firstNotNullOfOrNull { GuideContent.choice(bankId, it) }
        }
        return first?.icon.orEmpty()
    }

    fun resolvedText(session: GuideSession, fieldId: String): String {
        val own = answerOf(session, fieldId).text.trim()
        if (own.isNotBlank()) return own
        val reference = GuideContent.field(fieldId)?.referenceFieldId ?: return ""
        return displayValue(session, reference)
    }

    fun displayValue(session: GuideSession, fieldId: String): String {
        val field = GuideContent.field(fieldId) ?: return answerOf(session, fieldId).text.trim()
        val answer = answerOf(session, fieldId)
        return when (field.type) {
            GuideFieldType.FREE_TEXT -> answer.text.trim().ifBlank {
                field.referenceFieldId?.let { displayValue(session, it) }.orEmpty()
            }
            GuideFieldType.SINGLE_SELECT,
            GuideFieldType.MULTI_SELECT -> resolvedChoiceLabel(session, fieldId)
            GuideFieldType.SELECT_PLUS_TEXT -> {
                val label = resolvedChoiceLabel(session, fieldId)
                val extra = answer.text.trim()
                when {
                    label.isNotBlank() && extra.isNotBlank() -> "$label. $extra"
                    extra.isNotBlank() -> extra
                    else -> label
                }
            }
        }
    }

    fun snapshot(session: GuideSession): List<SnapshotChip> {
        val chips = mutableListOf<SnapshotChip>()
        fun add(fieldId: String) {
            val label = resolvedChoiceLabel(session, fieldId).ifBlank {
                answerOf(session, fieldId).text.trim()
            }
            if (label.isBlank()) return
            val icon = resolvedChoiceIcon(session, fieldId).ifBlank { "•" }
            chips += SnapshotChip(icon, label)
        }
        add(GuideIds.IDEA_TYPE)
        add(GuideIds.IDEA_NUCLEUS)
        add(GuideIds.PROTAGONIST_ARCHETYPE)
        add(GuideIds.PROTAGONIST_GOAL)
        add(GuideIds.WORLD_TYPE)
        add(GuideIds.CONFLICT_MAIN)
        add(GuideIds.ENDING_TYPE)
        val title = answerOf(session, GuideIds.IDEA_TITLE).text.trim()
        if (title.isNotBlank()) {
            chips.add(0, SnapshotChip("📖", title))
        }
        return chips
    }

    fun summary(session: GuideSession): List<SummaryRow> {
        val rows = mutableListOf<SummaryRow>()
        fun row(label: String, value: String, stage: GuideStage) {
            if (value.isNotBlank()) rows += SummaryRow(label, value, stage)
        }

        row("Título", displayValue(session, GuideIds.IDEA_TITLE), GuideStage.IDEA)
        row("Tipo", displayValue(session, GuideIds.IDEA_TYPE), GuideStage.IDEA)
        row("Núcleo", displayValue(session, GuideIds.IDEA_NUCLEUS), GuideStage.IDEA)
        row("Temas", displayValue(session, GuideIds.IDEA_THEMES), GuideStage.IDEA)
        row("Premisa", displayValue(session, GuideIds.IDEA_PREMISE), GuideStage.IDEA)

        row("Arquetipo", displayValue(session, GuideIds.PROTAGONIST_ARCHETYPE), GuideStage.PROTAGONIST)
        row("Objetivo", displayValue(session, GuideIds.PROTAGONIST_GOAL), GuideStage.PROTAGONIST)
        row("Motivación", displayValue(session, GuideIds.PROTAGONIST_MOTIVATION), GuideStage.PROTAGONIST)
        row("Debilidad", displayValue(session, GuideIds.PROTAGONIST_WEAKNESS), GuideStage.PROTAGONIST)
        row("Conflicto interno", displayValue(session, GuideIds.PROTAGONIST_INNER), GuideStage.PROTAGONIST)
        row("Evolución del protagonista", displayValue(session, GuideIds.PROTAGONIST_ARC), GuideStage.PROTAGONIST)

        row("Mundo", displayValue(session, GuideIds.WORLD_TYPE), GuideStage.WORLD)
        row("Escala", displayValue(session, GuideIds.WORLD_SCALE), GuideStage.WORLD)
        row("Lugar principal", displayValue(session, GuideIds.WORLD_PLACE), GuideStage.WORLD)
        row("Elementos especiales", displayValue(session, GuideIds.WORLD_ELEMENTS), GuideStage.WORLD)
        val elementsCustom = answerOf(session, GuideIds.WORLD_ELEMENTS).customText.trim()
        if (elementsCustom.isNotBlank() && displayValue(session, GuideIds.WORLD_ELEMENTS).contains(elementsCustom).not()) {
            row("Elemento propio", elementsCustom, GuideStage.WORLD)
        }
        row("Reglas importantes", displayValue(session, GuideIds.WORLD_RULES), GuideStage.WORLD)

        row("Conflicto", displayValue(session, GuideIds.CONFLICT_MAIN), GuideStage.CONFLICT)
        row("Qué quiere", displayValue(session, GuideIds.CONFLICT_WANT), GuideStage.CONFLICT)
        row("Qué se lo impide", displayValue(session, GuideIds.CONFLICT_BLOCK), GuideStage.CONFLICT)
        row("Qué está en juego", displayValue(session, GuideIds.CONFLICT_STAKES), GuideStage.CONFLICT)
        row("Modelo de antagonismo", displayValue(session, GuideIds.CONFLICT_ANTAGONIST_MODEL), GuideStage.CONFLICT)
        row("Método de la oposición", displayValue(session, GuideIds.CONFLICT_ANTAGONIST_METHOD), GuideStage.CONFLICT)

        row("Funciones pensadas", displayValue(session, GuideIds.CHARACTERS_NEEDED), GuideStage.CHARACTERS)

        session.characters.filter { it.hasContent() }.forEach { character ->
            val parts = listOfNotNull(
                character.name.trim().ifBlank { null },
                character.functionLabel.trim().ifBlank { null },
                character.description.trim().ifBlank { null },
                character.personality.trim().takeIf { it.isNotBlank() }?.let { "Personalidad: $it" },
                character.goal.trim().takeIf { it.isNotBlank() }?.let { "Objetivo: $it" },
                character.motivation.trim().takeIf { it.isNotBlank() }?.let { "Motivación: $it" },
                character.relationToProtagonist.trim().takeIf { it.isNotBlank() }?.let { "Relación: $it" },
                character.possibleArc.trim().takeIf { it.isNotBlank() }?.let { "Arco: $it" }
            )
            if (parts.isNotEmpty()) {
                row(character.role.label, parts.joinToString("\n"), GuideStage.CHARACTERS)
            }
        }

        row("Detonante", displayValue(session, GuideIds.PLOT_TRIGGER), GuideStage.PLOT)
        row("Incidente detonante", displayValue(session, GuideIds.PLOT_INCIDENT), GuideStage.PLOT)
        row("Giro", displayValue(session, GuideIds.PLOT_TURNING), GuideStage.PLOT)
        row("Crisis", displayValue(session, GuideIds.PLOT_CRISIS), GuideStage.PLOT)

        session.plotBeats.filter { it.hasContent() }.forEach { beat ->
            val value = listOf(beat.title.trim(), beat.summary.trim())
                .filter { it.isNotBlank() }
                .joinToString(". ")
            row(beat.slot.label, value, GuideStage.PLOT)
        }

        row("Momento decisivo", displayValue(session, GuideIds.CLIMAX_MOMENT), GuideStage.CLIMAX)
        row("En juego en el clímax", displayValue(session, GuideIds.CLIMAX_STAKES), GuideStage.CLIMAX)
        row("Decisión", displayValue(session, GuideIds.CLIMAX_DECISION), GuideStage.CLIMAX)
        row("Qué demuestra", displayValue(session, GuideIds.CLIMAX_PROVES), GuideStage.CLIMAX)
        row("Resultado del clímax", displayValue(session, GuideIds.CLIMAX_OUTCOME), GuideStage.CLIMAX)

        row("Tipo de final", displayValue(session, GuideIds.ENDING_TYPE), GuideStage.ENDING)
        row("Estado del protagonista", displayValue(session, GuideIds.ENDING_STATE), GuideStage.ENDING)
        row("Resultado del conflicto", displayValue(session, GuideIds.ENDING_CONFLICT), GuideStage.ENDING)
        row("Evolución final", displayValue(session, GuideIds.ENDING_ARC), GuideStage.ENDING)
        row("Consecuencias", displayValue(session, GuideIds.ENDING_CONSEQUENCES), GuideStage.ENDING)
        row("Elementos abiertos", displayValue(session, GuideIds.ENDING_OPEN), GuideStage.ENDING)
        return rows
    }

    fun summaryText(session: GuideSession): String {
        val rows = summary(session)
        if (rows.isEmpty()) return ""
        return buildString {
            var lastStage: GuideStage? = null
            rows.forEach { row ->
                if (row.stage != lastStage) {
                    if (isNotEmpty()) appendLine()
                    appendLine(row.stage.label)
                    lastStage = row.stage
                }
                appendLine(row.label)
                appendLine(row.value)
                appendLine()
            }
        }.trim()
    }

    fun prepareStage(session: GuideSession): GuideSession {
        var next = session
        if (next.current == GuideStage.CHARACTERS || next.current == GuideStage.SUMMARY) {
            next = ensureCharacters(next)
        }
        if (next.current == GuideStage.PLOT || next.current == GuideStage.SUMMARY) {
            next = ensurePlot(next)
        }
        return next
    }

    internal fun writeAnswer(
        session: GuideSession,
        fieldId: String,
        answer: GuideAnswer
    ): GuideSession = session.copy(answers = session.answers + (fieldId to answer))

    internal fun takeId(session: GuideSession): Pair<GuideSession, String> =
        session.copy(nextId = session.nextId + 1) to "g-${session.nextId}"

    internal fun ensureCharacters(session: GuideSession): GuideSession {
        var next = session
        if (next.characters.none { it.role == GuideCharacterRole.PROTAGONIST }) {
            val (updated, id) = takeId(next)
            next = updated.copy(
                characters = updated.characters + GuideCharacterDraft(
                    id = id,
                    role = GuideCharacterRole.PROTAGONIST,
                    description = resolvedChoiceLabel(updated, GuideIds.PROTAGONIST_ARCHETYPE),
                    goal = displayValue(updated, GuideIds.PROTAGONIST_GOAL),
                    motivation = displayValue(updated, GuideIds.PROTAGONIST_MOTIVATION)
                )
            )
        } else {
            next = next.copy(
                characters = next.characters.map { character ->
                    if (character.role != GuideCharacterRole.PROTAGONIST) character
                    else character.copy(
                        description = character.description.ifBlank {
                            resolvedChoiceLabel(next, GuideIds.PROTAGONIST_ARCHETYPE)
                        },
                        goal = character.goal.ifBlank { displayValue(next, GuideIds.PROTAGONIST_GOAL) },
                        motivation = character.motivation.ifBlank {
                            displayValue(next, GuideIds.PROTAGONIST_MOTIVATION)
                        }
                    )
                }
            )
        }
        if (next.characters.none { it.role == GuideCharacterRole.ANTAGONIST }) {
            val (updated, id) = takeId(next)
            next = updated.copy(
                characters = updated.characters + GuideCharacterDraft(
                    id = id,
                    role = GuideCharacterRole.ANTAGONIST,
                    name = displayValue(updated, GuideIds.CONFLICT_ANTAGONIST_NAME),
                    goal = displayValue(updated, GuideIds.CONFLICT_ANTAGONIST_GOAL),
                    motivation = displayValue(updated, GuideIds.CONFLICT_ANTAGONIST_MOTIVATION),
                    relationToProtagonist = displayValue(updated, GuideIds.CONFLICT_ANTAGONIST_RELATION)
                )
            )
        } else {
            next = next.copy(
                characters = next.characters.map { character ->
                    if (character.role != GuideCharacterRole.ANTAGONIST) character
                    else character.copy(
                        name = character.name.ifBlank {
                            displayValue(next, GuideIds.CONFLICT_ANTAGONIST_NAME)
                        },
                        goal = character.goal.ifBlank {
                            displayValue(next, GuideIds.CONFLICT_ANTAGONIST_GOAL)
                        },
                        motivation = character.motivation.ifBlank {
                            displayValue(next, GuideIds.CONFLICT_ANTAGONIST_MOTIVATION)
                        },
                        relationToProtagonist = character.relationToProtagonist.ifBlank {
                            displayValue(next, GuideIds.CONFLICT_ANTAGONIST_RELATION)
                        }
                    )
                }
            )
        }
        return next
    }

    internal fun ensurePlot(session: GuideSession): GuideSession {
        var next = session
        val required = listOf(
            GuidePlotSlot.OPENING,
            GuidePlotSlot.TURNING_POINT,
            GuidePlotSlot.CRISIS
        )
        required.forEach { slot ->
            if (next.plotBeats.none { it.slot == slot }) {
                val (updated, id) = takeId(next)
                next = updated.copy(plotBeats = updated.plotBeats + GuidePlotBeat(id = id, slot = slot))
            }
        }
        if (next.plotBeats.none { it.slot == GuidePlotSlot.DEVELOPMENT }) {
            val (updated, id) = takeId(next)
            next = updated.copy(
                plotBeats = updated.plotBeats + GuidePlotBeat(id = id, slot = GuidePlotSlot.DEVELOPMENT)
            )
        }
        return next.copy(plotBeats = sortBeats(next.plotBeats))
    }

    private fun sortBeats(beats: List<GuidePlotBeat>): List<GuidePlotBeat> =
        beats.sortedWith(compareBy<GuidePlotBeat> { it.slot.ordinal }.thenBy { it.id })
}
