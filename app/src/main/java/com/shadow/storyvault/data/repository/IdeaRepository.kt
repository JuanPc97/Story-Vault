package com.shadow.storyvault.data.repository

import androidx.room.withTransaction
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.toEntity
import com.shadow.storyvault.data.model.toModel
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaSeed
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.domain.IdeaTemplates
import com.shadow.storyvault.domain.IdeaToNote
import com.shadow.storyvault.domain.LibraryBackup
import com.shadow.storyvault.domain.LibraryBackupFile
import com.shadow.storyvault.domain.LibraryImportResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class IdeaRepository(private val db: StoryVaultDatabase) {
    private val ideas = db.ideaDao()
    private val sections = db.ideaSectionDao()
    private val notes = db.noteDao()

    fun observeIdeas(): Flow<List<Idea>> = combine(
        ideas.observeAll(),
        sections.observeAll()
    ) { ideaList, sectionList ->
        val byIdea = sectionList.groupBy { it.ideaId }
        ideaList.map { entity ->
            entity.toModel(byIdea[entity.id].orEmpty().map { it.toModel() })
        }
    }

    fun observeIdea(id: String): Flow<Idea?> {
        if (id.isBlank()) return flowOf(null)
        return combine(
            ideas.observeById(id),
            sections.observeForIdea(id)
        ) { entity, sectionList ->
            entity?.toModel(sectionList.map { it.toModel() })
        }
    }

    suspend fun getIdea(id: String): Idea? {
        val entity = ideas.getById(id) ?: return null
        return entity.toModel(sections.getForIdea(id).map { it.toModel() })
    }

    suspend fun getAllIdeas(): List<Idea> {
        val sectionList = sections.getAll().groupBy { it.ideaId }
        return ideas.getAll().map { entity ->
            entity.toModel(sectionList[entity.id].orEmpty().map { it.toModel() })
        }
    }

    suspend fun createIdea(category: IdeaCategory): String =
        createPreparedIdea(IdeaSeed(title = "", description = "", category = category))

    suspend fun createPreparedIdea(seed: IdeaSeed): String {
        val id = newId()
        val now = now()
        val idea = Idea(
            id = id,
            title = seed.title,
            description = seed.description,
            category = seed.category,
            status = IdeaStatus.IDEA,
            favorite = false,
            tags = seed.tags,
            createdAt = now,
            updatedAt = now,
            sections = IdeaTemplates.sectionsFor(seed.category, id, ::newId)
        )
        upsertIdea(idea, touch = false)
        return id
    }

    suspend fun upsertIdea(idea: Idea, touch: Boolean = true) {
        val stored = if (touch) idea.copy(updatedAt = now()) else idea
        db.withTransaction {
            ideas.upsert(stored.toEntity())
            sections.deleteForIdea(stored.id)
            if (stored.sections.isNotEmpty()) {
                sections.upsertAll(stored.sections.map { it.copy(ideaId = stored.id).toEntity() })
            }
        }
    }

    suspend fun deleteIdea(id: String) {
        ideas.deleteById(id)
    }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        ideas.setFavorite(id, favorite)
    }

    suspend fun useInProject(ideaId: String, projectId: String): String? {
        val idea = getIdea(ideaId) ?: return null
        return copyIdeaAsNote(idea, projectId)
    }

    suspend fun copyIdeaAsNote(idea: Idea, projectId: String): String {
        val timestamp = now()
        val id = newId()
        notes.upsert(
            Note(
                id = id,
                projectId = projectId,
                title = IdeaToNote.titleOf(idea),
                text = IdeaToNote.bodyOf(idea),
                canvasX = null,
                canvasY = null,
                createdAt = timestamp,
                updatedAt = timestamp
            ).toEntity()
        )
        db.projectDao().touch(projectId, timestamp)
        return id
    }

    suspend fun copyNoteToProject(noteId: String, destProjectId: String): String? {
        val source = notes.getById(noteId)?.toModel() ?: return null
        val timestamp = now()
        val id = newId()
        notes.upsert(
            Note(
                id = id,
                projectId = destProjectId,
                title = source.title,
                text = source.text,
                canvasX = null,
                canvasY = null,
                createdAt = timestamp,
                updatedAt = timestamp
            ).toEntity()
        )
        db.projectDao().touch(destProjectId, timestamp)
        return id
    }

    suspend fun exportBackup(now: Long = now()): String {
        val file = LibraryBackupFile(
            exportedAt = now,
            ideas = getAllIdeas()
        )
        return LibraryBackup.encode(file)
    }

    suspend fun importBackup(raw: String, now: Long = now()): LibraryImportResult? {
        val decoded = LibraryBackup.decode(raw) ?: return null
        val result = LibraryBackup.merge(getAllIdeas(), decoded.ideas, ::newId, now)
        if (result.imported.isEmpty()) return result
        db.withTransaction {
            result.imported.forEach { idea ->
                ideas.upsert(idea.toEntity())
                if (idea.sections.isNotEmpty()) {
                    sections.upsertAll(idea.sections.map { it.toEntity() })
                }
            }
        }
        return result
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
        fun now(): Long = System.currentTimeMillis()
    }
}
