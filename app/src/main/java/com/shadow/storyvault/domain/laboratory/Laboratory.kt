package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.narrative.NarrativeCompatibility
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.RankCandidate
import com.shadow.storyvault.domain.narrative.RankedChoice

data class OfferedPlotPoint(
    val point: PlotPoint,
    val bind: BindResult,
    val ranked: RankedChoice?,
    val opportunityAffinity: Int = 0,
    val applicability: PlotApplicability = PlotApplicability.PRIMARY
)

/**
 * Fachada de dominio del núcleo causal. No es UI.
 */
object Laboratory {

    fun currentLedger(session: GuideSession): StoryLedger =
        Replay.currentLedger(session)

    fun reconstruct(session: GuideSession): ReconstructResult =
        Replay.reconstruct(session)

    fun revalidate(session: GuideSession): GuideSession =
        Replay.revalidate(session)

    fun dropLast(session: GuideSession): GuideSession =
        Replay.dropLast(session)

    fun accept(
        session: GuideSession,
        plotPointId: String,
        boundSlots: Map<String, String> = emptyMap(),
        customPrompt: String? = null
    ): GuideSession {
        val entry = HistoryEntry(
            plotPointId = plotPointId,
            boundSlots = boundSlots,
            customPrompt = customPrompt
        )
        return revalidate(session.copy(history = session.history + entry))
    }

    fun opportunities(session: GuideSession): List<NarrativeOpportunity> =
        NarrativeOpportunityDeriver.derive(currentLedger(session))

    /**
     * Solo PlotPoints válidos: Bind + precondiciones.
     * Aplicabilidad, oportunidades y [NarrativeCompatibility.rank] ordenan; no deciden validez.
     * Adaptación mínima: cada PlotPoint se envuelve como [GuideChoice]
     * para reutilizar el ranker del Bloque 13 sin cambiarlo.
     */
    fun offeredPlotPoints(session: GuideSession): List<OfferedPlotPoint> {
        if (session.spineClosed) return emptyList()
        val reconstructed = reconstruct(session)
        val ledger = reconstructed.ledger
        val opportunities = NarrativeOpportunityDeriver.derive(ledger)
        val context = NarrativeContext.from(session)
        val catalog = PlotPointCatalog.byId()
        val candidates = PlotPointCatalog.all.filter { point ->
            val bind = Bind.bind(point, ledger, context)
            bind.complete && PreconditionEvaluator.allHold(
                point = point,
                ledger = ledger,
                binding = bind.assignment,
                history = session.history,
                catalog = catalog,
                checkUnused = true
            )
        }
        if (candidates.isEmpty()) return emptyList()
        val rankInput = candidates.map { point ->
            RankCandidate(
                bankId = "laboratory.plot",
                choice = GuideChoice(
                    id = point.id,
                    icon = "",
                    title = point.prompt,
                    description = "",
                    signals = point.signals
                )
            )
        }
        val ranked = NarrativeCompatibility.rank(context, rankInput, field = null)
            .associateBy { it.choice.id }
        return candidates
            .map { point ->
                OfferedPlotPoint(
                    point = point,
                    bind = Bind.bind(point, ledger, context),
                    ranked = ranked[point.id],
                    opportunityAffinity = NarrativeOpportunityDeriver.affinity(point, opportunities),
                    applicability = PlotApplicabilityJudge.of(point, context)
                )
            }
            .sortedWith(
                compareByDescending<OfferedPlotPoint> { applicabilityRank(it.applicability) }
                    .thenByDescending { it.opportunityAffinity }
                    .thenByDescending { it.ranked?.score ?: 0 }
                    .thenByDescending { stageBias(it, ledger, session) }
                    .thenBy { PlotPointCatalog.all.indexOf(it.point) }
            )
    }

    fun suggest(session: GuideSession): List<SuggesterResult> = Suggester.suggest(session)

    fun closeSpine(session: GuideSession): GuideSession =
        session.copy(spineClosed = true)

    fun reopenSpine(session: GuideSession): GuideSession =
        session.copy(spineClosed = false)

    fun replaceHistoryBinding(
        session: GuideSession,
        index: Int,
        boundSlots: Map<String, String>
    ): GuideSession {
        if (index !in session.history.indices) return session
        val updated = session.history.toMutableList()
        updated[index] = updated[index].copy(boundSlots = boundSlots)
        return revalidate(session.copy(history = updated))
    }

    fun assignmentHolds(
        session: GuideSession,
        point: PlotPoint,
        assignment: Map<String, String>
    ): Boolean {
        val ledger = currentLedger(session)
        return Bind.bindingValid(point, ledger, assignment) &&
            PreconditionEvaluator.allHold(
                point = point,
                ledger = ledger,
                binding = assignment,
                history = session.history,
                catalog = PlotPointCatalog.byId(),
                checkUnused = true
            )
    }

    private fun applicabilityRank(applicability: PlotApplicability): Int = when (applicability) {
        PlotApplicability.PRIMARY -> 2
        PlotApplicability.SECONDARY -> 1
        PlotApplicability.OTHER -> 0
    }

    private fun stageBias(
        offer: OfferedPlotPoint,
        ledger: StoryLedger,
        session: GuideSession
    ): Int {
        // Sesgo de oferta. No asigna actos del Project.
        val suspects = ledger.assertions.any { it.predicate == Predicate.SUSPECTS }
        return when (offer.point.stage) {
            PlotStage.EARLY -> if (!suspects) 4 else 0
            PlotStage.RISE -> if (suspects) 2 else 0
            PlotStage.TURN -> if (suspects) 1 else -2
            PlotStage.LANDING -> if (session.history.isEmpty()) -50 else 0
        }
    }
}
