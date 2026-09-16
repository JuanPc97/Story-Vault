package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryPaperTest {

    @Test
    fun mysteryIdentity_paperChain_pp1ToPp7() {
        var session = LaboratoryFixtures.paperSession()
        val base = Laboratory.currentLedger(session)
        assertTrue(base.hasSeat(com.shadow.storyvault.domain.narrative.NarrativeSeat.PROTAGONIST))
        assertTrue(base.hasSeat(com.shadow.storyvault.domain.narrative.NarrativeSeat.MENTOR))
        assertTrue(base.hasSeat(com.shadow.storyvault.domain.narrative.NarrativeSeat.RIVAL))
        assertTrue(base.hasSeat(com.shadow.storyvault.domain.narrative.NarrativeSeat.FRIEND))
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, base.entitiesOf(EntityKind.SECRET).single().id)
        assertEquals(LedgerIds.FACTION_ORGANIZATION, base.entitiesOf(EntityKind.FACTION).single().id)
        assertEquals(GoalStatus.ACTIVE, base.goal?.status)
        assertTrue(session.history.isEmpty())

        val rivalId = LedgerIds.character("rivalNeed")
        val friendId = LedgerIds.character("bestFriend")
        val mentorId = LedgerIds.character("mentor")
        val rivalry = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.RIVALRY)
        val care = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.CARE)
        val trust = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST)
        assertTrue(base.hasAssertion(rivalry))
        assertTrue(base.hasAssertion(care))
        assertTrue(base.hasAssertion(trust))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val after1 = Laboratory.currentLedger(session)
        assertTrue(after1.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)))
        assertFalse(after1.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val after2 = Laboratory.currentLedger(session)
        val strainRival = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
        assertTrue(after2.hasAssertion(rivalry))
        assertTrue(after2.hasAssertion(strainRival))
        assertTrue(after2.knows(rivalId, LedgerIds.SECRET_HIDDEN_TRUTH))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.FRIEND_UNEASY)
        val after3 = Laboratory.currentLedger(session)
        assertTrue(after3.hasAssertion(Assertion(friendId, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        val after4 = Laboratory.currentLedger(session)
        val strainMentor = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.STRAIN)
        assertTrue(after4.hasAssertion(Assertion(mentorId, Predicate.KNOWS, LedgerIds.SECRET_HIDDEN_TRUTH)))
        assertTrue(after4.hasAssertion(trust))
        assertTrue(after4.hasAssertion(strainMentor))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ORG_USES_THE_BOND)
        val after5 = Laboratory.currentLedger(session)
        assertTrue(
            after5.hasAssertion(Assertion(LedgerIds.FACTION_ORGANIZATION, Predicate.OPPOSES, friendId))
        )

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        val after6 = Laboratory.currentLedger(session)
        val strainFriend = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.STRAIN)
        assertTrue(after6.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertEquals(GoalStatus.FULFILLED, after6.goal?.status)
        assertTrue(after6.hasAssertion(care))
        assertTrue(after6.hasAssertion(strainFriend))
        assertTrue(after6.hasAssertion(rivalry))
        assertTrue(after6.hasAssertion(strainRival))
        assertTrue(after6.hasAssertion(trust))
        assertTrue(after6.hasAssertion(strainMentor))

        val catalog = PlotPointCatalog.byId()
        val pp1 = PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!
        val bind1 = Bind.bind(pp1, after6, NarrativeContext.from(session))
        assertFalse(
            PreconditionEvaluator.allHold(
                point = pp1,
                ledger = after6,
                binding = bind1.assignment,
                history = emptyList(),
                catalog = catalog,
                checkUnused = false
            )
        )
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.AFTERMATH_OWN_CHOICE)
        val after7 = Laboratory.currentLedger(session)
        val respectMentor = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.RESPECT)
        assertTrue(after7.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(after7.hasAssertion(respectMentor))
        assertTrue(after7.hasAssertion(strainMentor))
        assertEquals(GoalStatus.FULFILLED, after7.goal?.status)
        assertEquals(7, session.history.size)
        assertTrue(session.history.none { it.needsReview })
        assertEquals(Laboratory.currentLedger(session), Laboratory.currentLedger(session))
    }
}
