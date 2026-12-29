package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Idea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryPresentationTest {

    @Test
    fun newCategories_areAvailableForCreateAndEdit() {
        val labels = IdeaCategory.entries.map { it.label }
        assertTrue(labels.contains("Lección"))
        assertTrue(labels.contains("Foreshadowing"))
        assertTrue(labels.contains("Arco narrativo"))
        assertTrue(labels.contains("Símbolo"))
        assertEquals(IdeaCategory.LESSON, IdeaCategory.fromId("lesson"))
        assertEquals(IdeaCategory.FORESHADOWING, IdeaCategory.fromId("foreshadowing"))
        assertEquals(IdeaCategory.ARC, IdeaCategory.fromId("arc"))
        assertEquals(IdeaCategory.SYMBOL, IdeaCategory.fromId("symbol"))
        assertTrue(IdeaTemplates.sectionsFor(IdeaCategory.LESSON, "i", { "s" }).isNotEmpty())
        assertTrue(IdeaTemplates.sectionsFor(IdeaCategory.FORESHADOWING, "i", { "s" }).isNotEmpty())
        assertTrue(IdeaTemplates.sectionsFor(IdeaCategory.ARC, "i", { "s" }).isNotEmpty())
        assertTrue(IdeaTemplates.sectionsFor(IdeaCategory.SYMBOL, "i", { "s" }).isNotEmpty())
    }

    @Test
    fun existingCategories_keepTheirIds() {
        assertEquals("scene", IdeaCategory.SCENE.id)
        assertEquals("character", IdeaCategory.CHARACTER.id)
        assertEquals("plot", IdeaCategory.PLOT.id)
        assertEquals("conflict", IdeaCategory.CONFLICT.id)
        assertEquals("theme", IdeaCategory.THEME.id)
        assertEquals("world", IdeaCategory.WORLD.id)
        assertEquals("twist", IdeaCategory.TWIST.id)
        assertEquals("relation", IdeaCategory.RELATION.id)
        assertEquals("dialogue", IdeaCategory.DIALOGUE.id)
        assertEquals("visual", IdeaCategory.VISUAL.id)
        assertEquals("free", IdeaCategory.FREE.id)
        assertEquals(IdeaCategory.SCENE, IdeaCategory.fromId("scene"))
        assertEquals(IdeaCategory.FREE, IdeaCategory.fromId("desconocida"))
    }

    @Test
    fun catalog_showsAllTagsWhenExpanded() {
        val ideas = listOf(
            idea(tags = listOf("uno", "dos")),
            idea(id = "b", tags = listOf("tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"))
        )
        val catalog = LibraryCatalog.tagsOf(ideas)
        assertEquals(9, catalog.size)
        assertEquals(LibraryLayout.CATALOG_COMPACT_LIMIT, LibraryCatalog.visible(catalog, expanded = false).size)
        assertEquals(catalog, LibraryCatalog.visible(catalog, expanded = true))
        assertTrue(LibraryCatalog.canExpand(catalog))
        assertEquals(catalog, LibraryCatalog.tagsOf(ideas))
    }

    @Test
    fun expandingTags_doesNotChangeStoredTags() {
        val original = idea(tags = listOf("alpha", "beta", "gamma"))
        val before = original.tags
        val catalog = LibraryCatalog.tagsOf(listOf(original))
        LibraryCatalog.visible(catalog, expanded = true)
        LibraryCatalog.visible(catalog, expanded = false)
        assertEquals(before, original.tags)
        assertEquals(listOf("alpha", "beta", "gamma"), LibraryCatalog.tagsOf(listOf(original)))
    }

    @Test
    fun fourViews_keepEssentialCardContent() {
        val idea = idea(
            title = "El puente",
            description = "Se rompe al amanecer.\nNadie cruza.",
            category = IdeaCategory.SCENE,
            tags = listOf("a", "b", "c", "d", "e")
        )
        LibraryViewMode.entries.forEach { mode ->
            val card = LibraryLayout.card(idea, mode)
            assertEquals("El puente", card.title)
            assertTrue(card.categoryLine.contains("Escena"))
            assertTrue(card.tags.size <= LibraryLayout.cardTagLimit(mode))
        }
        assertNull(LibraryLayout.card(idea, LibraryViewMode.COMPACT).summary)
        assertEquals("Se rompe al amanecer.", LibraryLayout.card(idea, LibraryViewMode.NORMAL).summary)
        assertTrue(LibraryLayout.card(idea, LibraryViewMode.LARGE).summary!!.contains("Nadie cruza."))
        assertTrue(LibraryLayout.card(idea, LibraryViewMode.LIST).summary!!.contains("Nadie cruza."))
        assertTrue(LibraryLayout.card(idea, LibraryViewMode.LIST).showStatus)
        assertFalse(LibraryLayout.card(idea, LibraryViewMode.COMPACT).showStatus)
    }

    @Test
    fun viewMode_persistsById() {
        assertEquals(LibraryViewMode.COMPACT, LibraryViewMode.fromId("compact"))
        assertEquals(LibraryViewMode.NORMAL, LibraryViewMode.fromId("normal"))
        assertEquals(LibraryViewMode.LARGE, LibraryViewMode.fromId("large"))
        assertEquals(LibraryViewMode.LIST, LibraryViewMode.fromId("list"))
        assertEquals(LibraryViewMode.NORMAL, LibraryViewMode.fromId(null))
        assertEquals(LibraryViewMode.NORMAL, LibraryViewMode.fromId("otro"))
    }

    @Test
    fun columns_adaptToWidth() {
        assertEquals(3, LibraryLayout.columns(LibraryViewMode.COMPACT, 400))
        assertEquals(2, LibraryLayout.columns(LibraryViewMode.NORMAL, 400))
        assertEquals(6, LibraryLayout.columns(LibraryViewMode.NORMAL, 1000))
        assertEquals(1, LibraryLayout.columns(LibraryViewMode.LARGE, 400))
        assertEquals(1, LibraryLayout.columns(LibraryViewMode.LIST, 400))
        assertEquals(2, LibraryLayout.columns(LibraryViewMode.COMPACT, 270))
        assertEquals(1, LibraryLayout.columns(LibraryViewMode.LARGE, 300))
    }

    @Test
    fun categoryFilter_keepsMatchingIdeas() {
        val ideas = listOf(
            idea(id = "l", category = IdeaCategory.LESSON),
            idea(id = "s", category = IdeaCategory.SCENE),
            idea(id = "a", category = IdeaCategory.ARC)
        )
        assertEquals(listOf("l"), IdeaFilters(categories = setOf("lesson")).apply(ideas).map { it.id })
        assertEquals(ideas, IdeaFilters.NONE.apply(ideas))
    }

    @Test
    fun tagFilter_matchesAnySelectedTag() {
        val ideas = listOf(
            idea(id = "a", tags = listOf("noche")),
            idea(id = "b", tags = listOf("río")),
            idea(id = "c", tags = listOf("noche", "río"))
        )
        val filtered = IdeaFilters(tags = setOf("noche", "río")).apply(ideas)
        assertEquals(listOf("a", "b", "c"), filtered.map { it.id })
    }

    @Test
    fun searchAndFilters_combine() {
        val ideas = listOf(
            idea(id = "keep", title = "Puente roto", category = IdeaCategory.SCENE, tags = listOf("noche")),
            idea(id = "wrongCat", title = "Puente antiguo", category = IdeaCategory.WORLD, tags = listOf("noche")),
            idea(id = "wrongTag", title = "Puente secreto", category = IdeaCategory.SCENE, tags = listOf("día")),
            idea(id = "miss", title = "Bosque", category = IdeaCategory.SCENE, tags = listOf("noche"))
        )
        val visible = IdeaLibraryQuery.visible(
            ideas,
            "puente",
            IdeaFilters(categories = setOf("scene"), tags = setOf("noche")),
            IdeaQuickFilter.ALL
        )
        assertEquals(listOf("keep"), visible.map { it.id })
    }

    @Test
    fun clearingFilters_restoresResults() {
        val ideas = listOf(
            idea(id = "a", category = IdeaCategory.LESSON, favorite = true, tags = listOf("moral")),
            idea(id = "b", category = IdeaCategory.SCENE)
        )
        val filtered = IdeaLibraryQuery.visible(
            ideas,
            "moral",
            IdeaFilters(categories = setOf("lesson"), favoriteOnly = true, tags = setOf("moral")),
            IdeaQuickFilter.FAVORITES
        )
        assertEquals(listOf("a"), filtered.map { it.id })
        val restored = IdeaLibraryQuery.visible(ideas, "", IdeaFilters.NONE, IdeaQuickFilter.ALL)
        assertEquals(listOf("a", "b"), restored.map { it.id })
    }

    @Test
    fun favorites_keepWorkingWithViewsAndFilters() {
        val favored = idea(id = "f", favorite = true, title = "Guardada")
        val other = idea(id = "o", favorite = false, title = "Otra")
        val visible = IdeaLibraryQuery.visible(
            listOf(favored, other),
            "",
            IdeaFilters(favoriteOnly = true),
            IdeaQuickFilter.ALL
        )
        assertEquals(listOf("f"), visible.map { it.id })
        assertTrue(LibraryLayout.card(favored, LibraryViewMode.LIST).title.contains("Guardada"))
        assertTrue(favored.favorite)
        assertFalse(other.favorite)
    }

    @Test
    fun viewsAndFilters_doNotMutateIdeas() {
        val original = idea(
            title = "Inmutable",
            description = "Texto",
            category = IdeaCategory.FORESHADOWING,
            tags = listOf("pista"),
            favorite = true
        )
        val snapshot = original.copy()
        LibraryLayout.card(original, LibraryViewMode.LARGE)
        IdeaFilters(categories = setOf("scene"), tags = setOf("otra")).apply(listOf(original))
        LibraryCatalog.visible(LibraryCatalog.tagsOf(listOf(original)), expanded = true)
        assertEquals(snapshot, original)
    }

    @Test
    fun backup_roundTripsNewCategories() {
        val idea = idea(
            title = "La moneda",
            description = "Aparece antes de cada pérdida.",
            category = IdeaCategory.SYMBOL,
            tags = listOf("motivo")
        )
        val json = LibraryBackup.encode(LibraryBackupFile(exportedAt = 7, ideas = listOf(idea)))
        val back = LibraryBackup.decode(json)!!.ideas.single()
        assertEquals(IdeaCategory.SYMBOL, back.category)
        assertEquals("La moneda", back.title)
        assertEquals(listOf("motivo"), back.tags)
        val old = LibraryBackup.decode(
            """{"format":"storyvault-library","version":1,"exportedAt":1,"ideas":[{"id":"old","title":"Antigua","description":"","category":"scene","status":"idea","favorite":false,"tags":[],"createdAt":1,"updatedAt":1,"sections":[]}]}"""
        )
        assertNotNull(old)
        assertEquals(IdeaCategory.SCENE, old!!.ideas.single().category)
        assertEquals("Antigua", old.ideas.single().title)
    }

    @Test
    fun tagsChipLabel_staysCompact() {
        assertEquals("Etiquetas", IdeaFilters.NONE.tagsChipLabel)
        val many = IdeaFilters(tags = setOf("a", "b", "c", "d", "e"))
        assertEquals("Etiquetas · 5", many.tagsChipLabel)
    }

    @Test
    fun toggleTag_doesNotCreateDuplicates() {
        val selected = IdeaFilters.NONE.toggleTag("Noche")
        assertEquals(setOf("Noche"), selected.tags)
        val cleared = selected.toggleTag("#noche")
        assertTrue(cleared.tags.isEmpty())
    }

    @Test
    fun cardAlwaysHasOpenableIdentity() {
        val idea = idea(id = "open-me", title = "Detalle")
        LibraryViewMode.entries.forEach { mode ->
            val card = LibraryLayout.card(idea, mode)
            assertEquals("Detalle", card.title)
            assertNotEquals("", idea.id)
        }
    }

    private fun idea(
        id: String = "i1",
        title: String = "Idea",
        description: String = "",
        category: IdeaCategory = IdeaCategory.FREE,
        favorite: Boolean = false,
        tags: List<String> = emptyList()
    ) = Idea(
        id = id,
        title = title,
        description = description,
        category = category,
        status = IdeaStatus.IDEA,
        favorite = favorite,
        tags = tags,
        createdAt = 1,
        updatedAt = 1,
        sections = emptyList()
    )
}
