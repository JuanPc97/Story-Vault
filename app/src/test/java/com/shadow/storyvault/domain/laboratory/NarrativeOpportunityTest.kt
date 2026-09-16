package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NarrativeOpportunityTest {

    @Test
    fun test1_secretExists_protagonistDoesNotSuspect_isUnsuspected() {
        val ledger = secretCast()
        val kinds = kindsOf(ledger)
        assertTrue(kinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertFalse(kinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        val opportunity = NarrativeOpportunityDeriver.derive(ledger)
            .single { it.kind == OpportunityKind.SECRET_UNSUSPECTED }
        assertEquals(LedgerIds.PROTAGONIST, opportunity.subjectId)
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, opportunity.objectId)
    }

    @Test
    fun test2_protagonistSuspectsSecret_butDoesNotKnow_isSuspectedNotKnown() {
        val ledger = secretCast().withAssertion(
            Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        val kinds = kindsOf(ledger)
        assertTrue(kinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        assertFalse(kinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
    }

    @Test
    fun test3_mentorKnowsSecret_protagonistDoesNot_isCharacterKnowsMore() {
        val ledger = secretCast()
            .withEntity(LedgerEntity.Character(mentorId, "Mentor", setOf(NarrativeSeat.MENTOR)))
            .withAssertion(Assertion(mentorId, Predicate.KNOWS, LedgerIds.SECRET_HIDDEN_TRUTH))
        val kinds = kindsOf(ledger)
        assertTrue(kinds.contains(OpportunityKind.CHARACTER_KNOWS_MORE))
        val opportunity = NarrativeOpportunityDeriver.derive(ledger)
            .single { it.kind == OpportunityKind.CHARACTER_KNOWS_MORE }
        assertEquals(mentorId, opportunity.subjectId)
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, opportunity.objectId)
    }

    @Test
    fun test4_activeGoalWithoutOpposition_isGoalWithoutObstacle() {
        val ledger = StoryLedger()
            .withEntity(
                LedgerEntity.Character(LedgerIds.PROTAGONIST, "Alex", setOf(NarrativeSeat.PROTAGONIST))
            )
            .withGoal(
                Goal(LedgerIds.GOAL_TRUTH, LedgerIds.PROTAGONIST, "Descubrir la verdad", GoalStatus.ACTIVE)
            )
        val kinds = kindsOf(ledger)
        assertTrue(kinds.contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
        val opposed = ledger.withEntity(
            LedgerEntity.Faction(LedgerIds.FACTION_ORGANIZATION, "Org", setOf(NarrativeSeat.ANTAGONIST))
        ).withAssertion(
            Assertion(LedgerIds.FACTION_ORGANIZATION, Predicate.OPPOSES, LedgerIds.PROTAGONIST)
        )
        assertFalse(kindsOf(opposed).contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
    }

    @Test
    fun test5_existingStrain_isRelationStrained() {
        val friendId = LedgerIds.character("bestFriend")
        val ledger = secretCast()
            .withEntity(LedgerEntity.Character(friendId, "Amigo", setOf(NarrativeSeat.FRIEND)))
            .withAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.STRAIN)
            )
        val kinds = kindsOf(ledger)
        assertTrue(kinds.contains(OpportunityKind.RELATION_STRAINED))
        val opportunity = NarrativeOpportunityDeriver.derive(ledger)
            .single { it.kind == OpportunityKind.RELATION_STRAINED }
        assertTrue(opportunity.relatedIds.containsAll(listOf(LedgerIds.PROTAGONIST, friendId)))
    }

    @Test
    fun test6_insufficientState_doesNotInventOpportunities() {
        assertTrue(NarrativeOpportunityDeriver.derive(StoryLedger()).isEmpty())
        val onlyPlace = StoryLedger().withEntity(LedgerEntity.Place("place.x", "Un sitio"))
        assertTrue(NarrativeOpportunityDeriver.derive(onlyPlace).isEmpty())
        val onlyHero = StoryLedger().withEntity(
            LedgerEntity.Character(LedgerIds.PROTAGONIST, "Alex", setOf(NarrativeSeat.PROTAGONIST))
        )
        assertTrue(NarrativeOpportunityDeriver.derive(onlyHero).isEmpty())
    }

    @Test
    fun test7_opportunityDisappearsWhenLedgerChanges() {
        val suspected = secretCast().withAssertion(
            Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertTrue(kindsOf(suspected).contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        val known = suspected.withAssertion(
            Assertion(LedgerIds.PROTAGONIST, Predicate.KNOWS, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertFalse(kindsOf(known).contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        assertFalse(kindsOf(known).contains(OpportunityKind.SECRET_UNSUSPECTED))
    }

    @Test
    fun test8_matchingCannotValidatePlotPointThatFailsPreconditions() {
        val ledger = secretCast()
        val opportunities = NarrativeOpportunityDeriver.derive(ledger)
        assertTrue(opportunities.any { it.kind == OpportunityKind.SECRET_UNSUSPECTED })
        val unmatched = PlotPoint(
            id = "needs_place",
            prompt = "Un lugar que no existe",
            stage = PlotStage.EARLY,
            slots = listOf(PlotSlot("place", EntityKind.PLACE)),
            preconditions = listOf(Precondition.ExistsKind(EntityKind.PLACE)),
            effects = emptyList(),
            opportunityKinds = setOf(OpportunityKind.SECRET_UNSUSPECTED)
        )
        val matched = NarrativeOpportunityDeriver.matchingPlotPoints(
            opportunities,
            listOf(unmatched, PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!)
        )
        assertTrue(matched.any { it.id == unmatched.id })
        val context = NarrativeContext.from(LaboratoryFixtures.paperSession())
        val bind = Bind.bind(unmatched, ledger, context)
        assertFalse(bind.complete)
        assertFalse(
            PreconditionEvaluator.allHold(
                point = unmatched,
                ledger = ledger,
                binding = emptyMap(),
                history = emptyList(),
                catalog = emptyMap(),
                checkUnused = true
            )
        )
        val sessionWithoutSecret = sessionWithoutSecret()
        assertFalse(
            LaboratoryFixtures.offeredIds(sessionWithoutSecret)
                .contains(PlotPointCatalog.CLUE_WRONG_BELIEF)
        )
        assertTrue(
            NarrativeOpportunityDeriver.matchingPlotPoints(
                NarrativeOpportunityDeriver.derive(Laboratory.currentLedger(sessionWithoutSecret)),
                PlotPointCatalog.all
            ).none { it.id == PlotPointCatalog.CLUE_WRONG_BELIEF }
        )
    }

    @Test
    fun test9_opportunitiesDoNotModifyLedger() {
        val ledger = secretCast()
            .withAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH))
        val snapshot = ledger.copy()
        val derived = NarrativeOpportunityDeriver.derive(ledger)
        assertTrue(derived.isNotEmpty())
        assertEquals(snapshot, ledger)
        assertEquals(snapshot.assertions, ledger.assertions)
        assertEquals(snapshot.entities, ledger.entities)
        assertEquals(snapshot.goal, ledger.goal)
    }

    @Test
    fun test10_emptyOpportunityKinds_stillWorkWhenValid() {
        val session = LaboratoryFixtures.paperSession()
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val bare = PlotPoint(
            id = "bare_valid_clue",
            prompt = "Una pista sin afinidad declarada",
            stage = PlotStage.EARLY,
            slots = listOf(
                PlotSlot("investigator", EntityKind.CHARACTER, setOf(NarrativeSeat.PROTAGONIST)),
                PlotSlot("secret", EntityKind.SECRET)
            ),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST)
            ),
            effects = emptyList(),
            opportunityKinds = emptySet()
        )
        assertTrue(bare.opportunityKinds.isEmpty())
        val opportunities = NarrativeOpportunityDeriver.derive(ledger)
        assertEquals(0, NarrativeOpportunityDeriver.affinity(bare, opportunities))
        val bind = Bind.bind(bare, ledger, context)
        assertTrue(bind.complete)
        assertTrue(
            PreconditionEvaluator.allHold(
                point = bare,
                ledger = ledger,
                binding = bind.assignment,
                history = emptyList(),
                catalog = emptyMap(),
                checkUnused = true
            )
        )
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun causalCycle_opportunitiesFollowAcceptedClue() {
        var session = LaboratoryFixtures.paperSession()
        val before = Laboratory.opportunities(session)
        assertTrue(before.any { it.kind == OpportunityKind.SECRET_UNSUSPECTED })
        assertFalse(before.any { it.kind == OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN })
        assertFalse(before.any { it.kind == OpportunityKind.CHARACTER_KNOWS_MORE })

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val afterClue = Laboratory.opportunities(session)
        assertFalse(afterClue.any { it.kind == OpportunityKind.SECRET_UNSUSPECTED })
        assertTrue(afterClue.any { it.kind == OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN })
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        val afterMentor = Laboratory.opportunities(session)
        assertTrue(afterMentor.any { it.kind == OpportunityKind.CHARACTER_KNOWS_MORE })
        assertTrue(
            Laboratory.currentLedger(session).knows(mentorId, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertFalse(
            Laboratory.currentLedger(session).knows(LedgerIds.PROTAGONIST, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
        assertTrue(
            LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF).not()
        )
        val clueOffer = Laboratory.offeredPlotPoints(session)
        assertTrue(clueOffer.none { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF })
    }

    private fun secretCast(): StoryLedger =
        StoryLedger()
            .withEntity(
                LedgerEntity.Character(LedgerIds.PROTAGONIST, "Alex", setOf(NarrativeSeat.PROTAGONIST))
            )
            .withEntity(LedgerEntity.Secret(LedgerIds.SECRET_HIDDEN_TRUTH, "Origen oculto"))

    private fun kindsOf(ledger: StoryLedger): Set<OpportunityKind> =
        NarrativeOpportunityDeriver.derive(ledger).map { it.kind }.toSet()

    private fun sessionWithoutSecret(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = com.shadow.storyvault.domain.guide.ScriptGuide.begin(
            com.shadow.storyvault.domain.guide.ScriptGuide.start()
        )
        session = com.shadow.storyvault.domain.guide.ScriptGuide.toggleMulti(
            session,
            com.shadow.storyvault.domain.guide.GuideIds.IDEA_TYPE,
            "mystery"
        )
        session = com.shadow.storyvault.domain.guide.ScriptGuide.selectSingle(
            session,
            com.shadow.storyvault.domain.guide.GuideIds.PROTAGONIST_ARCHETYPE,
            "investigator"
        )
        session = com.shadow.storyvault.domain.guide.ScriptGuide.selectSingle(
            session,
            com.shadow.storyvault.domain.guide.GuideIds.PROTAGONIST_GOAL,
            "truth"
        )
        return session
    }

    private val mentorId = LedgerIds.character("mentor")
}
