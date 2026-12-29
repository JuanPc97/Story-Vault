package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block30LaboratoryProjectConversionTest {

    @Test
    fun emptyHistory_createsValidProjectWithoutLaboratoryEvents() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(session.history.isEmpty())
        val blueprint = blueprint(session)
        assertNotNull(blueprint.project.id)
        assertEquals(3, blueprint.acts.size)
        assertEquals(GuideConversion.MAIN_STORY_LINE, blueprint.storyLines.single().name)
        assertEquals(StoryLineKind.MAIN, blueprint.storyLines.single().type)
        assertTrue(laboratoryEvents(blueprint).isEmpty())
        assertTrue(blueprint.characters.any { it.role == "Protagonista" })
    }

    @Test
    fun onePlotPoint_createsExactlyOneLaboratoryEvent() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val blueprint = blueprint(session)
        val lab = laboratoryEvents(blueprint)
        assertEquals(1, lab.size)
        assertEquals(clueTitle(), lab.single().title)
        assertEquals(0, lab.single().temporalOrder)
        assertTrue(lab.single().characterIds.isNotEmpty())
    }

    @Test
    fun multiplePlotPoints_preserveHistoryOrder() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.MENTOR_ALREADY_KNEW
            )
        )
        val titles = laboratoryEvents(blueprint(session)).map { it.title }
        assertEquals(
            listOf(clueTitle(), rivalTitle(), mentorTitle()),
            titles
        )
        assertEquals(listOf(0, 1, 2), laboratoryEvents(blueprint(session)).map { it.temporalOrder })
    }

    @Test
    fun undo_beforeConvert_dropsDiscardedDecision() {
        val abc = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FRIEND_UNEASY
            )
        )
        val undone = Laboratory.dropLast(abc)
        val titles = laboratoryEvents(blueprint(undone)).map { it.title }
        assertEquals(listOf(clueTitle(), rivalTitle()), titles)
        assertFalse(titles.contains(friendTitle()))
    }

    @Test
    fun undoThenOtherBranch_doesNotKeepDiscardedPoint() {
        val start = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val viaRival = LaboratoryFixtures.accept(start, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val viaConfront = LaboratoryFixtures.accept(viaRival, PlotPointCatalog.CONFRONT_RIVAL_OVER_SECRET)
        val undone = Laboratory.dropLast(Laboratory.dropLast(viaConfront))
        val faced = LaboratoryFixtures.accept(undone, PlotPointCatalog.FACE_THE_TRUTH)
        val titles = laboratoryEvents(blueprint(faced)).map { it.title }
        assertEquals(
            listOf(clueTitle(), faceTitle()),
            titles
        )
        assertFalse(titles.any { it.contains("Plante cara") })
        assertFalse(titles.any { it.contains("sabe más") })
    }

    @Test
    fun mysteryBranch_dilemma_doesNotCreateProtect() {
        val dilemma = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        val titles = laboratoryEvents(blueprint(dilemma)).map { it.title }
        assertTrue(titles.contains(dilemmaTitle()))
        assertFalse(titles.contains(protectTitle()))
        assertFalse(titles.contains(acceptCostTitle()))
    }

    @Test
    fun mysteryBranch_protect_doesNotCreateDilemmaAftermath() {
        val protectedBond = LaboratoryFixtures.accept(mysteryCrisis(), PlotPointCatalog.PROTECT_THE_BOND)
        val settled = LaboratoryFixtures.accept(protectedBond, PlotPointCatalog.ACCEPT_THE_COST)
        val titles = laboratoryEvents(blueprint(settled)).map { it.title }
        assertTrue(titles.contains(protectTitle()))
        assertTrue(titles.contains(acceptCostTitle()))
        assertFalse(titles.contains(dilemmaTitle()))
        assertFalse(titles.contains(aftermathTitle()))
    }

    @Test
    fun romanceBranches_convertOnlyChosenPath() {
        val close = LaboratoryFixtures.accept(
            LaboratoryFixtures.romanceSession(),
            PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED
        )
        val repaired = LaboratoryFixtures.accept(close, PlotPointCatalog.REPAIR_THE_BOND)
        val pulled = LaboratoryFixtures.accept(close, PlotPointCatalog.PULL_AWAY)
        val repairTitles = laboratoryEvents(blueprint(repaired)).map { it.title }
        val pullTitles = laboratoryEvents(blueprint(pulled)).map { it.title }
        assertTrue(repairTitles.any { it.contains("aliviar la tensión") })
        assertFalse(repairTitles.any { it.contains("Se aleja") })
        assertTrue(pullTitles.any { it.contains("Se aleja") })
        assertFalse(pullTitles.any { it.contains("aliviar la tensión") })
    }

    @Test
    fun conflictBranches_convertOnlyChosenPath() {
        val raised = LaboratoryFixtures.accept(
            LaboratoryFixtures.conflictSession(),
            PlotPointCatalog.RAISE_THE_STAKES
        )
        val victory = walk(
            raised,
            listOf(PlotPointCatalog.DEMAND_RECOGNITION, PlotPointCatalog.CLAIM_VICTORY)
        )
        val defeat = LaboratoryFixtures.accept(raised, PlotPointCatalog.CONCEDE_THE_CONTEST)
        val winTitles = laboratoryEvents(blueprint(victory)).map { it.title }
        val loseTitles = laboratoryEvents(blueprint(defeat)).map { it.title }
        assertTrue(winTitles.any { it.contains("Reclama el premio") })
        assertFalse(winTitles.any { it.contains("Cede la prueba") })
        assertTrue(loseTitles.any { it.contains("Cede la prueba") })
        assertFalse(loseTitles.any { it.contains("Reclama el premio") })
    }

    @Test
    fun custom_keepsUserText_withoutPlotPointEntity() {
        val afterClue = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val custom = Laboratory.accept(afterClue, GuideIds.CUSTOM, emptyMap(), "Habla con un extraño")
        val faced = LaboratoryFixtures.accept(custom, PlotPointCatalog.FACE_THE_TRUTH)
        val blueprint = blueprint(faced)
        val titles = laboratoryEvents(blueprint).map { it.title }
        assertEquals(3, titles.size)
        assertEquals(clueTitle(), titles[0])
        assertTrue(titles[1] == "Habla con un extraño" || blueprint.events[1].summary == "Habla con un extraño")
        assertEquals(faceTitle(), titles[2])
        assertTrue(laboratoryEvents(blueprint)[1].characterIds.isEmpty())
        assertTrue(blueprint.events.none { it.title == GuideIds.CUSTOM })
    }

    @Test
    fun characters_areReused_notDuplicated() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val blueprint = blueprint(session)
        val names = blueprint.characters.map { it.name }
        assertEquals(names.size, names.distinct().size)
        assertTrue(blueprint.characters.any { it.role == "Protagonista" })
        assertTrue(blueprint.characters.any { it.name == "Mentor" })
        assertTrue(blueprint.characters.any { it.name == "Mejor amigo" })
        assertTrue(blueprint.characters.any { it.name == "Rival" })
        val lab = laboratoryEvents(blueprint).single()
        val protagonist = blueprint.characters.first { it.role == "Protagonista" }
        assertTrue(lab.characterIds.contains(protagonist.id))
    }

    @Test
    fun relations_useExistingEventRelationAndCharacterRelationship() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE
            )
        )
        val blueprint = blueprint(session)
        val lab = laboratoryEvents(blueprint)
        assertEquals(1, blueprint.relations.count { it.type == EventRelationType.CONSEQUENCE })
        assertEquals(lab[0].id, blueprint.relations.single().sourceEventId)
        assertEquals(lab[1].id, blueprint.relations.single().targetEventId)
        assertTrue(blueprint.characterRelationships.any { it.type == "Rivalidad" })
        assertTrue(blueprint.characterRelationships.any { it.type == "Cuidado" })
        val projectIds = blueprint.characters.map { it.id }.toSet()
        blueprint.characterRelationships.forEach { rel ->
            assertTrue(rel.characterAId in projectIds)
            assertTrue(rel.characterBId in projectIds)
        }
    }

    @Test
    fun actsAndStoryLines_followExistingModel() {
        val session = walk(
            LaboratoryFixtures.paperSession(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.RIVAL_KNOWS_MORE,
                PlotPointCatalog.FACE_THE_TRUTH
            )
        )
        val blueprint = blueprint(session)
        val lab = laboratoryEvents(blueprint)
        val main = blueprint.storyLines.single().id
        assertTrue(lab.all { it.storyLineIds == listOf(main) })
        assertEquals(blueprint.acts[0].id, lab[0].actId)
        assertEquals(blueprint.acts[1].id, lab[1].actId)
        assertEquals(blueprint.acts[1].id, lab[2].actId)
    }

    @Test
    fun convertGate_rejectsSecondAttemptWhileBusy() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(GuideConversion.canConvert(session))
        assertTrue(GuideConvertGate.accept(converting = false, canConvert = true))
        assertFalse(GuideConvertGate.accept(converting = true, canConvert = true))
        assertFalse(GuideConvertGate.accept(converting = false, canConvert = false))
        val nextId = ids()
        val first = GuideConversion.buildBlueprint(session, nextId, clock())!!
        val second = GuideConversion.buildBlueprint(session, nextId, clock())!!
        assertTrue(first.project.id != second.project.id)
        assertFalse(GuideConvertGate.accept(true, GuideConversion.canConvert(session)))
    }

    @Test
    fun fullMysteryChain_convertsChosenEventsOnly() {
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
        val blueprint = blueprint(session)
        val titles = laboratoryEvents(blueprint).map { it.title }
        assertEquals(6, titles.size)
        assertEquals(
            listOf(
                clueTitle(),
                rivalTitle(),
                mentorTitle(),
                orgTitle(),
                dilemmaTitle(),
                aftermathTitle()
            ),
            titles
        )
        assertFalse(titles.contains(protectTitle()))
        val protagonist = blueprint.characters.first { it.role == "Protagonista" }
        val mentor = blueprint.characters.first { it.name == "Mentor" }
        val friend = blueprint.characters.first { it.name == "Mejor amigo" }
        val rival = blueprint.characters.first { it.name == "Rival" }
        assertTrue(laboratoryEvents(blueprint)[0].characterIds.contains(protagonist.id))
        assertTrue(laboratoryEvents(blueprint)[1].characterIds.contains(rival.id))
        assertTrue(laboratoryEvents(blueprint)[2].characterIds.contains(mentor.id))
        assertTrue(laboratoryEvents(blueprint)[4].characterIds.contains(friend.id))
        assertEquals(5, blueprint.relations.count { it.type == EventRelationType.CONSEQUENCE })
        assertTrue(blueprint.notes.any { it.text.contains("Objetivo:") && it.text.contains("cumplido") })
    }

    @Test
    fun fullHybrid_keepsCharactersAndEvents() {
        val start = LaboratoryFixtures.mysteryAdventureRomance()
        val session = walk(
            start,
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.FACE_THE_TRUTH,
                PlotPointCatalog.ROMANCE_CLOSENESS_IS_TESTED,
                PlotPointCatalog.THE_SECRET_BETWEEN_YOU,
                PlotPointCatalog.FIRST_BARRIER
            )
        )
        val blueprint = blueprint(session)
        val titles = laboratoryEvents(blueprint).map { it.title }
        assertEquals(5, titles.size)
        assertTrue(blueprint.characters.any { it.role == "Protagonista" })
        assertTrue(blueprint.characters.any { it.name == "Mentor" })
        assertTrue(blueprint.characters.any { it.name == "Rival" })
        assertTrue(blueprint.characters.any { it.name == "Interés romántico" })
        val love = blueprint.characters.first { it.name == "Interés romántico" }
        assertTrue(laboratoryEvents(blueprint)[2].characterIds.contains(love.id))
        assertTrue(laboratoryEvents(blueprint)[3].characterIds.contains(love.id))
        assertEquals(titles.size, titles.distinct().size)
        assertTrue(blueprint.characterRelationships.any { it.type == "Cuidado" || it.type == "Tensión" })
    }

    @Test
    fun guideBeatsRemain_andHistoryAppendsAfterThem() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Puerto")
        session = ScriptGuide.goTo(session, GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "El desembarco", summary = "Llegan de noche")
        }
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "bestFriend")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val blueprint = blueprint(session)
        assertEquals("El desembarco", blueprint.events.first().title)
        assertEquals(clueTitle(), blueprint.events.last().title)
        assertEquals(2, blueprint.events.size)
        assertEquals(0, blueprint.events.first().temporalOrder)
        assertEquals(1, blueprint.events.last().temporalOrder)
    }

    private fun mysteryCrisis() = walk(
        LaboratoryFixtures.paperSession(),
        listOf(
            PlotPointCatalog.CLUE_WRONG_BELIEF,
            PlotPointCatalog.MENTOR_ALREADY_KNEW,
            PlotPointCatalog.ORG_USES_THE_BOND
        )
    )

    private fun walk(start: GuideSession, ids: List<String>): GuideSession =
        ids.fold(start) { session, id -> LaboratoryFixtures.accept(session, id) }

    private fun blueprint(session: GuideSession) =
        GuideConversion.buildBlueprint(session, ids(), clock())!!

    private fun laboratoryEvents(blueprint: GuideProjectBlueprint) = blueprint.events

    private fun clueTitle() = PlotPointCatalog.find(PlotPointCatalog.CLUE_WRONG_BELIEF)!!.prompt
    private fun rivalTitle() = PlotPointCatalog.find(PlotPointCatalog.RIVAL_KNOWS_MORE)!!.prompt
    private fun mentorTitle() = PlotPointCatalog.find(PlotPointCatalog.MENTOR_ALREADY_KNEW)!!.prompt
    private fun friendTitle() = PlotPointCatalog.find(PlotPointCatalog.FRIEND_UNEASY)!!.prompt
    private fun faceTitle() = PlotPointCatalog.find(PlotPointCatalog.FACE_THE_TRUTH)!!.prompt
    private fun orgTitle() = PlotPointCatalog.find(PlotPointCatalog.ORG_USES_THE_BOND)!!.prompt
    private fun dilemmaTitle() = PlotPointCatalog.find(PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)!!.prompt
    private fun protectTitle() = PlotPointCatalog.find(PlotPointCatalog.PROTECT_THE_BOND)!!.prompt
    private fun aftermathTitle() = PlotPointCatalog.find(PlotPointCatalog.AFTERMATH_OWN_CHOICE)!!.prompt
    private fun acceptCostTitle() = PlotPointCatalog.find(PlotPointCatalog.ACCEPT_THE_COST)!!.prompt

    private fun ids(): () -> String {
        var n = 0
        return { "id-${n++}" }
    }

    private fun clock(): () -> Long = { 1_700_000_000_000L }
}
