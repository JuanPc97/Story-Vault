package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.data.model.IdeaSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Block8LogicTest {

    @Test
    fun mixer_manualSelect_keepsLibraryOrder() {
        val a = sampleIdea(id = "a", title = "Mentor estricto", category = IdeaCategory.CHARACTER)
        val b = sampleIdea(id = "b", title = "Persecución nocturna", category = IdeaCategory.SCENE)
        val c = sampleIdea(id = "c", title = "El precio de la libertad", category = IdeaCategory.THEME)
        val picked = IdeaMixer.pickManual(listOf(a, b, c), setOf("c", "a"))
        assertEquals(listOf("a", "c"), picked.map { it.id })
        assertTrue(IdeaMixer.canMixManual(setOf("a", "c")))
        assertFalse(IdeaMixer.canMixManual(setOf("a")))
    }

    @Test
    fun mixer_randomSelect_respectsCountAndPreferredCategory() {
        val ideas = listOf(
            sampleIdea(id = "c1", category = IdeaCategory.CHARACTER),
            sampleIdea(id = "c2", category = IdeaCategory.CHARACTER),
            sampleIdea(id = "s1", category = IdeaCategory.SCENE),
            sampleIdea(id = "t1", category = IdeaCategory.THEME)
        )
        val pick = IdeaMixer.pickRandom(
            ideas = ideas,
            count = 2,
            preferredCategories = setOf(IdeaCategory.CHARACTER),
            random = Random(4)
        )
        assertEquals(2, pick.size)
        assertTrue(pick.all { it.category == IdeaCategory.CHARACTER })
        assertTrue(IdeaMixer.canMixRandom(ideas, emptySet()))
    }

    @Test
    fun mixer_random_avoidsExactPreviousComboWhenPossible() {
        val ideas = (1..4).map { sampleIdea(id = "i$it", title = "Idea $it") }
        val first = IdeaMixer.pickRandom(ideas, count = 2, previousIds = null, random = Random(2))
        val second = IdeaMixer.pickRandom(
            ideas = ideas,
            count = 2,
            previousIds = MixerCombo.signature(first),
            random = Random(2)
        )
        assertEquals(2, first.size)
        assertEquals(2, second.size)
        assertNotEquals(MixerCombo.signature(first), MixerCombo.signature(second))
    }

    @Test
    fun mixer_random_reusesWhenNotEnoughCombos() {
        val a = sampleIdea(id = "a")
        val b = sampleIdea(id = "b")
        val only = IdeaMixer.pickRandom(
            ideas = listOf(a, b),
            count = 2,
            previousIds = setOf("a", "b"),
            random = Random(0)
        )
        assertEquals(setOf("a", "b"), MixerCombo.signature(only))
    }

    @Test
    fun mixer_emptyLibrary_cannotMix() {
        assertTrue(IdeaMixer.pickManual(emptyList(), setOf("x")).isEmpty())
        assertTrue(IdeaMixer.pickRandom(emptyList(), count = 3).isEmpty())
        assertFalse(IdeaMixer.canMixManual(emptySet()))
        assertFalse(IdeaMixer.canMixRandom(emptyList(), emptySet()))
    }

    @Test
    fun mixer_saveComboAsIdea_usesOnlySourceContent_originalsIntact() {
        val originalA = sampleIdea(
            id = "a",
            title = "Mentor estricto",
            description = "No perdona el error",
            category = IdeaCategory.CHARACTER,
            tags = listOf("maestro"),
            sections = listOf(section("s1", "a", "Personalidad", "Frío y justo", 0))
        )
        val originalB = sampleIdea(
            id = "b",
            title = "Persecución nocturna",
            description = "Callejones bajo la lluvia",
            category = IdeaCategory.SCENE,
            tags = listOf("noche")
        )
        val beforeA = originalA.copy()
        val beforeB = originalB.copy()
        val seed = IdeaMixer.toSeed(listOf(originalA, originalB))
        assertEquals(beforeA, originalA)
        assertEquals(beforeB, originalB)
        assertTrue(seed.title.contains("Mentor estricto"))
        assertTrue(seed.title.contains("Persecución nocturna"))
        assertEquals(IdeaCategory.FREE, seed.category)
        assertTrue(seed.description.contains("No perdona el error"))
        assertTrue(seed.description.contains("Frío y justo"))
        assertTrue(seed.description.contains("Callejones bajo la lluvia"))
        assertTrue(seed.description.contains("Combinación"))
        assertTrue(seed.tags.contains("maestro"))
        assertTrue(seed.tags.contains("noche"))
        assertFalse(seed.description.contains("historia generada"))
        val sameCat = IdeaMixer.toSeed(
            listOf(
                originalA,
                sampleIdea(id = "c", title = "Alumno rebelde", category = IdeaCategory.CHARACTER)
            )
        )
        assertEquals(IdeaCategory.CHARACTER, sameCat.category)
    }

    @Test
    fun questions_hasInitialCategoriesAndWideBank() {
        val labels = QuestionCategory.entries.map { it.label }
        assertTrue(labels.containsAll(
            listOf(
                "Personajes", "Conflicto", "Relaciones", "Mundo", "Trama",
                "Escenas", "Temas", "Antagonistas", "Giros", "Final"
            )
        ))
        assertEquals(10, QuestionCategory.entries.size)
        assertTrue(CreativeQuestions.all.size >= 100)
        QuestionCategory.entries.forEach { category ->
            assertTrue(CreativeQuestions.forCategory(category).size >= 12)
        }
    }

    @Test
    fun questions_selectionStaysInCategory_andRandomCanLeaveIt() {
        val start = CreativeQuestions.start(QuestionCategory.SCENES, Random(3))
        assertEquals(QuestionCategory.SCENES, start.current?.category)
        val next = CreativeQuestions.another(start, Random(3))
        assertEquals(QuestionCategory.SCENES, next.current?.category)
        assertNotEquals(start.current?.id, next.current?.id)
        assertTrue(next.canGoPrevious)
        val back = CreativeQuestions.previous(next)
        assertEquals(start.current?.id, back.current?.id)
        val random = CreativeQuestions.randomAny(start, Random(11))
        assertNotEquals(start.current?.id, random.current?.id)
        assertTrue(CreativeQuestions.all.any { it.category != QuestionCategory.SCENES })
    }

    @Test
    fun questions_saveAnswerAsIdea_suggestedCategoryMatches() {
        QuestionCategory.entries.forEach { category ->
            val question = CreativeQuestions.forCategory(category).first()
            assertEquals(category.ideaCategory, CreativeQuestions.suggestedCategory(question))
            val seed = CreativeQuestions.toSeed(question, "  una respuesta  ")
            assertEquals(question.text, seed.title)
            assertEquals("una respuesta", seed.description)
            assertEquals(category.ideaCategory, seed.category)
            assertTrue(seed.tags.isEmpty())
        }
        assertEquals(IdeaCategory.CHARACTER, QuestionCategory.CHARACTERS.ideaCategory)
        assertEquals(IdeaCategory.CONFLICT, QuestionCategory.CONFLICT.ideaCategory)
        assertEquals(IdeaCategory.RELATION, QuestionCategory.RELATIONS.ideaCategory)
        assertEquals(IdeaCategory.WORLD, QuestionCategory.WORLD.ideaCategory)
        assertEquals(IdeaCategory.PLOT, QuestionCategory.PLOT.ideaCategory)
        assertEquals(IdeaCategory.SCENE, QuestionCategory.SCENES.ideaCategory)
        assertEquals(IdeaCategory.THEME, QuestionCategory.THEMES.ideaCategory)
        assertEquals(IdeaCategory.CHARACTER, QuestionCategory.ANTAGONISTS.ideaCategory)
        assertEquals(IdeaCategory.TWIST, QuestionCategory.TWISTS.ideaCategory)
        assertEquals(IdeaCategory.PLOT, QuestionCategory.ENDING.ideaCategory)
    }

    @Test
    fun questions_keepsAnswersWhileNavigating() {
        val start = CreativeQuestions.start(QuestionCategory.THEMES, Random(1))
        val answered = CreativeQuestions.setAnswer(start, "el precio de la libertad")
        val next = CreativeQuestions.another(answered, Random(1))
        val back = CreativeQuestions.previous(next)
        assertEquals("el precio de la libertad", back.answer)
    }

    private fun sampleIdea(
        id: String = "i1",
        title: String = "Idea",
        description: String = "",
        category: IdeaCategory = IdeaCategory.FREE,
        tags: List<String> = emptyList(),
        sections: List<IdeaSection> = emptyList()
    ) = Idea(
        id = id,
        title = title,
        description = description,
        category = category,
        status = IdeaStatus.IDEA,
        favorite = false,
        tags = tags,
        createdAt = 1,
        updatedAt = 1,
        sections = sections
    )

    private fun section(
        id: String,
        ideaId: String,
        name: String,
        content: String,
        order: Int
    ) = IdeaSection(id, ideaId, name, content, order, custom = false)
}
