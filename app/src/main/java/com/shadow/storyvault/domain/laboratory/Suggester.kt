package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat

enum class SuggesterKind {
    MISSING_SEAT
}

data class SuggesterResult(
    val kind: SuggesterKind,
    val seat: NarrativeSeat? = null,
    val prompt: String
)

object Suggester {

    fun suggest(session: GuideSession): List<SuggesterResult> =
        suggest(
            ledger = Replay.currentLedger(session),
            context = NarrativeContext.from(session),
            history = session.history
        )

    fun suggest(
        ledger: StoryLedger,
        points: List<PlotPoint> = PlotPointCatalog.all,
        context: NarrativeContext? = null,
        history: List<HistoryEntry> = emptyList()
    ): List<SuggesterResult> {
        val bindContext = context ?: emptyContext()
        val opportunities = NarrativeOpportunityDeriver.derive(ledger)
        val missing = linkedSetOf<NarrativeSeat>()
        points.forEach { point ->
            if (!PlotApplicabilityJudge.suggestable(point, bindContext)) return@forEach
            seatIfOnlyBlockage(point, ledger, bindContext, history, opportunities)?.let { missing += it }
        }
        return missing.map { seat ->
            SuggesterResult(
                kind = SuggesterKind.MISSING_SEAT,
                seat = seat,
                prompt = "Esta historia parece necesitar: ${labelOf(seat)}"
            )
        }
    }

    private fun seatIfOnlyBlockage(
        point: PlotPoint,
        ledger: StoryLedger,
        context: NarrativeContext,
        history: List<HistoryEntry>,
        opportunities: List<NarrativeOpportunity>
    ): NarrativeSeat? {
        val needed = linkedSetOf<NarrativeSeat>()
        point.slots.forEach { slot -> needed += slot.allowedSeats }
        point.preconditions.filterIsInstance<Precondition.ExistsSeat>().forEach { needed += it.seat }
        val absent = needed.filter { !ledger.hasSeat(it) }.toSet()
        if (absent.size != 1) return null
        val seat = absent.single()
        if (point.opportunityKinds.isNotEmpty()) {
            val open = opportunities.map { it.kind }.toSet()
            if (point.opportunityKinds.none { it in open }) return null
        }
        val bind = Bind.bind(point, ledger, context)
        val emptySlots = bind.slots.filter { it.candidates.isEmpty() }
        if (emptySlots.size != 1) return null
        val blocked = point.slots.firstOrNull { it.name == emptySlots.single().name } ?: return null
        if (seat !in blocked.allowedSeats) return null
        val blockedNames = point.slots.filter { seat in it.allowedSeats }.map { it.name }.toSet()
        val remaining = point.preconditions.filter { pre ->
            when (pre) {
                is Precondition.ExistsSeat -> pre.seat != seat
                is Precondition.Alive -> pre.slotName !in blockedNames
                is Precondition.Distinct ->
                    pre.slotA !in blockedNames && pre.slotB !in blockedNames
                else -> true
            }
        }
        val catalog = PlotPointCatalog.byId()
        val holds = remaining.all { pre ->
            PreconditionEvaluator.holds(
                pre,
                ledger,
                bind.assignment,
                history,
                point.id,
                catalog,
                checkUnused = true
            )
        }
        return if (holds) seat else null
    }

    private fun emptyContext(): NarrativeContext =
        NarrativeContext(
            selections = emptyList(),
            signalWeights = emptyMap(),
            usedRefs = emptySet(),
            occupiedSeats = emptySet(),
            customFields = emptyList(),
            pickCount = 0
        )

    private fun labelOf(seat: NarrativeSeat): String = when (seat) {
        NarrativeSeat.PROTAGONIST -> "un protagonista"
        NarrativeSeat.MENTOR -> "un mentor"
        NarrativeSeat.RIVAL -> "un rival"
        NarrativeSeat.FRIEND -> "un amigo"
        NarrativeSeat.ANTAGONIST -> "un antagonista"
        NarrativeSeat.LOVE_INTEREST -> "un interés romántico"
        NarrativeSeat.FAMILY -> "alguien de la familia"
        NarrativeSeat.AUTHORITY -> "una figura de autoridad"
    }
}
