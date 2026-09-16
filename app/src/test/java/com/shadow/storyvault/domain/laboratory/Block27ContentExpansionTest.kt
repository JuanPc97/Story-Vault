package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Block27ContentExpansionTest {

    @Test
    fun mystery_newPointsAndBranchAfterClue() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val offered = offered(afterClue)
        assertTrue(offered.contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertTrue(offered.contains(PlotPointCatalog.FRIEND_UNEASY))
        assertTrue(offered.contains(PlotPointCatalog.FACE_THE_TRUTH))
        assertTrue(offered.contains(PlotPointCatalog.CONCEAL_THE_SUSPICION))
        assertFalse(offered.contains(PlotPointCatalog.CONFIDE_IN_FRIEND))

        val faced = LaboratoryFixtures.accept(afterClue, PlotPointCatalog.FACE_THE_TRUTH)
        val facedLedger = Laboratory.currentLedger(faced)
        assertTrue(facedLedger.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertEquals(GoalStatus.ACTIVE, facedLedger.goal?.status)
        assertTrue(offered(faced).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertFalse(offered(faced).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
        assertFalse(offered(faced).contains(PlotPointCatalog.FACE_THE_TRUTH))

        val concealed = LaboratoryFixtures.accept(afterClue, PlotPointCatalog.CONCEAL_THE_SUSPICION)
        assertTrue(
            Laboratory.currentLedger(concealed).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.HIDES, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(offered(concealed).contains(PlotPointCatalog.COME_CLEAN))
        assertFalse(Laboratory.currentLedger(concealed).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
    }

    @Test
    fun mystery_confrontRivalChangesOpposition() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val rivalId = LedgerIds.character("rivalNeed")
        assertTrue(offered(session).contains(PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET)
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.OPPOSES, rivalId)
            )
        )
        assertTrue(
            Laboratory.opportunities(session).any { it.kind == OpportunityKind.OPPOSITION_UNRESOLVED }
        )
        assertFalse(offered(session).contains(PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET))
    }

    @Test
    fun adventure_branchAfterBarrier() {
        val afterBarrier = LaboratoryFixtures.accept(
            LaboratoryFixtures.adventureSession(),
            PlotPointCatalog.FIRST_BARRIER
        )
        val offered = offered(afterBarrier)
        assertTrue(offered.contains(PlotPointCatalog.RIVAL_CHALLENGES_READINESS))
        assertTrue(offered.contains(PlotPointCatalog.ASK_MENTOR_FOR_HELP))
        assertTrue(offered.contains(PlotPointCatalog.SEEK_ANOTHER_PATH))

        val asked = LaboratoryFixtures.accept(afterBarrier, PlotPointCatalog.ASK_MENTOR_FOR_HELP)
        assertTrue(
            Laboratory.currentLedger(asked).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("mentor"),
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(
            Laboratory.currentLedger(asked).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.STRAIN
                )
            )
        )

        val side = LaboratoryFixtures.accept(afterBarrier, PlotPointCatalog.SEEK_ANOTHER_PATH)
        val sideLedger = Laboratory.currentLedger(side)
        assertFalse(
            sideLedger.hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(
            sideLedger.hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("mentor"),
                    RelatedType.RESPECT
                )
            )
        )
        assertTrue(offered(side).contains(PlotPointCatalog.WALK_THE_SIDE_ROUTE))
        assertFalse(offered(side).contains(PlotPointCatalog.AUTHORITY_CLOSES_PATH))
        assertNotEquals(Laboratory.currentLedger(asked).assertions, sideLedger.assertions)
    }

    @Test
    fun romance_branchAfterCloseness() {
        val afterClose = LaboratoryFixtures.accept(
            LaboratoryFixtures.romanceSession(),
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
        )
        val offered = offered(afterClose)
        assertTrue(offered.contains(PlotPointCatalog.RIVAL_CREATES_TENSION))
        assertTrue(offered.contains(PlotPointCatalog.REPAIR_THE_BOND))
        assertTrue(offered.contains(PlotPointCatalog.OFFER_RESPECT))

        val repaired = LaboratoryFixtures.accept(afterClose, PlotPointCatalog.REPAIR_THE_BOND)
        val loveId = LedgerIds.character("romantic")
        assertFalse(
            Laboratory.currentLedger(repaired).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.STRAIN)
            )
        )
        assertTrue(offered(repaired).contains(PlotPointCatalog.OFFER_RESPECT))
        assertFalse(offered(repaired).contains(PlotPointCatalog.RIVAL_CREATES_TENSION))

        val respected = LaboratoryFixtures.accept(afterClose, PlotPointCatalog.OFFER_RESPECT)
        assertTrue(
            Laboratory.currentLedger(respected).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.RESPECT)
            )
        )
        assertTrue(
            Laboratory.currentLedger(respected).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.STRAIN)
            )
        )
        assertTrue(offered(respected).contains(PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES))
    }

    @Test
    fun conflict_fixtureAndBranch() {
        val session = LaboratoryFixtures.conflictSession()
        val ledger = Laboratory.currentLedger(session)
        assertEquals(LedgerIds.GOAL_WIN, ledger.goal?.id)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertTrue(ledger.hasSeat(NarrativeSeat.RIVAL))
        assertTrue(ledger.hasSeat(NarrativeSeat.AUTHORITY))
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        val offered = offered(session)
        assertTrue(offered.contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered.contains(PlotPointCatalog.RAISE_THE_STAKES))

        val rivalPath = LaboratoryFixtures.accept(session, PlotPointCatalog.RAISE_THE_STAKES)
        assertTrue(
            Laboratory.currentLedger(rivalPath).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("rivalNeed"),
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(offered(rivalPath).contains(PlotPointCatalog.DEMAND_RECOGNITION))
        val recognized = LaboratoryFixtures.accept(rivalPath, PlotPointCatalog.DEMAND_RECOGNITION)
        val claimed = LaboratoryFixtures.accept(recognized, PlotPointCatalog.CLAIM_VICTORY)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(claimed).goal?.status)
        assertTrue(offered(claimed).contains(PlotPointCatalog.COST_OF_WINNING))

        val authorityPath = LaboratoryFixtures.accept(session, PlotPointCatalog.FIRST_BARRIER)
        assertFalse(offered(authorityPath).contains(PlotPointCatalog.CLAIM_VICTORY))
        assertNotEquals(
            Laboratory.currentLedger(rivalPath).assertions,
            Laboratory.currentLedger(authorityPath).assertions
        )
    }

    @Test
    fun principalBranch_sameLedger_twoChoices_diverge() {
        val shared = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertTrue(offered(shared).containsAll(
            listOf(PlotPointCatalog.FACE_THE_TRUTH, PlotPointCatalog.RIVAL_KNOWS_MORE)
        ))

        val pathA = LaboratoryFixtures.accept(shared, PlotPointCatalog.FACE_THE_TRUTH)
        val pathB = LaboratoryFixtures.accept(shared, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val ledgerA = Laboratory.currentLedger(pathA)
        val ledgerB = Laboratory.currentLedger(pathB)
        assertTrue(ledgerA.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertFalse(ledgerB.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(
            ledgerB.knows(LedgerIds.character("rivalNeed"), LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertNotEquals(offered(pathA), offered(pathB))
        assertTrue(offered(pathA).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertFalse(offered(pathB).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertTrue(offered(pathB).contains(PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET))
        assertFalse(offered(pathA).contains(PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET))
        assertNotEquals(
            Laboratory.opportunities(pathA).map { it.kind }.toSet(),
            Laboratory.opportunities(pathB).map { it.kind }.toSet()
        )
    }

    @Test
    fun replay_undoThenOtherBranch_isClean() {
        val start = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val afterA = LaboratoryFixtures.accept(start, PlotPointCatalog.FACE_THE_TRUTH)
        assertTrue(Laboratory.currentLedger(afterA).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        val undone = Laboratory.dropLast(afterA)
        assertEquals(Laboratory.currentLedger(start), Laboratory.currentLedger(undone))
        val afterB = LaboratoryFixtures.accept(undone, PlotPointCatalog.RIVAL_KNOWS_MORE)
        assertFalse(Laboratory.currentLedger(afterB).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(
            Laboratory.currentLedger(afterB).knows(LedgerIds.character("rivalNeed"), LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertEquals(2, afterB.history.size)
        assertFalse(afterB.history.any { it.needsReview })
    }

    @Test
    fun hybrids_keepCoreOffersWithoutAbsurdSeats() {
        val mysteryRomance = ScriptGuide.toggleMulti(
            ScriptGuide.toggleMulti(LaboratoryFixtures.paperSession(), GuideIds.IDEA_TYPE, "romance"),
            GuideIds.CHARACTERS_NEEDED,
            "romantic"
        )
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(mysteryRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(Laboratory.suggest(mysteryRomance).any { it.seat == NarrativeSeat.AUTHORITY })

        val mysteryAdventure = ScriptGuide.toggleMulti(
            LaboratoryFixtures.paperSession(),
            GuideIds.IDEA_TYPE,
            "adventure"
        )
        assertTrue(offered(mysteryAdventure).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(mysteryAdventure).contains(PlotPointCatalog.FIRST_BARRIER))

        val adventureRomance = ScriptGuide.toggleMulti(
            ScriptGuide.toggleMulti(LaboratoryFixtures.adventureSession(), GuideIds.IDEA_TYPE, "romance"),
            GuideIds.CHARACTERS_NEEDED,
            "romantic"
        )
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(adventureRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun existingSlicesStillWalk() {
        walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FRIEND_UNEASY,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        walk(
            LaboratoryFixtures.adventureSession(),
            listOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
                PlotPointCatalog.MENTOR_WARNS_OF_COST,
                PlotPointCatalog.AUTHORITY_CLOSES_PATH,
                PlotPointCatalog.PROTAGONIST_MUST_CHOOSE,
                PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES,
                PlotPointCatalog.FIRST_STEP_INTO_FREEDOM
            )
        ).also {
            assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(it).goal?.status)
        }
        walk(
            LaboratoryFixtures.romanceSession(),
            listOf(
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
                PlotPointCatalog.RIVAL_CREATES_TENSION,
                PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY,
                PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE,
                PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES,
                PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS,
                PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE
            )
        )
    }

    private fun offered(session: GuideSession): Set<String> = LaboratoryFixtures.offeredIds(session)

    private fun walk(start: GuideSession, ids: List<String>): GuideSession {
        var session = start
        ids.forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
        }
        return session
    }
}
