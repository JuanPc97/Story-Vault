package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Block29CoherenceQaTest {

    // --- 29.1 Combinaciones ---

    @Test
    fun combinations_mysteryIdentityFriendshipRomance_ledgersAndOffers() {
        val identity = LaboratoryFixtures.paperSession()
        assertComboLedger(
            identity,
            goalId = LedgerIds.GOAL_TRUTH,
            secret = true,
            seats = setOf(
                NarrativeSeat.PROTAGONIST,
                NarrativeSeat.MENTOR,
                NarrativeSeat.FRIEND,
                NarrativeSeat.RIVAL
            ),
            expectedOffers = setOf(PlotPointCatalog.CLUE_WRONG_BELIEF),
            forbiddenOffers = setOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
            )
        )
        assertTrue(
            Laboratory.currentLedger(identity).hasAssertion(
                Assertion(
                    LedgerIds.FACTION_ORGANIZATION,
                    Predicate.HIDES,
                    LedgerIds.SECRET_HIDDEN_TRUTH
                )
            )
        )
        assertEquals(
            PlotApplicability.OTHER,
            grade(identity, PlotPointCatalog.FIRST_BARRIER)
        )

        val friendship = LaboratoryFixtures.withTheme(identity, "friendship")
        assertTrue(Laboratory.currentLedger(friendship).hasSeat(NarrativeSeat.FRIEND))
        assertTrue(offered(friendship).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(friendship).contains(PlotPointCatalog.ASK_A_FRIEND))
        assertNotEquals(PlotApplicability.OTHER, grade(friendship, PlotPointCatalog.ASK_A_FRIEND))

        val romance = LaboratoryFixtures.mysteryRomance()
        assertComboLedger(
            romance,
            goalId = LedgerIds.GOAL_TRUTH,
            secret = true,
            seats = setOf(NarrativeSeat.LOVE_INTEREST, NarrativeSeat.FRIEND, NarrativeSeat.RIVAL),
            expectedOffers = setOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
            ),
            forbiddenOffers = setOf(PlotPointCatalog.FIRST_BARRIER)
        )
        val afterClue = LaboratoryFixtures.accept(romance, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertTrue(
            Laboratory.currentLedger(afterClue).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
    }

    @Test
    fun combinations_adventureFreedomGrowthRomance() {
        val adventure = LaboratoryFixtures.adventureSession()
        assertComboLedger(
            adventure,
            goalId = LedgerIds.GOAL_ESCAPE,
            secret = false,
            seats = setOf(
                NarrativeSeat.PROTAGONIST,
                NarrativeSeat.MENTOR,
                NarrativeSeat.RIVAL,
                NarrativeSeat.AUTHORITY
            ),
            expectedOffers = setOf(PlotPointCatalog.FIRST_BARRIER, PlotPointCatalog.RAISE_THE_STAKES),
            forbiddenOffers = setOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
            )
        )
        assertTrue(
            Laboratory.currentLedger(adventure).hasAssertion(
                Assertion(
                    LedgerIds.character("authority"),
                    Predicate.OPPOSES,
                    LedgerIds.PROTAGONIST
                )
            )
        )
        assertNotEquals(PlotApplicability.PRIMARY, grade(adventure, PlotPointCatalog.CLUE_WRONG_BELIEF))

        val withRomance = LaboratoryFixtures.adventureRomance()
        assertTrue(offered(withRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(withRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(withRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun combinations_conflictPowerFriendshipAdventure() {
        val conflict = LaboratoryFixtures.conflictSession()
        assertComboLedger(
            conflict,
            goalId = LedgerIds.GOAL_WIN,
            secret = false,
            seats = setOf(NarrativeSeat.PROTAGONIST, NarrativeSeat.RIVAL, NarrativeSeat.AUTHORITY),
            expectedOffers = setOf(PlotPointCatalog.RAISE_THE_STAKES, PlotPointCatalog.FIRST_BARRIER),
            forbiddenOffers = setOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
            )
        )

        val withFriend = LaboratoryFixtures.conflictFriendship()
        assertTrue(Laboratory.currentLedger(withFriend).hasSeat(NarrativeSeat.FRIEND))
        assertTrue(offered(withFriend).contains(PlotPointCatalog.ASK_A_FRIEND))
        assertTrue(offered(withFriend).contains(PlotPointCatalog.RAISE_THE_STAKES))

        val withAdventure = LaboratoryFixtures.conflictAdventure()
        assertTrue(offered(withAdventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(withAdventure).contains(PlotPointCatalog.RAISE_THE_STAKES))
        assertFalse(Laboratory.currentLedger(withAdventure).entitiesOf(EntityKind.SECRET).isNotEmpty())
    }

    @Test
    fun combinations_hybrids_keepNaturalOffers() {
        val mysteryAdventure = LaboratoryFixtures.mysteryAdventure()
        assertTrue(offered(mysteryAdventure).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(mysteryAdventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(Laboratory.suggest(mysteryAdventure).any { it.seat == NarrativeSeat.AUTHORITY })

        val mysteryRomance = LaboratoryFixtures.mysteryRomance()
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))

        val adventureRomance = LaboratoryFixtures.adventureRomance()
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))

        val triple = LaboratoryFixtures.mysteryAdventureRomance()
        assertTrue(offered(triple).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(triple).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(triple).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertTrue(Laboratory.currentLedger(triple).hasSeat(NarrativeSeat.AUTHORITY))
        assertTrue(Laboratory.currentLedger(triple).hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(Laboratory.currentLedger(triple).entitiesOf(EntityKind.SECRET).isNotEmpty())

        val conflictRomance = LaboratoryFixtures.conflictRomance()
        assertTrue(offered(conflictRomance).contains(PlotPointCatalog.RAISE_THE_STAKES))
        assertTrue(offered(conflictRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))

        val conflictAdventureRomance = LaboratoryFixtures.conflictAdventureRomance()
        assertTrue(offered(conflictAdventureRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(conflictAdventureRomance).contains(PlotPointCatalog.RAISE_THE_STAKES))
        assertTrue(offered(conflictAdventureRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(conflictAdventureRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun combinations_everyOfferSatisfiesPreconditions_andImpossiblePointsStayOut() {
        val sessions = listOf(
            LaboratoryFixtures.paperSession(),
            LaboratoryFixtures.adventureSession(),
            LaboratoryFixtures.romanceSession(),
            LaboratoryFixtures.conflictSession(),
            LaboratoryFixtures.mysteryRomance(),
            LaboratoryFixtures.mysteryAdventureRomance()
        )
        sessions.forEach { session ->
            assertOffersMatchValidity(session)
            Laboratory.offeredPlotPoints(session).forEach { offer ->
                assertTrue(
                    offer.point.id,
                    Laboratory.assignmentHolds(session, offer.point, offer.bind.assignment)
                )
            }
        }
        assertFalse(offered(LaboratoryFixtures.romanceSession()).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(LaboratoryFixtures.paperSession()).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(offered(LaboratoryFixtures.adventureSession()).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(LaboratoryFixtures.conflictSession()).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
    }

    // --- 29.2 Ramas ---

    @Test
    fun branch_mysteryCrisis_knowVsProtect() {
        val crisis = mysteryCrisis()
        assertTrue(offered(crisis).containsAll(
            listOf(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND, PlotPointCatalog.PROTECT_THE_BOND)
        ))
        val fulfilled = LaboratoryFixtures.accept(crisis, PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        val failed = LaboratoryFixtures.accept(crisis, PlotPointCatalog.PROTECT_THE_BOND)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(fulfilled).goal?.status)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(failed).goal?.status)
        assertTrue(Laboratory.currentLedger(fulfilled).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertFalse(Laboratory.currentLedger(failed).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertNotEquals(offered(fulfilled), offered(failed))
        assertTrue(offered(fulfilled).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
        assertTrue(offered(failed).contains(PlotPointCatalog.ACCEPT_THE_COST))
        assertFalse(offered(failed).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
    }

    @Test
    fun branch_knownTruth_confideVsCut() {
        val known = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            PlotPointCatalog.FACE_THE_TRUTH
        )
        val friend = LedgerIds.character("bestFriend")
        val confide = LaboratoryFixtures.accept(known, PlotPointCatalog.CONFIDE_IN_FRIEND)
        val cut = LaboratoryFixtures.accept(known, PlotPointCatalog.THE_TRUTH_CUTS)
        assertTrue(Laboratory.currentLedger(confide).knows(friend, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(Laboratory.currentLedger(cut).knows(friend, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(related(confide, friend, RelatedType.TRUST))
        assertFalse(related(confide, friend, RelatedType.STRAIN))
        assertTrue(related(cut, friend, RelatedType.STRAIN))
        assertFalse(related(cut, friend, RelatedType.TRUST))
        assertNotEquals(offered(confide), offered(cut))
        assertFalse(offered(cut).contains(PlotPointCatalog.ASK_A_FRIEND))
        assertTrue(offered(confide).contains(PlotPointCatalog.ASK_A_FRIEND))
    }

    @Test
    fun branch_conceal_comeCleanVsLie_replay() {
        val concealed = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            PlotPointCatalog.CONCEAL_THE_SUSPICION
        )
        assertTrue(
            Laboratory.currentLedger(concealed).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.HIDES, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        val friend = LedgerIds.character("bestFriend")
        val clean = LaboratoryFixtures.accept(concealed, PlotPointCatalog.COME_CLEAN)
        val lie = LaboratoryFixtures.accept(concealed, PlotPointCatalog.THE_LIE_STRAINS_THE_BOND)
        assertFalse(
            Laboratory.currentLedger(clean).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.HIDES, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(
            Laboratory.currentLedger(lie).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.HIDES, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(related(clean, friend, RelatedType.STRAIN))
        assertTrue(related(lie, friend, RelatedType.STRAIN))
        assertNotEquals(Laboratory.currentLedger(clean).assertions, Laboratory.currentLedger(lie).assertions)

        val replayedClean = Laboratory.revalidate(clean)
        val replayedLie = Laboratory.revalidate(lie)
        assertEquals(Laboratory.currentLedger(clean), Laboratory.currentLedger(replayedClean))
        assertEquals(Laboratory.currentLedger(lie), Laboratory.currentLedger(replayedLie))
        assertFalse(replayedClean.history.any { it.needsReview })
        assertFalse(replayedLie.history.any { it.needsReview })
    }

    @Test
    fun branch_authorityFear_continueVsYield() {
        val afterFear = walk(
            LaboratoryFixtures.adventureSession(),
            listOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
                PlotPointCatalog.MENTOR_WARNS_OF_COST,
                PlotPointCatalog.AUTHORITY_CLOSES_PATH
            )
        )
        assertTrue(offered(afterFear).contains(PlotPointCatalog.PROTAGONIST_MUST_CHOOSE))
        assertTrue(offered(afterFear).contains(PlotPointCatalog.YIELD_TO_THE_BARRIER))
        val continued = LaboratoryFixtures.accept(afterFear, PlotPointCatalog.PROTAGONIST_MUST_CHOOSE)
        val yielded = LaboratoryFixtures.accept(afterFear, PlotPointCatalog.YIELD_TO_THE_BARRIER)
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(continued).goal?.status)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(yielded).goal?.status)
        assertTrue(related(continued, LedgerIds.character("mentor"), RelatedType.RESPECT))
        assertTrue(offered(yielded).contains(PlotPointCatalog.ACCEPT_THE_CAGE))
        assertFalse(offered(continued).contains(PlotPointCatalog.ACCEPT_THE_CAGE))
        val caged = LaboratoryFixtures.accept(yielded, PlotPointCatalog.ACCEPT_THE_CAGE)
        assertFalse(related(caged, LedgerIds.character("authority"), RelatedType.FEAR))
    }

    @Test
    fun branch_romance_repairVsPullAway() {
        val close = LaboratoryFixtures.accept(
            LaboratoryFixtures.romanceSession(),
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
        )
        val love = LedgerIds.character("romantic")
        val repaired = LaboratoryFixtures.accept(close, PlotPointCatalog.REPAIR_THE_BOND)
        val pulled = LaboratoryFixtures.accept(close, PlotPointCatalog.PULL_AWAY)
        assertTrue(related(repaired, love, RelatedType.CARE))
        assertFalse(related(repaired, love, RelatedType.STRAIN))
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(repaired).goal?.status)
        assertFalse(related(pulled, love, RelatedType.CARE))
        assertTrue(related(pulled, love, RelatedType.STRAIN))
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(pulled).goal?.status)
        assertTrue(offered(pulled).contains(PlotPointCatalog.SETTLE_THE_DISTANCE))
        assertFalse(offered(repaired).contains(PlotPointCatalog.SETTLE_THE_DISTANCE))
    }

    @Test
    fun branch_conflict_recognizeVsConcede() {
        val raised = LaboratoryFixtures.accept(
            LaboratoryFixtures.conflictSession(),
            PlotPointCatalog.RAISE_THE_STAKES
        )
        val recognized = LaboratoryFixtures.accept(raised, PlotPointCatalog.DEMAND_RECOGNITION)
        val conceded = LaboratoryFixtures.accept(raised, PlotPointCatalog.CONCEDE_THE_CONTEST)
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(recognized).goal?.status)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(conceded).goal?.status)
        assertTrue(offered(recognized).contains(PlotPointCatalog.CLAIM_VICTORY))
        assertFalse(offered(conceded).contains(PlotPointCatalog.CLAIM_VICTORY))
        assertTrue(offered(conceded).contains(PlotPointCatalog.LIVE_WITH_DEFEAT))
        val claimed = LaboratoryFixtures.accept(recognized, PlotPointCatalog.CLAIM_VICTORY)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(claimed).goal?.status)
        assertTrue(offered(claimed).contains(PlotPointCatalog.COST_OF_WINNING))
        assertFalse(offered(conceded).contains(PlotPointCatalog.COST_OF_WINNING))
    }

    // --- 29.3 Causalidad ---

    @Test
    fun causality_priorStateGatesLaterPoint() {
        assertCausalGate(
            start = LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            enableWith = PlotPointCatalog.MENTOR_ALREADY_KNEW,
            gated = PlotPointCatalog.ORG_USES_THE_BOND
        )
        assertCausalGate(
            start = LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            enableWith = PlotPointCatalog.RIVAL_KNOWS_MORE,
            gated = PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET
        )
        assertCausalGate(
            start = LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            enableWith = PlotPointCatalog.CONCEAL_THE_SUSPICION,
            gated = PlotPointCatalog.COME_CLEAN
        )
        assertCausalGate(
            start = LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            enableWith = PlotPointCatalog.FACE_THE_TRUTH,
            gated = PlotPointCatalog.CONFIDE_IN_FRIEND
        )
        assertCausalGate(
            start = LaboratoryFixtures.adventureSession(),
            enableWith = PlotPointCatalog.FIRST_BARRIER,
            gated = PlotPointCatalog.AUTHORITY_CLOSES_PATH
        )
        assertCausalGate(
            start = LaboratoryFixtures.conflictSession(),
            enableWith = PlotPointCatalog.RAISE_THE_STAKES,
            gated = PlotPointCatalog.DEMAND_RECOGNITION
        )
        val yielded = walk(
            LaboratoryFixtures.adventureSession(),
            listOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
                PlotPointCatalog.MENTOR_WARNS_OF_COST,
                PlotPointCatalog.AUTHORITY_CLOSES_PATH
            )
        )
        assertCausalGate(
            start = yielded,
            enableWith = PlotPointCatalog.YIELD_TO_THE_BARRIER,
            gated = PlotPointCatalog.ACCEPT_THE_CAGE
        )
        val claimed = walk(
            LaboratoryFixtures.conflictSession(),
            listOf(
                PlotPointCatalog.RAISE_THE_STAKES,
                PlotPointCatalog.DEMAND_RECOGNITION
            )
        )
        assertCausalGate(
            start = claimed,
            enableWith = PlotPointCatalog.CLAIM_VICTORY,
            gated = PlotPointCatalog.COST_OF_WINNING
        )
    }

    // --- 29.4 Undo / Replay ---

    @Test
    fun undoReplay_abcThenAbd_matchesFreshAbd() {
        val start = LaboratoryFixtures.paperSession()
        val a = LaboratoryFixtures.accept(start, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val ab = LaboratoryFixtures.accept(a, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val abc = LaboratoryFixtures.accept(ab, PlotPointCatalog.FRIEND_UNEASY)
        val backToAb = Laboratory.dropLast(abc)
        assertEquals(Laboratory.currentLedger(ab), Laboratory.currentLedger(backToAb))
        assertEquals(ab.history.map { it.plotPointId }, backToAb.history.map { it.plotPointId })
        val abd = LaboratoryFixtures.accept(backToAb, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        val freshAbd = walk(
            start,
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.MENTOR_ALREADY_KNEW
            )
        )
        assertEquals(Laboratory.currentLedger(freshAbd), Laboratory.currentLedger(abd))
        assertEquals(freshAbd.history.map { it.plotPointId }, abd.history.map { it.plotPointId })
        assertFalse(abd.history.any { it.needsReview })
        assertFalse(
            Laboratory.currentLedger(abd).hasAssertion(
                Assertion(
                    LedgerIds.character("bestFriend"),
                    Predicate.SUSPECTS,
                    LedgerIds.SECRET_HIDDEN_TRUTH
                )
            )
        )
    }

    @Test
    fun undoReplay_doubleUndoThenOtherBranch_leavesNoResidue() {
        val start = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val viaRival = LaboratoryFixtures.accept(start, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val viaConfront = LaboratoryFixtures.accept(viaRival, PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET)
        val undoneTwice = Laboratory.dropLast(Laboratory.dropLast(viaConfront))
        assertEquals(Laboratory.currentLedger(start), Laboratory.currentLedger(undoneTwice))
        val viaFace = LaboratoryFixtures.accept(undoneTwice, PlotPointCatalog.FACE_THE_TRUTH)
        val rivalId = LedgerIds.character("rivalNeed")
        assertFalse(
            Laboratory.currentLedger(viaFace).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.OPPOSES, rivalId)
            )
        )
        assertFalse(
            Laboratory.currentLedger(viaFace).knows(rivalId, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertTrue(Laboratory.currentLedger(viaFace).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertFalse(offered(viaFace).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(viaFace.history.any { it.needsReview })
    }

    // --- 29.5 Repetición ---

    @Test
    fun repetition_unusedIdAndAlternatePatternRemain() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertFalse(offered(afterClue).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(afterClue).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertTrue(offered(afterClue).contains(PlotPointCatalog.FACE_THE_TRUTH))
        assertTrue(offered(afterClue).contains(PlotPointCatalog.CONCEAL_THE_SUSPICION))
        val faced = LaboratoryFixtures.accept(afterClue, PlotPointCatalog.FACE_THE_TRUTH)
        assertFalse(offered(faced).contains(PlotPointCatalog.FACE_THE_TRUTH))
        assertTrue(offered(faced).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertTrue(offered(faced).contains(PlotPointCatalog.THE_TRUTH_CUTS))
        val custom = Laboratory.accept(faced, GuideIds.CUSTOM, emptyMap(), "Una escena mía")
        assertFalse(offered(custom).contains(PlotPointCatalog.FACE_THE_TRUTH))
        assertTrue(offered(custom).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
    }

    // --- 29.6 FULFILLED vs FAILED ---

    @Test
    fun goalStatus_fulfilledAndFailedOpenDifferentFutures() {
        val conflictFulfilled = walk(
            LaboratoryFixtures.conflictSession(),
            listOf(
                PlotPointCatalog.RAISE_THE_STAKES,
                PlotPointCatalog.DEMAND_RECOGNITION,
                PlotPointCatalog.CLAIM_VICTORY
            )
        )
        val conflictFailed = walk(
            LaboratoryFixtures.conflictSession(),
            listOf(PlotPointCatalog.RAISE_THE_STAKES, PlotPointCatalog.CONCEDE_THE_CONTEST)
        )
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(conflictFulfilled).goal?.status)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(conflictFailed).goal?.status)
        assertTrue(offered(conflictFulfilled).contains(PlotPointCatalog.COST_OF_WINNING))
        assertFalse(offered(conflictFailed).contains(PlotPointCatalog.COST_OF_WINNING))
        assertTrue(offered(conflictFailed).contains(PlotPointCatalog.LIVE_WITH_DEFEAT))
        assertFalse(offered(conflictFulfilled).contains(PlotPointCatalog.LIVE_WITH_DEFEAT))

        val quiet = walk(
            LaboratoryFixtures.romanceSession(),
            listOf(
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
                PlotPointCatalog.REPAIR_THE_BOND,
                PlotPointCatalog.OFFER_RESPECT,
                PlotPointCatalog.QUIET_COMMITMENT
            )
        )
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(quiet).goal?.status)
        val pulled = walk(
            LaboratoryFixtures.romanceSession(),
            listOf(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED, PlotPointCatalog.PULL_AWAY)
        )
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(pulled).goal?.status)
        assertNotEquals(
            Laboratory.opportunities(quiet).map { it.kind }.toSet(),
            Laboratory.opportunities(pulled).map { it.kind }.toSet()
        )

        val freedom = walk(
            LaboratoryFixtures.adventureSession(),
            listOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
                PlotPointCatalog.MENTOR_WARNS_OF_COST,
                PlotPointCatalog.AUTHORITY_CLOSES_PATH,
                PlotPointCatalog.PROTAGONIST_MUST_CHOOSE,
                PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES,
                PlotPointCatalog.FIRST_STEP_INTO_FREEDOM,
                PlotPointCatalog.CLAIM_THE_FREEDOM
            )
        )
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(freedom).goal?.status)
        assertTrue(offered(freedom).contains(PlotPointCatalog.RELEASE_THE_HOLD))
        val protect = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.PROTECT_THE_BOND)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(protect).goal?.status)
        assertFalse(offered(protect).contains(PlotPointCatalog.RELEASE_THE_HOLD))
    }

    // --- 29.7 Opportunities / ranking ---

    @Test
    fun ranking_otherRemainsValid_primaryDoesNotSkipPreconditions() {
        val romanceWithAuthority = ScriptGuide.selectSingle(
            LaboratoryFixtures.romanceSession(),
            GuideIds.CONFLICT_ANTAGONIST_MODEL,
            "authority"
        )
        val barrierOffer = Laboratory.offeredPlotPoints(romanceWithAuthority)
            .first { it.point.id == PlotPointCatalog.FIRST_BARRIER }
        assertEquals(PlotApplicability.OTHER, barrierOffer.applicability)
        assertTrue(Laboratory.assignmentHolds(romanceWithAuthority, barrierOffer.point, barrierOffer.bind.assignment))

        val mystery = LaboratoryFixtures.paperSession()
        val context = NarrativeContext.from(mystery)
        assertEquals(
            PlotApplicability.PRIMARY,
            PlotApplicabilityJudge.of(PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!, context)
        )
        assertFalse(offered(mystery).contains(PlotPointCatalog.FACE_THE_TRUTH))
        Laboratory.suggest(mystery).forEach { suggestion ->
            assertEquals(SuggesterKind.MISSING_SEAT, suggestion.kind)
        }
        val offeredIds = offered(mystery)
        val validIds = validIds(mystery)
        assertEquals(validIds, offeredIds)
        PlotPointCatalog.all.filter { it.id !in validIds }.forEach { point ->
            if (point.opportunityKinds.isNotEmpty()) {
                val open = Laboratory.opportunities(mystery).map { it.kind }.toSet()
                if (point.opportunityKinds.any { it in open }) {
                    assertFalse(
                        "Opportunity no debe validar ${point.id}",
                        Laboratory.assignmentHolds(mystery, point, emptyMap())
                    )
                }
            }
        }
    }

    // --- 29.8 Cadenas humanas ---

    @Test
    fun story_mysteryChain_isCausal() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        val ledger = Laboratory.currentLedger(session)
        assertTrue(ledger.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertEquals(GoalStatus.FULFILLED, ledger.goal?.status)
        assertTrue(related(session, LedgerIds.character("mentor"), RelatedType.RESPECT))
        assertTrue(related(session, LedgerIds.character("bestFriend"), RelatedType.STRAIN))
        assertFalse(session.history.any { it.needsReview })
        assertEquals(6, session.history.size)
    }

    @Test
    fun story_adventureChain_barrierToFreedom() {
        val session = walk(
            LaboratoryFixtures.adventureSession(),
            listOf(
                PlotPointCatalog.FIRST_BARRIER,
                PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
                PlotPointCatalog.MENTOR_WARNS_OF_COST,
                PlotPointCatalog.AUTHORITY_CLOSES_PATH,
                PlotPointCatalog.PROTAGONIST_MUST_CHOOSE,
                PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES,
                PlotPointCatalog.FIRST_STEP_INTO_FREEDOM,
                PlotPointCatalog.CLAIM_THE_FREEDOM,
                PlotPointCatalog.RELEASE_THE_HOLD
            )
        )
        val ledger = Laboratory.currentLedger(session)
        assertEquals(GoalStatus.FULFILLED, ledger.goal?.status)
        assertFalse(related(session, LedgerIds.character("authority"), RelatedType.FEAR))
        assertFalse(related(session, LedgerIds.character("authority"), RelatedType.STRAIN))
        assertFalse(session.history.any { it.needsReview })
    }

    @Test
    fun story_romanceChain_closenessToCommit() {
        val session = walk(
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
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(session).goal?.status)
        assertTrue(related(session, LedgerIds.character("romantic"), RelatedType.CARE))
        assertFalse(related(session, LedgerIds.character("romantic"), RelatedType.STRAIN))
        assertFalse(related(session, LedgerIds.character("rivalNeed"), RelatedType.STRAIN))
    }

    @Test
    fun story_conflictChain_stakesToCost() {
        val session = walk(
            LaboratoryFixtures.conflictSession(),
            listOf(
                PlotPointCatalog.RAISE_THE_STAKES,
                PlotPointCatalog.DEMAND_RECOGNITION,
                PlotPointCatalog.CLAIM_VICTORY,
                PlotPointCatalog.COST_OF_WINNING
            )
        )
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(session).goal?.status)
        assertFalse(related(session, LedgerIds.character("rivalNeed"), RelatedType.STRAIN))
        assertTrue(related(session, LedgerIds.character("rivalNeed"), RelatedType.RESPECT))
    }

    @Test
    fun story_hybridMysteryAdventureRomance_threeFamilies() {
        val start = LaboratoryFixtures.mysteryAdventureRomance()
        assertTrue(offered(start).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(start).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(start).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        val suspected = LaboratoryFixtures.accept(start, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val known = LaboratoryFixtures.accept(suspected, PlotPointCatalog.FACE_THE_TRUTH)
        val close = LaboratoryFixtures.accept(known, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        assertTrue(offered(close).contains(PlotPointCatalog.THE_SECRET_BETWEEN_YOU))
        val shared = LaboratoryFixtures.accept(close, PlotPointCatalog.THE_SECRET_BETWEEN_YOU)
        assertTrue(
            Laboratory.currentLedger(shared).knows(
                LedgerIds.character("romantic"),
                LedgerIds.SECRET_HIDDEN_TRUTH
            )
        )
        assertTrue(related(shared, LedgerIds.character("romantic"), RelatedType.STRAIN))
        val barred = LaboratoryFixtures.accept(shared, PlotPointCatalog.FIRST_BARRIER)
        assertTrue(related(barred, LedgerIds.character("authority"), RelatedType.STRAIN))
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(barred).goal?.status)
        assertTrue(offered(barred).contains(PlotPointCatalog.REPAIR_THE_BOND))
        assertFalse(barred.history.any { it.needsReview })
    }

    // --- 29.9 Custom ---

    @Test
    fun custom_coexistsWithHistory_withoutEffects() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val ledger = Laboratory.currentLedger(afterClue)
        val custom = Laboratory.accept(afterClue, GuideIds.CUSTOM, emptyMap(), "Habla con un extraño")
        assertEquals(GuideIds.CUSTOM, custom.history.last().plotPointId)
        assertEquals("Habla con un extraño", custom.history.last().customPrompt)
        assertEquals(ledger, Laboratory.currentLedger(custom))
        assertFalse(custom.history.any { it.needsReview })
        assertTrue(offered(custom).contains(PlotPointCatalog.FACE_THE_TRUTH))
        val faced = LaboratoryFixtures.accept(custom, PlotPointCatalog.FACE_THE_TRUTH)
        assertEquals(3, faced.history.size)
        assertEquals(GuideIds.CUSTOM, faced.history[1].plotPointId)
        assertTrue(Laboratory.currentLedger(faced).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        val replayed = Laboratory.revalidate(faced)
        assertEquals(Laboratory.currentLedger(faced), Laboratory.currentLedger(replayed))
    }

    // --- 29.10 Spine ---

    @Test
    fun spine_closedHidesOffers_acceptStillAppliesInternally() {
        val open = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertTrue(Laboratory.offeredPlotPoints(open).isNotEmpty())
        val closed = Laboratory.closeSpine(open)
        assertTrue(closed.spineClosed)
        assertTrue(Laboratory.offeredPlotPoints(closed).isEmpty())
        val assignment = open.history.single().boundSlots
        val stillAccepted = Laboratory.accept(closed, PlotPointCatalog.FACE_THE_TRUTH, assignment)
        assertTrue(stillAccepted.spineClosed)
        assertTrue(Laboratory.currentLedger(stillAccepted).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(Laboratory.offeredPlotPoints(stillAccepted).isEmpty())
        val reopened = Laboratory.reopenSpine(stillAccepted)
        assertFalse(reopened.spineClosed)
        assertTrue(Laboratory.offeredPlotPoints(reopened).isNotEmpty())
        assertFalse(offered(reopened).contains(PlotPointCatalog.FACE_THE_TRUTH))
    }

    @Test
    fun catalogSize_isUnchangedByQa() {
        assertEquals(55, PlotPointCatalog.all.size)
        assertEquals(55, PlotPointCatalog.all.distinctBy { it.id }.size)
    }

    private fun assertComboLedger(
        session: GuideSession,
        goalId: String,
        secret: Boolean,
        seats: Set<NarrativeSeat>,
        expectedOffers: Set<String>,
        forbiddenOffers: Set<String>
    ) {
        val ledger = Laboratory.currentLedger(session)
        assertEquals(goalId, ledger.goal?.id)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        seats.forEach { seat -> assertTrue(seat.name, ledger.hasSeat(seat)) }
        assertEquals(secret, ledger.entitiesOf(EntityKind.SECRET).isNotEmpty())
        val ids = offered(session)
        expectedOffers.forEach { id -> assertTrue(id, ids.contains(id)) }
        forbiddenOffers.forEach { id -> assertFalse(id, ids.contains(id)) }
        assertOffersMatchValidity(session)
        Deriver.derive(session).let { derived ->
            assertEquals(derived.entities.toSet(), Laboratory.currentLedger(session).entities.toSet())
        }
    }

    private fun assertOffersMatchValidity(session: GuideSession) {
        assertEquals(validIds(session), offered(session))
    }

    private fun assertCausalGate(start: GuideSession, enableWith: String, gated: String) {
        assertFalse("$gated before $enableWith", offered(start).contains(gated))
        val enabled = LaboratoryFixtures.accept(start, enableWith)
        assertTrue("$gated after $enableWith", offered(enabled).contains(gated))
        val undone = Laboratory.dropLast(enabled)
        assertEquals(Laboratory.currentLedger(start), Laboratory.currentLedger(undone))
        assertFalse("$gated after undo $enableWith", offered(undone).contains(gated))
    }

    private fun mysteryCrisis(): GuideSession = walk(
        LaboratoryFixtures.paperSession(),
        listOf(
            PlotPointCatalog.CLUE_WRONG_BELIEF,
            PlotPointCatalog.MENTOR_ALREADY_KNEW,
            PlotPointCatalog.ORG_USES_THE_BOND
        )
    )

    private fun related(session: GuideSession, otherId: String, type: RelatedType): Boolean =
        Laboratory.currentLedger(session).hasAssertion(
            Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, otherId, type)
        )

    private fun grade(session: GuideSession, plotPointId: String): PlotApplicability =
        PlotApplicabilityJudge.of(
            PlotPointCatalog.find(plotPointId)!!,
            NarrativeContext.from(session)
        )

    private fun offered(session: GuideSession): Set<String> = LaboratoryFixtures.offeredIds(session)

    private fun validIds(session: GuideSession): Set<String> {
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val catalog = PlotPointCatalog.byId()
        return PlotPointCatalog.all.filter { point ->
            val bind = Bind.bind(point, ledger, context)
            bind.complete && PreconditionEvaluator.allHold(
                point = point,
                ledger = ledger,
                binding = bind.assignment,
                history = session.history,
                catalog = catalog,
                checkUnused = true
            )
        }.map { it.id }.toSet()
    }

    private fun walk(start: GuideSession, ids: List<String>): GuideSession {
        var session = start
        ids.forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
        }
        return session
    }
}
