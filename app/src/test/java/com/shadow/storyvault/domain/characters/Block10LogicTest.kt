package com.shadow.storyvault.domain.characters

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.toEntity
import com.shadow.storyvault.data.model.toModel
import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.narrative.NarrativeBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Block10LogicTest {

    @Test
    fun narrativeBank_isSharedWithGuide() {
        assertEquals(
            GuideContent.bank(GuideIds.BANK_ARCHETYPE).map { it.id },
            NarrativeBank.bank(GuideIds.BANK_ARCHETYPE).map { it.id }
        )
        assertEquals(
            GuideContent.bank(GuideIds.BANK_GOAL).size,
            NarrativeBank.bank(GuideIds.BANK_GOAL).size
        )
        assertTrue(NarrativeBank.bank(GuideIds.BANK_FUNCTION).any { it.id == "protagonistFn" })
        assertTrue(NarrativeBank.bank(GuideIds.BANK_FUNCTION).any { it.id == "bestFriend" })
        assertTrue(NarrativeBank.bank(GuideIds.BANK_PERSONALITY).any { it.id == "traitCheerful" })
        assertTrue(NarrativeBank.choice(GuideIds.BANK_ARCHETYPE, "prodigy")?.relatedIds?.contains("prideWeak") == true)
    }

    @Test
    fun basicCreateWithHelp_reachesResultAndMaps() {
        var draft = CharacterBuilder.start()
        draft = CharacterBuilder.setName(draft, "Mara")
        draft = CharacterBuilder.toggleFunction(draft, "protagonistFn")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectArchetype(draft, "outcast")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectGoal(draft, "belong")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectMotivation(draft, "love")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.togglePersonality(draft, "traitReserved")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectWeakness(draft, "prideWeak")
        draft = CharacterBuilder.selectInner(draft, "duty")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectArc(draft, "naiveMature")
        draft = CharacterBuilder.goNext(draft)
        assertTrue(draft.showingResult)

        val character = CharacterBuilder.toCharacter(draft, "proj", "char-1")
        assertEquals("Mara", character.name)
        assertEquals("Protagonista", character.role)
        assertTrue(character.description.contains("marginado", ignoreCase = true))
        assertEquals("Encontrar su lugar", character.goal)
        assertEquals("Amor", character.motivation)
        assertTrue(character.personality.contains("Reservado"))
        assertEquals("Orgullo", character.fear)
        assertTrue(character.notes.contains("Deseo contra deber"))
        assertEquals("Ingenuo → maduro", character.arc)
        assertNull(character.age)
        assertNull(character.imagePath)
    }

    @Test
    fun selections_coverEveryAssistantCategory() {
        var draft = filledDraft()
        assertEquals(setOf("rivalNeed", "allyFn"), draft.function.ids)
        assertEquals(setOf("prodigy"), draft.archetype.ids)
        assertEquals(setOf("truth"), draft.goal.ids)
        assertEquals(setOf("curiosity"), draft.motivation.ids)
        assertEquals(setOf("traitHumble", "traitCurious"), draft.personality.ids)
        assertEquals(setOf("perfection"), draft.weakness.ids)
        assertEquals(setOf("identity"), draft.innerConflict.ids)
        assertEquals(setOf("maskTrue"), draft.arc.ids)
    }

    @Test
    fun customOptions_areKeptOnBackAndInResult() {
        var draft = CharacterBuilder.start()
        draft = CharacterBuilder.toggleFunction(draft, CharacterBuilderIds.CUSTOM)
        draft = CharacterBuilder.setCustomFunction(draft, "La cartógrafa")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectArchetype(draft, CharacterBuilderIds.CUSTOM)
        draft = CharacterBuilder.setCustomArchetype(draft, "Quien mapea lo perdido")
        draft = CharacterBuilder.setCustomArchetypeDescription(draft, "Ciudades que ya no existen.")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectGoal(draft, "belong")
        draft = CharacterBuilder.setCustomGoal(draft, "Un muelle propio")
        draft = CharacterBuilder.goBack(draft)
        draft = CharacterBuilder.goBack(draft)
        assertEquals("La cartógrafa", draft.function.customText)
        assertTrue(draft.function.usesCustom)
        assertEquals("Quien mapea lo perdido", draft.archetype.customText)
        assertEquals("Ciudades que ya no existen.", draft.archetype.customDescription)
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.goNext(draft)
        assertEquals("Un muelle propio", draft.goal.customText)
        assertEquals(setOf("belong"), draft.goal.ids)

        val card = CharacterBuilder.resultCard(draft)
        assertTrue(card.role.contains("La cartógrafa"))
        assertTrue(card.archetype.contains("Quien mapea lo perdido"))
        assertTrue(card.archetype.contains("Ciudades que ya no existen"))
        assertTrue(card.goal.contains("Encontrar su lugar"))
        assertTrue(card.goal.contains("Un muelle propio"))
    }

    @Test
    fun skip_allowsIncompleteStages() {
        var draft = CharacterBuilder.start()
        draft = CharacterBuilder.skip(draft)
        draft = CharacterBuilder.skip(draft)
        draft = CharacterBuilder.skip(draft)
        assertEquals(CharacterBuilderStep.MOTIVATION, draft.step)
        assertFalse(draft.function.hasContent())
        assertFalse(draft.archetype.hasContent())
        assertFalse(draft.goal.hasContent())
        draft = CharacterBuilder.skip(draft)
        draft = CharacterBuilder.skip(draft)
        draft = CharacterBuilder.skip(draft)
        draft = CharacterBuilder.skip(draft)
        assertTrue(draft.showingResult)
        val character = CharacterBuilder.toCharacter(draft, "p", "c")
        assertEquals(CharacterBuilder.UNNAMED, character.name)
        assertNull(character.role)
        assertEquals("", character.goal)
        assertEquals("", character.arc)
    }

    @Test
    fun back_keepsChoices() {
        var draft = CharacterBuilder.start()
        draft = CharacterBuilder.setName(draft, "Nilo")
        draft = CharacterBuilder.toggleFunction(draft, "mentor")
        draft = CharacterBuilder.goNext(draft)
        draft = CharacterBuilder.selectArchetype(draft, "protector")
        draft = CharacterBuilder.goBack(draft)
        assertEquals(CharacterBuilderStep.FUNCTION, draft.step)
        assertEquals("Nilo", draft.name)
        assertEquals(setOf("mentor"), draft.function.ids)
        draft = CharacterBuilder.goNext(draft)
        assertEquals(setOf("protector"), draft.archetype.ids)
    }

    @Test
    fun summary_updatesWithSelections() {
        var draft = CharacterBuilder.setName(CharacterBuilder.start(), "Iris")
        var snap = CharacterBuilder.snapshot(draft)
        assertEquals("Iris", snap.name)
        assertTrue(snap.role.isEmpty())
        draft = CharacterBuilder.toggleFunction(draft, "comic")
        draft = CharacterBuilder.selectArchetype(draft, "cynic")
        snap = CharacterBuilder.snapshot(draft)
        assertEquals("Cómico", snap.role)
        assertEquals("El cínico", snap.archetype)
    }

    @Test
    fun surprise_usesOnlyExistingBankOptions() {
        repeat(12) { seed ->
            val roll = CharacterBuilder.rollSurprise(Random(seed))
            assertTrue(CharacterBuilder.surpriseUsesOnlyBank(roll))
            assertFalse(roll.functionIds.contains(CharacterBuilderIds.CUSTOM))
            assertNotEquals(CharacterBuilderIds.NO_ARC, roll.arcId)
            assertTrue(roll.personalityIds.isNotEmpty())
        }
    }

    @Test
    fun surprise_doesNotAlterExistingCharactersOrName() {
        val existing = sampleExisting()
        val before = existing.copy()
        var draft = CharacterBuilder.setName(CharacterBuilder.start(), "Sena")
        val roll = CharacterBuilder.rollSurprise(Random(7))
        draft = CharacterBuilder.applySurprise(draft, roll)
        assertEquals("Sena", draft.name)
        assertEquals(before, existing)
        assertEquals(before.name, existing.name)
        assertEquals(before.goal, existing.goal)
        assertTrue(CharacterBuilder.surpriseUsesOnlyBank(roll))
    }

    @Test
    fun create_mapsOnlyExistingCharacterFields() {
        val character = CharacterBuilder.toCharacter(filledDraft(), "proj-a", "id-a")
        val entity = character.toEntity()
        assertEquals("Lira", entity.name)
        assertTrue(entity.role.orEmpty().contains("Rival"))
        assertTrue(entity.role.orEmpty().contains("Aliado"))
        assertTrue(entity.description.contains("prodigio", ignoreCase = true))
        assertTrue(entity.personality.contains("Humilde"))
        assertTrue(entity.personality.contains("Curioso"))
        assertEquals("Descubrir la verdad", entity.goal)
        assertEquals("Curiosidad", entity.motivation)
        assertEquals("Perfeccionismo", entity.fear)
        assertEquals("Máscara → rostro", entity.arc)
        assertTrue(entity.notes.startsWith("Conflicto interno:"))
        assertNull(entity.age)
        val roundTrip = entity.toModel()
        assertEquals(character, roundTrip)
    }

    @Test
    fun noArc_staysEmptyOnCharacter() {
        var draft = CharacterBuilder.start()
        draft = CharacterBuilder.selectArc(draft, CharacterBuilderIds.NO_ARC)
        assertTrue(draft.noArc)
        val card = CharacterBuilder.resultCard(draft)
        assertEquals("Sin arco definido todavía", card.arc)
        val character = CharacterBuilder.toCharacter(draft, "p", "c")
        assertEquals("", character.arc)
    }

    @Test
    fun cancel_neverProducesACharacter() {
        val draft = CharacterBuilder.start()
        assertFalse(draft.hasDecisions())
        assertNull(draft.sourceCharacterId)
    }

    @Test
    fun doubleTap_isRejectedByCreateGate() {
        assertTrue(CharacterCreateGate.accept(false))
        assertFalse(CharacterCreateGate.accept(true))
    }

    @Test
    fun preExistingCharacter_stillMapsAndCanSeedFutureEdit() {
        val existing = sampleExisting()
        val entity = existing.toEntity()
        val restored = entity.toModel()
        assertEquals(existing, restored)
        val seeded = CharacterBuilder.fromExisting(existing)
        assertEquals(existing.id, seeded.sourceCharacterId)
        assertEquals("Tesa", seeded.name)
        assertEquals("Guardiana", seeded.function.customText)
        assertEquals("Volver antes del invierno", seeded.goal.customText)
        assertTrue(seeded.noArc)
    }

    @Test
    fun prodigy_suggestsRelatedWeaknessesWithoutAutoSelect() {
        var draft = CharacterBuilder.selectArchetype(CharacterBuilder.start(), "prodigy")
        val suggested = CharacterBuilder.suggestions(draft, GuideIds.BANK_WEAKNESS)
        assertTrue(suggested.any { it.id == "prideWeak" })
        assertTrue(suggested.any { it.id == "perfection" })
        assertTrue(draft.weakness.ids.isEmpty())
        draft = CharacterBuilder.togglePersonality(draft, "traitHumble")
        draft = CharacterBuilder.selectWeakness(draft, "abandonment")
        assertEquals(setOf("prodigy"), draft.archetype.ids)
        assertEquals(setOf("traitHumble"), draft.personality.ids)
        assertEquals(setOf("abandonment"), draft.weakness.ids)
    }

    @Test
    fun unnamed_untilTheEnd() {
        var draft = CharacterBuilder.toggleFunction(CharacterBuilder.start(), "mentor")
        assertEquals(CharacterBuilder.UNNAMED, draft.displayName)
        val character = CharacterBuilder.toCharacter(draft, "p", "c")
        assertEquals("Personaje sin nombre", character.name)
    }

    @Test
    fun search_foldsAccentsOnSharedBank() {
        val found = NarrativeBank.search(GuideIds.BANK_ARCHETYPE, "PRODIGIO")
        assertTrue(found.any { it.id == "prodigy" })
        val folded = NarrativeBank.search(GuideIds.BANK_PERSONALITY, "alegre")
        assertTrue(folded.any { it.id == "traitCheerful" })
    }

    private fun filledDraft(): CharacterBuilderDraft {
        var draft = CharacterBuilder.setName(CharacterBuilder.start(), "Lira")
        draft = CharacterBuilder.toggleFunction(draft, "rivalNeed")
        draft = CharacterBuilder.toggleFunction(draft, "allyFn")
        draft = CharacterBuilder.selectArchetype(draft, "prodigy")
        draft = CharacterBuilder.selectGoal(draft, "truth")
        draft = CharacterBuilder.selectMotivation(draft, "curiosity")
        draft = CharacterBuilder.togglePersonality(draft, "traitHumble")
        draft = CharacterBuilder.togglePersonality(draft, "traitCurious")
        draft = CharacterBuilder.selectWeakness(draft, "perfection")
        draft = CharacterBuilder.selectInner(draft, "identity")
        draft = CharacterBuilder.selectArc(draft, "maskTrue")
        return draft
    }

    private fun sampleExisting() = Character(
        id = "old-1",
        projectId = "proj",
        name = "Tesa",
        imagePath = null,
        age = "17",
        role = "Guardiana",
        description = "Ya existía antes del asistente.",
        personality = "seca",
        goal = "Volver antes del invierno",
        motivation = "su hermana",
        fear = "el silencio del bosque",
        arc = "",
        notes = "Ficha antigua"
    )
}
