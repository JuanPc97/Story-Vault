package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RomanceRelationshipTest {

    private val loveId = LedgerIds.character("romantic")
    private val rivalId = LedgerIds.character("rivalNeed")

    private val care = Assertion(
        LedgerIds.PROTAGONIST,
        Predicate.RELATED,
        loveId,
        RelatedType.CARE
    )
    private val rivalry = Assertion(
        LedgerIds.PROTAGONIST,
        Predicate.RELATED,
        rivalId,
        RelatedType.RIVALRY
    )
    private val loveStrain = Assertion(
        LedgerIds.PROTAGONIST,
        Predicate.RELATED,
        loveId,
        RelatedType.STRAIN
    )
    private val rivalStrain = Assertion(
        LedgerIds.PROTAGONIST,
        Predicate.RELATED,
        rivalId,
        RelatedType.STRAIN
    )
    private val loveRivalStrain = Assertion(
        loveId,
        Predicate.RELATED,
        rivalId,
        RelatedType.STRAIN
    )
    private val respect = Assertion(
        LedgerIds.PROTAGONIST,
        Predicate.RELATED,
        loveId,
        RelatedType.RESPECT
    )

    @Test
    fun test1_initialFixtureHasPeopleGoalAndRelations() {
        val ledger = Laboratory.currentLedger(LaboratoryFixtures.romanceSession())
        assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
        assertTrue(ledger.hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(ledger.hasSeat(NarrativeSeat.RIVAL))
        assertEquals(loveId, ledger.entities.find { NarrativeSeat.LOVE_INTEREST in it.seats }?.id)
        assertEquals(rivalId, ledger.entities.find { NarrativeSeat.RIVAL in it.seats }?.id)
        assertEquals(LedgerIds.GOAL_BE_WITH_PERSON, ledger.goal?.id)
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertEquals(LedgerIds.PROTAGONIST, ledger.goal?.ownerId)
        assertTrue(ledger.goal!!.label.contains("Estar con esa persona", ignoreCase = true))
        assertTrue(ledger.hasAssertion(care))
        assertTrue(ledger.hasAssertion(rivalry))
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        assertTrue(ledger.entitiesOf(EntityKind.FACTION).isEmpty())
        assertFalse(ledger.assertions.any { it.predicate == Predicate.OPPOSES })
        assertTrue(DerivationCatalog.opsFor(ChoiceRef(GuideIds.BANK_STORY_TYPE, "romance")).isEmpty())
        assertTrue(DerivationCatalog.opsFor(ChoiceRef(GuideIds.BANK_THEME, "loveTheme")).isEmpty())
    }

    @Test
    fun test2_firstPointLeavesCareAndAddsStrain() {
        val before = LaboratoryFixtures.romanceSession()
        val base = Laboratory.currentLedger(before)
        assertTrue(base.hasAssertion(care))
        assertFalse(base.hasAssertion(loveStrain))
        val accepted = LaboratoryFixtures.accept(before, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        val after = Laboratory.currentLedger(accepted)
        assertEquals(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED, accepted.history.single().plotPointId)
        assertTrue(after.hasAssertion(care))
        assertTrue(after.hasAssertion(loveStrain))
        assertEquals(base.entities, after.entities)
        assertEquals(Deriver.derive(accepted), base)
    }

    @Test
    fun test3_chainChangesLedgerAtEveryStep() {
        var session = LaboratoryFixtures.romanceSession()
        val startEntities = Laboratory.currentLedger(session).entities.size
        val context = NarrativeContext.from(session)

        val closeness = PlotPointCatalog.find(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)!!
        val closenessBind = Bind.bind(closeness, Laboratory.currentLedger(session), context)
        assertTrue(closenessBind.complete)
        assertEquals(LedgerIds.PROTAGONIST, closenessBind.assignment["investigator"])
        assertEquals(loveId, closenessBind.assignment["loveInterest"])
        assertEquals(setOf(NarrativeSeat.LOVE_INTEREST), Laboratory.currentLedger(session).entity(loveId)?.seats)

        val rivalPoint = PlotPointCatalog.find(PlotPointCatalog.RIVAL_CREATES_TENSION)!!
        assertFalse(Bind.bind(rivalPoint, Laboratory.currentLedger(session), context).complete)

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        val after1 = Laboratory.currentLedger(session)
        assertTrue(after1.hasAssertion(loveStrain))
        val rivalBind = Bind.bind(rivalPoint, after1, context)
        assertTrue(rivalBind.complete)
        assertEquals(rivalId, rivalBind.assignment["rival"])
        assertEquals(loveId, rivalBind.assignment["loveInterest"])
        assertEquals(LedgerIds.PROTAGONIST, rivalBind.assignment["investigator"])
        assertNotEquals(rivalBind.assignment["rival"], rivalBind.assignment["loveInterest"])
        assertEquals(setOf(NarrativeSeat.RIVAL), after1.entity(rivalId)?.seats)
        assertFalse(
            Bind.bindingValid(
                rivalPoint,
                after1,
                rivalBind.assignment + ("rival" to loveId)
            )
        )

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_CREATES_TENSION)
        val after2 = Laboratory.currentLedger(session)
        assertTrue(after2.hasAssertion(rivalStrain))
        assertTrue(after2.hasAssertion(loveStrain))
        assertFalse(after2.hasAssertion(loveRivalStrain))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY)
        val after3 = Laboratory.currentLedger(session)
        assertTrue(after3.hasAssertion(loveRivalStrain))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE)
        val after4 = Laboratory.currentLedger(session)
        assertTrue(after4.hasAssertion(respect))
        assertTrue(after4.hasAssertion(care))
        assertTrue(after4.hasAssertion(loveStrain))
        assertEquals(GoalStatus.ACTIVE, after4.goal?.status)

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES)
        val after5 = Laboratory.currentLedger(session)
        assertFalse(after5.hasAssertion(loveStrain))
        assertTrue(after5.hasAssertion(care))
        assertTrue(after5.hasAssertion(respect))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS)
        val after6 = Laboratory.currentLedger(session)
        assertEquals(GoalStatus.FULFILLED, after6.goal?.status)
        assertTrue(after6.hasAssertion(rivalStrain))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE)
        val after7 = Laboratory.currentLedger(session)
        assertFalse(after7.hasAssertion(rivalStrain))
        assertTrue(after7.hasAssertion(rivalry))
        assertTrue(after7.hasAssertion(care))
        assertTrue(after7.hasAssertion(respect))
        assertEquals(startEntities, after7.entities.size)
        assertEquals(
            listOf(
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
                PlotPointCatalog.RIVAL_CREATES_TENSION,
                PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY,
                PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE,
                PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES,
                PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS,
                PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE
            ),
            session.history.map { it.plotPointId }
        )
    }

    @Test
    fun test4_laterPointsStayInvalidUntilCausalState() {
        val start = LaboratoryFixtures.romanceSession()
        assertTrue(offered(start).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(start).contains(PlotPointCatalog.RIVAL_CREATES_TENSION))
        assertFalse(offered(start).contains(PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY))
        assertFalse(offered(start).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE))
        assertFalse(offered(start).contains(PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES))
        assertFalse(offered(start).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS))
        assertFalse(offered(start).contains(PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE))

        var session = LaboratoryFixtures.accept(start, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        assertTrue(offered(session).contains(PlotPointCatalog.RIVAL_CREATES_TENSION))
        assertFalse(offered(session).contains(PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY))
        assertFalse(offered(session).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_CREATES_TENSION)
        assertTrue(offered(session).contains(PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY))
        assertFalse(offered(session).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY)
        assertTrue(offered(session).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE))
        assertFalse(offered(session).contains(PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE)
        assertTrue(offered(session).contains(PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES))
        assertFalse(offered(session).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES)
        assertTrue(offered(session).contains(PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS))
        assertFalse(offered(session).contains(PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE))
    }

    @Test
    fun test5_retractReallyRemovesTheStrainedBond() {
        var session = walkTo(LaboratoryFixtures.romanceSession(), PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE)
        val before = Laboratory.currentLedger(session)
        assertTrue(before.hasAssertion(care))
        assertTrue(before.hasAssertion(loveStrain))
        assertTrue(before.hasAssertion(respect))
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES)
        val after = Laboratory.currentLedger(session)
        assertTrue(after.hasAssertion(care))
        assertTrue(after.hasAssertion(respect))
        assertFalse(after.hasAssertion(loveStrain))
        assertEquals(before.entities, after.entities)
    }

    @Test
    fun test6_goalStaysActiveUntilCommit() {
        var session = LaboratoryFixtures.romanceSession()
        val order = listOf(
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
            PlotPointCatalog.RIVAL_CREATES_TENSION,
            PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY,
            PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE,
            PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES
        )
        order.forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
            assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(session).goal?.status)
        }
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(session).goal?.status)
    }

    @Test
    fun test7_opportunitiesFollowLedgerWithoutRomanceKinds() {
        val start = LaboratoryFixtures.romanceSession()
        val startKinds = kindsOf(start)
        assertTrue(startKinds.contains(OpportunityKind.RELATION_UNTESTED))
        assertTrue(startKinds.contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
        assertFalse(startKinds.contains(OpportunityKind.RELATION_STRAINED))
        assertFalse(startKinds.contains(OpportunityKind.OPPOSITION_UNRESOLVED))
        assertFalse(startKinds.contains(OpportunityKind.SECRET_UNSUSPECTED))
        assertFalse(startKinds.contains(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN))
        assertFalse(startKinds.contains(OpportunityKind.CHARACTER_KNOWS_MORE))
        assertFalse(startKinds.contains(OpportunityKind.CONSEQUENCE_OPEN))

        val afterCloseness = LaboratoryFixtures.accept(start, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        val afterClosenessKinds = kindsOf(afterCloseness)
        assertTrue(afterClosenessKinds.contains(OpportunityKind.RELATION_STRAINED))
        assertFalse(afterClosenessKinds.contains(OpportunityKind.RELATION_UNTESTED))
        assertTrue(afterClosenessKinds.contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
        assertTrue(offered(afterCloseness).contains(PlotPointCatalog.RIVAL_CREATES_TENSION))

        val afterChange = walkTo(start, PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES)
        val afterChangeKinds = kindsOf(afterChange)
        assertTrue(afterChangeKinds.contains(OpportunityKind.RELATION_UNTESTED))
        assertTrue(afterChangeKinds.contains(OpportunityKind.RELATION_STRAINED))
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(afterChange).goal?.status)

        val afterCommit = LaboratoryFixtures.accept(afterChange, PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS)
        val afterCommitKinds = kindsOf(afterCommit)
        assertTrue(afterCommitKinds.contains(OpportunityKind.CONSEQUENCE_OPEN))
        assertFalse(afterCommitKinds.contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))
        assertTrue(offered(afterCommit).contains(PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE))

        val afterAftermath = LaboratoryFixtures.accept(afterCommit, PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE)
        assertFalse(kindsOf(afterAftermath).contains(OpportunityKind.CONSEQUENCE_OPEN))
        assertTrue(kindsOf(afterAftermath).contains(OpportunityKind.RELATION_STRAINED))
    }

    @Test
    fun test8_suggesterOnlyUsesAlmostValidSeats() {
        val complete = LaboratoryFixtures.romanceSession()
        val completeSeats = Laboratory.suggest(complete).map { it.seat }.toSet()
        assertFalse(completeSeats.contains(NarrativeSeat.FRIEND))
        assertFalse(completeSeats.contains(NarrativeSeat.MENTOR))
        assertFalse(completeSeats.contains(NarrativeSeat.AUTHORITY))
        assertFalse(completeSeats.contains(NarrativeSeat.FAMILY))
        assertFalse(completeSeats.contains(NarrativeSeat.ANTAGONIST))

        val withoutLove = sessionWithoutLoveInterest()
        assertFalse(Laboratory.currentLedger(withoutLove).hasSeat(NarrativeSeat.LOVE_INTEREST))
        val withoutLoveSeats = Laboratory.suggest(withoutLove).map { it.seat }.toSet()
        assertFalse(withoutLoveSeats.contains(NarrativeSeat.LOVE_INTEREST))
        assertFalse(withoutLoveSeats.contains(NarrativeSeat.FRIEND))
        assertFalse(withoutLoveSeats.contains(NarrativeSeat.AUTHORITY))
        assertFalse(withoutLoveSeats.contains(NarrativeSeat.FAMILY))

        val withoutRival = sessionWithoutRival()
        assertFalse(Laboratory.currentLedger(withoutRival).hasSeat(NarrativeSeat.RIVAL))
        val withoutRivalSeats = Laboratory.suggest(withoutRival).map { it.seat }.toSet()
        assertFalse(withoutRivalSeats.contains(NarrativeSeat.RIVAL))
        assertFalse(withoutRivalSeats.contains(NarrativeSeat.FRIEND))
        assertFalse(withoutRivalSeats.contains(NarrativeSeat.AUTHORITY))
    }

    @Test
    fun test9_usedPlotPointIsNotOfferedAgain() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.romanceSession(),
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
        )
        assertFalse(offered(session).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        val walked = walkTo(session, PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE)
        chain().forEach { id ->
            assertFalse(offered(walked).contains(id))
        }
    }

    @Test
    fun test10_mysteryAndAdventureSlicesStillWork() {
        val mystery = LaboratoryFixtures.paperSession()
        assertTrue(offered(mystery).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(mystery).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(mystery).contains(PlotPointCatalog.FIRST_BARRIER))
        val afterClue = LaboratoryFixtures.accept(mystery, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertTrue(
            Laboratory.currentLedger(afterClue).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertTrue(offered(afterClue).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))

        val adventure = LaboratoryFixtures.adventureSession()
        assertTrue(offered(adventure).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(offered(adventure).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(adventure).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        val afterBarrier = LaboratoryFixtures.accept(adventure, PlotPointCatalog.FIRST_BARRIER)
        assertTrue(
            Laboratory.currentLedger(afterBarrier).hasAssertion(
                Assertion(
                    LedgerIds.PROTAGONIST,
                    Predicate.RELATED,
                    LedgerIds.character("authority"),
                    RelatedType.STRAIN
                )
            )
        )
        assertTrue(offered(afterBarrier).contains(PlotPointCatalog.RIVAL_CHALLENGES_READINESS))

        val romance = LaboratoryFixtures.romanceSession()
        assertTrue(offered(romance).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertFalse(offered(romance).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(offered(romance).contains(PlotPointCatalog.FIRST_BARRIER))
    }

    private fun offered(session: GuideSession): Set<String> = LaboratoryFixtures.offeredIds(session)

    private fun kindsOf(session: GuideSession): Set<OpportunityKind> =
        Laboratory.opportunities(session).map { it.kind }.toSet()

    private fun chain(): List<String> = listOf(
        PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
        PlotPointCatalog.RIVAL_CREATES_TENSION,
        PlotPointCatalog.LOVE_INTEREST_DRAWN_INTO_RIVALRY,
        PlotPointCatalog.ROMANCE_PROTAGONIST_MUST_CHOOSE,
        PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES,
        PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS,
        PlotPointCatalog.AFTER_RELATIONSHIP_CHOICE
    )

    private fun walkTo(start: GuideSession, untilId: String): GuideSession {
        var session = start
        for (id in chain()) {
            if (session.history.any { it.plotPointId == id }) {
                if (id == untilId) return session
                continue
            }
            session = LaboratoryFixtures.accept(session, id)
            if (id == untilId) return session
        }
        return session
    }

    private fun sessionWithoutLoveInterest(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "romance")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "protector")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "findPerson")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        return session
    }

    private fun sessionWithoutRival(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "romance")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "protector")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "findPerson")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "romantic")
        return session
    }
}
