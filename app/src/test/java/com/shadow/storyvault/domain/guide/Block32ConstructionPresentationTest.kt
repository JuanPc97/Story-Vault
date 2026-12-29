package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.narrative.RecommendBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block32ConstructionPresentationTest {

    @Test
    fun paperSession_showsSeveralPrimaryOptions_withoutDuplicates() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val offers = Laboratory.offeredPlotPoints(session)
        assertTrue(offers.size > 1)
        val decision = LaboratoryExperience.constructionDecision(session)
        assertTrue(decision.primary.size in 3..LaboratoryExperience.PRIMARY_LIMIT || offers.size < 3)
        assertTrue(decision.primary.size <= LaboratoryExperience.PRIMARY_LIMIT)
        assertTrue(decision.primary.size <= offers.size)
        assertEquals(decision.primary.map { it.id }.distinct(), decision.primary.map { it.id })
        assertEquals(decision.allOptions.map { it.id }.distinct(), decision.allOptions.map { it.id })
        assertTrue(decision.allOptions.size >= decision.primary.size)
    }

    @Test
    fun verMas_expandsWithoutChangingOfferOrder() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val offers = Laboratory.offeredPlotPoints(session)
        val decision = LaboratoryExperience.constructionDecision(session)
        val primary = decision.visible(ConstructionReveal.PRIMARY)
        val more = decision.visible(ConstructionReveal.MORE)
        val all = decision.visible(ConstructionReveal.ALL)
        assertTrue(more.map { it.id }.containsAll(primary.map { it.id }))
        assertTrue(all.map { it.id }.containsAll(more.map { it.id }))
        assertEquals(offers.map { it.point.id }.toSet(), all.map { it.id }.toSet())
        val offerOrder = offers.map { it.point.id }
        assertEquals(offerOrder.filter { it in primary.map { option -> option.id } }, primary.map { it.id })
        if (offers.size > LaboratoryExperience.PRIMARY_LIMIT) {
            assertTrue(decision.hiddenCount(ConstructionReveal.PRIMARY) > 0)
            assertTrue(all.size > primary.size)
        }
    }

    @Test
    fun primaryOptions_preferCurrentNeed_thenFillFromValidOffers() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val kind = LaboratoryExperience.leadingOpportunity(session)
        val decision = LaboratoryExperience.constructionDecision(session, kind)
        val offers = Laboratory.offeredPlotPoints(session)
        if (kind != null) {
            val matching = offers.filter {
                kind in it.point.opportunityKinds || it.opportunityAffinity > 0
            }
            if (matching.isNotEmpty()) {
                assertEquals(matching.first().point.id, decision.primary.first().id)
            }
            if (matching.size == 1 && offers.size > 1) {
                assertTrue(decision.primary.size >= 2)
            }
        }
        assertTrue(decision.primary.size <= 5)
        assertFalse(decision.primary.map { it.id }.toSet().size < decision.primary.size)
    }

    @Test
    fun titles_comeFromExistingPrompts() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val decision = LaboratoryExperience.constructionDecision(session)
        decision.allOptions.forEach { option ->
            assertEquals(option.offer.point.prompt, option.explanation)
            assertTrue(option.title.isNotBlank())
            assertTrue(option.offer.point.prompt.contains(option.title.take(12)) || option.title.length <= 48)
        }
        val long = "El protagonista encuentra una pista que apunta hacia aquello que está intentando descubrir."
        val title = LaboratoryExperience.eventTitle(long)
        assertTrue(title.length < long.length)
        assertTrue(long.startsWith(title) || long.contains(title))
    }

    @Test
    fun selectingOneOption_isAnAlternative_notACombination() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val decision = LaboratoryExperience.constructionDecision(session)
        val first = decision.primary.first()
        val second = decision.primary.getOrNull(1) ?: decision.allOptions.getOrNull(1)
        val accepted = Laboratory.accept(session, first.id, first.offer.bind.assignment)
        assertEquals(1, accepted.history.size)
        assertEquals(first.id, accepted.history.single().plotPointId)
        if (second != null) {
            assertFalse(accepted.history.any { it.plotPointId == second.id })
        }
    }

    @Test
    fun custom_stillUsesGuideIdsAndDoesNotRankAsOffer() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val before = LaboratoryExperience.constructionDecision(session).allOptions.map { it.id }
        assertFalse(before.contains(GuideIds.CUSTOM))
        val custom = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "El protagonista abre una carta")
        assertEquals(GuideIds.CUSTOM, custom.history.single().plotPointId)
        assertEquals("El protagonista abre una carta", custom.history.single().customPrompt)
        assertEquals(session.history.size + 1, custom.history.size)
    }

    @Test
    fun missingSeat_isSupport_notANarrativeOption() {
        val session = LaboratoryFixtures.accept(
            ScriptGuide.toggleMulti(
                LaboratoryFixtures.paperSession(),
                GuideIds.CHARACTERS_NEEDED,
                "rivalNeed"
            ),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val decision = LaboratoryExperience.constructionDecision(session)
        val seatIds = decision.seats.mapNotNull { it.suggestion.seat?.name }
        assertTrue(decision.allOptions.none { it.id in seatIds })
        decision.seats.forEach { support ->
            assertTrue(support.title.startsWith("Puede ayudarte"))
            assertFalse(support.title.contains("MISSING"))
            assertFalse(support.body.contains("seat", ignoreCase = true))
        }
        val historySize = session.history.size
        val withCharacter = LaboratoryExperience.applySeatCharacter(
            session,
            "confidant",
            relation = "Admiración",
            want = "Protegerlo"
        )
        assertEquals(historySize, withCharacter.history.size)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, withCharacter.currentStepId)
        assertEquals(session.history, withCharacter.history)
        assertTrue(withCharacter.characters.any { it.functionId == "confidant" })
    }

    @Test
    fun emptyConstruction_hasNoInventedOffers() {
        val session = ScriptGuide.goToStep(
            ScriptGuide.begin(ScriptGuide.start()),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val decision = LaboratoryExperience.constructionDecision(session)
        assertTrue(decision.allOptions.isEmpty())
        assertTrue(decision.primary.isEmpty())
        assertEquals(0, decision.hiddenCount(ConstructionReveal.PRIMARY))
        assertTrue(Laboratory.offeredPlotPoints(session).isEmpty())
    }

    @Test
    fun undo_restoresPreviousOptions() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val before = LaboratoryExperience.constructionDecision(session)
        val accepted = Laboratory.accept(
            session,
            before.primary.first().id,
            before.primary.first().offer.bind.assignment
        )
        assertEquals(1, accepted.history.size)
        val undone = Laboratory.dropLast(accepted)
        val restored = LaboratoryExperience.constructionDecision(undone)
        assertEquals(before.allOptions.map { it.id }, restored.allOptions.map { it.id })
        assertTrue(undone.history.isEmpty())
    }

    @Test
    fun bands_arePresentationOnly_andRestStaysBehindVerMas() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val decision = LaboratoryExperience.constructionDecision(session)
        val moreIds = decision.more.map { it.id }.toSet()
        val restIds = decision.rest.map { it.id }.toSet()
        assertTrue(moreIds.intersect(restIds).isEmpty())
        assertTrue(decision.primary.map { it.id }.toSet().intersect(moreIds).isEmpty())
        val restOptions = decision.rest
        if (restOptions.isNotEmpty()) {
            val shownPrimary = decision.visible(ConstructionReveal.PRIMARY).map { it.id }
            assertTrue(restOptions.none { it.id in shownPrimary })
            val all = decision.visible(ConstructionReveal.ALL).map { it.id }
            assertTrue(all.containsAll(restOptions.map { it.id }))
        }
        decision.allOptions.forEach { option ->
            val band = option.offer.ranked?.band
            assertTrue(band == null || band == RecommendBand.PRIORITY || band == RecommendBand.SECONDARY || band == RecommendBand.REST)
        }
    }
}
