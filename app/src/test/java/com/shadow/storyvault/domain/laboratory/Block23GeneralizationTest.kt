package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block23GeneralizationTest {

    private val mentorId = LedgerIds.character("mentor")
    private val friendId = LedgerIds.character("bestFriend")
    private val authorityId = LedgerIds.character("authority")

    @Test
    fun suggester1_adventureWithoutFriend_doesNotSuggestFriend() {
        val session = LaboratoryFixtures.adventureSession()
        assertFalse(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.FRIEND))
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.FRIEND })
    }

    @Test
    fun suggester2_mysteryAfterClueWithoutFriend_suggestsFriend() {
        val session = LaboratoryFixtures.accept(mysteryWithoutFriend(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertFalse(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.FRIEND))
        assertTrue(Laboratory.suggest(session).any { it.seat == NarrativeSeat.FRIEND })
    }

    @Test
    fun suggester3_mysteryWithoutFriendBeforeClue_doesNotSuggestFriend() {
        val session = mysteryWithoutFriend()
        assertFalse(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.FRIEND))
        assertFalse(
            Laboratory.currentLedger(session).assertions.any { it.predicate == Predicate.SUSPECTS }
        )
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.FRIEND })
    }

    @Test
    fun suggester4_mysteryAfterClueWithoutMentor_suggestsMentor() {
        val session = LaboratoryFixtures.accept(mysteryWithoutMentor(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertFalse(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.MENTOR))
        assertTrue(Laboratory.suggest(session).any { it.seat == NarrativeSeat.MENTOR })
    }

    @Test
    fun suggester5_factionDoesNotCountAsAuthoritySeat() {
        val session = LaboratoryFixtures.paperSession()
        val ledger = Laboratory.currentLedger(session)
        assertTrue(ledger.entitiesOf(EntityKind.FACTION).isNotEmpty())
        assertFalse(ledger.hasSeat(NarrativeSeat.AUTHORITY))
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.AUTHORITY })
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.FIRST_BARRIER))
    }

    @Test
    fun relationUntested1_trustWithoutPressure_doesNotAppear() {
        val ledger = StoryLedger()
            .withEntity(hero())
            .withEntity(mentor())
            .withAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST))
        assertFalse(kindsOf(ledger).contains(OpportunityKind.RELATION_UNTESTED))
    }

    @Test
    fun relationUntested2_trustPlusGoalPlusOpposition_appears() {
        val ledger = StoryLedger()
            .withEntity(hero())
            .withEntity(mentor())
            .withEntity(authority())
            .withGoal(Goal(LedgerIds.GOAL_ESCAPE, LedgerIds.PROTAGONIST, "Escapar", GoalStatus.ACTIVE))
            .withAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST))
            .withAssertion(Assertion(authorityId, Predicate.OPPOSES, LedgerIds.PROTAGONIST))
        assertTrue(kindsOf(ledger).contains(OpportunityKind.RELATION_UNTESTED))
    }

    @Test
    fun relationUntested3_mysteryKeepsSecretOpportunities() {
        val session = LaboratoryFixtures.paperSession()
        val kinds = Laboratory.opportunities(session).map { it.kind }.toSet()
        assertTrue(kinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertTrue(kinds.contains(OpportunityKind.RELATION_UNTESTED))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun relationUntested4_adventureProducesItWithoutSecret() {
        val session = LaboratoryFixtures.adventureSession()
        assertTrue(Laboratory.currentLedger(session).entitiesOf(EntityKind.SECRET).isEmpty())
        assertTrue(
            Laboratory.opportunities(session).any { it.kind == OpportunityKind.RELATION_UNTESTED }
        )
    }

    @Test
    fun relationUntested5_disappearsWhenPressureGoesAway() {
        val pressed = StoryLedger()
            .withEntity(hero())
            .withEntity(mentor())
            .withEntity(authority())
            .withGoal(Goal(LedgerIds.GOAL_ESCAPE, LedgerIds.PROTAGONIST, "Escapar", GoalStatus.ACTIVE))
            .withAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST))
            .withAssertion(Assertion(authorityId, Predicate.OPPOSES, LedgerIds.PROTAGONIST))
        assertTrue(kindsOf(pressed).contains(OpportunityKind.RELATION_UNTESTED))
        val relaxed = pressed.withGoal(
            pressed.goal!!.copy(status = GoalStatus.FULFILLED)
        )
        assertFalse(kindsOf(relaxed).contains(OpportunityKind.RELATION_UNTESTED))
    }

    @Test
    fun consequence1_mysteryAfterDilemma_stillOpens() {
        val session = walkMysteryToDilemma()
        assertTrue(
            Laboratory.opportunities(session).any { it.kind == OpportunityKind.CONSEQUENCE_OPEN }
        )
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
    }

    @Test
    fun consequence2_adventureFulfilledPlusStrain_opensWithoutSecret() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.adventureSession(),
            PlotPointCatalog.FIRST_BARRIER
        )
        val ledger = Laboratory.currentLedger(session)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        val closed = EffectApplier.apply(ledger, listOf(Effect.FulfillGoal), emptyMap())
        assertEquals(GoalStatus.FULFILLED, closed.goal?.status)
        assertTrue(kindsOf(closed).contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun consequence3_activeGoalPlusStrain_doesNotOpen() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.adventureSession(),
            PlotPointCatalog.FIRST_BARRIER
        )
        val ledger = Laboratory.currentLedger(session)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertTrue(ledger.assertions.any { it.relatedType == RelatedType.STRAIN })
        assertFalse(kindsOf(ledger).contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun consequence4_fulfilledWithoutStrain_doesNotOpen() {
        val ledger = StoryLedger()
            .withEntity(hero())
            .withGoal(Goal(LedgerIds.GOAL_ESCAPE, LedgerIds.PROTAGONIST, "Escapar", GoalStatus.FULFILLED))
        assertFalse(kindsOf(ledger).contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun consequence5_fulfilledStrainRemoved_disappears() {
        val friend = LedgerEntity.Character(friendId, "Amigo", setOf(NarrativeSeat.FRIEND))
        val strain = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, friendId, RelatedType.STRAIN)
        val open = StoryLedger()
            .withEntity(hero())
            .withEntity(friend)
            .withGoal(Goal(LedgerIds.GOAL_TRUTH, LedgerIds.PROTAGONIST, "Verdad", GoalStatus.FULFILLED))
            .withAssertion(strain)
        assertTrue(kindsOf(open).contains(OpportunityKind.CONSEQUENCE_OPEN))
        assertFalse(kindsOf(open.withoutAssertion(strain)).contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun consequence6_canExistWithoutSecret() {
        val strain = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.STRAIN)
        val ledger = StoryLedger()
            .withEntity(hero())
            .withEntity(mentor())
            .withGoal(Goal(LedgerIds.GOAL_ESCAPE, LedgerIds.PROTAGONIST, "Escapar", GoalStatus.FULFILLED))
            .withAssertion(strain)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        assertTrue(kindsOf(ledger).contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun firstStep_keepsGoalActive_andChangesLedger() {
        var session = LaboratoryFixtures.adventureSession()
        session = walkAdventureTo(session, PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES)
        val before = Laboratory.currentLedger(session)
        val fear = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, authorityId, RelatedType.FEAR)
        assertEquals(GoalStatus.ACTIVE, before.goal?.status)
        assertTrue(before.hasAssertion(fear))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.FIRST_STEP_INTO_FREEDOM)
        val after = Laboratory.currentLedger(session)
        assertEquals(GoalStatus.ACTIVE, after.goal?.status)
        assertFalse(after.hasAssertion(fear))
        assertEquals(before.entities, after.entities)
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
    }

    @Test
    fun mentorAlreadyKnew_affinityIsBeforeKnowsMore() {
        val point = PlotPointCatalog.find(PlotPointCatalog.MENTOR_ALREADY_KNEW)!!
        assertFalse(point.opportunityKinds.contains(OpportunityKind.CHARACTER_KNOWS_MORE))
        assertTrue(point.opportunityKinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertFalse(
            Laboratory.opportunities(afterClue).any { it.kind == OpportunityKind.CHARACTER_KNOWS_MORE }
        )
        assertTrue(LaboratoryFixtures.offeredIds(afterClue).contains(PlotPointCatalog.MENTOR_ALREADY_KNEW))
        val afterMentor = LaboratoryFixtures.accept(afterClue, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        assertTrue(
            Laboratory.opportunities(afterMentor).any { it.kind == OpportunityKind.CHARACTER_KNOWS_MORE }
        )
        assertTrue(
            Laboratory.currentLedger(afterMentor).knows(mentorId, LedgerIds.SECRET_HIDDEN_TRUTH)
        )
    }

    @Test
    fun mysteryChain_stillWalksToAftermath() {
        val session = walkMysteryToDilemma()
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
        val done = LaboratoryFixtures.accept(session, PlotPointCatalog.AFTERMATH_OWN_CHOICE)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(done).goal?.status)
        assertEquals(7, done.history.size)
    }

    @Test
    fun adventureChain_stillWalksToFirstStep() {
        var session = LaboratoryFixtures.adventureSession()
        session = walkAdventureTo(session, PlotPointCatalog.FIRST_STEP_INTO_FREEDOM)
        assertEquals(7, session.history.size)
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(session).goal?.status)
    }

    private fun kindsOf(ledger: StoryLedger): Set<OpportunityKind> =
        NarrativeOpportunityDeriver.derive(ledger).map { it.kind }.toSet()

    private fun hero() =
        LedgerEntity.Character(LedgerIds.PROTAGONIST, "Alex", setOf(NarrativeSeat.PROTAGONIST))

    private fun mentor() =
        LedgerEntity.Character(mentorId, "Mentor", setOf(NarrativeSeat.MENTOR))

    private fun authority() =
        LedgerEntity.Character(authorityId, "Autoridad", setOf(NarrativeSeat.AUTHORITY))

    private fun mysteryWithoutFriend(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        return session
    }

    private fun mysteryWithoutMentor(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "bestFriend")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        return session
    }

    private fun walkMysteryToDilemma(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = LaboratoryFixtures.paperSession()
        listOf(
            PlotPointCatalog.CLUE_WRONG_BELIEF,
            PlotPointCatalog.RIVAL_KNOWS_MORE,
            PlotPointCatalog.FRIEND_UNEASY,
            PlotPointCatalog.MENTOR_ALREADY_KNEW,
            PlotPointCatalog.ORG_USES_THE_BOND,
            PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND
        ).forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
        }
        return session
    }

    private fun walkAdventureTo(
        start: com.shadow.storyvault.domain.guide.GuideSession,
        untilId: String
    ): com.shadow.storyvault.domain.guide.GuideSession {
        val order = listOf(
            PlotPointCatalog.FIRST_BARRIER,
            PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
            PlotPointCatalog.MENTOR_WARNS_OF_COST,
            PlotPointCatalog.AUTHORITY_CLOSES_PATH,
            PlotPointCatalog.PROTAGONIST_MUST_CHOOSE,
            PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES,
            PlotPointCatalog.FIRST_STEP_INTO_FREEDOM
        )
        var session = start
        for (id in order) {
            if (session.history.none { it.plotPointId == id }) {
                session = LaboratoryFixtures.accept(session, id)
            }
            if (id == untilId) return session
        }
        return session
    }
}
