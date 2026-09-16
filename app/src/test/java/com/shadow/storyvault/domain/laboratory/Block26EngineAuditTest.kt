package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block26EngineAuditTest {

    @Test
    fun deriver_isDeterministic() {
        val session = LaboratoryFixtures.paperSession()
        assertEquals(Deriver.derive(session), Deriver.derive(session))
        assertEquals(Replay.reconstruct(session), Replay.reconstruct(session))
    }

    @Test
    fun emptyAndThinSessions_doNotBreakEngine() {
        val empty = GuideSession()
        assertTrue(Laboratory.currentLedger(empty).entities.isEmpty())
        assertTrue(Laboratory.offeredPlotPoints(empty).isEmpty())
        assertTrue(Laboratory.suggest(empty).isEmpty())
        assertFalse(LaboratorySpine.visible(empty))

        val begun = ScriptGuide.begin(ScriptGuide.start())
        assertTrue(Laboratory.currentLedger(begun).entities.isEmpty())
        assertTrue(Laboratory.offeredPlotPoints(begun).isEmpty())

        val oneChoice = ScriptGuide.toggleMulti(begun, GuideIds.IDEA_TYPE, "mystery")
        assertTrue(Laboratory.currentLedger(oneChoice).entities.isEmpty())
        assertNull(Laboratory.currentLedger(oneChoice).goal)
        PlotPointCatalog.all.forEach { point ->
            assertEquals(
                PlotApplicability.PRIMARY,
                PlotApplicabilityJudge.of(point, NarrativeContext.from(oneChoice))
            )
        }
    }

    @Test
    fun customAndMultiSelect_keepLedgerCoherent() {
        var session = LaboratoryFixtures.paperSession()
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "freedom")
        val ledger = Laboratory.currentLedger(session)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isNotEmpty())
        assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
        val custom = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "Una escena mía")
        assertEquals(ledger, Laboratory.currentLedger(custom))
        assertEquals(1, custom.history.size)
        assertFalse(custom.history.single().needsReview)
        assertTrue(LaboratoryFixtures.offeredIds(custom).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun repeatedUndo_restoresDerivedLedger() {
        var session = LaboratoryFixtures.paperSession()
        val base = Laboratory.currentLedger(session)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        session = Laboratory.dropLast(session)
        session = Laboratory.dropLast(session)
        assertTrue(session.history.isEmpty())
        assertEquals(base, Laboratory.currentLedger(session))
        session = Laboratory.dropLast(session)
        assertTrue(session.history.isEmpty())
        assertEquals(base, Laboratory.currentLedger(session))
    }

    @Test
    fun unusedId_returnsAfterUndo_andCustomDoesNotOccupyCatalogId() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        session = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "Otra toma")
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        session = Laboratory.dropLast(session)
        session = Laboratory.dropLast(session)
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
    }

    @Test
    fun needsReview_thenBecomesValidAgain() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = Laboratory.revalidate(session)
        assertTrue(session.history[1].needsReview)
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = Laboratory.revalidate(session)
        assertFalse(session.history.any { it.needsReview })
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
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
    fun spineClosed_hidesOffers_keepsHistory_undoDoesNotReopen() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val closed = Laboratory.closeSpine(session)
        assertTrue(closed.spineClosed)
        assertEquals(session.history, closed.history)
        assertTrue(Laboratory.offeredPlotPoints(closed).isEmpty())
        val afterChoice = ScriptGuide.toggleMulti(closed, GuideIds.IDEA_THEMES, "friendship")
        assertTrue(afterChoice.spineClosed)
        assertTrue(Laboratory.offeredPlotPoints(afterChoice).isEmpty())
        val undone = Laboratory.dropLast(afterChoice)
        assertTrue(undone.spineClosed)
        assertTrue(undone.history.isEmpty())
        assertTrue(Laboratory.offeredPlotPoints(undone).isEmpty())
        val opened = Laboratory.reopenSpine(undone)
        assertFalse(opened.spineClosed)
        assertTrue(Laboratory.offeredPlotPoints(opened).isNotEmpty())
    }

    @Test
    fun absences_doNotOfferDependentPoints_orSpawnEntities() {
        val noProtagonist = ScriptGuide.toggleMulti(
            ScriptGuide.begin(ScriptGuide.start()),
            GuideIds.IDEA_TYPE,
            "mystery"
        )
        assertFalse(Laboratory.currentLedger(noProtagonist).hasSeat(NarrativeSeat.PROTAGONIST))
        assertTrue(LaboratoryFixtures.offeredIds(noProtagonist).isEmpty())

        val noSecret = sessionWithout(secret = false)
        assertTrue(Laboratory.currentLedger(noSecret).entitiesOf(EntityKind.SECRET).isEmpty())
        assertFalse(LaboratoryFixtures.offeredIds(noSecret).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))

        val noGoal = sessionWithout(goal = false)
        assertNull(Laboratory.currentLedger(noGoal).goal)
        assertFalse(LaboratoryFixtures.offeredIds(noGoal).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))

        val noRival = sessionWithout(rival = false)
        val afterClue = LaboratoryFixtures.accept(noRival, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertFalse(Laboratory.currentLedger(afterClue).hasSeat(NarrativeSeat.RIVAL))
        assertFalse(LaboratoryFixtures.offeredIds(afterClue).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        assertEquals(
            Deriver.derive(afterClue).entities.size,
            Laboratory.currentLedger(afterClue).entities.size
        )

        val noMentor = sessionWithout(mentor = false)
        assertFalse(Laboratory.suggest(noMentor).any { it.seat == NarrativeSeat.MENTOR })
    }

    @Test
    fun terminalGoals_andDeadCharacter_areHardFilters() {
        val fulfilled = EffectApplier.apply(
            Laboratory.currentLedger(LaboratoryFixtures.romanceSession()),
            listOf(Effect.FulfillGoal),
            emptyMap()
        )
        assertEquals(GoalStatus.FULFILLED, fulfilled.goal?.status)
        assertFalse(kindsOf(fulfilled).contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))

        val failed = EffectApplier.apply(
            Laboratory.currentLedger(LaboratoryFixtures.adventureSession()),
            listOf(Effect.FailGoal),
            emptyMap()
        )
        assertEquals(GoalStatus.FAILED, failed.goal?.status)
        assertFalse(kindsOf(failed).contains(OpportunityKind.GOAL_WITHOUT_OBSTACLE))

        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val rivalId = LedgerIds.character("rivalNeed")
        val deadLedger = Laboratory.currentLedger(session).withEntity(
            (Laboratory.currentLedger(session).entity(rivalId) as LedgerEntity.Character).copy(alive = false)
        )
        val point = PlotPointCatalog.find(PlotPointCatalog.RIVAL_KNOWS_MORE)!!
        assertFalse(Bind.bind(point, deadLedger, NarrativeContext.from(session)).complete)
        assertTrue(deadLedger.hasSeat(NarrativeSeat.RIVAL))
    }

    @Test
    fun relationsAreDirected_andRelatedTypeIsExact() {
        val ledger = Laboratory.currentLedger(LaboratoryFixtures.romanceSession())
        val loveId = LedgerIds.character("romantic")
        val care = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.CARE)
        val reverse = Assertion(loveId, Predicate.RELATED, LedgerIds.PROTAGONIST, RelatedType.CARE)
        val rivalry = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, loveId, RelatedType.RIVALRY)
        assertTrue(ledger.hasAssertion(care))
        assertFalse(ledger.hasAssertion(reverse))
        assertFalse(ledger.hasAssertion(rivalry))
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.Asserted(
                    LedgerRef.Entity(LedgerIds.PROTAGONIST),
                    Predicate.RELATED,
                    LedgerRef.Entity(loveId),
                    RelatedType.RIVALRY
                ),
                ledger,
                emptyMap(),
                emptyList(),
                "x",
                emptyMap(),
                false
            )
        )
    }

    @Test
    fun bindDoesNotMutateLedger_andDoesNotSpawn() {
        val session = LaboratoryFixtures.paperSession()
        val before = Laboratory.currentLedger(session)
        val snapshot = before.copy()
        val point = PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!
        val bind = Bind.bind(point, before, NarrativeContext.from(session))
        assertTrue(bind.complete)
        assertEquals(snapshot, before)
        assertEquals(snapshot, Laboratory.currentLedger(session))
        assertEquals(Deriver.derive(session).entities.size, before.entities.size)
    }

    @Test
    fun hybrids_doNotCorruptLedgerOrDuplicateOffers() {
        val mysteryRomance = withTypes(LaboratoryFixtures.paperSession(), "romance")
        val adventureRomance = withTypes(LaboratoryFixtures.adventureSession(), "romance")
        val mysteryAdventure = withTypes(LaboratoryFixtures.paperSession(), "adventure")
        val allThree = withTypes(mysteryAdventure, "romance")

        listOf(mysteryRomance, adventureRomance, mysteryAdventure, allThree).forEach { session ->
            val ledger = Laboratory.currentLedger(session)
            assertTrue(ledger.hasSeat(NarrativeSeat.PROTAGONIST))
            assertEquals(ledger.entities.map { it.id }.distinct().size, ledger.entities.size)
            val offers = Laboratory.offeredPlotPoints(session)
            assertEquals(offers.map { it.point.id }.distinct().size, offers.size)
            offers.forEach { offer ->
                assertTrue(offer.bind.complete)
                assertTrue(Bind.bindingValid(offer.point, ledger, offer.bind.assignment))
                offer.bind.assignment.values.forEach { id ->
                    assertTrue(ledger.entity(id) != null)
                }
            }
            Laboratory.suggest(session).forEach { suggestion ->
                assertTrue(suggestion.seat != null)
                assertFalse(ledger.hasSeat(suggestion.seat!!))
            }
        }

        assertTrue(Laboratory.currentLedger(mysteryRomance).entitiesOf(EntityKind.SECRET).isNotEmpty())
        assertTrue(Laboratory.currentLedger(mysteryRomance).hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(Laboratory.currentLedger(adventureRomance).hasSeat(NarrativeSeat.AUTHORITY))
        assertTrue(Laboratory.currentLedger(adventureRomance).hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(Laboratory.currentLedger(mysteryAdventure).entitiesOf(EntityKind.SECRET).isNotEmpty())
        assertFalse(Laboratory.currentLedger(mysteryAdventure).hasSeat(NarrativeSeat.AUTHORITY))
        assertTrue(Laboratory.currentLedger(allThree).entitiesOf(EntityKind.SECRET).isNotEmpty())
        assertTrue(Laboratory.currentLedger(allThree).hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertFalse(
            Laboratory.suggest(LaboratoryFixtures.romanceSession()).any { it.seat == NarrativeSeat.MENTOR }
        )
    }

    @Test
    fun applicability_doesNotInvalidateOther() {
        var session = LaboratoryFixtures.romanceSession()
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        val offers = Laboratory.offeredPlotPoints(session)
        val other = offers.first { it.point.id == PlotPointCatalog.FIRST_BARRIER }
        assertEquals(PlotApplicability.OTHER, other.applicability)
        assertTrue(other.bind.complete)
        val accepted = LaboratoryFixtures.accept(session, PlotPointCatalog.FIRST_BARRIER)
        assertEquals(PlotPointCatalog.FIRST_BARRIER, accepted.history.single().plotPointId)
        assertFalse(accepted.history.single().needsReview)
    }

    @Test
    fun kill_ignoresNonCharacters() {
        val faction = LedgerEntity.Faction("org", "Org", setOf(NarrativeSeat.ANTAGONIST))
        val ledger = StoryLedger().withEntity(faction)
        val next = EffectApplier.apply(ledger, listOf(Effect.Kill("organization")), mapOf("organization" to "org"))
        assertEquals(ledger, next)
        assertTrue(next.entity("org")!!.alive)
    }

    @Test
    fun verticalSlices_stillWalk() {
        val mystery = walk(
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
        assertEquals(7, mystery.history.size)
        assertFalse(mystery.history.any { it.needsReview })

        val adventure = walk(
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
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(adventure).goal?.status)

        val romance = walk(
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
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(romance).goal?.status)
    }

    private fun kindsOf(ledger: StoryLedger): Set<OpportunityKind> =
        NarrativeOpportunityDeriver.derive(ledger).map { it.kind }.toSet()

    private fun withTypes(session: GuideSession, vararg types: String): GuideSession {
        var next = session
        types.forEach { type ->
            next = ScriptGuide.toggleMulti(next, GuideIds.IDEA_TYPE, type)
        }
        if ("romance" in types) {
            next = ScriptGuide.toggleMulti(next, GuideIds.IDEA_THEMES, "loveTheme")
            if (!Laboratory.currentLedger(next).hasSeat(NarrativeSeat.LOVE_INTEREST)) {
                next = ScriptGuide.toggleMulti(next, GuideIds.CHARACTERS_NEEDED, "romantic")
            }
        }
        return next
    }

    private fun walk(start: GuideSession, ids: List<String>): GuideSession {
        var session = start
        ids.forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
        }
        return session
    }

    private fun sessionWithout(
        secret: Boolean = true,
        goal: Boolean = true,
        rival: Boolean = true,
        mentor: Boolean = true
    ): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        if (goal) session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        if (secret) session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        if (mentor) session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "bestFriend")
        if (rival) session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        return session
    }
}
