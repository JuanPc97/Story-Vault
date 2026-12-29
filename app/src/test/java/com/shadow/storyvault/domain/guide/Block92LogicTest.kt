package com.shadow.storyvault.domain.guide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block92LogicTest {

    @Test
    fun allBanksExist_withMinimumOptionsAndCategories() {
        GuideContent.requiredBankIds.forEach { bankId ->
            val options = GuideContent.bank(bankId)
            val min = GuideContent.minOptionsByBank.getValue(bankId)
            assertTrue("$bankId should exist", GuideContent.allBanks().containsKey(bankId))
            assertTrue("$bankId should have at least $min options, was ${options.size}", options.size >= min)
            assertTrue("$bankId options need categories", options.all { it.category.isNotBlank() })
            assertTrue("$bankId titles must be unique", options.map { it.title }.toSet().size == options.size)
            assertTrue("$bankId ids must be unique", options.map { it.id }.toSet().size == options.size)
            assertTrue("$bankId descriptions must add context", options.all { it.description.length > 20 })
        }
    }

    @Test
    fun ideaFields_areMultiAndSingleAsSpecified() {
        assertEquals(GuideFieldType.MULTI_SELECT, GuideContent.field(GuideIds.IDEA_TYPE)?.type)
        assertEquals(GuideFieldType.SINGLE_SELECT, GuideContent.field(GuideIds.IDEA_NUCLEUS)?.type)
        assertEquals(GuideFieldType.MULTI_SELECT, GuideContent.field(GuideIds.IDEA_THEMES)?.type)
        assertTrue(GuideContent.field(GuideIds.IDEA_TYPE)?.customAllowed == true)
        assertTrue(GuideContent.field(GuideIds.IDEA_THEMES)?.customAllowed == true)
        assertTrue(GuideContent.bank(GuideIds.BANK_STORY_TYPE).any { it.id == "adventure" })
        assertTrue(GuideContent.bank(GuideIds.BANK_THEME).any { it.id == "identity" })
    }

    @Test
    fun singleAndMulti_keepSelectionsAndAllowEmpty() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        assertEquals(setOf("hiddenTruth"), ScriptGuide.answerOf(session, GuideIds.IDEA_NUCLEUS).selectedIds)
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        assertTrue(ScriptGuide.answerOf(session, GuideIds.IDEA_NUCLEUS).selectedIds.isEmpty())

        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        assertEquals(setOf("adventure", "mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        assertEquals(setOf("mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
    }

    @Test
    fun customOption_savesTitleDescriptionAndAppearsInSummary() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.PROTAGONIST_ARCHETYPE, "La cartógrafa ciega")
        session = ScriptGuide.setCustomDescription(
            session,
            GuideIds.PROTAGONIST_ARCHETYPE,
            "Mapea ciudades que ya no existen."
        )
        val answer = ScriptGuide.answerOf(session, GuideIds.PROTAGONIST_ARCHETYPE)
        assertTrue(answer.usesCustom)
        assertEquals("La cartógrafa ciega", answer.customText)
        assertEquals("Mapea ciudades que ya no existen.", answer.customDescription)
        val label = ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARCHETYPE)
        assertTrue(label.contains("La cartógrafa ciega"))
        assertTrue(label.contains("Mapea ciudades que ya no existen."))
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        val summary = ScriptGuide.summary(session)
        assertTrue(summary.any { it.label == "Arquetipo" && it.value.contains("La cartógrafa ciega") })
    }

    @Test
    fun search_isCaseInsensitiveAndFoldsAccents() {
        val byTitle = GuideContent.search(GuideIds.BANK_ARCHETYPE, "MARGINADO")
        assertTrue(byTitle.any { it.id == "outcast" })
        val byAccent = GuideContent.search(GuideIds.BANK_ARCHETYPE, "ingenuo")
        assertTrue(byAccent.any { it.id == "naive" })
        val byTag = GuideContent.search(GuideIds.BANK_THEME, "pertenencia")
        assertTrue(byTag.any { it.id == "belonging" || it.id == "identity" })
        val empty = GuideContent.search(GuideIds.BANK_ARCHETYPE, "xyznoexiste")
        assertTrue(empty.isEmpty())
        assertTrue(GuideContent.matches(GuideContent.choice(GuideIds.BANK_THEME, "identity")!!, "IDENTIDAD"))
    }

    @Test
    fun selectionsSurviveNavigation_andSummaryKeepsUserContent() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        session = ScriptGuide.goTo(session, GuideStage.PROTAGONIST)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.goTo(session, GuideStage.PLOT)
        session = ScriptGuide.goBack(session)
        assertEquals(LaboratoryFlow.STEP_READY, session.currentStepId)
        assertEquals(GuideStage.IDEA, session.current)
        session = ScriptGuide.goTo(session, GuideStage.IDEA)
        assertEquals(setOf("adventure"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertEquals(setOf("identity"), ScriptGuide.answerOf(session, GuideIds.IDEA_THEMES).selectedIds)
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        val summary = ScriptGuide.summary(session)
        assertTrue(summary.any { it.label == "Tipo" && it.value.contains("Aventura") })
        assertTrue(summary.any { it.label == "Temas" && it.value.contains("Identidad") })
        assertTrue(summary.any { it.label == "Núcleo" && it.value.contains("lugar") })
        assertTrue(summary.any { it.value.contains("El marginado") })
    }

    @Test
    fun crossCuttingThemes_remindWithoutBlocking() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        assertTrue(ScriptGuide.themeReminder(session).titles.isEmpty())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "freedom")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.IDEA_THEMES, "Silencio heredado")
        val reminder = ScriptGuide.themeReminder(session)
        assertTrue(reminder.titles.contains("Identidad"))
        assertTrue(reminder.titles.contains("Libertad"))
        assertTrue(reminder.titles.contains("Silencio heredado"))
        assertTrue(reminder.label.startsWith("Temas elegidos:"))
        session = ScriptGuide.goTo(session, GuideStage.WORLD)
        session = ScriptGuide.selectSingle(session, GuideIds.WORLD_TYPE, "contemporary")
        assertEquals("Realista contemporáneo", ScriptGuide.resolvedChoiceLabel(session, GuideIds.WORLD_TYPE))
        assertTrue(ScriptGuide.themeReminder(session).titles.contains("Identidad"))
    }

    @Test
    fun plotBeats_canBeAddedFromBank_andKeepAct() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val before = session.plotBeats.count { it.slot == GuidePlotSlot.DEVELOPMENT }
        session = ScriptGuide.addDevelopmentFromChoice(session, "loyalty")
        assertEquals(before + 1, session.plotBeats.count { it.slot == GuidePlotSlot.DEVELOPMENT })
        val added = session.plotBeats.last { it.slot == GuidePlotSlot.DEVELOPMENT }
        assertEquals("Una lealtad dividida", added.title)
        assertEquals("development", added.slot.id)
        assertEquals("Desarrollo", added.slot.actName)
        assertTrue(added.summary.isNotBlank())

        session = ScriptGuide.selectSingle(session, GuideIds.PLOT_TURNING, "betrayalTurn")
        session = ScriptGuide.applyBeatSuggestion(
            session,
            GuidePlotSlot.TURNING_POINT,
            GuideIds.BANK_TURNING,
            "betrayalTurn"
        )
        val turning = session.plotBeats.first { it.slot == GuidePlotSlot.TURNING_POINT }
        assertEquals("Traición", turning.title)
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        val summary = ScriptGuide.summary(session)
        assertTrue(summary.any { it.stage == GuideStage.PLOT && it.value.contains("lealtad", ignoreCase = true) })
        assertTrue(summary.any { it.label == "Giro" && it.value.contains("Traición") })
    }

    @Test
    fun protagonistBanks_areSelectPlusText_andArcAllowsCustom() {
        val motivation = GuideContent.field(GuideIds.PROTAGONIST_MOTIVATION)
        val weakness = GuideContent.field(GuideIds.PROTAGONIST_WEAKNESS)
        val arc = GuideContent.field(GuideIds.PROTAGONIST_ARC)
        assertEquals(GuideFieldType.SELECT_PLUS_TEXT, motivation?.type)
        assertEquals(GuideFieldType.SELECT_PLUS_TEXT, weakness?.type)
        assertEquals(GuideFieldType.SELECT_PLUS_TEXT, arc?.type)
        assertEquals("Crear mi propio arco", arc?.customTitle)
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARC, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.PROTAGONIST_ARC, "Del rumor al testigo")
        assertEquals("Del rumor al testigo", ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARC))
    }

    @Test
    fun characterNeed_addsTemporaryDraft_withoutWipingEdits() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.CHARACTERS)
        session = ScriptGuide.addCharacterFromNeed(session, "mentor")
        assertTrue(session.characters.any { it.functionId == "mentor" && it.functionLabel == "Mentor" })
        val mentor = session.characters.first { it.functionId == "mentor" }
        session = ScriptGuide.updateCharacter(session, mentor.id) {
            it.copy(name = "Ira", personality = "seca", possibleArc = "aprende a pedirlo")
        }
        session = ScriptGuide.addCharacterFromNeed(session, "mentor")
        assertEquals(1, session.characters.count { it.functionId == "mentor" })
        val after = session.characters.first { it.functionId == "mentor" }
        assertEquals("Ira", after.name)
        assertEquals("seca", after.personality)
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        assertTrue(ScriptGuide.summary(session).any { it.value.contains("Ira") && it.value.contains("Arco") })
    }
}
