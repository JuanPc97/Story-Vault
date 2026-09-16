package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.narrative.NarrativeSeat

/**
 * Presentación y política de visibilidad del spine. No altera Deriver, Replay ni Bind.
 */
object LaboratorySpine {

    fun visible(session: GuideSession): Boolean {
        if (!session.started) return false
        if (session.history.isNotEmpty() || session.spineClosed) return true
        if (Laboratory.offeredPlotPoints(session).isNotEmpty()) return true
        val ledger = Laboratory.currentLedger(session)
        val ready = ledger.entity(LedgerIds.PROTAGONIST) != null &&
            (ledger.goal != null || ledger.entitiesOf(EntityKind.SECRET).isNotEmpty())
        return ready && Laboratory.suggest(session).isNotEmpty()
    }

    fun stageLabel(stage: PlotStage): String = when (stage) {
        PlotStage.EARLY -> "Una apertura"
        PlotStage.RISE -> "Cuando la historia sube"
        PlotStage.TURN -> "Un giro"
        PlotStage.LANDING -> "Hacia el desenlace"
    }

    fun slotLabel(slot: PlotSlot): String = when (slot.name) {
        "investigator" -> "Quién investiga"
        "secret" -> "El secreto"
        "rival" -> "El rival"
        "friend" -> "Alguien cercano"
        "mentor" -> "Alguien de confianza"
        "organization" -> "Quién se opone"
        "authority" -> "Una autoridad"
        "loveInterest" -> "A quien desea"
        else -> slot.name
    }

    fun historyPrompt(entry: HistoryEntry): String {
        val custom = entry.customPrompt?.trim().orEmpty()
        if (custom.isNotEmpty()) return custom
        return PlotPointCatalog.find(entry.plotPointId)?.prompt
            ?: "Una dirección tuya"
    }

    fun participantLabels(entry: HistoryEntry, ledger: StoryLedger): List<String> =
        entry.boundSlots.values.map { id ->
            ledger.entity(id)?.label?.takeIf { it.isNotBlank() } ?: "Alguien que ya no está en la historia"
        }.distinct()

    fun suggestionText(result: SuggesterResult): String {
        val seat = result.seat ?: return result.prompt
        val role = when (seat) {
            NarrativeSeat.PROTAGONIST -> "protagonista"
            NarrativeSeat.MENTOR -> "mentor"
            NarrativeSeat.RIVAL -> "rival"
            NarrativeSeat.FRIEND -> "amigo"
            NarrativeSeat.ANTAGONIST -> "antagonista"
            NarrativeSeat.LOVE_INTEREST -> "interés romántico"
            NarrativeSeat.FAMILY -> "familiar"
            NarrativeSeat.AUTHORITY -> "figura de autoridad"
        }
        return "Tu historia podría beneficiarse de alguien que ocupe el papel de $role."
    }

    fun stepIdFor(seat: NarrativeSeat): String = when (seat) {
        NarrativeSeat.PROTAGONIST -> GuideIds.PROTAGONIST_ARCHETYPE
        NarrativeSeat.ANTAGONIST, NarrativeSeat.AUTHORITY -> GuideIds.CONFLICT_ANTAGONIST_MODEL
        else -> LaboratoryFlow.STEP_CHARACTERS
    }

    fun withPicked(
        current: Map<String, String>,
        slotName: String,
        entityId: String
    ): Map<String, String> {
        val next = current.toMutableMap()
        next.entries.filter { it.key != slotName && it.value == entityId }.forEach { next.remove(it.key) }
        next[slotName] = entityId
        return next
    }
}
