package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.narrative.NarrativeCompatibility
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.RankCandidate

data class BindSlot(
    val name: String,
    val candidates: List<LedgerEntity>,
    val selectedId: String?
)

data class BindResult(
    val complete: Boolean,
    val assignment: Map<String, String>,
    val slots: List<BindSlot>
)

object Bind {

    fun bind(
        point: PlotPoint,
        ledger: StoryLedger,
        context: NarrativeContext
    ): BindResult {
        val perSlot = point.slots.map { slot ->
            slot.name to rankedCandidates(slot, ledger, context)
        }
        val fillable = perSlot.filter { it.second.isNotEmpty() }
        val assignment = if (fillable.isEmpty()) {
            emptyMap()
        } else {
            assignDistinct(fillable) ?: emptyMap()
        }
        val complete = assignment.size == point.slots.size &&
            PreconditionEvaluator.allHold(
                point = point,
                ledger = ledger,
                binding = assignment,
                history = emptyList(),
                catalog = emptyMap(),
                checkUnused = false
            )
        val slots = perSlot.map { (name, entities) ->
            BindSlot(name, entities, assignment[name])
        }
        return BindResult(
            complete = complete && bindingValid(point, ledger, assignment),
            assignment,
            slots
        )
    }

    fun bindingValid(
        point: PlotPoint,
        ledger: StoryLedger,
        binding: Map<String, String>
    ): Boolean {
        return point.slots.all { slot ->
            val id = binding[slot.name] ?: return false
            val entity = ledger.entity(id) ?: return false
            entity.kind == slot.kind &&
                (slot.allowedSeats.isEmpty() || entity.seats.any { it in slot.allowedSeats }) &&
                (entity.kind != EntityKind.CHARACTER || entity.alive)
        }
    }

    private fun rankedCandidates(
        slot: PlotSlot,
        ledger: StoryLedger,
        context: NarrativeContext
    ): List<LedgerEntity> {
        val filtered = ledger.entities.filter { entity ->
            entity.kind == slot.kind &&
                (slot.allowedSeats.isEmpty() || entity.seats.any { it in slot.allowedSeats }) &&
                (entity.kind != EntityKind.CHARACTER || entity.alive)
        }
        if (filtered.size <= 1) return filtered
        val candidates = filtered.map { entity ->
            RankCandidate(
                bankId = "ledger.bind",
                choice = GuideChoice(
                    id = entity.id,
                    icon = "",
                    title = entity.label,
                    description = "",
                    signals = context.selections
                        .filter { selection -> selection.seats.any { it in entity.seats } }
                        .flatMap { it.signals }
                        .distinct(),
                    seats = entity.seats.toList()
                )
            )
        }
        val ranked = NarrativeCompatibility.rank(context, candidates, field = null)
        val byId = filtered.associateBy { it.id }
        return ranked.mapNotNull { byId[it.choice.id] }
    }

    private fun assignDistinct(
        perSlot: List<Pair<String, List<LedgerEntity>>>
    ): Map<String, String>? {
        if (perSlot.any { it.second.isEmpty() }) return null
        fun search(index: Int, used: Set<String>, acc: Map<String, String>): Map<String, String>? {
            if (index == perSlot.size) return acc
            val (name, entities) = perSlot[index]
            entities.forEach { entity ->
                if (entity.id in used) return@forEach
                val found = search(index + 1, used + entity.id, acc + (name to entity.id))
                if (found != null) return found
            }
            return null
        }
        return search(0, emptySet(), emptyMap())
    }
}
