package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideBanks
import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeBank
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryCausalCycleTest {

    @Test
    fun test1_precondition_missingSecretKeepsClueInvalid() {
        val session = sessionWithoutSecret()
        val ledger = Laboratory.currentLedger(session)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
        assertEquals(GoalStatus.ACTIVE, ledger.goal?.status)
        assertFalse(validIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun test2_binding_mentorSlotUsesRealMentorSeat() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val point = PlotPointCatalog.find(PlotPointCatalog.MENTOR_ALREADY_KNEW)!!
        val bind = Bind.bind(point, ledger, context)
        val mentorId = LedgerIds.character("mentor")
        assertTrue(bind.complete)
        assertEquals(mentorId, bind.assignment["mentor"])
        assertEquals(setOf(NarrativeSeat.MENTOR), ledger.entity(mentorId)?.seats)
        assertEquals(LedgerIds.PROTAGONIST, bind.assignment["investigator"])
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, bind.assignment["secret"])
        assertTrue(Bind.bindingValid(point, ledger, bind.assignment))
    }

    @Test
    fun test3_accept_writesHistoryEntry() {
        val before = LaboratoryFixtures.paperSession()
        assertTrue(before.history.isEmpty())
        val accepted = LaboratoryFixtures.accept(before, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertEquals(1, accepted.history.size)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, accepted.history.single().plotPointId)
        assertFalse(accepted.history.single().needsReview)
        assertEquals(LedgerIds.PROTAGONIST, accepted.history.single().boundSlots["investigator"])
        assertEquals(LedgerIds.SECRET_HIDDEN_TRUTH, accepted.history.single().boundSlots["secret"])
    }

    @Test
    fun test4_replay_producesLedgerModifiedByAcceptedPlotPoint() {
        val before = LaboratoryFixtures.paperSession()
        val derived = Deriver.derive(before)
        val accepted = LaboratoryFixtures.accept(before, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val suspects = Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
        assertFalse(derived.hasAssertion(suspects))
        val replayed = Replay.currentLedger(accepted)
        assertTrue(replayed.hasAssertion(suspects))
        assertEquals(replayed, Replay.reconstruct(accepted).ledger)
        assertEquals(replayed, Laboratory.currentLedger(accepted))
        assertFalse(Deriver.derive(accepted).hasAssertion(suspects))
    }

    @Test
    fun test5_causality_acceptingAUnlocksB() {
        var session = LaboratoryFixtures.paperSession()
        assertTrue(validIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(validIds(session).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertFalse(validIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertTrue(validIds(session).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.FRIEND_UNEASY))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.MENTOR_ALREADY_KNEW))
        assertFalse(validIds(session).contains(PlotPointCatalog.ORG_USES_THE_BOND))
        assertFalse(validIds(session).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
        assertFalse(validIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
        assertEquals(validIds(session), LaboratoryFixtures.offeredIds(session))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.FRIEND_UNEASY)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        assertTrue(validIds(session).contains(PlotPointCatalog.ORG_USES_THE_BOND))
        assertFalse(validIds(session).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.ORG_USES_THE_BOND)
        assertTrue(validIds(session).contains(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND))
        assertFalse(validIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))

        session = LaboratoryFixtures.accept(session, PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        assertTrue(validIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.AFTERMATH_OWN_CHOICE))
        assertEquals(validIds(session), LaboratoryFixtures.offeredIds(session))
    }

    @Test
    fun test6_repetition_unusedIdKeepsAcceptedPlotPointOut() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val point = PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!
        val catalog = PlotPointCatalog.byId()
        val bind = Bind.bind(point, Laboratory.currentLedger(session), NarrativeContext.from(session))
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.UnusedId,
                Laboratory.currentLedger(session),
                bind.assignment,
                session.history,
                point.id,
                catalog,
                checkUnused = true
            )
        )
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.UnusedPattern("clue_changes_understanding"),
                Laboratory.currentLedger(session),
                bind.assignment,
                session.history,
                "other_clue",
                catalog,
                checkUnused = true
            )
        )
        assertFalse(validIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun test7_needsReview_staysInHistory_skipsEffects_replaySurvives() {
        val base = LaboratoryFixtures.paperSession()
        val rivalBind = mapOf(
            "investigator" to LedgerIds.PROTAGONIST,
            "rival" to LedgerIds.character("rivalNeed"),
            "secret" to LedgerIds.SECRET_HIDDEN_TRUTH
        )
        val reviewed = Laboratory.revalidate(
            base.copy(
                history = listOf(HistoryEntry(PlotPointCatalog.RIVAL_KNOWS_MORE, rivalBind))
            )
        )
        assertEquals(1, reviewed.history.size)
        assertTrue(reviewed.history.single().needsReview)
        assertEquals(PlotPointCatalog.RIVAL_KNOWS_MORE, reviewed.history.single().plotPointId)
        val ledger = Replay.currentLedger(reviewed)
        val rivalId = LedgerIds.character("rivalNeed")
        assertFalse(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
            )
        )
        assertFalse(ledger.knows(rivalId, LedgerIds.SECRET_HIDDEN_TRUTH))
        assertEquals(Deriver.derive(reviewed), ledger)
        assertEquals(Replay.reconstruct(reviewed), Replay.reconstruct(reviewed))
        assertEquals(1, Replay.reconstruct(reviewed).history.size)
        assertTrue(Replay.reconstruct(reviewed).history.single().needsReview)
    }

    @Test
    fun test8_catalog_plotPointsDoNotAlterDecisionBanks() {
        val banks = GuideBanks.all()
        val bankIds = banks.mapValues { (_, choices) -> choices.map { it.id } }
        assertEquals(NarrativeBank.all().keys, banks.keys)
        assertEquals(
            listOf(
                "adventure", "action", "thriller", "mystery", "horror", "comedy", "tragedy",
                "drama", "romance", "comingOfAge", "fantasy", "scifi", "dystopia", "historical",
                "western", "crime", "police", "political", "war", "survival", "competition",
                "sports", "school", "travel", "philosophical"
            ),
            bankIds.getValue(GuideIds.BANK_STORY_TYPE)
        )
        assertTrue(bankIds.getValue(GuideIds.BANK_NUCLEUS).contains("hiddenTruth"))
        assertTrue(bankIds.getValue(GuideIds.BANK_THEME).contains("identity"))
        assertTrue(bankIds.getValue(GuideIds.BANK_ARCHETYPE).contains("investigator"))
        assertTrue(bankIds.getValue(GuideIds.BANK_GOAL).contains("truth"))
        assertTrue(bankIds.getValue(GuideIds.BANK_NEEDED).containsAll(listOf("mentor", "bestFriend", "rivalNeed")))
        assertTrue(bankIds.getValue(GuideIds.BANK_ANTAGONIST).contains("organization"))
        val allChoiceIds = bankIds.values.flatten().toSet()
        PlotPointCatalog.all.forEach { point ->
            assertFalse(allChoiceIds.contains(point.id))
            assertFalse(GuideContent.fields.any { it.id == point.id })
            assertFalse(LaboratoryFlow.steps().any { it.id == point.id })
        }
        assertTrue(PlotPointCatalog.all.any { it.id == PlotPointCatalog.CLUE_WRONG_BELIEF })
        assertEquals(PlotPointCatalog.all.size, PlotPointCatalog.all.distinctBy { it.id }.size)
        assertEquals(GuideContent.fields.map { it.id }, GuideContent.fields.map { it.id }.distinct())
        assertEquals(
            LaboratoryFlow.steps().map { it.id },
            LaboratoryFlow.steps().map { it.id }.distinct()
        )
        assertNotEquals(0, GuideContent.fields.size)
        assertEquals(validIds(LaboratoryFixtures.paperSession()), LaboratoryFixtures.offeredIds(LaboratoryFixtures.paperSession()))
    }

    private fun sessionWithoutSecret() = run {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "bestFriend")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        session
    }

    private fun validIds(session: com.shadow.storyvault.domain.guide.GuideSession): Set<String> {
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
}
