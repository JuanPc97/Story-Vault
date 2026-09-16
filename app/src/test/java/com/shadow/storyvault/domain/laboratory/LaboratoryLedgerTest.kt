package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryLedgerTest {

    @Test
    fun relatedTypes_coexist_andRetractRemovesOnlyOne() {
        var ledger = StoryLedger()
            .withEntity(LedgerEntity.Character("a", "A", setOf(NarrativeSeat.PROTAGONIST)))
            .withEntity(LedgerEntity.Character("b", "B", setOf(NarrativeSeat.RIVAL)))
        val rivalry = Assertion("a", Predicate.RELATED, "b", RelatedType.RIVALRY)
        val strain = Assertion("a", Predicate.RELATED, "b", RelatedType.STRAIN)
        ledger = ledger.withAssertion(rivalry).withAssertion(strain)
        assertTrue(ledger.hasAssertion(rivalry))
        assertTrue(ledger.hasAssertion(strain))
        ledger = ledger.withoutAssertion(strain)
        assertTrue(ledger.hasAssertion(rivalry))
        assertFalse(ledger.hasAssertion(strain))
    }

    @Test
    fun absenceOfKnows_meansUnknown() {
        val ledger = StoryLedger()
            .withEntity(LedgerEntity.Character("a", "A", setOf(NarrativeSeat.PROTAGONIST)))
            .withEntity(LedgerEntity.Secret("s", "S"))
        assertFalse(ledger.knows("a", "s"))
        val next = ledger.withAssertion(Assertion("a", Predicate.KNOWS, "s"))
        assertTrue(next.knows("a", "s"))
    }

    @Test
    fun singleGoal_replacedBySetGoal() {
        var ledger = StoryLedger()
            .withEntity(LedgerEntity.Character(LedgerIds.PROTAGONIST, "P", setOf(NarrativeSeat.PROTAGONIST)))
        ledger = EffectApplier.apply(
            ledger,
            listOf(Effect.SetGoal("Uno"), Effect.SetGoal("Dos")),
            emptyMap()
        )
        assertEquals("Dos", ledger.goal?.label)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertEquals(LedgerIds.GOAL_TRUTH, ledger.goal?.id)
        ledger = EffectApplier.apply(ledger, listOf(Effect.FulfillGoal), emptyMap())
        assertEquals(GoalStatus.FULFILLED, ledger.goal?.status)
        ledger = EffectApplier.apply(ledger, listOf(Effect.FailGoal), emptyMap())
        assertEquals(GoalStatus.FAILED, ledger.goal?.status)
    }

    @Test
    fun setGoal_keepsExistingGoalId() {
        var ledger = StoryLedger()
            .withEntity(LedgerEntity.Character(LedgerIds.PROTAGONIST, "P", setOf(NarrativeSeat.PROTAGONIST)))
            .withGoal(Goal(LedgerIds.GOAL_ESCAPE, LedgerIds.PROTAGONIST, "Escapar", GoalStatus.ACTIVE))
        ledger = EffectApplier.apply(ledger, listOf(Effect.SetGoal("Salir de aquí")), emptyMap())
        assertEquals(LedgerIds.GOAL_ESCAPE, ledger.goal?.id)
        assertEquals("Salir de aquí", ledger.goal?.label)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertEquals(LedgerIds.PROTAGONIST, ledger.goal?.ownerId)
    }

    @Test
    fun kill_onlyAffectsCharacterAlive() {
        val mentor = LedgerEntity.Character("m", "M", setOf(NarrativeSeat.MENTOR))
        var ledger = StoryLedger().withEntity(mentor)
        ledger = EffectApplier.apply(
            ledger,
            listOf(Effect.Kill("mentor")),
            mapOf("mentor" to "m")
        )
        assertFalse(ledger.entity("m")!!.alive)
        assertEquals(1, ledger.entities.size)
    }

    @Test
    fun macros_becomeAssertions_andPlotPointsDoNotSpawn() {
        val before = Deriver.derive(LaboratoryFixtures.paperSession())
        val count = before.entities.size
        val binding = mapOf(
            "investigator" to LedgerIds.PROTAGONIST,
            "secret" to LedgerIds.SECRET_HIDDEN_TRUTH
        )
        val after = EffectApplier.apply(
            before,
            listOf(Effect.Suspect(LedgerRef.Slot("investigator"), LedgerRef.Slot("secret"))),
            binding
        )
        assertEquals(count, after.entities.size)
        assertTrue(after.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)))
        PlotPointCatalog.all.forEach { point ->
            point.effects.forEach { effect ->
                assertTrue(
                    point.id,
                    effect is Effect.Assert ||
                        effect is Effect.Retract ||
                        effect is Effect.SetGoal ||
                        effect is Effect.FulfillGoal ||
                        effect is Effect.FailGoal ||
                        effect is Effect.Kill ||
                        effect is Effect.Know ||
                        effect is Effect.Suspect ||
                        effect is Effect.Hide ||
                        effect is Effect.Oppose ||
                        effect is Effect.Relate
                )
            }
        }
    }

    @Test
    fun emptySession_hasNoEntities() {
        val ledger = Deriver.derive(GuideSession())
        assertTrue(ledger.entities.isEmpty())
        assertNull(ledger.goal)
    }

    @Test
    fun entities_ofEachKind_keepStableIdsAndSeats() {
        val ledger = StoryLedger()
            .withEntity(LedgerEntity.Character("c", "Cara", setOf(NarrativeSeat.PROTAGONIST)))
            .withEntity(LedgerEntity.Faction("f", "Red", setOf(NarrativeSeat.ANTAGONIST)))
            .withEntity(LedgerEntity.Place("p", "Ciudad"))
            .withEntity(LedgerEntity.Secret("s", "Verdad"))
        assertEquals(EntityKind.CHARACTER, ledger.entity("c")!!.kind)
        assertEquals(EntityKind.FACTION, ledger.entity("f")!!.kind)
        assertEquals(EntityKind.PLACE, ledger.entity("p")!!.kind)
        assertEquals(EntityKind.SECRET, ledger.entity("s")!!.kind)
        assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
        assertTrue(ledger.entity("c")!!.alive)
        assertEquals(1, ledger.entitiesOf(EntityKind.SECRET).size)
    }

    @Test
    fun assertions_areDirected_andRetractIsExact() {
        var ledger = StoryLedger()
            .withEntity(LedgerEntity.Character("a", "A", setOf(NarrativeSeat.PROTAGONIST)))
            .withEntity(LedgerEntity.Secret("s", "S"))
        val knows = Assertion("a", Predicate.KNOWS, "s")
        val reverse = Assertion("s", Predicate.KNOWS, "a")
        ledger = EffectApplier.apply(
            ledger,
            listOf(Effect.Assert(LedgerRef.Entity("a"), Predicate.KNOWS, LedgerRef.Entity("s"))),
            emptyMap()
        )
        assertTrue(ledger.hasAssertion(knows))
        assertFalse(ledger.hasAssertion(reverse))
        ledger = EffectApplier.apply(
            ledger,
            listOf(Effect.Retract(LedgerRef.Entity("a"), Predicate.KNOWS, LedgerRef.Entity("s"))),
            emptyMap()
        )
        assertFalse(ledger.hasAssertion(knows))
        assertFalse(ledger.knows("a", "s"))
    }

    @Test
    fun hideAndOppose_macros() {
        val ledger = StoryLedger()
            .withEntity(LedgerEntity.Faction("org", "Org", setOf(NarrativeSeat.ANTAGONIST)))
            .withEntity(LedgerEntity.Secret("s", "S"))
            .withEntity(LedgerEntity.Character("f", "F", setOf(NarrativeSeat.FRIEND)))
        val next = EffectApplier.apply(
            ledger,
            listOf(
                Effect.Hide(LedgerRef.Entity("org"), LedgerRef.Entity("s")),
                Effect.Oppose(LedgerRef.Entity("org"), LedgerRef.Entity("f"))
            ),
            emptyMap()
        )
        assertTrue(next.hasAssertion(Assertion("org", Predicate.HIDES, "s")))
        assertTrue(next.hasAssertion(Assertion("org", Predicate.OPPOSES, "f")))
        assertEquals(ledger.entities.size, next.entities.size)
    }
}
