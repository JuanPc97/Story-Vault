package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.GuideStage

/**
 * Vista derivada de [GuideSession]. No se persiste: se recalcula.
 * No copia textos largos ni interpreta opciones custom.
 */
data class NarrativeSelection(
    val ref: ChoiceRef,
    val fieldId: String,
    val stage: GuideStage,
    val signals: List<NarrativeSignal> = emptyList(),
    val links: List<ChoiceLink> = emptyList(),
    val seats: List<NarrativeSeat> = emptyList()
)

data class CustomFieldRecord(
    val fieldId: String,
    val title: String = "",
    val description: String = ""
)

data class NarrativeContext(
    val selections: List<NarrativeSelection>,
    val signalWeights: Map<NarrativeSignal, Int>,
    val usedRefs: Set<ChoiceRef>,
    val occupiedSeats: Set<NarrativeSeat>,
    val customFields: List<CustomFieldRecord>,
    val pickCount: Int
) {
    val isThin: Boolean get() = pickCount <= 1

    companion object {
        fun from(session: GuideSession): NarrativeContext {
            val selections = LinkedHashMap<ChoiceRef, NarrativeSelection>()
            val custom = mutableListOf<CustomFieldRecord>()

            session.answers.forEach { (fieldId, answer) ->
                val field = GuideContent.field(fieldId)
                val bankId = field?.bankId
                if (bankId != null) {
                    answer.selectedIds.forEach { choiceId ->
                        if (choiceId == GuideIds.CUSTOM) return@forEach
                        addSelection(selections, bankId, choiceId, fieldId, field.stage)
                    }
                }
                if (answer.usesCustom) {
                    custom += CustomFieldRecord(
                        fieldId = fieldId,
                        title = answer.customText,
                        description = answer.customDescription
                    )
                }
            }

            session.characters.forEach { character ->
                val functionId = character.functionId
                if (functionId.isNotBlank() && functionId != GuideIds.CUSTOM) {
                    addSelection(
                        selections,
                        GuideIds.BANK_NEEDED,
                        functionId,
                        GuideIds.CHARACTERS_NEEDED,
                        GuideStage.CHARACTERS
                    )
                }
            }

            val signalWeights = mutableMapOf<NarrativeSignal, Int>()
            selections.values.forEach { selection ->
                selection.signals.forEach { signal ->
                    signalWeights[signal] = (signalWeights[signal] ?: 0) + 1
                }
            }

            val catalogPicks = selections.size
            val pickCount = catalogPicks + custom.size
            return NarrativeContext(
                selections = selections.values.toList(),
                signalWeights = signalWeights,
                usedRefs = selections.keys,
                occupiedSeats = selections.values.flatMap { it.seats }.toSet(),
                customFields = custom,
                pickCount = pickCount
            )
        }

        private fun addSelection(
            into: MutableMap<ChoiceRef, NarrativeSelection>,
            bankId: String,
            choiceId: String,
            fieldId: String,
            stage: GuideStage
        ) {
            val ref = ChoiceRef(bankId, choiceId)
            if (ref in into) return
            val choice = NarrativeBank.choice(bankId, choiceId) ?: return
            into[ref] = NarrativeSelection(
                ref = ref,
                fieldId = fieldId,
                stage = stage,
                signals = choice.signals,
                links = choice.links,
                seats = choice.seats
            )
        }
    }
}
