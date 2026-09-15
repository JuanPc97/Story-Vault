package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideFieldDef
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideStage

enum class RecommendBand {
    PRIORITY,
    SECONDARY,
    REST
}

enum class ScoreReasonKind {
    LINK,
    SIGNAL,
    FIELD,
    SATURATION,
    ALREADY_USED
}

data class ScoreReason(
    val kind: ScoreReasonKind,
    val signal: NarrativeSignal? = null,
    val fit: FitKind? = null,
    val seat: NarrativeSeat? = null
)

data class RankCandidate(
    val ref: ChoiceRef,
    val choice: GuideChoice
) {
    constructor(bankId: String, choice: GuideChoice) : this(ChoiceRef(bankId, choice.id), choice)
}

data class RankedChoice(
    val choice: GuideChoice,
    val ref: ChoiceRef,
    val score: Int,
    val band: RecommendBand,
    val reasons: List<ScoreReason> = emptyList()
)

data class CompatibilityWeights(
    val linkNatural: Int = 12,
    val linkInteresting: Int = 8,
    val linkContrast: Int = 6,
    val signalMatch: Int = 3,
    val signalMatchCap: Int = 3,
    val fieldStageFit: Int = 2,
    val saturation: Int = 8,
    val alreadyUsed: Int = 4,
    val priorityRatio: Double = 0.65,
    val secondaryRatio: Double = 0.30
) {
    companion object {
        val Default = CompatibilityWeights()
    }

    fun link(fit: FitKind): Int = when (fit) {
        FitKind.NATURAL -> linkNatural
        FitKind.INTERESTING -> linkInteresting
        FitKind.CONTRAST -> linkContrast
    }
}

/**
 * Ranking puro: ordena por relevancia, no oculta ni bloquea.
 * Devuelve siempre todas las opciones de entrada.
 */
object NarrativeCompatibility {

    private val plotSignals = setOf(
        NarrativeSignal.TRUTH,
        NarrativeSignal.SECRET,
        NarrativeSignal.DISCOVERY,
        NarrativeSignal.INVESTIGATION
    )

    private val characterBanks = setOf(
        GuideIds.BANK_NEEDED,
        GuideIds.BANK_ANTAGONIST,
        GuideIds.BANK_ARCHETYPE,
        GuideIds.BANK_FUNCTION
    )

    private val plotBanks = setOf(
        GuideIds.BANK_TRIGGER,
        GuideIds.BANK_INCIDENT,
        GuideIds.BANK_TURNING,
        GuideIds.BANK_CRISIS,
        GuideIds.BANK_CLIMAX
    )

    fun rank(
        context: NarrativeContext,
        choices: List<GuideChoice>,
        bankId: String,
        field: GuideFieldDef? = null,
        weights: CompatibilityWeights = CompatibilityWeights.Default
    ): List<RankedChoice> = rank(
        context = context,
        candidates = choices.map { RankCandidate(bankId, it) },
        field = field,
        weights = weights
    )

    fun rank(
        context: NarrativeContext,
        field: GuideFieldDef,
        choices: List<GuideChoice>,
        weights: CompatibilityWeights = CompatibilityWeights.Default
    ): List<RankedChoice> {
        val bankId = field.bankId ?: return identityRank(choices)
        return rank(context, choices, bankId, field, weights)
    }

    fun rank(
        context: NarrativeContext,
        candidates: List<RankCandidate>,
        field: GuideFieldDef? = null,
        weights: CompatibilityWeights = CompatibilityWeights.Default
    ): List<RankedChoice> {
        if (candidates.isEmpty()) return emptyList()

        val scored = candidates.mapIndexed { index, candidate ->
            val (raw, reasons) = score(context, candidate, field, weights)
            Scored(index, candidate, adjustThin(context, raw), reasons)
        }
        val bands = assignBands(scored.map { it.score }, weights)
        return scored
            .map { row ->
                RankedChoice(
                    choice = row.candidate.choice,
                    ref = row.candidate.ref,
                    score = row.score,
                    band = bands[row.index],
                    reasons = row.reasons
                ) to row.index
            }
            .sortedWith(
                compareByDescending<Pair<RankedChoice, Int>> { it.first.score }.thenBy { it.second }
            )
            .map { it.first }
    }

    private fun identityRank(choices: List<GuideChoice>): List<RankedChoice> {
        return choices.map { choice ->
            RankedChoice(
                choice = choice,
                ref = ChoiceRef("", choice.id),
                score = 0,
                band = RecommendBand.REST
            )
        }
    }

    private data class Scored(
        val index: Int,
        val candidate: RankCandidate,
        val score: Int,
        val reasons: List<ScoreReason>
    )

    internal fun score(
        context: NarrativeContext,
        candidate: RankCandidate,
        field: GuideFieldDef?,
        weights: CompatibilityWeights
    ): Pair<Int, List<ScoreReason>> {
        val reasons = mutableListOf<ScoreReason>()
        var total = 0

        val linkPoints = linkScore(context, candidate, weights, reasons)
        total += linkPoints

        val signalPoints = signalScore(context, candidate.choice, weights, reasons)
        total += signalPoints

        val fieldPoints = fieldScore(candidate, field, weights, reasons)
        total += fieldPoints

        if (candidate.ref in context.usedRefs) {
            total -= weights.alreadyUsed
            reasons += ScoreReason(ScoreReasonKind.ALREADY_USED)
        }

        val saturated = candidate.choice.seats.intersect(context.occupiedSeats)
        if (saturated.isNotEmpty()) {
            total -= weights.saturation
            saturated.forEach { seat ->
                reasons += ScoreReason(ScoreReasonKind.SATURATION, seat = seat)
            }
        }

        return total to reasons
    }

    private fun linkScore(
        context: NarrativeContext,
        candidate: RankCandidate,
        weights: CompatibilityWeights,
        reasons: MutableList<ScoreReason>
    ): Int {
        var points = 0
        val seen = mutableSetOf<Triple<ChoiceRef, ChoiceRef, FitKind>>()

        fun add(from: ChoiceRef, to: ChoiceRef, fit: FitKind) {
            if (!seen.add(Triple(from, to, fit))) return
            points += weights.link(fit)
            reasons += ScoreReason(ScoreReasonKind.LINK, fit = fit)
        }

        context.selections.forEach { selection ->
            selection.links.forEach { link ->
                if (link.target == candidate.ref) {
                    add(selection.ref, candidate.ref, link.fit)
                }
            }
        }
        candidate.choice.links.forEach { link ->
            if (link.target in context.usedRefs) {
                add(candidate.ref, link.target, link.fit)
            }
        }
        return points
    }

    private fun signalScore(
        context: NarrativeContext,
        choice: GuideChoice,
        weights: CompatibilityWeights,
        reasons: MutableList<ScoreReason>
    ): Int {
        if (context.signalWeights.isEmpty()) return 0
        val overlap = choice.signals.filter { it in context.signalWeights }.distinct()
        val capped = overlap.take(weights.signalMatchCap)
        capped.forEach { signal ->
            reasons += ScoreReason(ScoreReasonKind.SIGNAL, signal = signal)
        }
        return capped.size * weights.signalMatch
    }

    private fun fieldScore(
        candidate: RankCandidate,
        field: GuideFieldDef?,
        weights: CompatibilityWeights,
        reasons: MutableList<ScoreReason>
    ): Int {
        val stage = field?.stage
        val bankId = candidate.ref.bankId
        var points = 0
        val characterField = stage == GuideStage.CHARACTERS ||
            stage == GuideStage.PROTAGONIST ||
            stage == GuideStage.CONFLICT ||
            bankId in characterBanks
        val plotField = stage == GuideStage.PLOT ||
            stage == GuideStage.CLIMAX ||
            bankId in plotBanks

        if (characterField &&
            (NarrativeSeat.RIVAL in candidate.choice.seats || NarrativeSignal.RIVALRY in candidate.choice.signals)
        ) {
            points += weights.fieldStageFit
            reasons += ScoreReason(ScoreReasonKind.FIELD, seat = NarrativeSeat.RIVAL)
        }
        if (plotField && candidate.choice.signals.any { it in plotSignals }) {
            points += weights.fieldStageFit
            reasons += ScoreReason(ScoreReasonKind.FIELD)
        }
        return points
    }

    private fun adjustThin(context: NarrativeContext, score: Int): Int =
        if (context.isThin) score.coerceAtLeast(0) else score

    private fun assignBands(scores: List<Int>, weights: CompatibilityWeights): List<RecommendBand> {
        val display = scores.map { it }
        val max = display.maxOrNull() ?: 0
        val min = display.minOrNull() ?: 0
        if (max <= 0 || max == min) {
            return List(scores.size) { RecommendBand.REST }
        }
        return display.map { score ->
            when {
                score > 0 && score >= max * weights.priorityRatio -> RecommendBand.PRIORITY
                score > 0 && score >= max * weights.secondaryRatio -> RecommendBand.SECONDARY
                else -> RecommendBand.REST
            }
        }
    }
}
