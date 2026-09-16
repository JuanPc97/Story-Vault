package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryDeriverTest {

    @Test
    fun derive_isDeterministic() {
        val session = LaboratoryFixtures.paperSession()
        assertEquals(Deriver.derive(session), Deriver.derive(session))
    }

    @Test
    fun mystery_doesNotCreateRival() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.entities.none { NarrativeSeat.RIVAL in it.seats })
        assertTrue(ledger.entities.isEmpty())
    }

    @Test
    fun identity_doesNotCreateSecret() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
    }

    @Test
    fun hiddenTruth_createsSecret_withoutHides() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        val ledger = Deriver.derive(session)
        assertEquals(1, ledger.entitiesOf(EntityKind.SECRET).size)
        assertTrue(ledger.assertions.none { it.predicate == Predicate.HIDES })
    }

    @Test
    fun organization_alone_doesNotHide() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.entity(LedgerIds.FACTION_ORGANIZATION) != null)
        assertTrue(ledger.assertions.none { it.predicate == Predicate.HIDES })
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.FACTION_ORGANIZATION, Predicate.OPPOSES, LedgerIds.PROTAGONIST)
            )
        )
    }

    @Test
    fun hiddenTruth_plusOrganization_producesHides() {
        val ledger = Deriver.derive(LaboratoryFixtures.paperSession())
        assertTrue(
            ledger.hasAssertion(
                Assertion(
                    LedgerIds.FACTION_ORGANIZATION,
                    Predicate.HIDES,
                    LedgerIds.SECRET_HIDDEN_TRUTH
                )
            )
        )
    }

    @Test
    fun paperBase_hasCastGoalAndRelations() {
        val ledger = Deriver.derive(LaboratoryFixtures.paperSession())
        assertTrue(ledger.entity(LedgerIds.PROTAGONIST) != null)
        assertTrue(ledger.hasSeat(NarrativeSeat.MENTOR))
        assertTrue(ledger.hasSeat(NarrativeSeat.RIVAL))
        assertTrue(ledger.hasSeat(NarrativeSeat.FRIEND))
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, ledger.entitiesOf(EntityKind.SECRET).single().id)
        assertEquals(LedgerIds.FACTION_ORGANIZATION, ledger.entitiesOf(EntityKind.FACTION).single().id)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertEquals("Descubrir la verdad", ledger.goal?.label)
        val rivalId = LedgerIds.character("rivalNeed")
        val friendId = LedgerIds.character("bestFriend")
        val mentorId = LedgerIds.character("mentor")
        assertTrue(ledger.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.RIVALRY)))
        assertTrue(ledger.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.CARE)))
        assertTrue(ledger.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST)))
        assertFalse(ledger.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
    }

    @Test
    fun magicAndScale_flags() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, "magic")
        session = ScriptGuide.selectSingle(session, GuideIds.WORLD_SCALE, "town")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.flags.hasMagic)
        assertEquals("town", ledger.flags.scale)
    }

    @Test
    fun whoAmI_doesNotCreateSecret() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "whoAmI")
        assertTrue(Deriver.derive(session).entitiesOf(EntityKind.SECRET).isEmpty())
    }

    @Test
    fun differentChoices_differentLedgers() {
        var a = ScriptGuide.begin(ScriptGuide.start())
        a = ScriptGuide.selectSingle(a, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        var b = ScriptGuide.begin(ScriptGuide.start())
        b = ScriptGuide.selectSingle(b, GuideIds.IDEA_NUCLEUS, "findPlace")
        assertNotEquals(Deriver.derive(a), Deriver.derive(b))
        assertNull(Deriver.derive(b).entity(LedgerIds.SECRET_HIDDEN_TRUTH))
    }

    @Test
    fun secretSocieties_doesNotCreateFaction() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, "secretSocieties")
        assertTrue(Deriver.derive(session).entitiesOf(EntityKind.FACTION).isEmpty())
    }

    @Test
    fun neededSeats_followExplicitChoices() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "romantic")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "parental")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "antagonistNeed")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(ledger.hasSeat(NarrativeSeat.FAMILY))
        assertTrue(ledger.hasSeat(NarrativeSeat.ANTAGONIST))
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.character("antagonistNeed"), Predicate.OPPOSES, LedgerIds.PROTAGONIST)
            )
        )
    }

    @Test
    fun fantasyWorld_setsMagic() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.WORLD_TYPE, "fantasyWorld")
        assertTrue(Deriver.derive(session).flags.hasMagic)
    }
}
