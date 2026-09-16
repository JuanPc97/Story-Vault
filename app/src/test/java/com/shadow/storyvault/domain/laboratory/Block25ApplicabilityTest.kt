package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block25ApplicabilityTest {

    @Test
    fun mystery_corePointsAreApplicable_adventureIsOther() {
        val session = LaboratoryFixtures.paperSession()
        val context = NarrativeContext.from(session)
        assertApplicable(context, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertApplicable(context, PlotPointCatalog.RIVAL_KNOWS_MORE)
        assertApplicable(context, PlotPointCatalog.MENTOR_ALREADY_KNEW)
        assertEquals(
            PlotApplicability.OTHER,
            PlotApplicabilityJudge.of(PlotPointCatalog.find(PlotPointCatalog.FIRST_BARRIER)!!, context)
        )
        assertEquals(
            PlotApplicability.OTHER,
            PlotApplicabilityJudge.of(
                PlotPointCatalog.find(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)!!,
                context
            )
        )
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.AUTHORITY })
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.LOVE_INTEREST })
    }

    @Test
    fun adventure_corePointsAreApplicable_mysteryIsOther() {
        val session = LaboratoryFixtures.adventureSession()
        val context = NarrativeContext.from(session)
        assertApplicable(context, PlotPointCatalog.FIRST_BARRIER)
        assertApplicable(context, PlotPointCatalog.RIVAL_CHALLENGES_READINESS)
        assertApplicable(context, PlotPointCatalog.MENTOR_WARNS_OF_COST)
        val clueGrade = PlotApplicabilityJudge.of(
            PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!,
            context
        )
        assertTrue(clueGrade != PlotApplicability.PRIMARY)
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.FIRST_BARRIER))
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.FRIEND })
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.LOVE_INTEREST })
    }

    @Test
    fun romance_corePointsAreApplicable_andDoesNotSuggestMentorFromAdventure() {
        val session = LaboratoryFixtures.romanceSession()
        val context = NarrativeContext.from(session)
        assertApplicable(context, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        assertApplicable(context, PlotPointCatalog.RIVAL_CREATES_TENSION)
        assertApplicable(context, PlotPointCatalog.ROMANCE_RELATIONSHIP_CHANGES)
        assertApplicable(context, PlotPointCatalog.ROMANCE_PROTAGONIST_COMMITS)
        assertEquals(
            PlotApplicability.OTHER,
            PlotApplicabilityJudge.of(
                PlotPointCatalog.find(PlotPointCatalog.MENTOR_WARNS_OF_COST)!!,
                context
            )
        )
        assertFalse(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.MENTOR))
        assertFalse(Laboratory.suggest(session).any { it.seat == NarrativeSeat.MENTOR })

        var walked = LaboratoryFixtures.accept(session, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        walked = LaboratoryFixtures.accept(walked, PlotPointCatalog.RIVAL_CREATES_TENSION)
        assertTrue(
            Laboratory.currentLedger(walked).assertions.any {
                it.relatedType == RelatedType.RIVALRY || it.relatedType == RelatedType.STRAIN
            }
        )
        assertFalse(Laboratory.currentLedger(walked).hasSeat(NarrativeSeat.MENTOR))
        assertFalse(Laboratory.suggest(walked).any { it.seat == NarrativeSeat.MENTOR })
    }

    @Test
    fun hybridMysteryAndRomance_keepsBothSpaces() {
        val session = mysteryRomanceSession()
        val context = NarrativeContext.from(session)
        assertApplicable(context, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertApplicable(context, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        assertTrue(Laboratory.currentLedger(session).hasSeat(NarrativeSeat.LOVE_INTEREST))
        assertTrue(Laboratory.currentLedger(session).entitiesOf(EntityKind.SECRET).isNotEmpty())
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
        assertEquals(
            PlotApplicability.OTHER,
            PlotApplicabilityJudge.of(PlotPointCatalog.find(PlotPointCatalog.FIRST_BARRIER)!!, context)
        )
    }

    @Test
    fun hybridAdventureAndRomance_keepsBothSpaces() {
        val session = adventureRomanceSession()
        val context = NarrativeContext.from(session)
        assertApplicable(context, PlotPointCatalog.FIRST_BARRIER)
        assertApplicable(context, PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)
        assertApplicable(context, PlotPointCatalog.MENTOR_WARNS_OF_COST)
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.FIRST_BARRIER))
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
    }

    @Test
    fun otherPlotPointRemainsOfferableIfValid() {
        var session = LaboratoryFixtures.romanceSession()
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        val context = NarrativeContext.from(session)
        assertEquals(
            PlotApplicability.OTHER,
            PlotApplicabilityJudge.of(PlotPointCatalog.find(PlotPointCatalog.FIRST_BARRIER)!!, context)
        )
        val offers = Laboratory.offeredPlotPoints(session)
        assertTrue(offers.any { it.point.id == PlotPointCatalog.FIRST_BARRIER })
        assertEquals(
            PlotApplicability.OTHER,
            offers.first { it.point.id == PlotPointCatalog.FIRST_BARRIER }.applicability
        )
        assertTrue(offers.any { it.point.id == PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED })
        val closenessIndex = offers.indexOfFirst { it.point.id == PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED }
        val barrierIndex = offers.indexOfFirst { it.point.id == PlotPointCatalog.FIRST_BARRIER }
        assertTrue(closenessIndex < barrierIndex)
        val accepted = LaboratoryFixtures.accept(session, PlotPointCatalog.FIRST_BARRIER)
        assertEquals(PlotPointCatalog.FIRST_BARRIER, accepted.history.single().plotPointId)
    }

    @Test
    fun customPrompt_isNotBlockedByApplicability() {
        val session = LaboratoryFixtures.romanceSession()
        val base = Laboratory.currentLedger(session)
        val custom = Laboratory.accept(
            session,
            GuideIds.CUSTOM,
            emptyMap(),
            "Deciden hablar bajo la lluvia"
        )
        assertEquals(GuideIds.CUSTOM, custom.history.single().plotPointId)
        assertEquals("Deciden hablar bajo la lluvia", custom.history.single().customPrompt)
        assertEquals(base, Laboratory.currentLedger(custom))
        assertTrue(LaboratoryFixtures.offeredIds(custom).contains(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED))
    }

    @Test
    fun thinContext_doesNotMarkCatalogAsOther() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        val context = NarrativeContext.from(session)
        assertTrue(context.isThin || context.signalWeights.isEmpty())
        PlotPointCatalog.all.forEach { point ->
            assertEquals(
                PlotApplicability.PRIMARY,
                PlotApplicabilityJudge.of(point, context)
            )
        }
    }

    @Test
    fun applicabilityIsNotAPrecondition() {
        val romance = LaboratoryFixtures.romanceSession()
        val closeness = PlotPointCatalog.find(PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED)!!
        assertFalse(closeness.preconditions.any { it is Precondition.FlagMagic || it is Precondition.FlagScale })
        val bind = Bind.bind(closeness, Laboratory.currentLedger(romance), NarrativeContext.from(romance))
        assertTrue(bind.complete)
        assertTrue(
            Laboratory.assignmentHolds(romance, closeness, bind.assignment)
        )
        assertTrue(
            PlotPointCatalog.all.none { point ->
                point.preconditions.any { it is Precondition.FlagMagic }
            }
        )
    }

    private fun assertApplicable(context: NarrativeContext, plotPointId: String) {
        val grade = PlotApplicabilityJudge.of(PlotPointCatalog.find(plotPointId)!!, context)
        assertTrue(plotPointId, grade != PlotApplicability.OTHER)
    }

    private fun mysteryRomanceSession(): GuideSession {
        var session = LaboratoryFixtures.paperSession()
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "romance")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "loveTheme")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "romantic")
        return session
    }

    private fun adventureRomanceSession(): GuideSession {
        var session = LaboratoryFixtures.adventureSession()
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "romance")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "loveTheme")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "romantic")
        return session
    }
}
