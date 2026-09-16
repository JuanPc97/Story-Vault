package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block13LogicTest {

    private val golden = listOf(
        GuideIds.BANK_STORY_TYPE to "mystery",
        GuideIds.BANK_STORY_TYPE to "crime",
        GuideIds.BANK_STORY_TYPE to "police",
        GuideIds.BANK_STORY_TYPE to "sports",
        GuideIds.BANK_STORY_TYPE to "comedy",
        GuideIds.BANK_NUCLEUS to "hiddenTruth",
        GuideIds.BANK_THEME to "truthTheme",
        GuideIds.BANK_THEME to "identity",
        GuideIds.BANK_ARCHETYPE to "investigator",
        GuideIds.BANK_ARCHETYPE to "naive",
        GuideIds.BANK_GOAL to "truth",
        GuideIds.BANK_INNER to "identity",
        GuideIds.BANK_ELEMENTS to "secret",
        GuideIds.BANK_BLOCK to "secret",
        GuideIds.BANK_BLOCK to "rivalBlock",
        GuideIds.BANK_STAKES to "truthStake",
        GuideIds.BANK_ANTAGONIST to "rival",
        GuideIds.BANK_NEEDED to "comic",
        GuideIds.BANK_NEEDED to "friendlyRival",
        GuideIds.BANK_NEEDED to "rivalNeed",
        GuideIds.BANK_NEEDED to "mysterious",
        GuideIds.BANK_NEEDED to "secretKeeper",
        GuideIds.BANK_TRIGGER to "discovery",
        GuideIds.BANK_TRIGGER to "death",
        GuideIds.BANK_TRIGGER to "witness",
        GuideIds.BANK_INCIDENT to "secretOpens",
        GuideIds.BANK_TURNING to "revelation",
        GuideIds.BANK_TURNING to "discoveryTurn",
        GuideIds.BANK_CRISIS to "unbearableTruth",
        GuideIds.BANK_CLIMAX to "reveal",
        GuideIds.BANK_CLIMAX to "mysteryCli",
        GuideIds.BANK_CLIMAX to "competitionCli"
    )

    @Test
    fun goldenDataset_idsExistInGuideBanks() {
        golden.forEach { (bankId, choiceId) ->
            assertNotNull("$bankId/$choiceId no existe", NarrativeBank.choice(bankId, choiceId))
        }
        val mystery = must(GuideIds.BANK_STORY_TYPE, "mystery")
        assertTrue(mystery.relatedIds.contains("truth"))
        assertTrue(mystery.signals.contains(NarrativeSignal.INVESTIGATION))
        assertTrue(mystery.links.any { it.target == ChoiceRef(GuideIds.BANK_CLIMAX, "mysteryCli") })
        assertTrue(must(GuideIds.BANK_NEEDED, "comic").signals.isEmpty())
        assertEquals(listOf(NarrativeSignal.RIVALRY), must(GuideIds.BANK_STORY_TYPE, "sports").signals)
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "comedy").signals.isEmpty())
        assertEquals(listOf(NarrativeSeat.RIVAL), must(GuideIds.BANK_NEEDED, "rivalNeed").seats)
    }

    @Test
    fun mysteryTruthInvestigation_ranksAboveSportsAndComic_withoutRemovingAny() {
        val context = mysteryTruthInvestigationContext()
        val related = listOf(
            GuideIds.BANK_CLIMAX to "reveal",
            GuideIds.BANK_CLIMAX to "mysteryCli",
            GuideIds.BANK_NUCLEUS to "hiddenTruth",
            GuideIds.BANK_INCIDENT to "secretOpens",
            GuideIds.BANK_TURNING to "revelation",
            GuideIds.BANK_NEEDED to "mysterious",
            GuideIds.BANK_NEEDED to "secretKeeper"
        )
        val irrelevant = listOf(
            GuideIds.BANK_STORY_TYPE to "sports",
            GuideIds.BANK_NEEDED to "comic",
            GuideIds.BANK_CLIMAX to "competitionCli"
        )
        val input = related + irrelevant
        val ranked = NarrativeCompatibility.rank(context, candidates(*input.toTypedArray()))

        assertEquals(input.size, ranked.size)
        assertEquals(input.map { it.second }.toSet(), ranked.map { it.choice.id }.toSet())
        assertTrue(ranked.none { it.score < 0 } || ranked.any { it.score > 0 })

        val relatedMin = related.minOf { id -> ranked.scoreOf(id.first, id.second) }
        val irrelevantMax = irrelevant.maxOf { id -> ranked.scoreOf(id.first, id.second) }
        assertTrue(
            "relacionadas ($relatedMin) deben quedar por encima de deportivo/cómico ($irrelevantMax)",
            relatedMin > irrelevantMax
        )
        related.forEach { (bankId, choiceId) ->
            val row = ranked.byRef(bankId, choiceId)
            val sports = ranked.byRef(GuideIds.BANK_STORY_TYPE, "sports")
            val comic = ranked.byRef(GuideIds.BANK_NEEDED, "comic")
            assertTrue("$choiceId debe preceder a sports", ranked.indexOf(row) < ranked.indexOf(sports))
            assertTrue("$choiceId debe preceder a comic", ranked.indexOf(row) < ranked.indexOf(comic))
        }
        assertTrue(ranked.any { it.band == RecommendBand.PRIORITY })
        assertEquals(RecommendBand.REST, ranked.byRef(GuideIds.BANK_STORY_TYPE, "sports").band)
        assertEquals(RecommendBand.REST, ranked.byRef(GuideIds.BANK_NEEDED, "comic").band)
    }

    @Test
    fun contrastLink_isPositive_notIncompatibility() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "naive")
        val context = NarrativeContext.from(session)
        assertEquals(1, context.pickCount)

        val ranked = NarrativeCompatibility.rank(
            context,
            candidates(
                GuideIds.BANK_TRIGGER to "death",
                GuideIds.BANK_STORY_TYPE to "sports",
                GuideIds.BANK_CRISIS to "unbearableTruth"
            )
        )
        val death = ranked.byRef(GuideIds.BANK_TRIGGER, "death")
        val sports = ranked.byRef(GuideIds.BANK_STORY_TYPE, "sports")
        assertTrue(death.score > 0)
        assertTrue(death.score > sports.score)
        assertTrue(death.reasons.any { it.kind == ScoreReasonKind.LINK && it.fit == FitKind.CONTRAST })
        assertTrue(ranked.all { it.score >= 0 })
        assertEquals(3, ranked.size)
    }

    @Test
    fun saturation_lowersAnotherRival_butKeepsIt() {
        var withRival = ScriptGuide.begin(ScriptGuide.start())
        withRival = ScriptGuide.toggleMulti(withRival, GuideIds.IDEA_TYPE, "mystery")
        withRival = ScriptGuide.selectSingle(withRival, GuideIds.CONFLICT_ANTAGONIST_MODEL, "rival")
        val saturated = NarrativeContext.from(withRival)
        assertTrue(NarrativeSeat.RIVAL in saturated.occupiedSeats)
        assertTrue(saturated.pickCount >= 2)

        var withoutRival = ScriptGuide.begin(ScriptGuide.start())
        withoutRival = ScriptGuide.toggleMulti(withoutRival, GuideIds.IDEA_TYPE, "mystery")
        val baseline = NarrativeContext.from(withoutRival)

        val pool = candidates(
            GuideIds.BANK_NEEDED to "rivalNeed",
            GuideIds.BANK_NEEDED to "friendlyRival",
            GuideIds.BANK_NEEDED to "mysterious"
        )
        val satRank = NarrativeCompatibility.rank(saturated, pool)
        val baseRank = NarrativeCompatibility.rank(baseline, pool)

        assertEquals(3, satRank.size)
        assertNotNull(satRank.byRef(GuideIds.BANK_NEEDED, "rivalNeed"))
        assertTrue(satRank.byRef(GuideIds.BANK_NEEDED, "rivalNeed").score <
            baseRank.byRef(GuideIds.BANK_NEEDED, "rivalNeed").score)
        assertTrue(satRank.byRef(GuideIds.BANK_NEEDED, "rivalNeed").score <
            satRank.byRef(GuideIds.BANK_NEEDED, "mysterious").score)
        assertTrue(satRank.byRef(GuideIds.BANK_NEEDED, "rivalNeed").reasons.any { it.kind == ScoreReasonKind.SATURATION })
    }

    @Test
    fun littleContext_keepsEveryOption_andNeverAllNegative() {
        val empty = NarrativeContext.from(ScriptGuide.start())
        assertEquals(0, empty.pickCount)
        val storyTypes = NarrativeBank.bank(GuideIds.BANK_STORY_TYPE)
        val emptyRank = NarrativeCompatibility.rank(empty, storyTypes, GuideIds.BANK_STORY_TYPE)
        assertEquals(storyTypes.size, emptyRank.size)
        assertEquals(storyTypes.map { it.id }, emptyRank.map { it.choice.id })
        assertTrue(emptyRank.none { it.score < 0 })
        assertTrue(emptyRank.all { it.band == RecommendBand.REST })

        var onePick = ScriptGuide.begin(ScriptGuide.start())
        onePick = ScriptGuide.toggleMulti(onePick, GuideIds.IDEA_TYPE, "mystery")
        val thin = NarrativeContext.from(onePick)
        assertEquals(1, thin.pickCount)
        val oneRank = NarrativeCompatibility.rank(thin, storyTypes, GuideIds.BANK_STORY_TYPE)
        assertEquals(storyTypes.size, oneRank.size)
        assertEquals(storyTypes.map { it.id }.toSet(), oneRank.map { it.choice.id }.toSet())
        assertTrue(oneRank.none { it.score < 0 })
        assertTrue(oneRank.any { it.score >= 0 })
    }

    @Test
    fun choiceRefs_useBankIdPlusChoiceId() {
        val themeIdentity = ChoiceRef(GuideIds.BANK_THEME, "identity")
        val innerIdentity = ChoiceRef(GuideIds.BANK_INNER, "identity")
        assertEquals("identity", themeIdentity.choiceId)
        assertEquals("identity", innerIdentity.choiceId)
        assertNotEquals(themeIdentity, innerIdentity)
        assertNotEquals(
            ChoiceRef(GuideIds.BANK_ELEMENTS, "secret"),
            ChoiceRef(GuideIds.BANK_BLOCK, "secret")
        )

        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        val context = NarrativeContext.from(session)
        assertTrue(context.usedRefs.contains(themeIdentity))
        assertFalse(context.usedRefs.contains(innerIdentity))
        assertFalse(context.usedRefs.any { it.choiceId == "identity" && it.bankId == GuideIds.BANK_INNER })
        assertTrue(context.usedRefs.all { it.bankId.isNotBlank() && it.choiceId.isNotBlank() })
    }

    @Test
    fun custom_isRecordedWithoutAnalysis() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.IDEA_NUCLEUS, "Una idea rara")
        session = ScriptGuide.setCustomDescription(session, GuideIds.IDEA_NUCLEUS, "Nota corta")
        val context = NarrativeContext.from(session)
        assertEquals(1, context.customFields.size)
        assertEquals(GuideIds.IDEA_NUCLEUS, context.customFields.single().fieldId)
        assertEquals("Una idea rara", context.customFields.single().title)
        assertTrue(context.selections.none { it.ref.choiceId == GuideIds.CUSTOM })
        assertTrue(context.signalWeights.isEmpty())
        assertEquals(1, context.pickCount)
    }

    @Test
    fun rank_neverDropsInput_evenWhenAlreadyUsed() {
        val context = mysteryTruthInvestigationContext()
        val types = NarrativeBank.bank(GuideIds.BANK_STORY_TYPE)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE)
        assertEquals(types.size, ranked.size)
        assertTrue(ranked.any { it.ref == ChoiceRef(GuideIds.BANK_STORY_TYPE, "mystery") })
        assertTrue(ranked.any { it.choice.id == "sports" })
        assertTrue(ranked.any { it.choice.id == "comedy" })
    }

    private fun mysteryTruthInvestigationContext(): NarrativeContext {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "truthTheme")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        return NarrativeContext.from(session)
    }

    private fun must(bankId: String, choiceId: String) =
        NarrativeBank.choice(bankId, choiceId) ?: error("Falta $bankId/$choiceId")

    private fun candidates(vararg pairs: Pair<String, String>): List<RankCandidate> =
        pairs.map { RankCandidate(it.first, must(it.first, it.second)) }

    private fun List<RankedChoice>.byRef(bankId: String, choiceId: String): RankedChoice =
        first { it.ref == ChoiceRef(bankId, choiceId) }

    private fun List<RankedChoice>.scoreOf(bankId: String, choiceId: String): Int =
        byRef(bankId, choiceId).score
}
