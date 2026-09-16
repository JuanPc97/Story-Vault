package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.NarrativeBank
import com.shadow.storyvault.domain.narrative.NarrativeSeat

object Deriver {

    fun derive(session: GuideSession): StoryLedger {
        val refs = selectedRefs(session)
        val ops = mutableListOf<DerivationOp>()
        refs.forEach { ref ->
            if (ref.bankId == GuideIds.BANK_ARCHETYPE) {
                ops += DerivationOp.EnsureEntity(
                    EntityKind.CHARACTER,
                    LedgerIds.PROTAGONIST,
                    setOf(NarrativeSeat.PROTAGONIST)
                )
            } else {
                ops += DerivationCatalog.opsFor(ref)
            }
        }
        var ledger = StoryLedger()
        val labels = mutableMapOf<String, String>()
        refs.forEach { ref ->
            val title = NarrativeBank.choice(ref.bankId, ref.choiceId)?.title
            if (title != null) {
                when {
                    ref.bankId == GuideIds.BANK_ARCHETYPE ->
                        labels[LedgerIds.PROTAGONIST] = title
                    ref.bankId == GuideIds.BANK_NEEDED ->
                        labels[LedgerIds.character(ref.choiceId)] = title
                    ref.bankId == GuideIds.BANK_ANTAGONIST && ref.choiceId == "organization" ->
                        labels[LedgerIds.FACTION_ORGANIZATION] = title
                    ref.bankId == GuideIds.BANK_ANTAGONIST && ref.choiceId == "rival" ->
                        labels[LedgerIds.character("antagonistRival")] = title
                    ref.bankId == GuideIds.BANK_ANTAGONIST && ref.choiceId == "authority" ->
                        labels[LedgerIds.character("authority")] = title
                    ref.bankId == GuideIds.BANK_ANTAGONIST && ref.choiceId == "tyrant" ->
                        labels[LedgerIds.character("tyrant")] = title
                    ref.bankId == GuideIds.BANK_NUCLEUS && ref.choiceId == "hiddenTruth" ->
                        labels[LedgerIds.SECRET_HIDDEN_TRUTH] = title
                }
            }
        }
        ops.filterIsInstance<DerivationOp.EnsureEntity>().forEach { op ->
            ledger = ledger.withEntity(entityOf(op, labels[op.id] ?: defaultLabel(op)))
        }
        ops.filterIsInstance<DerivationOp.SetFlagMagic>().forEach { op ->
            ledger = ledger.withFlags(ledger.flags.copy(hasMagic = op.hasMagic))
        }
        ops.filterIsInstance<DerivationOp.SetFlagScale>().forEach { op ->
            ledger = ledger.withFlags(ledger.flags.copy(scale = op.scale))
        }
        ops.filterIsInstance<DerivationOp.EnsureAssertion>().forEach { op ->
            if (ledger.entity(op.subjectId) != null && ledger.entity(op.objectId) != null) {
                ledger = ledger.withAssertion(
                    Assertion(op.subjectId, op.predicate, op.objectId, op.relatedType)
                )
            }
        }
        ops.filterIsInstance<DerivationOp.EnsureGoal>().forEach { op ->
            if (ledger.entity(op.ownerId) != null) {
                ledger = ledger.withGoal(
                    Goal(id = op.id, ownerId = op.ownerId, label = op.label, status = GoalStatus.ACTIVE)
                )
            }
        }
        val hasSecret = ledger.entity(LedgerIds.SECRET_HIDDEN_TRUTH) != null
        val hasOrg = ledger.entity(LedgerIds.FACTION_ORGANIZATION) != null
        if (hasSecret && hasOrg) {
            ledger = ledger.withAssertion(
                Assertion(
                    LedgerIds.FACTION_ORGANIZATION,
                    Predicate.HIDES,
                    LedgerIds.SECRET_HIDDEN_TRUTH
                )
            )
        }
        return ledger
    }

    private fun selectedRefs(session: GuideSession): List<ChoiceRef> {
        val refs = mutableListOf<ChoiceRef>()
        session.answers.forEach { (fieldId, answer) ->
            val bankId = GuideContent.field(fieldId)?.bankId ?: return@forEach
            answer.selectedIds.forEach { choiceId ->
                if (choiceId != GuideIds.CUSTOM) refs += ChoiceRef(bankId, choiceId)
            }
        }
        return refs
    }

    private fun entityOf(op: DerivationOp.EnsureEntity, label: String): LedgerEntity = when (op.kind) {
        EntityKind.CHARACTER -> LedgerEntity.Character(op.id, label, op.seats)
        EntityKind.FACTION -> LedgerEntity.Faction(op.id, label, op.seats)
        EntityKind.PLACE -> LedgerEntity.Place(op.id, label, op.seats)
        EntityKind.SECRET -> LedgerEntity.Secret(op.id, label, op.seats)
    }

    private fun defaultLabel(op: DerivationOp.EnsureEntity): String = when (op.kind) {
        EntityKind.CHARACTER -> "Personaje"
        EntityKind.FACTION -> "Facción"
        EntityKind.PLACE -> "Lugar"
        EntityKind.SECRET -> "Secreto"
    }
}
