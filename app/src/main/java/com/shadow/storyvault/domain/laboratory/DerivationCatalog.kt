package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.NarrativeSeat

sealed class DerivationOp {
    data class EnsureEntity(
        val kind: EntityKind,
        val id: String,
        val seats: Set<NarrativeSeat>
    ) : DerivationOp()

    data class EnsureAssertion(
        val subjectId: String,
        val predicate: Predicate,
        val objectId: String,
        val relatedType: RelatedType? = null
    ) : DerivationOp()

    data class EnsureGoal(
        val id: String,
        val ownerId: String,
        val label: String
    ) : DerivationOp()

    data class SetFlagMagic(val hasMagic: Boolean) : DerivationOp()
    data class SetFlagScale(val scale: String) : DerivationOp()
}

object DerivationCatalog {

    fun opsFor(ref: ChoiceRef): List<DerivationOp> = when (ref.bankId) {
        GuideIds.BANK_NEEDED -> needed(ref.choiceId)
        GuideIds.BANK_ANTAGONIST -> antagonist(ref.choiceId)
        GuideIds.BANK_NUCLEUS -> nucleus(ref.choiceId)
        GuideIds.BANK_GOAL -> goal(ref.choiceId)
        GuideIds.BANK_ELEMENTS -> elements(ref.choiceId)
        GuideIds.BANK_WORLD -> world(ref.choiceId)
        GuideIds.BANK_SCALE -> scale(ref.choiceId)
        else -> emptyList()
    }

    private fun needed(choiceId: String): List<DerivationOp> {
        val id = LedgerIds.character(choiceId)
        val p = LedgerIds.PROTAGONIST
        return when (choiceId) {
            "mentor" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.MENTOR)),
                DerivationOp.EnsureAssertion(p, Predicate.RELATED, id, RelatedType.TRUST)
            )
            "bestFriend" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.FRIEND)),
                DerivationOp.EnsureAssertion(p, Predicate.RELATED, id, RelatedType.CARE)
            )
            "rivalNeed", "friendlyRival" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.RIVAL)),
                DerivationOp.EnsureAssertion(p, Predicate.RELATED, id, RelatedType.RIVALRY)
            )
            "romantic" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.LOVE_INTEREST)),
                DerivationOp.EnsureAssertion(p, Predicate.RELATED, id, RelatedType.CARE)
            )
            "parental", "sibling" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.FAMILY))
            )
            "antagonistNeed" -> listOf(
                DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.ANTAGONIST)),
                DerivationOp.EnsureAssertion(id, Predicate.OPPOSES, p)
            )
            else -> emptyList()
        }
    }

    private fun antagonist(choiceId: String): List<DerivationOp> {
        val p = LedgerIds.PROTAGONIST
        return when (choiceId) {
            "organization" -> {
                val id = LedgerIds.FACTION_ORGANIZATION
                listOf(
                    DerivationOp.EnsureEntity(EntityKind.FACTION, id, setOf(NarrativeSeat.ANTAGONIST)),
                    DerivationOp.EnsureAssertion(id, Predicate.OPPOSES, p)
                )
            }
            "rival" -> {
                val id = LedgerIds.character("antagonistRival")
                listOf(
                    DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.RIVAL)),
                    DerivationOp.EnsureAssertion(p, Predicate.RELATED, id, RelatedType.RIVALRY),
                    DerivationOp.EnsureAssertion(id, Predicate.OPPOSES, p)
                )
            }
            "authority" -> {
                val id = LedgerIds.character("authority")
                listOf(
                    DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.AUTHORITY)),
                    DerivationOp.EnsureAssertion(id, Predicate.OPPOSES, p)
                )
            }
            "tyrant" -> {
                val id = LedgerIds.character("tyrant")
                listOf(
                    DerivationOp.EnsureEntity(EntityKind.CHARACTER, id, setOf(NarrativeSeat.AUTHORITY)),
                    DerivationOp.EnsureAssertion(id, Predicate.OPPOSES, p)
                )
            }
            else -> emptyList()
        }
    }

    private fun nucleus(choiceId: String): List<DerivationOp> = when (choiceId) {
        "hiddenTruth" -> listOf(
            DerivationOp.EnsureEntity(EntityKind.SECRET, LedgerIds.SECRET_HIDDEN_TRUTH, emptySet())
        )
        else -> emptyList()
    }

    private fun goal(choiceId: String): List<DerivationOp> {
        val owner = LedgerIds.PROTAGONIST
        return when (choiceId) {
            "truth" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_TRUTH, owner, "Descubrir la verdad")
            )
            "protect" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_PROTECT, owner, "Proteger a alguien")
            )
            "revengeGoal" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_REVENGE, owner, "Vengarse")
            )
            "survive" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_SURVIVE, owner, "Sobrevivir")
            )
            "win" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_WIN, owner, "Ganar")
            )
            "escape" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_ESCAPE, owner, "Escapar")
            )
            "findPerson" -> listOf(
                DerivationOp.EnsureGoal(LedgerIds.GOAL_BE_WITH_PERSON, owner, "Estar con esa persona")
            )
            else -> emptyList()
        }
    }

    private fun elements(choiceId: String): List<DerivationOp> = when (choiceId) {
        "magic" -> listOf(DerivationOp.SetFlagMagic(true))
        else -> emptyList()
    }

    private fun world(choiceId: String): List<DerivationOp> = when (choiceId) {
        "fantasyWorld" -> listOf(DerivationOp.SetFlagMagic(true))
        else -> emptyList()
    }

    private fun scale(choiceId: String): List<DerivationOp> = when (choiceId) {
        "room", "house", "street", "town", "region", "world", "planet", "worlds" ->
            listOf(DerivationOp.SetFlagScale(choiceId))
        else -> emptyList()
    }
}
