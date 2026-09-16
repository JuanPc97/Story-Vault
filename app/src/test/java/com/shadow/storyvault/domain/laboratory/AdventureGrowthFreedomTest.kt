package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdventureGrowthFreedomTest {

    private val rivalId = LedgerIds.character("rivalNeed")
    private val mentorId = LedgerIds.character("mentor")
    private val authorityId = LedgerIds.character("authority")

    @Test
    fun test1_initialContextDerivesExpectedLedger() {
        val ledger = Laboratory.currentLedger(LaboratoryFixtures.adventureSession())
        assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
        assertTrue(ledger.hasSeat(NarrativeSeat.MENTOR))
        assertTrue(ledger.hasSeat(NarrativeSeat.RIVAL))
        assertTrue(ledger.hasSeat(NarrativeSeat.AUTHORITY))
        assertEquals(authorityId, ledger.entities.find { NarrativeSeat.AUTHORITY in it.seats }?.id)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        assertEquals(EntityKind.CHARACTER, ledger.entity(authorityId)?.kind)
    }

    @Test
    fun test2_activeEscapeGoal() {
        val ledger = Laboratory.currentLedger(LaboratoryFixtures.adventureSession())
        assertEquals(LedgerIds.GOAL_ESCAPE, ledger.goal?.id)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertEquals(LedgerIds.PROTAGONIST, ledger.goal?.ownerId)
        assertTrue(ledger.goal!!.label.contains("Escapar", ignoreCase = true))
    }

    @Test
    fun test3_authorityOpposesProtagonist() {
        val ledger = Laboratory.currentLedger(LaboratoryFixtures.adventureSession())
        assertTrue(
            ledger.hasAssertion(
                Assertion(authorityId, Predicate.OPPOSES, LedgerIds.PROTAGONIST)
            )
        )
    }

    @Test
    fun test4_mentorAndRivalBindToRealCharacters() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.adventureSession(),
            PlotPointCatalog.FIRST_BARRIER
        )
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val rivalPoint = PlotPointCatalog.find(PlotPointCatalog.RIVAL_CHALLENGES_READINESS)!!
        val rivalBind = Bind.bind(rivalPoint, ledger, context)
        assertTrue(rivalBind.complete)
        assertEquals(rivalId, rivalBind.assignment["rival"])
        assertEquals(LedgerIds.PROTAGONIST, rivalBind.assignment["investigator"])
        assertEquals(setOf(NarrativeSeat.RIVAL), ledger.entity(rivalId)?.seats)

        val afterRival = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_CHALLENGES_READINESS)
        val mentorPoint = PlotPointCatalog.find(PlotPointCatalog.MENTOR_WARNS_OF_COST)!!
        val mentorBind = Bind.bind(mentorPoint, Laboratory.currentLedger(afterRival), NarrativeContext.from(afterRival))
        assertTrue(mentorBind.complete)
        assertEquals(mentorId, mentorBind.assignment["mentor"])
        assertEquals(setOf(NarrativeSeat.MENTOR), Laboratory.currentLedger(afterRival).entity(mentorId)?.seats)
        assertEquals(
            Laboratory.currentLedger(afterRival).entities.size,
            Laboratory.currentLedger(session).entities.size
        )
    }

    @Test
    fun test5_initialOpportunitiesMatchLedger() {
        val kinds = kindsOf(LaboratoryFixtures.adventureSession())
        assertTrue(kinds.contains(OpportunityKind.OPPOSITION_UNRESOLVED))
        assertTrue(kinds.contains(OpportunityKind.RELATION_UNTESTED))
        assertFalse(kinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertFalse(kinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        assertFalse(kinds.contains(OpportunityKind.CHARACTER_KNOWS_MORE))
        assertFalse(kinds.contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
        assertFalse(kinds.contains(OpportunityKind.RELATION_STRAINED))
        assertFalse(kinds.contains(OpportunityKind.CONSEQUENCE_OPEN))
    }

    @Test
    fun test6_firstBarrierInvalidWhenPreconditionsFail() {
        val withoutAuthority = sessionWithoutAuthority()
        assertFalse(Laboratory.currentLedger(withoutAuthority).hasSeat(NarrativeSeat.AUTHORITY))
        assertFalse(offered(withoutAuthority).contains(PlotPointCatalog.FIRST_BARRIER))

        val withoutGoal = sessionWithoutGoal()
        assertEquals(null, Laboratory.currentLedger(withoutGoal).goal)
        assertFalse(offered(withoutGoal).contains(PlotPointCatalog.FIRST_BARRIER))
    }

    @Test
    fun test7_acceptingFirstBarrierChangesLedger() {
        val before = LaboratoryFixtures.adventureSession()
        val base = Laboratory.currentLedger(before)
        val strain = Assertion(
            LedgerIds.PROTAGONIST,
            Predicate.RELATED,
            authorityId,
            RelatedType.STRAIN
        )
        assertFalse(base.hasAssertion(strain))
        val accepted = LaboratoryFixtures.accept(before, PlotPointCatalog.FIRST_BARRIER)
        assertEquals(PlotPointCatalog.FIRST_BARRIER, accepted.history.single().plotPointId)
        assertTrue(Laboratory.currentLedger(accepted).hasAssertion(strain))
        assertEquals(base.entities, Laboratory.currentLedger(accepted).entities)
        assertEquals(Deriver.derive(accepted), base)
    }

    @Test
    fun test8_afterFirstBarrierOpportunitiesOrValidPointsChange() {
        val before = LaboratoryFixtures.adventureSession()
        val beforeIds = offered(before)
        val beforeKinds = kindsOf(before)
        assertTrue(beforeIds.contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(beforeIds.contains(PlotPointCatalog.RIVAL_CHALLENGES_READINESS))
        assertFalse(beforeIds.contains(PlotPointCatalog.AUTHORITY_CLOSES_PATH))
        assertFalse(beforeKinds.contains(OpportunityKind.RELATION_STRAINED))

        val after = LaboratoryFixtures.accept(before, PlotPointCatalog.FIRST_BARRIER)
        val afterIds = offered(after)
        val afterKinds = kindsOf(after)
        assertFalse(afterIds.contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(afterIds.contains(PlotPointCatalog.RIVAL_CHALLENGES_READINESS))
        assertTrue(afterIds.contains(PlotPointCatalog.AUTHORITY_CLOSES_PATH))
        assertTrue(afterKinds.contains(OpportunityKind.RELATION_STRAINED))
        assertTrue(afterKinds.contains(OpportunityKind.OPPOSITION_UNRESOLVED))
        assertNotEquals(beforeIds, afterIds)
        assertNotEquals(beforeKinds, afterKinds)
    }

    @Test
    fun test9_rivalChallengeUsesRealRivalAndDoesNotSpawn() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.adventureSession(),
            PlotPointCatalog.FIRST_BARRIER
        )
        val entitiesBefore = Laboratory.currentLedger(session).entities.size
        val offer = Laboratory.offeredPlotPoints(session)
            .first { it.point.id == PlotPointCatalog.RIVAL_CHALLENGES_READINESS }
        assertEquals(rivalId, offer.bind.assignment["rival"])
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_CHALLENGES_READINESS)
        val ledger = Laboratory.currentLedger(session)
        assertEquals(entitiesBefore, ledger.entities.size)
        assertEquals(rivalId, session.history.last().boundSlots["rival"])
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
            )
        )
        assertTrue(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.RIVALRY)
            )
        )
    }

    @Test
    fun test10_relationEvolvesUsingExistingAssertions() {
        var session = LaboratoryFixtures.adventureSession()
        val trust = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.TRUST)
        assertTrue(Laboratory.currentLedger(session).hasAssertion(trust))
        session = walkTo(session, PlotPointCatalog.PROTAGONIST_MUST_CHOOSE)
        val afterChoice = Laboratory.currentLedger(session)
        val strain = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.STRAIN)
        val respect = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.RESPECT)
        assertTrue(afterChoice.hasAssertion(trust))
        assertTrue(afterChoice.hasAssertion(strain))
        assertTrue(afterChoice.hasAssertion(respect))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES)
        val afterChange = Laboratory.currentLedger(session)
        assertFalse(afterChange.hasAssertion(trust))
        assertTrue(afterChange.hasAssertion(strain))
        assertTrue(afterChange.hasAssertion(respect))
    }

    @Test
    fun test11_laterProposalInvalidBeforeCausalState() {
        val start = LaboratoryFixtures.adventureSession()
        assertFalse(offered(start).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
        assertFalse(offered(start).contains(PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES))
        assertFalse(offered(start).contains(PlotPointCatalog.PROTAGONIST_MUST_CHOOSE))
        var session = LaboratoryFixtures.accept(start, PlotPointCatalog.FIRST_BARRIER)
        assertFalse(offered(session).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
        session = walkTo(session, PlotPointCatalog.PROTAGONIST_MUST_CHOOSE)
        assertFalse(offered(session).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
        assertTrue(offered(session).contains(PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.MENTOR_RELATIONSHIP_CHANGES)
        assertTrue(offered(session).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.FIRST_STEP_INTO_FREEDOM)
        val afterStep = Laboratory.currentLedger(session)
        val fear = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, authorityId, RelatedType.FEAR)
        assertEquals(GoalStatus.ACTIVE, afterStep.goal?.status)
        assertFalse(afterStep.hasAssertion(fear))
        assertTrue(
            afterStep.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, mentorId, RelatedType.RESPECT)
            )
        )
        assertFalse(offered(session).contains(PlotPointCatalog.FIRST_STEP_INTO_FREEDOM))
    }

    @Test
    fun test12_noGenreSpecificKotlinBranchRequired() {
        assertTrue(DerivationCatalog.opsFor(ChoiceRef(GuideIds.BANK_STORY_TYPE, "adventure")).isEmpty())
        assertTrue(DerivationCatalog.opsFor(ChoiceRef(GuideIds.BANK_THEME, "growth")).isEmpty())
        assertTrue(DerivationCatalog.opsFor(ChoiceRef(GuideIds.BANK_THEME, "freedom")).isEmpty())
        val adventure = Laboratory.currentLedger(LaboratoryFixtures.adventureSession())
        val mystery = Laboratory.currentLedger(LaboratoryFixtures.paperSession())
        val sameDeriver = Deriver.derive(LaboratoryFixtures.adventureSession())
        assertEquals(adventure, sameDeriver)
        assertNotEquals(adventure.goal?.id, mystery.goal?.id)
        assertTrue(adventure.entitiesOf(EntityKind.SECRET).isEmpty())
        assertTrue(mystery.entitiesOf(EntityKind.SECRET).isNotEmpty())
        PlotPointCatalog.all.filter { it.id == PlotPointCatalog.FIRST_BARRIER }.forEach { point ->
            assertTrue(point.preconditions.none { it is Precondition.FlagMagic || it is Precondition.FlagScale })
        }
    }

    @Test
    fun test13_mysterySlicePlotPointsRemainValid() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(offered(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        val after = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertTrue(
            Laboratory.currentLedger(after).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(offered(after).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertFalse(offered(session).contains(PlotPointCatalog.FIRST_BARRIER))
    }

    @Test
    fun test14_adventureOpportunitiesDoNotPolluteMystery() {
        val mystery = LaboratoryFixtures.paperSession()
        val adventure = LaboratoryFixtures.adventureSession()
        val mysteryKinds = kindsOf(mystery)
        val adventureKinds = kindsOf(adventure)
        assertTrue(mysteryKinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertFalse(adventureKinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertFalse(mysteryKinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        assertFalse(adventureKinds.contains(OpportunityKind.CHARACTER_KNOWS_MORE))
        assertTrue(offered(mystery).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(mystery).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(offered(adventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(offered(adventure).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertNotEquals(mysteryKinds, adventureKinds)
        assertFalse(Laboratory.currentLedger(mystery).hasSeat(NarrativeSeat.AUTHORITY))
        assertFalse(Laboratory.currentLedger(adventure).hasSeat(NarrativeSeat.FRIEND))
    }

    private fun offered(session: com.shadow.storyvault.domain.guide.GuideSession): Set<String> =
        LaboratoryFixtures.offeredIds(session)

    private fun kindsOf(session: com.shadow.storyvault.domain.guide.GuideSession): Set<OpportunityKind> =
        Laboratory.opportunities(session).map { it.kind }.toSet()

    private fun walkTo(
        start: com.shadow.storyvault.domain.guide.GuideSession,
        untilId: String
    ): com.shadow.storyvault.domain.guide.GuideSession {
        val order = listOf(
            PlotPointCatalog.FIRST_BARRIER,
            PlotPointCatalog.RIVAL_CHALLENGES_READINESS,
            PlotPointCatalog.MENTOR_WARNS_OF_COST,
            PlotPointCatalog.AUTHORITY_CLOSES_PATH,
            PlotPointCatalog.PROTAGONIST_MUST_CHOOSE
        )
        var session = start
        for (id in order) {
            if (session.history.any { it.plotPointId == id }) {
                if (id == untilId) return session
                continue
            }
            session = LaboratoryFixtures.accept(session, id)
            if (id == untilId) return session
        }
        return session
    }

    private fun sessionWithoutAuthority(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "growth")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "adventurer")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "escape")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        return session
    }

    private fun sessionWithoutGoal(): com.shadow.storyvault.domain.guide.GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "adventurer")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        return session
    }
}
