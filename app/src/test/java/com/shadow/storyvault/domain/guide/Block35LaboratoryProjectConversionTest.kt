package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.laboratory.GoalStatus
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.PlotStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block35LaboratoryProjectConversionTest {

    @Test
    fun emptyHistory_createsNoArtificialEvents() {
        val session = LaboratoryFixtures.paperSession()
        val blueprint = blueprint(session)
        assertTrue(session.history.isEmpty())
        assertTrue(blueprint.events.isEmpty())
        assertEquals(3, blueprint.acts.size)
        assertTrue(GuideConversion.canConvert(session))
    }

    @Test
    fun oneHistoryEntry_createsExactlyOneEvent() {
        val session = accept(LaboratoryFixtures.paperSession(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val events = blueprint(session).events
        assertEquals(1, session.history.size)
        assertEquals(1, events.size)
        assertEquals(LaboratorySpine.historyPrompt(session.history.single()), events.single().title)
    }

    @Test
    fun nHistoryEntries_createExactlyNEvents() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FACE_THE_TRUTH
            )
        )
        assertEquals(session.history.size, blueprint(session).events.size)
        assertEquals(3, blueprint(session).events.size)
    }

    @Test
    fun eventOrder_matchesHistoryExactly() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.MENTOR_ALREADY_KNEW
            )
        )
        val events = blueprint(session).events
        assertEquals(session.history.map { LaboratorySpine.historyPrompt(it) }, events.map { it.title })
        assertEquals(listOf(0, 1, 2), events.map { it.temporalOrder })
    }

    @Test
    fun storyOutline_determinesActs() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND
            )
        )
        val prepared = LaboratoryProjectConversion.prepare(session)
        val outline = StoryOutlineBuilder.build(prepared)
        val blueprint = blueprint(session)
        assertActsMatchOutline(outline, blueprint)
    }

    @Test
    fun plotStage_doesNotGovernActs_landingStaysInActII() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.FACE_THE_TRUTH,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        val landingId = PlotPointCatalog.AFTERMATH_OWN_CHOICE
        assertEquals(PlotStage.LANDING, PlotPointCatalog.find(landingId)!!.stage)
        val outline = StoryOutlineBuilder.build(LaboratoryProjectConversion.prepare(session))
        val landingIndex = session.history.indexOfFirst { it.plotPointId == landingId }
        assertEquals(StoryActKind.ACT_II, actKindOf(outline, landingIndex))
        val blueprint = blueprint(session)
        assertEquals(2, actOrder(blueprint, blueprint.events[landingIndex]))
        assertTrue(blueprint.events.none { actOrder(blueprint, it) == 3 })
        assertActsMatchOutline(outline, blueprint)
    }

    @Test
    fun emptyActIII_doesNotInventAnEvent() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val blueprint = blueprint(session)
        val outline = StoryOutlineBuilder.build(LaboratoryProjectConversion.prepare(session))
        assertTrue(outline.acts[2].entries.isEmpty())
        assertEquals(1, blueprint.events.size)
        assertTrue(blueprint.events.none { actOrder(blueprint, it) == 3 })
        assertFalse(blueprint.events.any { it.title.contains("Resolución pendiente") })
    }

    @Test
    fun climax_isASingleEvent_notAnExtraBeat() {
        val session = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        val outline = StoryOutlineBuilder.build(LaboratoryProjectConversion.prepare(session))
        assertEquals(1, outline.acts.flatMap { it.entries }.count { it.role == OutlineRole.CLIMAX })
        val blueprint = blueprint(session)
        assertEquals(session.history.size, blueprint.events.size)
        assertEquals(4, blueprint.events.size)
        assertEquals(
            LaboratorySpine.historyPrompt(session.history.last()),
            blueprint.events.last().title
        )
        assertFalse(blueprint.events.any { it.title == "Clímax" })
    }

    @Test
    fun resolution_doesNotCreateAnExtraEvent() {
        val session = walk(
            mysteryCrisis(),
            listOf(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND, PlotPointCatalog.AFTERMATH_OWN_CHOICE)
        )
        val outline = StoryOutlineBuilder.build(LaboratoryProjectConversion.prepare(session))
        assertTrue(outline.acts.flatMap { it.entries }.any { it.role == OutlineRole.RESOLUTION })
        val blueprint = blueprint(session)
        assertEquals(session.history.size, blueprint.events.size)
        assertEquals(5, blueprint.events.size)
        assertFalse(blueprint.events.any { it.title == "Resolución" })
    }

    @Test
    fun custom_convertsWithUserText() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val session = Laboratory.accept(
            afterClue,
            GuideIds.CUSTOM,
            emptyMap(),
            "El protagonista decide ocultar la prueba."
        )
        val blueprint = blueprint(session)
        assertEquals(2, blueprint.events.size)
        val custom = blueprint.events[1]
        assertTrue(
            custom.title == "El protagonista decide ocultar la prueba." ||
                custom.summary == "El protagonista decide ocultar la prueba."
        )
        assertFalse(custom.title.contains("Clímax"))
        assertTrue(custom.characterIds.isEmpty())
    }

    @Test
    fun boundSlots_reachTheMatchingEvent() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(PlotPointCatalog.CLUE_WRONG_BELIEF, PlotPointCatalog.RIVAL_KNOWS_MORE)
        )
        val blueprint = blueprint(session)
        val protagonist = blueprint.characters.first { it.role == "Protagonista" }
        val rival = blueprint.characters.first { it.name == "Rival" }
        assertTrue(blueprint.events[0].characterIds.contains(protagonist.id))
        assertTrue(blueprint.events[1].characterIds.contains(rival.id))
        assertTrue(blueprint.events[1].characterIds.contains(protagonist.id))
    }

    @Test
    fun seatCharacter_doesNotCreateAnEvent() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val withCharacter = LaboratoryExperience.applySeatCharacter(
            session,
            "confidant",
            relation = "Admiración",
            want = "Protegerlo"
        )
        assertEquals(session.history.size, withCharacter.history.size)
        assertEquals(1, blueprint(withCharacter).events.size)
        assertTrue(blueprint(withCharacter).characters.any { it.name.contains("Confidente") || it.role != "Protagonista" })
    }

    @Test
    fun consequenceRelations_followHistoryOrder() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FACE_THE_TRUTH
            )
        )
        val blueprint = blueprint(session)
        val consequences = blueprint.relations.filter { it.type == EventRelationType.CONSEQUENCE }
        assertEquals(2, consequences.size)
        assertEquals(blueprint.events[0].id, consequences[0].sourceEventId)
        assertEquals(blueprint.events[1].id, consequences[0].targetEventId)
        assertEquals(blueprint.events[1].id, consequences[1].sourceEventId)
        assertEquals(blueprint.events[2].id, consequences[1].targetEventId)
    }

    @Test
    fun characterRelationships_arePreserved() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(PlotPointCatalog.CLUE_WRONG_BELIEF, PlotPointCatalog.RIVAL_KNOWS_MORE)
        )
        val blueprint = blueprint(session)
        assertTrue(blueprint.characterRelationships.any { it.type == "Rivalidad" || it.type == "Tensión" })
        val ids = blueprint.characters.map { it.id }.toSet()
        blueprint.characterRelationships.forEach { rel ->
            assertTrue(rel.characterAId in ids)
            assertTrue(rel.characterBId in ids)
        }
    }

    @Test
    fun fulfilledGoal_doesNotCreateAnExtraEvent() {
        val session = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(session).goal?.status)
        val blueprint = blueprint(session)
        assertEquals(session.history.size, blueprint.events.size)
        assertTrue(blueprint.notes.any { it.title == GuideConversion.SUMMARY_NOTE_TITLE })
        assertTrue(blueprint.notes.any { it.text.contains("cumplido") })
        assertFalse(blueprint.events.any { it.title.contains("Objetivo cumplido") })
    }

    @Test
    fun failedGoal_doesNotCreateAnExtraEvent() {
        val session = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.PROTECT_THE_BOND)
        assertEquals(GoalStatus.FAILED, Laboratory.currentLedger(session).goal?.status)
        val blueprint = blueprint(session)
        assertEquals(session.history.size, blueprint.events.size)
        assertTrue(blueprint.notes.any { it.text.contains("fallido") })
        assertFalse(blueprint.events.any { it.title.contains("Objetivo fallido") })
    }

    @Test
    fun incompleteStory_canStillCreateProject() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val outline = StoryOutlineBuilder.build(session)
        assertFalse(outline.isStructurallyComplete)
        assertTrue(GuideConversion.canConvert(session))
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())
        assertNotNull(blueprint)
        assertEquals(1, blueprint!!.events.size)
    }

    @Test
    fun summaryNote_stillWorks() {
        val session = LaboratoryFixtures.paperSession()
        val blueprint = blueprint(session)
        assertTrue(
            blueprint.notes.isEmpty() ||
                blueprint.notes.any { it.title == GuideConversion.SUMMARY_NOTE_TITLE }
        )
        val withGoal = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val notes = blueprint(withGoal).notes
        assertTrue(notes.any { it.title == GuideConversion.SUMMARY_NOTE_TITLE })
        assertTrue(notes.any { it.text.contains("Objetivo:") })
    }

    @Test
    fun conversion_doesNotDuplicateHistoryEntries() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FACE_THE_TRUTH
            )
        )
        val blueprint = blueprint(session)
        assertEquals(session.history.size, blueprint.events.size)
        assertEquals(blueprint.events.size, blueprint.events.map { it.title }.distinct().size)
        assertEquals(1, blueprint.events.count { it.title == LaboratorySpine.historyPrompt(session.history.first()) })
    }

    @Test
    fun disorderedPlotStages_followOutlineNotStage() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.FACE_THE_TRUTH,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        val stages = session.history.map { PlotPointCatalog.find(it.plotPointId)!!.stage }
        assertEquals(PlotStage.EARLY, stages[0])
        assertEquals(PlotStage.TURN, stages[1])
        assertEquals(PlotStage.LANDING, stages[2])
        val outline = StoryOutlineBuilder.build(LaboratoryProjectConversion.prepare(session))
        val blueprint = blueprint(session)
        assertEquals(listOf(1, 2, 2), outline.acts.flatMap { act ->
            act.entries.map { actIndex(act.kind) }
        })
        assertEquals(
            listOf(1, 2, 2),
            blueprint.events.map { actOrder(blueprint, it) }
        )
        assertFalse(actOrder(blueprint, blueprint.events[2]) == 3)
        assertActsMatchOutline(outline, blueprint)
        assertEquals(
            session.history.map { LaboratorySpine.historyPrompt(it) },
            blueprint.events.map { it.title }
        )
    }

    @Test
    fun fullChain_historyOutlineAndProjectStayAligned() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND
            )
        )
        assertEquals(
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND
            ),
            session.history.map { it.plotPointId }
        )
        val prepared = LaboratoryProjectConversion.prepare(session)
        val outline = StoryOutlineBuilder.build(prepared)
        val blueprint = blueprint(session)
        assertEquals(4, blueprint.events.size)
        assertEquals(session.history.map { LaboratorySpine.historyPrompt(it) }, blueprint.events.map { it.title })
        assertActsMatchOutline(outline, blueprint)
        val protagonist = blueprint.characters.first { it.role == "Protagonista" }
        assertTrue(blueprint.events[0].characterIds.contains(protagonist.id))
        assertEquals(3, blueprint.relations.count { it.type == EventRelationType.CONSEQUENCE })
        assertTrue(blueprint.events.all { it.storyLineIds == listOf(blueprint.storyLines.single().id) })
        assertFalse(outline.isStructurallyComplete && blueprint.events.size != 4)
        assertEquals(session.history.size, blueprint.events.size)
    }

    private fun mysteryCrisis() = walk(
        LaboratoryFixtures.paperSession(),
        listOf(
            PlotPointCatalog.CLUE_WRONG_BELIEF,
            PlotPointCatalog.MENTOR_ALREADY_KNEW,
            PlotPointCatalog.ORG_USES_THE_BOND
        )
    )

    private fun accept(session: GuideSession, id: String): GuideSession =
        LaboratoryFixtures.accept(session, id)

    private fun walk(start: GuideSession, ids: List<String>): GuideSession =
        ids.fold(start) { session, id -> LaboratoryFixtures.accept(session, id) }

    private fun blueprint(session: GuideSession) =
        GuideConversion.buildBlueprint(session, ids(), clock())!!

    private fun actOrder(blueprint: GuideProjectBlueprint, event: Event): Int =
        blueprint.acts.first { it.id == event.actId }.order + 1

    private fun actIndex(kind: StoryActKind): Int = when (kind) {
        StoryActKind.ACT_I -> 1
        StoryActKind.ACT_II -> 2
        StoryActKind.ACT_III -> 3
    }

    private fun actKindOf(outline: StoryOutline, historyIndex: Int): StoryActKind =
        outline.acts.first { act -> act.entries.any { it.historyIndex == historyIndex } }.kind

    private fun assertActsMatchOutline(outline: StoryOutline, blueprint: GuideProjectBlueprint) {
        outline.acts.forEach { act ->
            act.entries.forEach { entry ->
                val event = blueprint.events[entry.historyIndex]
                assertEquals(actIndex(act.kind), actOrder(blueprint, event))
            }
        }
        assertEquals(
            outline.acts.flatMap { it.entries }.map { it.historyIndex }.sorted(),
            blueprint.events.indices.toList()
        )
    }

    private fun ids(): () -> String {
        var n = 0
        return { "id-${n++}" }
    }

    private fun clock(): () -> Long = { 1_700_000_000_000L }
}
