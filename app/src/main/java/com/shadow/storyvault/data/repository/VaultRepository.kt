package com.shadow.storyvault.data.repository

import androidx.room.withTransaction
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.local.entity.EventCharacterCrossRef
import com.shadow.storyvault.data.local.entity.EventStoryLineCrossRef
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.data.model.toEntity
import com.shadow.storyvault.data.model.toModel
import com.shadow.storyvault.domain.CanvasPlacement
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.DeletedEventsSnapshot
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventRelations
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NoteToEvent
import com.shadow.storyvault.domain.ProjectSearch
import com.shadow.storyvault.domain.ProjectSearchResults
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette
import com.shadow.storyvault.domain.TemporalOrder
import com.shadow.storyvault.domain.guide.GuideConversion
import com.shadow.storyvault.domain.guide.GuideSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class VaultRepository(private val db: StoryVaultDatabase) {

    private val projects = db.projectDao()
    private val acts = db.actDao()
    private val storyLines = db.storyLineDao()
    private val characters = db.characterDao()
    private val events = db.eventDao()
    private val eventStoryLines = db.eventStoryLineDao()
    private val eventCharacters = db.eventCharacterDao()
    private val notes = db.noteDao()
    private val connections = db.connectionDao()
    private val relationships = db.characterRelationshipDao()
    private val scenarios = db.scenarioDao()
    private val eventRelations = db.eventRelationDao()
    private val scriptConfigs = db.scriptConfigDao()

    fun observeProjects(): Flow<List<Project>> =
        projects.observeAll().map { list -> list.map { it.toModel() } }

    fun observeProject(id: String): Flow<Project?> =
        projects.observeById(id).map { it?.toModel() }

    fun observeActs(projectId: String): Flow<List<Act>> =
        acts.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeStoryLines(projectId: String): Flow<List<StoryLine>> =
        storyLines.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeCharacters(projectId: String): Flow<List<Character>> =
        characters.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeScenarios(projectId: String): Flow<List<Scenario>> =
        scenarios.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeScenario(id: String): Flow<Scenario?> =
        scenarios.observeById(id).map { it?.toModel() }

    fun observeCharacter(id: String): Flow<Character?> =
        characters.observeById(id).map { it?.toModel() }

    fun observeNotes(projectId: String): Flow<List<Note>> =
        notes.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeNote(id: String): Flow<Note?> =
        notes.observeById(id).map { it?.toModel() }

    fun observeConnections(projectId: String): Flow<List<Connection>> =
        connections.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeEventRelations(projectId: String): Flow<List<EventRelation>> =
        eventRelations.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeScriptConfig(projectId: String): Flow<ScriptConfig> =
        scriptConfigs.observe(projectId).map { entity -> entity?.toModel() ?: ScriptConfig.NARRATIVE }

    fun observeRelationships(projectId: String): Flow<List<CharacterRelationship>> =
        relationships.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeRelationshipsForCharacter(characterId: String): Flow<List<CharacterRelationship>> =
        relationships.observeForCharacter(characterId).map { list -> list.map { it.toModel() } }

    fun observeEventIdsForCharacter(characterId: String): Flow<List<String>> =
        eventCharacters.observeEventIdsForCharacter(characterId)

    fun observeEvents(projectId: String): Flow<List<Event>> = combine(
        events.observe(projectId),
        eventStoryLines.observeForProject(projectId),
        eventCharacters.observeForProject(projectId)
    ) { eventList, slRefs, chRefs ->
        val slByEvent = slRefs.groupBy { it.eventId }
        val chByEvent = chRefs.groupBy { it.eventId }
        eventList.map { entity ->
            entity.toModel(
                storyLineIds = slByEvent[entity.id]?.map { it.storyLineId }.orEmpty(),
                characterIds = chByEvent[entity.id]?.map { it.characterId }.orEmpty()
            )
        }.sortedWith(Event.NarrativeOrder)
    }

    fun observeEvent(id: String): Flow<Event?> {
        if (id.isBlank()) return flowOf(null)
        return combine(
            events.observeById(id),
            eventStoryLines.observeForEvent(id),
            eventCharacters.observeCharacterIdsForEvent(id)
        ) { entity, slRefs, chIds ->
            entity?.toModel(
                storyLineIds = slRefs.map { it.storyLineId },
                characterIds = chIds
            )
        }
    }

    suspend fun createProject(name: String, imagePath: String? = null): String {
        val now = now()
        val projectId = newId()
        insertNewProject(
            Project(projectId, name.trim().ifBlank { "Sin título" }, imagePath, now, now)
        )
        return projectId
    }

    /**
     * Crea un proyecto nuevo a partir de la Guía. No modifica proyectos existentes.
     * Toda la inserción va en una sola transacción: si falla, no queda un proyecto a medias.
     */
    suspend fun createProjectFromGuide(session: GuideSession): String {
        val blueprint = GuideConversion.buildBlueprint(session)
            ?: error("La guía no tiene contenido suficiente para crear un proyecto")
        db.withTransaction {
            insertDemoBundle(
                project = blueprint.project,
                actList = blueprint.acts,
                lineList = blueprint.storyLines,
                characterList = blueprint.characters,
                eventList = blueprint.events,
                noteList = blueprint.notes,
                connectionList = emptyList(),
                relationshipList = emptyList(),
                scenarioList = blueprint.scenarios,
                relationList = blueprint.relations,
                scriptConfig = ScriptConfig.NARRATIVE
            )
        }
        return blueprint.project.id
    }

    private suspend fun insertNewProject(project: Project) {
        projects.upsert(project.toEntity())
        acts.upsertAll(
            listOf("Acto I", "Acto II", "Acto III").mapIndexed { index, name ->
                Act(newId(), project.id, name, index).toEntity()
            }
        )
        storyLines.upsert(
            StoryLine(
                id = newId(),
                projectId = project.id,
                name = "Historia principal",
                type = StoryLineKind.MAIN,
                order = 0,
                color = StoryLinePalette.colorAt(0),
                visible = true
            ).toEntity()
        )
        scriptConfigs.upsert(ScriptConfig.NARRATIVE.toEntity(project.id))
    }

    suspend fun renameProject(id: String, name: String) {
        projects.rename(id, name.trim().ifBlank { "Sin título" }, now())
    }

    suspend fun updateProjectImage(id: String, imagePath: String?) {
        projects.updateImage(id, imagePath, now())
    }

    suspend fun deleteProject(id: String) {
        projects.deleteById(id)
    }

    suspend fun touchProject(id: String) {
        projects.touch(id, now())
    }

    suspend fun upsertAct(act: Act) {
        acts.upsert(act.toEntity())
        touchProject(act.projectId)
    }

    suspend fun addAct(projectId: String, name: String = "Nuevo acto"): String {
        val existing = acts.getAll(projectId)
        val id = newId()
        acts.upsert(Act(id, projectId, name, existing.size).toEntity())
        touchProject(projectId)
        return id
    }

    suspend fun deleteAct(projectId: String, actId: String) {
        val remaining = acts.getAll(projectId).filter { it.id != actId }
        if (remaining.isEmpty()) return
        val fallback = remaining.minBy { it.order }.id
        acts.reassignEvents(actId, fallback)
        acts.deleteById(actId)
        remaining.sortedBy { it.order }.forEachIndexed { index, entity ->
            acts.upsert(entity.copy(order = index))
        }
        touchProject(projectId)
    }

    suspend fun upsertStoryLine(line: StoryLine) {
        storyLines.upsert(line.toEntity())
        touchProject(line.projectId)
    }

    suspend fun addStoryLine(
        projectId: String,
        name: String,
        type: StoryLineKind = StoryLineKind.CUSTOM
    ): String {
        val existing = storyLines.getAll(projectId)
        val id = newId()
        storyLines.upsert(
            StoryLine(
                id = id,
                projectId = projectId,
                name = name.trim().ifBlank { "Nueva línea" },
                type = type,
                order = existing.size,
                color = StoryLinePalette.colorAt(existing.size),
                visible = true
            ).toEntity()
        )
        touchProject(projectId)
        return id
    }

    suspend fun setStoryLineVisible(id: String, visible: Boolean, projectId: String) {
        storyLines.setVisible(id, visible)
        touchProject(projectId)
    }

    suspend fun deleteStoryLine(projectId: String, storyLineId: String) {
        db.withTransaction {
            val all = storyLines.getAll(projectId)
            if (all.size <= 1) return@withTransaction
            val remaining = all.filter { it.id != storyLineId }
            storyLines.deleteById(storyLineId)
            val needsMain = remaining.none { it.type == StoryLineKind.MAIN.id }
            remaining.sortedBy { it.order }.forEachIndexed { index, entity ->
                val promoted = if (needsMain && index == 0) {
                    entity.copy(order = index, type = StoryLineKind.MAIN.id)
                } else {
                    entity.copy(order = index)
                }
                storyLines.upsert(promoted)
            }
            ensureMainStoryLine(projectId)
            touchProject(projectId)
        }
    }

    suspend fun upsertCharacter(character: Character) {
        characters.upsert(character.toEntity())
        touchProject(character.projectId)
    }

    suspend fun createCharacter(projectId: String, name: String = ""): String {
        val id = newId()
        characters.upsert(
            Character(
                id = id,
                projectId = projectId,
                name = name,
                imagePath = null,
                age = null,
                role = null,
                description = "",
                personality = "",
                goal = "",
                motivation = "",
                fear = "",
                arc = "",
                notes = ""
            ).toEntity()
        )
        touchProject(projectId)
        return id
    }

    suspend fun deleteCharacter(projectId: String, characterId: String) {
        eventCharacters.deleteForCharacter(characterId)
        relationships.deleteForCharacter(characterId)
        characters.deleteById(characterId)
        touchProject(projectId)
    }

    suspend fun upsertScenario(scenario: Scenario) {
        scenarios.upsert(scenario.copy(updatedAt = now()).toEntity())
        touchProject(scenario.projectId)
    }

    suspend fun createScenario(projectId: String, name: String = ""): String {
        val timestamp = now()
        val id = newId()
        scenarios.upsert(
            Scenario(
                id = id,
                projectId = projectId,
                name = name,
                description = "",
                imagePath = null,
                createdAt = timestamp,
                updatedAt = timestamp
            ).toEntity()
        )
        touchProject(projectId)
        return id
    }

    suspend fun deleteScenario(projectId: String, scenarioId: String) {
        db.withTransaction {
            events.clearScenario(scenarioId, now())
            scenarios.deleteById(scenarioId)
            touchProject(projectId)
        }
    }

    suspend fun upsertRelationship(rel: CharacterRelationship) {
        relationships.upsert(rel.toEntity())
        touchProject(rel.projectId)
    }

    suspend fun deleteRelationship(projectId: String, id: String) {
        relationships.deleteById(id)
        touchProject(projectId)
    }

    suspend fun createEvent(
        projectId: String,
        typeIds: List<String>,
        canvasX: Float,
        canvasY: Float,
        actId: String? = null,
        storyLineId: String? = null
    ): String {
        return db.withTransaction {
            val timestamp = now()
            val id = newId()
            val types = EventTypeKind.fromIds(typeIds)
            val category = types.firstOrNull()?.suggestedCategory ?: EventCategory.NARRATIVE
            val title = types.firstOrNull()?.label ?: "Nuevo evento"
            val main = ensureMainStoryLine(projectId)
            val lineIds = listOfNotNull(storyLineId ?: main.id).distinct()
            val fallbackAct = actId ?: acts.getAll(projectId).minByOrNull { it.order }?.id
            val order = events.getAll(projectId).size
            events.upsert(
                Event(
                    id = id,
                    projectId = projectId,
                    title = title,
                    summary = "",
                    developmentText = "",
                    eventTypeIds = typeIds.ifEmpty { listOf(EventTypeKind.CUSTOM.id) },
                    category = category,
                    importance = Importance.MEDIUM,
                    actId = fallbackAct,
                    storyLineIds = lineIds,
                    characterIds = emptyList(),
                    canvasX = canvasX,
                    canvasY = canvasY,
                    temporalOrder = order,
                    durationType = DurationKind.INSTANT,
                    durationStart = null,
                    durationEnd = null,
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    scenarioId = null
                ).toEntity()
            )
            eventStoryLines.upsertAll(lineIds.map { EventStoryLineCrossRef(id, it) })
            touchProject(projectId)
            id
        }
    }

    suspend fun upsertEvent(event: Event) {
        db.withTransaction {
            val sanitized = event.withSanitizedDuration().copy(updatedAt = now())
            events.upsert(sanitized.toEntity())
            eventStoryLines.deleteForEvent(sanitized.id)
            if (sanitized.storyLineIds.isNotEmpty()) {
                eventStoryLines.upsertAll(
                    sanitized.storyLineIds.distinct().map { EventStoryLineCrossRef(sanitized.id, it) }
                )
            }
            eventCharacters.deleteForEvent(sanitized.id)
            if (sanitized.characterIds.isNotEmpty()) {
                eventCharacters.upsertAll(
                    sanitized.characterIds.distinct().map { EventCharacterCrossRef(sanitized.id, it) }
                )
            }
            touchProject(sanitized.projectId)
        }
    }

    suspend fun updateEventCanvasPosition(id: String, x: Float, y: Float, projectId: String) {
        events.updateCanvasPosition(id, x, y, now())
        touchProject(projectId)
    }

    suspend fun moveEventOrder(
        projectId: String,
        eventId: String,
        toIndex: Int,
        visibleIds: List<String>? = null
    ) {
        db.withTransaction {
            val ids = events.getAll(projectId).map { it.id }
            val next = if (visibleIds.isNullOrEmpty() || visibleIds.toSet() == ids.toSet()) {
                TemporalOrder.move(ids, eventId, toIndex)
            } else {
                TemporalOrder.moveFiltered(ids, visibleIds, eventId, toIndex)
            }
            if (next == ids) return@withTransaction
            writeCompactTemporalOrder(next)
            touchProject(projectId)
        }
    }

    suspend fun deleteEvent(projectId: String, eventId: String) {
        deleteEvents(projectId, listOf(eventId))
    }

    suspend fun deleteEvents(projectId: String, eventIds: List<String>) {
        val ids = eventIds.distinct().filter { it.isNotBlank() }
        if (ids.isEmpty()) return
        db.withTransaction {
            ids.forEach { eventId ->
                connections.deleteForEvent(eventId)
                eventRelations.deleteForEvent(eventId)
                eventStoryLines.deleteForEvent(eventId)
                eventCharacters.deleteForEvent(eventId)
            }
            events.deleteByIds(ids)
            writeCompactTemporalOrder(events.getAll(projectId).map { it.id })
            touchProject(projectId)
        }
    }

    /**
     * Copia el contenido del evento. No copia id, relaciones, orden exacto ni posición.
     * El duplicado queda justo después en la línea temporal y en un hueco libre del lienzo.
     */
    suspend fun duplicateEvent(
        projectId: String,
        eventId: String,
        cardWidth: Float,
        cardHeight: Float
    ): String? {
        return db.withTransaction {
            val entity = events.getById(eventId) ?: return@withTransaction null
            if (entity.projectId != projectId) return@withTransaction null
            val storyLineIds = eventStoryLines.storyLineIdsForEvent(eventId)
            val characterIds = eventCharacters.characterIdsForEvent(eventId)
            val source = entity.toModel(storyLineIds, characterIds)
            val timestamp = now()
            val newId = newId()
            val all = events.getAll(projectId)
            val occupied = all.map {
                CanvasPlacement.Rect(it.canvasX, it.canvasY, cardWidth, cardHeight)
            }
            val preferredX = source.canvasX + cardWidth * 0.45f
            val (x, y) = CanvasPlacement.findFree(
                preferredX,
                source.canvasY,
                cardWidth,
                cardHeight,
                occupied
            )
            val copy = source.copy(
                id = newId,
                canvasX = x,
                canvasY = y,
                temporalOrder = source.temporalOrder + 1,
                createdAt = timestamp,
                updatedAt = timestamp
            )
            events.upsert(copy.toEntity())
            if (storyLineIds.isNotEmpty()) {
                eventStoryLines.upsertAll(storyLineIds.map { EventStoryLineCrossRef(newId, it) })
            }
            if (characterIds.isNotEmpty()) {
                eventCharacters.upsertAll(characterIds.map { EventCharacterCrossRef(newId, it) })
            }
            writeCompactTemporalOrder(TemporalOrder.insertAfter(all.map { it.id }, eventId, newId))
            touchProject(projectId)
            newId
        }
    }

    /**
     * Duplica varios eventos de forma independiente. No copia EventRelations ni Connections.
     */
    suspend fun duplicateEvents(
        projectId: String,
        eventIds: List<String>,
        cardWidth: Float,
        cardHeight: Float
    ): List<String> {
        val created = mutableListOf<String>()
        eventIds.distinct().forEach { id ->
            duplicateEvent(projectId, id, cardWidth, cardHeight)?.let { created += it }
        }
        return created
    }

    suspend fun updateEventCanvasPositions(
        projectId: String,
        moves: List<Triple<String, Float, Float>>
    ) {
        if (moves.isEmpty()) return
        db.withTransaction {
            val timestamp = now()
            moves.forEach { (id, x, y) ->
                events.updateCanvasPosition(id, x, y, timestamp)
            }
            touchProject(projectId)
        }
    }

    suspend fun setEventsAct(projectId: String, eventIds: List<String>, actId: String) {
        db.withTransaction {
            val timestamp = now()
            eventIds.distinct().forEach { id ->
                val entity = events.getById(id) ?: return@forEach
                if (entity.projectId != projectId) return@forEach
                events.upsert(entity.copy(actId = actId, updatedAt = timestamp))
            }
            touchProject(projectId)
        }
    }

    suspend fun setEventsStoryLine(projectId: String, eventIds: List<String>, storyLineId: String) {
        db.withTransaction {
            val timestamp = now()
            eventIds.distinct().forEach { id ->
                val entity = events.getById(id) ?: return@forEach
                if (entity.projectId != projectId) return@forEach
                events.upsert(entity.copy(updatedAt = timestamp))
                eventStoryLines.deleteForEvent(id)
                eventStoryLines.upsert(EventStoryLineCrossRef(id, storyLineId))
            }
            touchProject(projectId)
        }
    }

    suspend fun getEvents(projectId: String): List<Event> {
        val eventList = events.getAll(projectId)
        val slByEvent = eventStoryLines.getForProject(projectId).groupBy { it.eventId }
        val chByEvent = eventCharacters.getForProject(projectId).groupBy { it.eventId }
        return eventList.map { entity ->
            entity.toModel(
                storyLineIds = slByEvent[entity.id]?.map { it.storyLineId }.orEmpty(),
                characterIds = chByEvent[entity.id]?.map { it.characterId }.orEmpty()
            )
        }.sortedWith(Event.NarrativeOrder)
    }

    suspend fun captureEvents(projectId: String, eventIds: Collection<String>): DeletedEventsSnapshot {
        val wanted = eventIds.toSet()
        val all = getEvents(projectId)
        val selected = all.filter { it.id in wanted }
        val relations = eventRelations.getAll(projectId)
            .map { it.toModel() }
            .filter { it.sourceEventId in wanted || it.targetEventId in wanted }
        val conns = connections.getAll(projectId)
            .map { it.toModel() }
            .filter { it.sourceEventId in wanted || it.targetEventId in wanted }
        return DeletedEventsSnapshot(
            events = selected,
            relations = relations,
            connections = conns,
            orderBefore = all.map { it.id }
        )
    }

    suspend fun restoreDeletedEvents(projectId: String, snapshot: DeletedEventsSnapshot) {
        if (snapshot.events.isEmpty()) return
        db.withTransaction {
            events.upsertAll(snapshot.events.map { it.toEntity() })
            eventStoryLines.upsertAll(
                snapshot.events.flatMap { event ->
                    event.storyLineIds.map { EventStoryLineCrossRef(event.id, it) }
                }
            )
            eventCharacters.upsertAll(
                snapshot.events.flatMap { event ->
                    event.characterIds.map { EventCharacterCrossRef(event.id, it) }
                }
            )
            if (snapshot.relations.isNotEmpty()) {
                eventRelations.upsertAll(snapshot.relations.map { it.toEntity() })
            }
            if (snapshot.connections.isNotEmpty()) {
                connections.upsertAll(snapshot.connections.map { it.toEntity() })
            }
            val order = snapshot.orderBefore.ifEmpty { events.getAll(projectId).map { it.id } }
            writeCompactTemporalOrder(order)
            touchProject(projectId)
        }
    }

    suspend fun writeTemporalOrder(projectId: String, idsInOrder: List<String>) {
        db.withTransaction {
            writeCompactTemporalOrder(idsInOrder)
            touchProject(projectId)
        }
    }

    suspend fun search(projectId: String, query: String): ProjectSearchResults {
        val needle = query.trim()
        if (needle.isEmpty()) return ProjectSearchResults.NONE
        return ProjectSearch.query(
            raw = needle,
            events = getEvents(projectId),
            characters = characters.getAll(projectId).map { it.toModel() },
            scenarios = scenarios.getAll(projectId).map { it.toModel() }
        )
    }

    suspend fun restoreStoryLine(
        line: StoryLine,
        associatedEventIds: List<String>,
        linesBefore: List<StoryLine>
    ) {
        db.withTransaction {
            linesBefore.forEach { storyLines.upsert(it.toEntity()) }
            storyLines.upsert(line.toEntity())
            if (associatedEventIds.isNotEmpty()) {
                eventStoryLines.upsertAll(
                    associatedEventIds.distinct().map { EventStoryLineCrossRef(it, line.id) }
                )
            }
            touchProject(line.projectId)
        }
    }

    suspend fun getEventIdsForStoryLine(storyLineId: String): List<String> =
        eventStoryLines.eventIdsForStoryLine(storyLineId)

    suspend fun getStoryLines(projectId: String): List<StoryLine> =
        storyLines.getAll(projectId).map { it.toModel() }

    suspend fun ensureTimelineIntegrity(projectId: String) {
        db.withTransaction {
            ensureMainStoryLine(projectId)
            val fallbackAct = acts.getAll(projectId).minByOrNull { it.order }?.id
            val timestamp = now()
            events.getAll(projectId).forEach { entity ->
                if (entity.actId == null && fallbackAct != null) {
                    events.upsert(entity.copy(actId = fallbackAct, updatedAt = timestamp))
                }
            }
            writeCompactTemporalOrder(events.getAll(projectId).map { it.id })
        }
    }

    private suspend fun ensureMainStoryLine(projectId: String): StoryLine {
        val existing = storyLines.getAll(projectId)
        existing.find { it.type == StoryLineKind.MAIN.id }?.let { return it.toModel() }
        existing.minByOrNull { it.order }?.let { first ->
            val promoted = first.copy(type = StoryLineKind.MAIN.id)
            storyLines.upsert(promoted)
            return promoted.toModel()
        }
        val created = StoryLine(
            id = newId(),
            projectId = projectId,
            name = "Historia principal",
            type = StoryLineKind.MAIN,
            order = 0,
            color = StoryLinePalette.colorAt(0),
            visible = true
        )
        storyLines.upsert(created.toEntity())
        return created
    }

    private suspend fun writeCompactTemporalOrder(idsInOrder: List<String>) {
        val timestamp = now()
        idsInOrder.forEachIndexed { index, id ->
            events.updateTemporalOrder(id, index, timestamp)
        }
    }

    suspend fun upsertNote(note: Note) {
        notes.upsert(note.copy(updatedAt = now()).toEntity())
        touchProject(note.projectId)
    }

    suspend fun createNote(
        projectId: String,
        title: String? = null,
        text: String = "",
        canvasX: Float? = null,
        canvasY: Float? = null
    ): String {
        val timestamp = now()
        val id = newId()
        notes.upsert(Note(id, projectId, title, text, canvasX, canvasY, timestamp, timestamp).toEntity())
        touchProject(projectId)
        return id
    }

    suspend fun updateNoteCanvasPosition(id: String, x: Float, y: Float, projectId: String) {
        notes.updateCanvasPosition(id, x, y, now())
        touchProject(projectId)
    }

    suspend fun deleteNote(projectId: String, noteId: String) {
        notes.deleteById(noteId)
        touchProject(projectId)
    }

    suspend fun convertNoteToEvent(projectId: String, noteId: String): String? {
        val note = notes.getById(noteId)?.toModel() ?: return null
        val eventId = createEvent(
            projectId = projectId,
            typeIds = listOf(EventTypeKind.CUSTOM.id),
            canvasX = note.canvasX ?: 160f,
            canvasY = note.canvasY ?: 160f
        )
        val entity = events.getById(eventId) ?: return eventId
        val converted = NoteToEvent.content(note.title, note.text)
        val model = entity.toModel(
            storyLineIds = eventStoryLines.storyLineIdsForEvent(eventId),
            characterIds = eventCharacters.characterIdsForEvent(eventId)
        ).copy(
            title = converted.title,
            summary = converted.summary,
            developmentText = converted.developmentText
        )
        upsertEvent(model)
        deleteNote(projectId, noteId)
        return eventId
    }

    suspend fun addConnection(
        projectId: String,
        sourceEventId: String,
        targetEventId: String,
        type: ConnectionKind
    ): String? {
        if (sourceEventId == targetEventId) return null
        val id = newId()
        connections.upsert(
            Connection(id, projectId, sourceEventId, targetEventId, type).toEntity()
        )
        touchProject(projectId)
        return id
    }

    suspend fun deleteConnection(projectId: String, id: String) {
        connections.deleteById(id)
        touchProject(projectId)
    }

    suspend fun addEventRelation(
        projectId: String,
        sourceEventId: String,
        targetEventId: String,
        type: EventRelationType,
        label: String? = null
    ): EventRelation? {
        val known = events.getAll(projectId).map { it.id }.toSet()
        if (!EventRelations.canLink(sourceEventId, targetEventId, known)) return null
        val existing = eventRelations.findPair(sourceEventId, targetEventId)
        val id = existing?.id ?: newId()
        val relation = EventRelation(
            id = id,
            projectId = projectId,
            sourceEventId = sourceEventId,
            targetEventId = targetEventId,
            type = type,
            label = label?.ifBlank { null },
            createdAt = existing?.createdAt ?: now()
        )
        eventRelations.upsert(relation.toEntity())
        touchProject(projectId)
        return relation
    }

    suspend fun updateEventRelation(relation: EventRelation): String? {
        val known = events.getAll(relation.projectId).map { it.id }.toSet()
        if (!EventRelations.canLink(relation.sourceEventId, relation.targetEventId, known)) return null
        eventRelations.upsert(relation.toEntity())
        touchProject(relation.projectId)
        return relation.id
    }

    suspend fun deleteEventRelation(projectId: String, id: String) {
        eventRelations.deleteById(id)
        touchProject(projectId)
    }

    suspend fun ensureScriptConfig(projectId: String, fallback: ScriptConfig = ScriptConfig.NARRATIVE) {
        if (scriptConfigs.get(projectId) != null) return
        scriptConfigs.upsert(fallback.matchedPreset().toEntity(projectId))
    }

    suspend fun setScriptConfig(projectId: String, config: ScriptConfig) {
        scriptConfigs.upsert(config.matchedPreset().toEntity(projectId))
        touchProject(projectId)
    }

    suspend fun seedDemoProject(): String {
        return com.shadow.storyvault.data.demo.DemoProjectFactory.seed(this)
    }

    suspend fun insertDemoBundle(
        project: Project,
        actList: List<Act>,
        lineList: List<StoryLine>,
        characterList: List<Character>,
        eventList: List<Event>,
        noteList: List<Note>,
        connectionList: List<Connection>,
        relationshipList: List<CharacterRelationship>,
        scenarioList: List<Scenario> = emptyList(),
        relationList: List<EventRelation> = emptyList(),
        scriptConfig: ScriptConfig = ScriptConfig.NARRATIVE
    ) {
        projects.upsert(project.toEntity())
        acts.upsertAll(actList.map { it.toEntity() })
        storyLines.upsertAll(lineList.map { it.toEntity() })
        characters.upsertAll(characterList.map { it.toEntity() })
        scenarios.upsertAll(scenarioList.map { it.toEntity() })
        events.upsertAll(eventList.map { it.toEntity() })
        eventStoryLines.upsertAll(
            eventList.flatMap { event ->
                event.storyLineIds.map { EventStoryLineCrossRef(event.id, it) }
            }
        )
        eventCharacters.upsertAll(
            eventList.flatMap { event ->
                event.characterIds.map { EventCharacterCrossRef(event.id, it) }
            }
        )
        notes.upsertAll(noteList.map { it.toEntity() })
        connections.upsertAll(connectionList.map { it.toEntity() })
        relationships.upsertAll(relationshipList.map { it.toEntity() })
        eventRelations.upsertAll(relationList.map { it.toEntity() })
        scriptConfigs.upsert(scriptConfig.toEntity(project.id))
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
        fun now(): Long = System.currentTimeMillis()
    }
}
