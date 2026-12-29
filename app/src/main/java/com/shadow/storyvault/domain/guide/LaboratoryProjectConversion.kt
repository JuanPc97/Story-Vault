package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.laboratory.EntityKind
import com.shadow.storyvault.domain.laboratory.GoalStatus
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.LedgerIds
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.Predicate
import com.shadow.storyvault.domain.laboratory.RelatedType

/**
 * Puente Laboratorio → Project.
 * History decide qué ocurre y en qué orden.
 * StoryOutline decide el acto.
 * PlotStage no gobierna la estructura del proyecto: solo sesga ofertas en Construcción.
 */
object LaboratoryProjectConversion {

    fun convertibleHistory(session: GuideSession): List<HistoryEntry> =
        session.history.filter(::isConvertible)

    fun hasConvertibleHistory(session: GuideSession): Boolean =
        convertibleHistory(session).isNotEmpty()

    fun prepare(session: GuideSession): GuideSession {
        var next = ScriptGuide.prepareStage(session.copy(current = GuideStage.SUMMARY))
        ScriptGuide.answerOf(next, GuideIds.CHARACTERS_NEEDED).selectedIds.forEach { choiceId ->
            next = ScriptGuide.addCharacterFromNeed(next, choiceId)
        }
        next = labelAntagonistFromModel(next)
        return next
    }

    fun historyDrafts(session: GuideSession): List<GuideEventDraft> {
        val outline = StoryOutlineBuilder.build(session)
        val placement = outline.acts.flatMap { act ->
            act.entries.map { entry -> entry.historyIndex to (act.kind to entry.role) }
        }.toMap()
        var draftIndex = 0
        return session.history.mapIndexedNotNull { historyIndex, entry ->
            if (!isConvertible(entry)) return@mapIndexedNotNull null
            val (actKind, role) = placement[historyIndex]
                ?: fallbackPlacement(historyIndex)
            val slot = slotFor(role)
            val prompt = LaboratorySpine.historyPrompt(entry)
            val custom = entry.plotPointId == GuideIds.CUSTOM
            val (title, summary, development) = if (custom) {
                GuideConversion.splitEventTexts(
                    title = "",
                    brief = prompt,
                    developed = "",
                    fallbackTitle = "Decisión propia"
                )
            } else {
                GuideConversion.splitEventTexts(
                    title = prompt,
                    brief = "",
                    developed = "",
                    fallbackTitle = slot.label
                )
            }
            GuideConversion.eventDraft(
                id = "lab-history-${draftIndex++}",
                title = title,
                summary = summary,
                development = development,
                slot = slot,
                choiceId = if (custom) GuideIds.CUSTOM else entry.plotPointId,
                laboratory = true,
                ledgerCharacterIds = characterLedgerIds(session, entry),
                actIndex = actIndexFor(actKind)
            )
        }
    }

    fun draftIdForLedger(session: GuideSession, ledgerId: String): String? {
        when (ledgerId) {
            LedgerIds.PROTAGONIST ->
                return session.characters.find { it.role == GuideCharacterRole.PROTAGONIST }?.id
            LedgerIds.FACTION_ORGANIZATION,
            LedgerIds.character("authority"),
            LedgerIds.character("tyrant"),
            LedgerIds.character("antagonistRival") ->
                return session.characters.find { it.role == GuideCharacterRole.ANTAGONIST }?.id
        }
        if (!ledgerId.startsWith("char.")) return null
        val choiceId = ledgerId.removePrefix("char.")
        session.characters.find { it.functionId == choiceId }?.id?.let { return it }
        if (choiceId == "protagonist") {
            return session.characters.find { it.role == GuideCharacterRole.PROTAGONIST }?.id
        }
        return null
    }

    fun projectCharacterIds(
        session: GuideSession,
        ledgerIds: List<String>,
        draftToProject: Map<String, String>
    ): List<String> = ledgerIds.mapNotNull { ledgerId ->
        val draftId = draftIdForLedger(session, ledgerId) ?: return@mapNotNull null
        draftToProject[draftId]
    }.distinct()

    fun historyRelations(
        projectId: String,
        events: List<Event>,
        drafts: List<GuideEventDraft>,
        newId: () -> String,
        now: Long
    ): List<EventRelation> {
        val historyEvents = events.filterIndexed { index, _ ->
            drafts.getOrNull(index)?.laboratory == true
        }
        if (historyEvents.size < 2) return emptyList()
        return historyEvents.zipWithNext { source, target ->
            EventRelation(
                id = newId(),
                projectId = projectId,
                sourceEventId = source.id,
                targetEventId = target.id,
                type = EventRelationType.CONSEQUENCE,
                label = null,
                createdAt = now
            )
        }
    }

    fun characterRelationships(
        projectId: String,
        session: GuideSession,
        draftToProject: Map<String, String>,
        newId: () -> String
    ): List<CharacterRelationship> {
        val ledger = Laboratory.currentLedger(session)
        val seen = mutableSetOf<String>()
        return ledger.assertions.mapNotNull { assertion ->
            if (assertion.predicate != Predicate.RELATED && assertion.predicate != Predicate.OPPOSES) {
                return@mapNotNull null
            }
            val a = projectIdFor(session, assertion.subjectId, draftToProject) ?: return@mapNotNull null
            val b = projectIdFor(session, assertion.objectId, draftToProject) ?: return@mapNotNull null
            if (a == b) return@mapNotNull null
            val type = relationshipType(assertion.predicate, assertion.relatedType)
            val key = listOf(a, b).sorted().joinToString("|") + "|" + type
            if (!seen.add(key)) return@mapNotNull null
            CharacterRelationship(
                id = newId(),
                projectId = projectId,
                characterAId = a,
                characterBId = b,
                type = type,
                description = null
            )
        }
    }

    fun goalSummaryLine(session: GuideSession): String? {
        val goal = Laboratory.currentLedger(session).goal ?: return null
        val status = when (goal.status) {
            GoalStatus.ACTIVE -> "activo"
            GoalStatus.FULFILLED -> "cumplido"
            GoalStatus.FAILED -> "fallido"
        }
        return "Objetivo: ${goal.label} ($status)"
    }

    private fun projectIdFor(
        session: GuideSession,
        ledgerId: String,
        draftToProject: Map<String, String>
    ): String? {
        val draftId = draftIdForLedger(session, ledgerId) ?: return null
        return draftToProject[draftId]
    }

    private fun characterLedgerIds(session: GuideSession, entry: HistoryEntry): List<String> {
        if (entry.plotPointId == GuideIds.CUSTOM) return emptyList()
        val ledger = Laboratory.currentLedger(session)
        return entry.boundSlots.values.filter { id ->
            ledger.entity(id)?.kind == EntityKind.CHARACTER || id == LedgerIds.FACTION_ORGANIZATION
        }.distinct()
    }

    private fun labelAntagonistFromModel(session: GuideSession): GuideSession {
        val antagonist = session.characters.find { it.role == GuideCharacterRole.ANTAGONIST }
            ?: return session
        if (antagonist.hasContent()) return session
        val modelId = ScriptGuide.answerOf(session, GuideIds.CONFLICT_ANTAGONIST_MODEL)
            .selectedIds.firstOrNull().orEmpty()
        val modelLabel = ScriptGuide.resolvedChoiceLabel(session, GuideIds.CONFLICT_ANTAGONIST_MODEL)
        if (modelLabel.isBlank() && modelId.isBlank()) return session
        return ScriptGuide.updateCharacter(session, antagonist.id) {
            it.copy(
                functionId = it.functionId.ifBlank { modelId },
                functionLabel = it.functionLabel.ifBlank { modelLabel }
            )
        }
    }

    private fun isConvertible(entry: HistoryEntry): Boolean =
        !entry.needsReview && (
            entry.plotPointId == GuideIds.CUSTOM ||
                PlotPointCatalog.find(entry.plotPointId) != null
            )

    private fun fallbackPlacement(historyIndex: Int): Pair<StoryActKind, OutlineRole> =
        if (historyIndex == 0) {
            StoryActKind.ACT_I to OutlineRole.INCITING_CHANGE
        } else {
            StoryActKind.ACT_II to OutlineRole.DEVELOPMENT
        }

    private fun actIndexFor(kind: StoryActKind): Int = when (kind) {
        StoryActKind.ACT_I -> 0
        StoryActKind.ACT_II -> 1
        StoryActKind.ACT_III -> 2
    }

    private fun slotFor(role: OutlineRole): GuidePlotSlot = when (role) {
        OutlineRole.INCITING_CHANGE -> GuidePlotSlot.OPENING
        OutlineRole.DEVELOPMENT -> GuidePlotSlot.DEVELOPMENT
        OutlineRole.TURNING_POINT -> GuidePlotSlot.TURNING_POINT
        OutlineRole.CRISIS -> GuidePlotSlot.CRISIS
        OutlineRole.CLIMAX -> GuidePlotSlot.CLIMAX
        OutlineRole.RESOLUTION -> GuidePlotSlot.ENDING
    }

    private fun relationshipType(predicate: Predicate, relatedType: RelatedType?): String = when (predicate) {
        Predicate.OPPOSES -> "Oposición"
        Predicate.RELATED -> when (relatedType) {
            RelatedType.TRUST -> "Confianza"
            RelatedType.RIVALRY -> "Rivalidad"
            RelatedType.CARE -> "Cuidado"
            RelatedType.FEAR -> "Miedo"
            RelatedType.RESPECT -> "Respeto"
            RelatedType.STRAIN -> "Tensión"
            null -> "Relación"
        }
        else -> "Relación"
    }
}
