package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideFieldType
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block14LogicTest {

    @Test
    fun emptyGuide_doesNotShowArtificialRecommendations() {
        val session = ScriptGuide.start()
        val context = NarrativeContext.from(session)
        val types = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val field = GuideContent.field(GuideIds.IDEA_TYPE)
        assertNotNull(field)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE, field)
        val sections = GuideChoicePresentation.sections(ranked, context)
        assertFalse(sections.showRecommendations)
        assertEquals(types.size, ranked.size)
        assertEquals(types.map { it.id }, ranked.map { it.choice.id })
    }

    @Test
    fun mysteryContext_presentsPriorityAboveRest_withoutDuplicates() {
        val context = mysteryTruthInvestigationContext()
        val field = GuideContent.field(GuideIds.CLIMAX_MOMENT)
        val climax = GuideContent.bank(GuideIds.BANK_CLIMAX)
        val ranked = NarrativeCompatibility.rank(context, climax, GuideIds.BANK_CLIMAX, field)
        val sections = GuideChoicePresentation.sections(ranked, context)

        assertTrue(sections.showRecommendations)
        assertTrue(sections.contains("mysteryCli"))
        assertTrue(sections.contains("reveal"))
        assertTrue(sections.contains("competitionCli"))
        assertTrue(sections.priority.any { it.choice.id == "mysteryCli" || it.choice.id == "reveal" })
        assertTrue(sections.rest.any { it.choice.id == "competitionCli" } ||
            sections.secondary.any { it.choice.id == "competitionCli" })
        assertEquals(
            climax.size,
            sections.priority.size + sections.secondary.size + sections.rest.size
        )
        val ids = (sections.priority + sections.secondary + sections.rest).map { it.choice.id }
        assertEquals(ids.size, ids.distinct().size)
        val mystery = ranked.first { it.choice.id == "mysteryCli" }
        val sportsLike = ranked.first { it.choice.id == "competitionCli" }
        assertTrue(mystery.score > sportsLike.score)
        assertTrue(ranked.indexOf(mystery) < ranked.indexOf(sportsLike))
    }

    @Test
    fun restOptions_remainAvailableInShowAllBand() {
        val context = mysteryTruthInvestigationContext()
        val needed = GuideContent.bank(GuideIds.BANK_NEEDED)
        val field = GuideContent.field(GuideIds.CHARACTERS_NEEDED)
        val ranked = NarrativeCompatibility.rank(context, needed, GuideIds.BANK_NEEDED, field)
        val sections = GuideChoicePresentation.sections(ranked, context)
        assertTrue(sections.contains("comic"))
        assertTrue(ranked.any { it.choice.id == "comic" })
        val comic = ranked.first { it.choice.id == "comic" }
        assertTrue(
            comic.band == RecommendBand.REST ||
                comic.band == RecommendBand.SECONDARY
        )
    }

    @Test
    fun contrastOption_canAppearInNormalBands() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "naive")
        val context = NarrativeContext.from(session)
        val triggers = GuideContent.bank(GuideIds.BANK_TRIGGER)
        val field = GuideContent.field(GuideIds.PLOT_TRIGGER)
        val ranked = NarrativeCompatibility.rank(context, triggers, GuideIds.BANK_TRIGGER, field)
        val death = ranked.first { it.choice.id == "death" }
        assertTrue(death.score > 0)
        assertTrue(death.band == RecommendBand.PRIORITY || death.band == RecommendBand.SECONDARY)
        val line = GuideChoicePresentation.reasonLine(death.reasons)
        assertEquals("Contrasta con una elección anterior.", line)
    }

    @Test
    fun search_findsRestOptionRegardlessOfBand() {
        val context = mysteryTruthInvestigationContext()
        val types = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE)
        val sports = ranked.first { it.choice.id == "sports" }
        assertEquals(RecommendBand.REST, sports.band)
        val hits = types.filter { GuideContent.matches(it, "deport") }
        assertTrue(hits.any { it.id == "sports" })
        assertTrue(hits.any { it.id == sports.choice.id })
    }

    @Test
    fun multiselect_keepsSelectedVisibleWhenPinned() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "sports")
        val answer = ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE)
        assertEquals(GuideFieldType.MULTI_SELECT, GuideContent.field(GuideIds.IDEA_TYPE)?.type)
        assertTrue("mystery" in answer.selectedIds)
        assertTrue("sports" in answer.selectedIds)

        val context = NarrativeContext.from(session)
        val types = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE)
        val pinned = GuideChoicePresentation.selectedRows(ranked, answer.selectedIds)
        assertEquals(setOf("mystery", "sports"), pinned.map { it.choice.id }.toSet())
        val leftover = GuideChoicePresentation.minusSelected(
            GuideChoicePresentation.sections(ranked, context).rest,
            answer.selectedIds.toSet()
        )
        assertTrue(leftover.none { it.choice.id == "sports" })
    }

    @Test
    fun mysteryPlusSports_keepsFullStoryTypeCatalogVisible() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "sports")
        val types = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val field = GuideContent.field(GuideIds.IDEA_TYPE)
        val context = NarrativeContext.from(session)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE, field)
        val sections = GuideChoicePresentation.sections(ranked, context)
        val selected = ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds
        val visible = GuideChoicePresentation.visibleCatalogIds(ranked, sections, selected)

        assertTrue(sections.showRecommendations)
        assertEquals(types.size, ranked.size)
        assertEquals(types.map { it.id }.toSet(), visible)
        assertTrue("mystery" in visible)
        assertTrue("sports" in visible)
        assertTrue("police" in visible)
        assertTrue("crime" in visible)
        assertTrue("comedy" in visible)
        assertTrue("adventure" in visible)
        val unselected = visible - selected
        assertEquals(types.size - selected.size, unselected.size)
    }

    @Test
    fun comedyPlusSports_stillShowsFullCatalog() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "comedy")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "sports")
        val types = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val field = GuideContent.field(GuideIds.IDEA_TYPE)
        val context = NarrativeContext.from(session)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE, field)
        val sections = GuideChoicePresentation.sections(ranked, context)
        val selected = ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds
        val visible = GuideChoicePresentation.visibleCatalogIds(ranked, sections, selected)

        assertEquals(types.size, ranked.size)
        assertEquals(types.map { it.id }.toSet(), visible)
        assertTrue("comedy" in visible)
        assertTrue("sports" in visible)
        assertTrue("mystery" in visible)
        assertEquals(
            types.size,
            sections.priority.size + sections.secondary.size + sections.rest.size
        )
    }

    @Test
    fun plotBlockChips_areSuggestions_notThePlotCatalog() {
        val field = GuideContent.field(GuideIds.PLOT_TRIGGER)
        val triggers = GuideContent.bank(GuideIds.BANK_TRIGGER)
        val blocks = GuideContent.bank(GuideIds.BANK_BLOCK)
        val context = mysteryTruthInvestigationContext()
        val rankedTriggers = NarrativeCompatibility.rank(context, triggers, GuideIds.BANK_TRIGGER, field)
        val rankedBlocks = NarrativeCompatibility.rank(context, blocks, GuideIds.BANK_BLOCK)
        val blockSections = GuideChoicePresentation.sections(rankedBlocks, context)
        val chips = if (blockSections.showRecommendations) {
            (blockSections.priority + blockSections.secondary).map { it.choice.id }.distinct().take(6)
        } else {
            blocks.take(6).map { it.id }
        }
        assertEquals(triggers.size, rankedTriggers.size)
        assertTrue(blocks.size > chips.size || blocks.size <= 6)
        assertTrue(chips.size <= 6)
        assertTrue(chips.size < rankedTriggers.size || rankedTriggers.size <= 6)
    }

    private fun mysteryTruthInvestigationContext(): NarrativeContext {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "truthTheme")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        return NarrativeContext.from(session)
    }
}
