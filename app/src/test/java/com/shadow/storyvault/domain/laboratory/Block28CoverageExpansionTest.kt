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

class Block28CoverageExpansionTest {

    @Test
    fun mystery_protectVsDilemma_failGoalAndConsequence() {
        val crisis = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND
            )
        )
        val offered = offered(crisis)
        assertTrue(offered.contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
        assertTrue(offered.contains(PlotPointCatalog.PROTECT_THE_BOND))

        val protectedBond = LaboratoryFixtures.accept(crisis, PlotPointCatalog.PROTECT_THE_BOND)
        val ledger = Laboratory.currentLedger(protectedBond)
        assertEquals(GoalStatus.FAILED, ledger.goal?.status)
        assertFalse(ledger.knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(
            ledger.hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("bestFriend"),
                    RelatedType.TRUST
                )
            )
        )
        assertTrue(
            ledger.hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.FACTION_ORGANIZATION,
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(
            Laboratory.opportunities(protectedBond).any { it.kind == OpportunityKind.CONSEQUENCE_OPEN }
        )
        assertTrue(offered(protectedBond).contains(PlotPointCatalog.ACCEPT_THE_COST))
        assertFalse(offered(protectedBond).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
        assertFalse(offered(protectedBond).contains(PlotPointCatalog.FACE_THE_TRUTH))

        val settled = LaboratoryFixtures.accept(protectedBond, PlotPointCatalog.ACCEPT_THE_COST)
        assertFalse(
            Laboratory.currentLedger(settled).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.FACTION_ORGANIZATION,
                    RelatedType.STRAIN
                )
            )
        )
        assertFalse(offered(settled).contains(PlotPointCatalog.ACCEPT_THE_COST))
        assertFalse(offered(settled).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
    }

    @Test
    fun mystery_truthCutsVsConfide_changesRelation() {
        val known = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            PlotPointCatalog.FACE_THE_TRUTH
        )
        val offered = offered(known)
        assertTrue(offered.contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertTrue(offered.contains(PlotPointCatalog.THE_TRUTH_CUTS))

        val cut = LaboratoryFixtures.accept(known, PlotPointCatalog.THE_TRUTH_CUTS)
        val friendId = LedgerIds.character("bestFriend")
        val ledger = Laboratory.currentLedger(cut)
        assertTrue(ledger.knows(friendId, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.STRAIN)
            )
        )
        assertFalse(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.TRUST)
            )
        )
        assertTrue(Laboratory.opportunities(cut).any { it.kind == OpportunityKind.RELATION_STRAINED })
        assertFalse(offered(cut).contains(PlotPointCatalog.CONFIDE_IN_FRIEND))
        assertFalse(offered(cut).contains(PlotPointCatalog.ASK_A_FRIEND))
    }

    @Test
    fun consequence_hidingStrainsBond_withoutComingClean() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val concealed = LaboratoryFixtures.accept(afterClue, PlotPointCatalog.CONCEAL_THE_SUSPICION)
        val beforeKinds = Laboratory.opportunities(concealed).map { it.kind }.toSet()
        assertTrue(offered(concealed).contains(PlotPointCatalog.COME_CLEAN))
        assertTrue(offered(concealed).contains(PlotPointCatalog.THE_LIE_STRAINS_THE_BOND))
        assertTrue(offered(concealed).contains(PlotPointCatalog.ASK_A_FRIEND))

        val strained = LaboratoryFixtures.accept(concealed, PlotPointCatalog.THE_LIE_STRAINS_THE_BOND)
        val ledger = Laboratory.currentLedger(strained)
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.HIDES, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(
            ledger.hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("bestFriend"),
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(Laboratory.opportunities(strained).any { it.kind == OpportunityKind.RELATION_STRAINED })
        assertFalse(offered(strained).contains(PlotPointCatalog.ASK_A_FRIEND))
        assertTrue(offered(strained).contains(PlotPointCatalog.COME_CLEAN))
        assertNotEquals(beforeKinds, Laboratory.opportunities(strained).map { it.kind }.toSet())
    }

    @Test
    fun adventure_yieldVsChoose_thenCage() {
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

        val yielded = LaboratoryFixtures.accept(afterFear, PlotPointCatalog.YIELD_TO_THE_BARRIER)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(yielded).goal?.status)
        assertTrue(
            Laboratory.currentLedger(yielded).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.FEAR
                )
            )
        )
        assertTrue(offered(yielded).contains(PlotPointCatalog.ACCEPT_THE_CAGE))
        assertFalse(offered(yielded).contains(PlotPointCatalog.PROTAGONIST_MUST_CHOOSE))
        assertFalse(offered(yielded).contains(PlotPointCatalog.CLAIM_THE_FREEDOM))

        val caged = LaboratoryFixtures.accept(yielded, PlotPointCatalog.ACCEPT_THE_CAGE)
        assertFalse(
            Laboratory.currentLedger(caged).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.FEAR
                )
            )
        )
    }

    @Test
    fun adventure_claimFreedom_fulfillsAfterFirstStep() {
        val stepped = walk(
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
        )
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(stepped).goal?.status)
        assertTrue(offered(stepped).contains(PlotPointCatalog.CLAIM_THE_FREEDOM))

        val claimed = LaboratoryFixtures.accept(stepped, PlotPointCatalog.CLAIM_THE_FREEDOM)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(claimed).goal?.status)
        assertTrue(offered(claimed).contains(PlotPointCatalog.RELEASE_THE_HOLD))
        val released = LaboratoryFixtures.accept(claimed, PlotPointCatalog.RELEASE_THE_HOLD)
        assertFalse(
            Laboratory.currentLedger(released).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.STRAIN
                )
            )
        )
    }

    @Test
    fun romance_pullAway_failsGoalAndSettlesDistance() {
        val afterClose = LaboratoryFixtures.accept(
            LaboratoryFixtures.romanceSession(),
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
        )
        assertTrue(offered(afterClose).contains(PlotPointCatalog.REPAIR_THE_BOND))
        assertTrue(offered(afterClose).contains(PlotPointCatalog.PULL_AWAY))

        val pulled = LaboratoryFixtures.accept(afterClose, PlotPointCatalog.PULL_AWAY)
        val loveId = LedgerIds.character("romantic")
        val ledger = Laboratory.currentLedger(pulled)
        assertEquals(GoalStatus.FAILED, ledger.goal?.status)
        assertFalse(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.CARE)
            )
        )
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.STRAIN)
            )
        )
        assertFalse(offered(pulled).contains(PlotPointCatalog.REPAIR_THE_BOND))
        assertFalse(offered(pulled).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS))
        assertTrue(offered(pulled).contains(PlotPointCatalog.SETTLE_THE_DISTANCE))

        val settled = LaboratoryFixtures.accept(pulled, PlotPointCatalog.SETTLE_THE_DISTANCE)
        assertFalse(
            Laboratory.currentLedger(settled).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.STRAIN)
            )
        )
    }

    @Test
    fun conflict_concedeVsRecognition_thenLiveWithDefeat() {
        val raised = LaboratoryFixtures.accept(
            LaboratoryFixtures.conflictSession(),
            PlotPointCatalog.RAISE_THE_STAKES
        )
        assertTrue(offered(raised).contains(PlotPointCatalog.DEMAND_RECOGNITION))
        assertTrue(offered(raised).contains(PlotPointCatalog.CONCEDE_THE_CONTEST))

        val conceded = LaboratoryFixtures.accept(raised, PlotPointCatalog.CONCEDE_THE_CONTEST)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(conceded).goal?.status)
        assertFalse(offered(conceded).contains(PlotPointCatalog.CLAIM_VICTORY))
        assertTrue(offered(conceded).contains(PlotPointCatalog.LIVE_WITH_DEFEAT))

        val lived = LaboratoryFixtures.accept(conceded, PlotPointCatalog.LIVE_WITH_DEFEAT)
        assertFalse(
            Laboratory.currentLedger(lived).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("rivalNeed"),
                    RelatedType.STRAIN
                )
            )
        )
    }

    @Test
    fun escalation_confrontBecomesFear_thenHoldTheLine() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET)
        val rivalId = LedgerIds.character("rivalNeed")
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.OPPOSES, rivalId)
            )
        )
        assertFalse(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.FEAR)
            )
        )
        assertTrue(offered(session).contains(PlotPointCatalog.THE_RIVAL_PUSHES_BACK))
        assertFalse(offered(session).contains(PlotPointCatalog.HOLD_THE_LINE))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.THE_RIVAL_PUSHES_BACK)
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.FEAR)
            )
        )
        assertTrue(offered(session).contains(PlotPointCatalog.HOLD_THE_LINE))
        val held = LaboratoryFixtures.accept(session, PlotPointCatalog.HOLD_THE_LINE)
        assertFalse(
            Laboratory.currentLedger(held).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.FEAR)
            )
        )
        assertTrue(
            Laboratory.currentLedger(held).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.RESPECT)
            )
        )
        assertFalse(offered(held).contains(PlotPointCatalog.THE_RIVAL_PUSHES_BACK))
    }

    @Test
    fun twist_turnChangesFutureOptions() {
        val known = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(
                LaboratoryFixtures.paperSession(),
                PlotPointCatalog.CLUE_WRONG_BELIEF
            ),
            PlotPointCatalog.FACE_THE_TRUTH
        )
        val face = PlotPointCatalog.find(PlotPointCatalog.FACE_THE_TRUTH)!!
        assertEquals(PlotStage.TURN, face.stage)
        assertTrue(Laboratory.currentLedger(known).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertTrue(offered(known).contains(PlotPointCatalog.THE_TRUTH_CUTS))
        assertFalse(offered(known).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))

        val cut = PlotPointCatalog.find(PlotPointCatalog.THE_TRUTH_CUTS)!!
        assertEquals(PlotStage.TURN, cut.stage)
        val afterCut = LaboratoryFixtures.accept(known, PlotPointCatalog.THE_TRUTH_CUTS)
        assertNotEquals(offered(known), offered(afterCut))
        assertTrue(
            Laboratory.opportunities(afterCut).any { it.kind == OpportunityKind.RELATION_STRAINED }
        )
        assertFalse(
            Laboratory.opportunities(known).any { it.kind == OpportunityKind.RELATION_STRAINED }
        )
    }

    @Test
    fun resolution_goalFailedAndFulfilledAreBothReachable() {
        val failed = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(
                LaboratoryFixtures.conflictSession(),
                PlotPointCatalog.RAISE_THE_STAKES
            ),
            PlotPointCatalog.CONCEDE_THE_CONTEST
        )
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(failed).goal?.status)

        val fulfilled = LaboratoryFixtures.accept(
            walk(
                LaboratoryFixtures.conflictSession(),
                listOf(
                    PlotPointCatalog.RAISE_THE_STAKES,
                    PlotPointCatalog.DEMAND_RECOGNITION,
                    PlotPointCatalog.CLAIM_VICTORY
                )
            ),
            PlotPointCatalog.COST_OF_WINNING
        )
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(fulfilled).goal?.status)
        assertNotEquals(
            Laboratory.currentLedger(failed).goal?.status,
            Laboratory.currentLedger(fulfilled).goal?.status
        )
    }

    @Test
    fun replay_undoProtectThenTakeDilemma() {
        val crisis = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND
            )
        )
        val afterProtect = LaboratoryFixtures.accept(crisis, PlotPointCatalog.PROTECT_THE_BOND)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(afterProtect).goal?.status)
        val undone = Laboratory.dropLast(afterProtect)
        assertEquals(Laboratory.currentLedger(crisis), Laboratory.currentLedger(undone))
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(undone).goal?.status)

        val afterDilemma = LaboratoryFixtures.accept(undone, PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(afterDilemma).goal?.status)
        assertTrue(Laboratory.currentLedger(afterDilemma).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertFalse(Laboratory.currentLedger(afterProtect).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertNotEquals(
            Laboratory.opportunities(afterProtect).map { it.kind }.toSet(),
            Laboratory.opportunities(afterDilemma).map { it.kind }.toSet()
        )
        assertFalse(afterDilemma.history.any { it.needsReview })
    }

    @Test
    fun hybrids_keepNaturalCombinations() {
        val mysteryRomance = ScriptGuide.toggleMulti(
            ScriptGuide.toggleMulti(LaboratoryFixtures.paperSession(), GuideIds.IDEA_TYPE, "romance"),
            GuideIds.CHARACTERS_NEEDED,
            "romantic"
        )
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(offered(mysteryRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        val knownLove = LaboratoryFixtures.accept(
            LaboratoryFixtures.accept(mysteryRomance, PlotPointCatalog.CLUE_WRONG_BELIEF),
            PlotPointCatalog.FACE_THE_TRUTH
        )
        assertTrue(offered(knownLove).contains(PlotPointCatalog.THE_SECRET_BETWEEN_YOU))
        val shared = LaboratoryFixtures.accept(knownLove, PlotPointCatalog.THE_SECRET_BETWEEN_YOU)
        assertTrue(
            Laboratory.currentLedger(shared).knows(
                LedgerIds.character("romantic"),
                LedgerIds.SECRET_HIDDEN_TRUTH
            )
        )

        val mysteryAdventure = ScriptGuide.toggleMulti(
            LaboratoryFixtures.paperSession(),
            GuideIds.IDEA_TYPE,
            "adventure"
        )
        assertTrue(offered(mysteryAdventure).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(mysteryAdventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(Laboratory.suggest(mysteryAdventure).any { it.seat == NarrativeSeat.AUTHORITY })

        val adventureRomance = ScriptGuide.toggleMulti(
            ScriptGuide.toggleMulti(LaboratoryFixtures.adventureSession(), GuideIds.IDEA_TYPE, "romance"),
            GuideIds.CHARACTERS_NEEDED,
            "romantic"
        )
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(adventureRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(adventureRomance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))

        val triple = ScriptGuide.selectSingle(
            ScriptGuide.toggleMulti(adventureRomance, GuideIds.IDEA_TYPE, "mystery"),
            GuideIds.IDEA_NUCLEUS,
            "hiddenTruth"
        )
        assertTrue(offered(triple).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(triple).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertTrue(offered(triple).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))

        val conflictAdventure = ScriptGuide.toggleMulti(
            LaboratoryFixtures.conflictSession(),
            GuideIds.IDEA_TYPE,
            "adventure"
        )
        assertTrue(offered(conflictAdventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(conflictAdventure).contains(PlotPointCatalog.RAISE_THE_STAKES))

        val conflictRomance = ScriptGuide.toggleMulti(
            ScriptGuide.toggleMulti(LaboratoryFixtures.conflictSession(), GuideIds.IDEA_TYPE, "romance"),
            GuideIds.CHARACTERS_NEEDED,
            "romantic"
        )
        assertTrue(offered(conflictRomance).contains(PlotPointCatalog.RAISE_THE_STAKES))
        assertTrue(offered(conflictRomance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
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
