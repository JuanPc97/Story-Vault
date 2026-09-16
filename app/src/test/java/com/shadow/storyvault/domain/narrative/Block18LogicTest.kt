package com.shadow.storyvault.domain.narrative

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.laboratory.Deriver
import com.shadow.storyvault.domain.laboratory.EntityKind
import com.shadow.storyvault.domain.laboratory.LedgerIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Block18LogicTest {

    @Test
    fun banks_wereAudited_andKeepTheClosedSignalVocabulary() {
        val banks = NarrativeBank.all()
        assertEquals(26, banks.size)
        val choices = banks.values.flatten()
        assertTrue(choices.size > 300)
        choices.forEach { choice ->
            choice.signals.forEach { signal ->
                assertTrue(signal in NarrativeSignal.entries)
            }
        }
        NarrativeSignal.entries.forEach { signal ->
            assertTrue(
                "$signal debe aparecer al menos una vez",
                choices.any { signal in it.signals }
            )
        }
    }

    @Test
    fun mysteryPlusIdentity_buildsInvestigationSecretIdentityContext() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        val context = NarrativeContext.from(session)
        assertTrue(context.signalWeights.keys.containsAll(
            setOf(
                NarrativeSignal.TRUTH,
                NarrativeSignal.SECRET,
                NarrativeSignal.IDENTITY,
                NarrativeSignal.INVESTIGATION,
                NarrativeSignal.DISCOVERY
            )
        ))
        assertFalse(NarrativeSignal.RIVALRY in context.signalWeights)
        assertFalse(NarrativeSignal.AMBITION in context.signalWeights)
        assertTrue(Deriver.derive(session).entitiesOf(EntityKind.SECRET).isEmpty())
    }

    @Test
    fun adventureGrowthFreedom_buildsADistinctContext() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "growth")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "freedom")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "adventurer")
        val context = NarrativeContext.from(session)
        assertTrue(context.signalWeights.keys.containsAll(
            setOf(NarrativeSignal.GROWTH, NarrativeSignal.FREEDOM, NarrativeSignal.DISCOVERY)
        ))
        assertFalse(NarrativeSignal.INVESTIGATION in context.signalWeights)
        assertFalse(NarrativeSignal.SECRET in context.signalWeights)
        assertFalse(NarrativeSignal.RIVALRY in context.signalWeights)
    }

    @Test
    fun rivalryAmbitionCompetition_buildsADistinctContext() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "competition")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "ambition")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "growth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        val context = NarrativeContext.from(session)
        assertTrue(context.signalWeights.keys.containsAll(
            setOf(NarrativeSignal.RIVALRY, NarrativeSignal.AMBITION, NarrativeSignal.GROWTH)
        ))
        assertFalse(NarrativeSignal.SECRET in context.signalWeights)
        assertFalse(NarrativeSignal.INVESTIGATION in context.signalWeights)
        assertTrue(NarrativeSeat.RIVAL in context.occupiedSeats)
    }

    @Test
    fun importantDecisions_produceDifferentContexts() {
        val mystery = contextOf {
            toggleMulti(GuideIds.IDEA_TYPE, "mystery")
            toggleMulti(GuideIds.IDEA_THEMES, "identity")
        }
        val adventure = contextOf {
            toggleMulti(GuideIds.IDEA_TYPE, "adventure")
            toggleMulti(GuideIds.IDEA_THEMES, "growth")
            toggleMulti(GuideIds.IDEA_THEMES, "freedom")
        }
        val rivalry = contextOf {
            toggleMulti(GuideIds.IDEA_TYPE, "competition")
            toggleMulti(GuideIds.IDEA_THEMES, "ambition")
        }
        assertNotEquals(mystery.signalWeights.keys, adventure.signalWeights.keys)
        assertNotEquals(mystery.signalWeights.keys, rivalry.signalWeights.keys)
        assertNotEquals(adventure.signalWeights.keys, rivalry.signalWeights.keys)
    }

    @Test
    fun toneAndSetting_stayWithoutSignals() {
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "comedy").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "action").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "drama").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "historical").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "school").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_STORY_TYPE, "philosophical").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_NEEDED, "comic").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_THEME, "memory").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_THEME, "hope").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_THEME, "fate").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_THEME, "betrayal").signals.isEmpty())
        assertTrue(must(GuideIds.BANK_SCALE, "town").signals.isEmpty())
    }

    @Test
    fun ranking_stillExposesTheWholeCatalog() {
        val context = contextOf {
            toggleMulti(GuideIds.IDEA_TYPE, "mystery")
            toggleMulti(GuideIds.IDEA_THEMES, "identity")
        }
        val types = NarrativeBank.bank(GuideIds.BANK_STORY_TYPE)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE)
        assertEquals(types.size, ranked.size)
        assertEquals(types.map { it.id }.toSet(), ranked.map { it.choice.id }.toSet())
        assertTrue(ranked.any { it.choice.id == "comedy" })
        assertTrue(ranked.any { it.choice.id == "sports" })
        assertTrue(ranked.any { it.choice.id == "adventure" })
    }

    @Test
    fun friendshipTheme_doesNotPromoteRevenge() {
        val context = contextOf {
            toggleMulti(GuideIds.IDEA_THEMES, "friendship")
            toggleMulti(GuideIds.IDEA_THEMES, "growth")
        }
        val ranked = NarrativeCompatibility.rank(
            context,
            candidates(
                GuideIds.BANK_NEEDED to "bestFriend",
                GuideIds.BANK_NUCLEUS to "revenge",
                GuideIds.BANK_THEME to "revengeTheme"
            )
        )
        assertTrue(ranked.byId("bestFriend").score > ranked.byId("revenge").score)
        assertTrue(ranked.byId("bestFriend").score > ranked.byId("revengeTheme").score)
        assertEquals(3, ranked.size)
    }

    @Test
    fun authorityAntagonist_derivesAuthoritySeat_withoutASecret() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outsider")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        val ledger = Deriver.derive(session)
        assertTrue(ledger.hasSeat(NarrativeSeat.AUTHORITY))
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
        assertEquals("Autoridad", ledger.entity(LedgerIds.character("authority"))?.label)
    }

    @Test
    fun protectGoal_becomesActiveWhenThereIsAProtagonist() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "protector")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "protect")
        val ledger = Deriver.derive(session)
        assertEquals(LedgerIds.GOAL_PROTECT, ledger.goal?.id)
        assertEquals("Proteger a alguien", ledger.goal?.label)
        assertTrue(ledger.entitiesOf(EntityKind.SECRET).isEmpty())
    }

    @Test
    fun supernaturalWorld_doesNotInventMagic() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.WORLD_TYPE, "supernatural")
        assertFalse(Deriver.derive(session).flags.hasMagic)
    }

    @Test
    fun comedyAlone_doesNotCreateRecommendationsInTypes() {
        val context = contextOf { toggleMulti(GuideIds.IDEA_TYPE, "comedy") }
        assertEquals(1, context.pickCount)
        assertTrue(context.signalWeights.isEmpty())
        val types = NarrativeBank.bank(GuideIds.BANK_STORY_TYPE)
        val ranked = NarrativeCompatibility.rank(context, types, GuideIds.BANK_STORY_TYPE)
        assertEquals(types.size, ranked.size)
        assertTrue(ranked.all { it.band == RecommendBand.REST || it.score >= 0 })
    }

    private fun contextOf(build: SessionBuilder.() -> Unit): NarrativeContext {
        val builder = SessionBuilder()
        builder.build()
        return NarrativeContext.from(builder.session)
    }

    private class SessionBuilder {
        var session = ScriptGuide.begin(ScriptGuide.start())
        fun toggleMulti(fieldId: String, choiceId: String) {
            session = ScriptGuide.toggleMulti(session, fieldId, choiceId)
        }
        fun selectSingle(fieldId: String, choiceId: String) {
            session = ScriptGuide.selectSingle(session, fieldId, choiceId)
        }
    }

    private fun must(bankId: String, choiceId: String) =
        NarrativeBank.choice(bankId, choiceId) ?: error("Falta $bankId/$choiceId")

    private fun candidates(vararg pairs: Pair<String, String>) =
        pairs.map { RankCandidate(it.first, must(it.first, it.second)) }

    private fun List<RankedChoice>.byId(choiceId: String): RankedChoice =
        first { it.choice.id == choiceId }
}
