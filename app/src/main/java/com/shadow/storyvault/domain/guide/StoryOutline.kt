package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.GoalStatus
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.LedgerIds
import com.shadow.storyvault.domain.laboratory.OpportunityKind
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.Predicate
import com.shadow.storyvault.domain.laboratory.StoryLedger
import com.shadow.storyvault.domain.narrative.NarrativeSeat

enum class StoryActKind {
    ACT_I,
    ACT_II,
    ACT_III
}

enum class OutlineRole {
    INCITING_CHANGE,
    DEVELOPMENT,
    TURNING_POINT,
    CRISIS,
    CLIMAX,
    RESOLUTION
}

enum class StructuralNoteKind {
    PRESENT,
    MISSING
}

data class StructuralNote(
    val kind: StructuralNoteKind,
    val text: String
)

data class StoryOutlineEntry(
    val historyIndex: Int,
    val title: String,
    val role: OutlineRole
)

data class StoryAct(
    val kind: StoryActKind,
    val title: String,
    val subtitle: String,
    val entries: List<StoryOutlineEntry>
)

data class StoryOutline(
    val acts: List<StoryAct>,
    val structuralNotes: List<StructuralNote>,
    val isStructurallyComplete: Boolean
)

/**
 * Proyección pura: History + Replay/Ledger → arquitectura de tres actos.
 * No persiste, no modifica Session ni el motor causal.
 */
object StoryOutlineBuilder {

    fun build(session: GuideSession): StoryOutline {
        val analyses = analyze(session)
        val roles = classify(analyses)
        val acts = partition(roles)
        val hasBeginning = roles.any { it.role == OutlineRole.INCITING_CHANGE } ||
            acts.first { it.kind == StoryActKind.ACT_I }.entries.isNotEmpty()
        val hasDevelopment = acts.first { it.kind == StoryActKind.ACT_II }.entries.isNotEmpty()
        val hasClimax = roles.any { it.role == OutlineRole.CLIMAX }
        val hasResolution = roles.any { it.role == OutlineRole.RESOLUTION }
        return StoryOutline(
            acts = acts,
            structuralNotes = notesFor(session, acts, roles),
            isStructurallyComplete = hasBeginning && hasDevelopment && hasClimax && hasResolution
        )
    }

    fun roleLabel(role: OutlineRole): String = when (role) {
        OutlineRole.INCITING_CHANGE -> "Incidente"
        OutlineRole.DEVELOPMENT -> "Desarrollo"
        OutlineRole.TURNING_POINT -> "Giro"
        OutlineRole.CRISIS -> "Crisis"
        OutlineRole.CLIMAX -> "Clímax"
        OutlineRole.RESOLUTION -> "Resolución"
    }

    private data class Analysis(
        val index: Int,
        val entry: HistoryEntry,
        val before: StoryLedger,
        val after: StoryLedger
    ) {
        val changed: Boolean
            get() = before.assertions != after.assertions ||
                before.goal?.status != after.goal?.status ||
                before.entities.map { it.id to it.alive } != after.entities.map { it.id to it.alive }

        val goalResolved: Boolean
            get() = before.goal?.status == GoalStatus.ACTIVE &&
                (after.goal?.status == GoalStatus.FULFILLED || after.goal?.status == GoalStatus.FAILED)

        val goalAlreadySettled: Boolean
            get() = before.goal?.status == GoalStatus.FULFILLED ||
                before.goal?.status == GoalStatus.FAILED

        val heroLearned: Boolean
            get() {
                val hero = protagonistId(after) ?: protagonistId(before) ?: return false
                val beforeKnown = before.assertions.filter {
                    it.predicate == Predicate.KNOWS && it.subjectId == hero
                }.toSet()
                val afterKnown = after.assertions.filter {
                    it.predicate == Predicate.KNOWS && it.subjectId == hero
                }.toSet()
                return afterKnown.any { it !in beforeKnown }
            }

        val newOpposition: Boolean
            get() {
                val beforeOppose = before.assertions.filter { it.predicate == Predicate.OPPOSES }.toSet()
                val afterOppose = after.assertions.filter { it.predicate == Predicate.OPPOSES }.toSet()
                return afterOppose.any { it !in beforeOppose }
            }

        val someoneDied: Boolean
            get() {
                val beforeAlive = before.entities.filter { it.alive }.map { it.id }.toSet()
                val afterAlive = after.entities.filter { it.alive }.map { it.id }.toSet()
                return beforeAlive.any { it !in afterAlive }
            }

        val consequencePoint: Boolean
            get() {
                val point = PlotPointCatalog.find(entry.plotPointId) ?: return false
                return OpportunityKind.CONSEQUENCE_OPEN in point.opportunityKinds
            }
    }

    private fun analyze(session: GuideSession): List<Analysis> =
        session.history.mapIndexed { index, entry ->
            Analysis(
                index = index,
                entry = entry,
                before = ledgerAt(session, index),
                after = ledgerAt(session, index + 1)
            )
        }

    private fun classify(analyses: List<Analysis>): List<StoryOutlineEntry> {
        if (analyses.isEmpty()) return emptyList()
        val climaxIndex = analyses.indexOfFirst { it.goalResolved }.takeIf { it >= 0 }
        val firstChange = analyses.indexOfFirst { it.changed }.takeIf { it >= 0 }
            ?: 0
        return analyses.map { analysis ->
            val role = when {
                analysis.goalResolved -> OutlineRole.CLIMAX
                climaxIndex != null && analysis.index > climaxIndex &&
                    (analysis.goalAlreadySettled || analysis.consequencePoint) ->
                    OutlineRole.RESOLUTION
                analysis.index == firstChange && analysis.index != climaxIndex ->
                    OutlineRole.INCITING_CHANGE
                analysis.heroLearned -> OutlineRole.TURNING_POINT
                (analysis.newOpposition || analysis.someoneDied) &&
                    analysis.after.goal?.status == GoalStatus.ACTIVE ->
                    OutlineRole.CRISIS
                else -> OutlineRole.DEVELOPMENT
            }
            StoryOutlineEntry(
                historyIndex = analysis.index,
                title = LaboratoryExperience.eventTitle(LaboratorySpine.historyPrompt(analysis.entry)),
                role = role
            )
        }
    }

    private fun partition(entries: List<StoryOutlineEntry>): List<StoryAct> {
        val climaxIndex = entries.indexOfFirst { it.role == OutlineRole.CLIMAX }.takeIf { it >= 0 }
        val incitingIndex = entries.indexOfFirst { it.role == OutlineRole.INCITING_CHANGE }.takeIf { it >= 0 }
        val actIEnd = incitingIndex
        val grouped = entries.groupBy { entry ->
            when {
                climaxIndex != null && entry.historyIndex >= climaxIndex -> StoryActKind.ACT_III
                actIEnd != null && entry.historyIndex <= actIEnd -> StoryActKind.ACT_I
                else -> StoryActKind.ACT_II
            }
        }
        return listOf(
            act(StoryActKind.ACT_I, "Acto I", "El comienzo", grouped),
            act(StoryActKind.ACT_II, "Acto II", "El desarrollo", grouped),
            act(StoryActKind.ACT_III, "Acto III", "El desenlace", grouped)
        )
    }

    private fun act(
        kind: StoryActKind,
        title: String,
        subtitle: String,
        grouped: Map<StoryActKind, List<StoryOutlineEntry>>
    ): StoryAct = StoryAct(
        kind = kind,
        title = title,
        subtitle = subtitle,
        entries = grouped[kind].orEmpty().sortedBy { it.historyIndex }
    )

    private fun notesFor(
        session: GuideSession,
        acts: List<StoryAct>,
        entries: List<StoryOutlineEntry>
    ): List<StructuralNote> {
        if (session.history.isEmpty()) {
            return listOf(
                StructuralNote(
                    StructuralNoteKind.MISSING,
                    "Tu historia tiene una base, pero todavía no has añadido acontecimientos."
                )
            )
        }
        val hasBeginning = entries.any { it.role == OutlineRole.INCITING_CHANGE } ||
            acts.first { it.kind == StoryActKind.ACT_I }.entries.isNotEmpty()
        val hasDevelopment = acts.first { it.kind == StoryActKind.ACT_II }.entries.isNotEmpty()
        val hasCrisis = entries.any { it.role == OutlineRole.CRISIS }
        val hasClimax = entries.any { it.role == OutlineRole.CLIMAX }
        val hasResolution = entries.any { it.role == OutlineRole.RESOLUTION }
        return buildList {
            add(
                if (hasBeginning) {
                    StructuralNote(StructuralNoteKind.PRESENT, "La historia tiene un comienzo reconocible.")
                } else {
                    StructuralNote(StructuralNoteKind.MISSING, "Todavía no se identifica un comienzo claro.")
                }
            )
            add(
                if (hasDevelopment) {
                    StructuralNote(StructuralNoteKind.PRESENT, "Existe un desarrollo.")
                } else {
                    StructuralNote(StructuralNoteKind.MISSING, "Todavía no hay desarrollo suficiente.")
                }
            )
            add(
                if (hasCrisis) {
                    StructuralNote(StructuralNoteKind.PRESENT, "Se identifica una crisis.")
                } else {
                    StructuralNote(StructuralNoteKind.MISSING, "Aún no se identifica una crisis clara.")
                }
            )
            add(
                if (hasClimax) {
                    StructuralNote(StructuralNoteKind.PRESENT, "Hay un punto decisivo identificado.")
                } else {
                    StructuralNote(StructuralNoteKind.MISSING, "Todavía no se identifica un clímax claro.")
                }
            )
            add(
                if (hasResolution) {
                    StructuralNote(StructuralNoteKind.PRESENT, "La resolución está construida.")
                } else {
                    StructuralNote(
                        StructuralNoteKind.MISSING,
                        "Todavía no se identifica un desenlace claro."
                    )
                }
            )
        }
    }

    private fun ledgerAt(session: GuideSession, count: Int): StoryLedger =
        Laboratory.currentLedger(session.copy(history = session.history.take(count)))

    private fun protagonistId(ledger: StoryLedger): String? =
        ledger.entities.find { NarrativeSeat.PROTAGONIST in it.seats }?.id
            ?: ledger.entity(LedgerIds.PROTAGONIST)?.id
}
