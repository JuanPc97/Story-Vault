package com.shadow.storyvault.domain

import com.shadow.storyvault.data.local.MIGRATION_3_4
import com.shadow.storyvault.data.local.RoomSchemaTestSupport
import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.data.model.IdeaSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block7LogicTest {

    @Test
    fun createIdea_titleOnlyIsValid() {
        val idea = sampleIdea(title = "Un hombre que nunca puede mentir", description = "")
        assertEquals("Un hombre que nunca puede mentir", idea.title)
        assertTrue(idea.description.isEmpty())
        assertEquals(IdeaStatus.IDEA, idea.status)
        assertFalse(idea.favorite)
    }

    @Test
    fun templates_characterHasSuggestedSections_freeHasNone() {
        var n = 0
        val character = IdeaTemplates.sectionsFor(IdeaCategory.CHARACTER, "i1") { "s-${n++}" }
        assertTrue(character.any { it.name == "Personalidad" })
        assertTrue(character.any { it.name == "Arco potencial" })
        assertTrue(character.all { it.content.isEmpty() && !it.custom })
        assertTrue(IdeaTemplates.sectionsFor(IdeaCategory.FREE, "i2") { "x" }.isEmpty())
    }

    @Test
    fun changeCategory_keepsExistingAndAddsMissingTemplate() {
        val idea = sampleIdea(
            category = IdeaCategory.FREE,
            sections = listOf(section("a", "i1", "Notas", "ya escrito", 0, custom = true))
        )
        var n = 0
        val changed = IdeaSections.changeCategory(idea, IdeaCategory.THEME) { "n${n++}" }
        assertEquals(IdeaCategory.THEME, changed.category)
        assertTrue(changed.sections.any { it.name == "Notas" && it.content == "ya escrito" })
        assertTrue(changed.sections.any { it.name == "Pregunta central" })
        assertEquals(0, changed.sections.first().order)
        assertEquals(changed.sections.lastIndex, changed.sections.last().order)
    }

    @Test
    fun changeCategory_sameCategoryDoesNothing() {
        val idea = sampleIdea(category = IdeaCategory.SCENE)
        assertEquals(idea, IdeaSections.changeCategory(idea, IdeaCategory.SCENE) { "x" })
    }

    @Test
    fun customSection_addRenameRemoveReorder() {
        var sections = emptyList<IdeaSection>()
        sections = IdeaSections.addCustom(sections, "i1", "Giro extra", "contenido", { "c1" })
        sections = IdeaSections.addCustom(sections, "i1", "Detalle", "", { "c2" })
        assertEquals(2, sections.size)
        assertTrue(sections[0].custom)
        sections = IdeaSections.rename(sections, "c1", "Giro")
        sections = IdeaSections.updateContent(sections, "c1", "el secreto")
        assertEquals("Giro", sections[0].name)
        assertEquals("el secreto", sections[0].content)
        sections = IdeaSections.move(sections, "c1", 1)
        assertEquals(listOf("c2", "c1"), sections.map { it.id })
        assertEquals(listOf(0, 1), sections.map { it.order })
        sections = IdeaSections.remove(sections, "c2")
        assertEquals(listOf("c1"), sections.map { it.id })
        assertEquals(0, sections.single().order)
    }

    @Test
    fun tags_addNormalizeReuseAndRemove() {
        var tags = emptyList<String>()
        tags = IdeaTags.add(tags, "  #Shonen ")
        tags = IdeaTags.add(tags, "shonen")
        tags = IdeaTags.add(tags, "villano")
        assertEquals(listOf("Shonen", "villano"), tags)
        assertEquals("#Shonen", IdeaTags.display("Shonen"))
        tags = IdeaTags.remove(tags, "#shonen")
        assertEquals(listOf("villano"), tags)
        assertNull(IdeaTags.normalize("   #  "))
    }

    @Test
    fun favoriteAndStatus_doNotRequireContent() {
        val idea = sampleIdea(title = "Solo título")
        val favored = idea.copy(favorite = true, status = IdeaStatus.DEVELOPING)
        assertTrue(favored.favorite)
        assertEquals(IdeaStatus.DEVELOPING, favored.status)
        assertEquals(idea.title, favored.title)
        assertEquals(idea.sections, favored.sections)
    }

    @Test
    fun search_titleDescriptionSectionsTagsCategory_accentInsensitive() {
        val idea = sampleIdea(
            title = "Canción del cañón",
            description = "Una pregunta sobre el honor",
            category = IdeaCategory.CHARACTER,
            tags = listOf("niño"),
            sections = listOf(section("s1", "i1", "Miedos", "Nunca puede mentir", 0))
        )
        assertTrue(IdeaSearch.matches(idea, "cancion"))
        assertTrue(IdeaSearch.matches(idea, "CANÓN"))
        assertTrue(IdeaSearch.matches(idea, "honor"))
        assertTrue(IdeaSearch.matches(idea, "mentir"))
        assertTrue(IdeaSearch.matches(idea, "nino"))
        assertTrue(IdeaSearch.matches(idea, "personaje"))
        assertTrue(IdeaSearch.matches(idea, "miedos"))
        assertFalse(IdeaSearch.matches(idea, "batalla naval"))
        assertEquals(1, IdeaSearch.query("cañon", listOf(idea)).size)
        assertTrue(IdeaSearch.query("   ", listOf(idea)).contains(idea))
    }

    @Test
    fun filters_categoryStatusFavoriteTags_andClear() {
        val a = sampleIdea(id = "a", category = IdeaCategory.SCENE, status = IdeaStatus.IDEA, favorite = true, tags = listOf("shonen"))
        val b = sampleIdea(id = "b", category = IdeaCategory.THEME, status = IdeaStatus.DEVELOPING, favorite = false, tags = listOf("lento"))
        val c = sampleIdea(id = "c", category = IdeaCategory.SCENE, status = IdeaStatus.ARCHIVED, favorite = false, tags = listOf("shonen"))
        val all = listOf(a, b, c)
        assertEquals(listOf("a", "c"), IdeaFilters(categories = setOf("scene")).apply(all).map { it.id })
        assertEquals(listOf("b"), IdeaFilters(statuses = setOf("developing")).apply(all).map { it.id })
        assertEquals(listOf("a"), IdeaFilters(favoriteOnly = true).apply(all).map { it.id })
        assertEquals(listOf("a", "c"), IdeaFilters(tags = setOf("Shonen")).apply(all).map { it.id })
        assertEquals(3, IdeaFilters.NONE.apply(all).size)
        assertEquals("Filtros · 2", IdeaFilters(categories = setOf("scene"), favoriteOnly = true).chipLabel)
        assertFalse(IdeaFilters.NONE.isActive)
    }

    @Test
    fun quickFilters_favoritesDevelopingArchivedRecent() {
        val old = sampleIdea(id = "old", favorite = true, status = IdeaStatus.ARCHIVED, updatedAt = 10)
        val mid = sampleIdea(id = "mid", status = IdeaStatus.DEVELOPING, updatedAt = 20)
        val fresh = sampleIdea(id = "fresh", favorite = true, status = IdeaStatus.IDEA, updatedAt = 30)
        val list = listOf(old, mid, fresh)
        assertEquals(listOf("fresh", "old"), IdeaLibraryQuery.visible(list, "", IdeaFilters.NONE, IdeaQuickFilter.FAVORITES).map { it.id })
        assertEquals(listOf("mid"), IdeaLibraryQuery.visible(list, "", IdeaFilters.NONE, IdeaQuickFilter.DEVELOPING).map { it.id })
        assertEquals(listOf("old"), IdeaLibraryQuery.visible(list, "", IdeaFilters.NONE, IdeaQuickFilter.ARCHIVED).map { it.id })
        assertEquals(listOf("fresh", "mid", "old"), IdeaLibraryQuery.visible(list, "", IdeaFilters.NONE, IdeaQuickFilter.RECENT).map { it.id })
    }

    @Test
    fun useInProject_copiesTitleDescriptionSectionsAndTags() {
        val idea = sampleIdea(
            title = "Un hombre que nunca puede mentir",
            description = "Premisa breve",
            tags = listOf("villano"),
            sections = listOf(
                section("s1", "i1", "Personalidad", "Recto hasta el dolor", 0),
                section("s2", "i1", "Vacía", "", 1)
            )
        )
        assertEquals("Un hombre que nunca puede mentir", IdeaToNote.titleOf(idea))
        val body = IdeaToNote.bodyOf(idea)
        assertTrue(body.contains("Premisa breve"))
        assertTrue(body.contains("Personalidad"))
        assertTrue(body.contains("Recto hasta el dolor"))
        assertTrue(body.contains("#villano"))
        assertEquals("Idea", IdeaToNote.titleOf(sampleIdea(title = "  ")))
    }

    @Test
    fun copyNoteGuard_blocksRapidRepeat() {
        assertTrue(NoteCopyGuard.allow(null, null, 0, "n1", "p2", 1_000))
        assertFalse(NoteCopyGuard.allow("n1", "p2", 1_000, "n1", "p2", 1_000 + 400))
        assertTrue(NoteCopyGuard.allow("n1", "p2", 1_000, "n1", "p2", 1_000 + NoteCopyGuard.WINDOW_MS))
        assertTrue(NoteCopyGuard.allow("n1", "p2", 1_000, "n1", "p3", 1_100))
    }

    @Test
    fun backup_roundTripKeepsLibraryData() {
        val idea = sampleIdea(
            title = "Canción \"secreta\"",
            description = "Línea\ncon salto",
            category = IdeaCategory.DIALOGUE,
            status = IdeaStatus.USED,
            favorite = true,
            tags = listOf("shonen", "villano"),
            sections = listOf(section("s1", "i1", "Frase / diálogo", "Nunca miento", 0))
        )
        val json = LibraryBackup.encode(LibraryBackupFile(exportedAt = 99, ideas = listOf(idea)))
        assertTrue(json.contains("\"format\":\"storyvault-library\""))
        val decoded = LibraryBackup.decode(json)
        assertNotNull(decoded)
        val back = decoded!!.ideas.single()
        assertEquals(idea.title, back.title)
        assertEquals(idea.description, back.description)
        assertEquals(IdeaCategory.DIALOGUE, back.category)
        assertEquals(IdeaStatus.USED, back.status)
        assertTrue(back.favorite)
        assertEquals(listOf("shonen", "villano"), back.tags)
        assertEquals("Frase / diálogo", back.sections.single().name)
        assertEquals("Nunca miento", back.sections.single().content)
        assertNull(LibraryBackup.decode("""{"format":"otro","version":1,"ideas":[]}"""))
    }

    @Test
    fun import_keepsExisting_newIdsOnConflict_skipsObviousDuplicates() {
        val existing = sampleIdea(id = "same", title = "Original", description = "A")
        val duplicate = sampleIdea(id = "other", title = "Original", description = "A")
        val conflict = sampleIdea(id = "same", title = "Otra idea", description = "B")
        val fresh = sampleIdea(id = "new", title = "Nueva", description = "C")
        val ids = mutableListOf("gen-1", "gen-2", "gen-3")
        val result = LibraryBackup.merge(
            existing = listOf(existing),
            incoming = listOf(duplicate, conflict, fresh),
            newId = { ids.removeAt(0) },
            now = 50
        )
        assertEquals(1, result.skippedDuplicates)
        assertEquals(1, result.remappedIds)
        assertEquals(2, result.imported.size)
        assertTrue(result.imported.none { it.id == "same" && it.title == "Otra idea" })
        assertTrue(result.imported.any { it.title == "Otra idea" && it.id != "same" })
        assertTrue(result.imported.any { it.id == "new" && it.title == "Nueva" })
    }

    @Test
    fun migration_3_4_isAdditiveAndDoesNotCreateUndeclaredIdeaIndexes() {
        assertEquals(3, MIGRATION_3_4.startVersion)
        assertEquals(4, MIGRATION_3_4.endVersion)
        val statements = RoomSchemaTestSupport.captureExecSql(MIGRATION_3_4)
        val sql = statements.joinToString("\n")
        assertTrue(statements.any { it.contains("CREATE TABLE") && it.contains("`ideas`") })
        assertTrue(statements.any { it.contains("CREATE TABLE") && it.contains("`idea_sections`") })
        assertTrue(sql.contains("`index_idea_sections_ideaId`"))
        assertTrue(sql.contains("`index_idea_sections_ideaId_sortOrder`"))
        assertFalse(sql.contains("index_ideas_category"))
        assertFalse(sql.contains("index_ideas_status"))
        assertFalse(sql.contains("index_ideas_updatedAt"))
        assertFalse(sql.contains("DROP TABLE `projects`"))
        assertFalse(sql.contains("DROP TABLE `events`"))
        assertFalse(sql.contains("ALTER TABLE `events`"))
        assertFalse(sql.contains("ALTER TABLE `projects`"))
    }

    private fun sampleIdea(
        id: String = "i1",
        title: String = "Idea",
        description: String = "",
        category: IdeaCategory = IdeaCategory.FREE,
        status: IdeaStatus = IdeaStatus.IDEA,
        favorite: Boolean = false,
        tags: List<String> = emptyList(),
        createdAt: Long = 1,
        updatedAt: Long = 1,
        sections: List<IdeaSection> = emptyList()
    ) = Idea(
        id = id,
        title = title,
        description = description,
        category = category,
        status = status,
        favorite = favorite,
        tags = tags,
        createdAt = createdAt,
        updatedAt = updatedAt,
        sections = sections
    )

    private fun section(
        id: String,
        ideaId: String,
        name: String,
        content: String,
        order: Int,
        custom: Boolean = false
    ) = IdeaSection(id, ideaId, name, content, order, custom)
}
