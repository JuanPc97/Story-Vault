package com.shadow.storyvault.data.repository

import androidx.room.withTransaction
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.local.entity.EventCharacterCrossRef
import com.shadow.storyvault.data.local.entity.EventStoryLineCrossRef
import com.shadow.storyvault.data.local.entity.SecretEventEntity
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.ProjectSummary
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.SecretLink
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.data.model.toEntity
import com.shadow.storyvault.data.model.toModel
import com.shadow.storyvault.domain.CanvasPlacement
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.DeletedEventsSnapshot
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EditDiff
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventOrder
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventRelations
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NoteToEvent
import com.shadow.storyvault.domain.ProjectSearch
import com.shadow.storyvault.domain.ProjectSearchResults
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.SecretRole
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette
import com.shadow.storyvault.domain.TemporalOrder
import com.shadow.storyvault.domain.guide.GuideConversion
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.LaboratoryConversion
import com.shadow.storyvault.domain.guide.LaboratoryStory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    private val stages = db.relationshipStageDao()
    private val secrets = db.secretDao()

    fun observeProjects(): Flow<List<Project>> =
        projects.observeAll().map { list -> list.map { it.toModel() } }

    fun observeProjectSummaries(): Flow<Map<String, ProjectSummary>> =
        projects.observeSummaries().map { rows -> rows.associate { it.projectId to it.toModel() } }

    fun observeRelationshipStages(projectId: String): Flow<List<RelationshipStage>> =
        stages.observe(projectId).map { list -> list.map { it.toModel() } }

    fun observeSecrets(projectId: String): Flow<List<Secret>> = combine(
        secrets.observe(projectId),
        secrets.observeLinks(projectId)
    ) { list, links ->
        val bySecret = links.groupBy { it.secretId }
        list.map { it.toModel(bySecret[it.id].orEmpty()) }
    }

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
                relationshipList = blueprint.characterRelationships,
                scenarioList = blueprint.scenarios,
                relationList = blueprint.relations,
                scriptConfig = ScriptConfig.NARRATIVE
            )
        }
        return blueprint.project.id
    }

    suspend fun createProjectFromLaboratory(story: LaboratoryStory): String {
        val blueprint = LaboratoryConversion.blueprint(story)
        db.withTransaction {
            insertDemoBundle(
                project = blueprint.project,
                actList = blueprint.acts,
                lineList = blueprint.storyLines,
                characterList = blueprint.characters,
                eventList = blueprint.events,
                noteList = blueprint.notes,
                connectionList = emptyList(),
                relationshipList = blueprint.characterRelationships,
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

    suspend fun updateProjectDetails(id: String, synopsis: String, status: ProjectStatus) {
        projects.updateDetails(id, synopsis, status.id, now())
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
        db.withTransaction {
            val all = acts.getAll(projectId)
            val remaining = all.filter { it.id != actId }
            if (remaining.isEmpty()) return@withTransaction
            // Los acontecimientos pasan al acto anterior (o al siguiente si era el primero).
            val index = all.indexOfFirst { it.id == actId }
            val fallback = (all.getOrNull(index - 1) ?: remaining.first()).id
            acts.reassignEvents(actId, fallback)
            acts.deleteById(actId)
            remaining.forEachIndexed { i, entity -> acts.upsert(entity.copy(order = i)) }
            touchProject(projectId)
        }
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

    /** Guardado del editor: no resucita una ficha borrada ni pisa la imagen, que va por su cuenta. */
    suspend fun saveCharacterContent(character: Character) {
        db.withTransaction {
            val current = characters.getById(character.id) ?: return@withTransaction
            val next = character.copy(imagePath = current.imagePath).toEntity()
            if (next == current) return@withTransaction
            characters.upsert(next)
            touchProject(character.projectId)
        }
    }

    suspend fun setCharacterImage(id: String, imagePath: String?) {
        db.withTransaction {
            val current = characters.getById(id) ?: return@withTransaction
            characters.upsert(current.copy(imagePath = imagePath))
            touchProject(current.projectId)
        }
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

    suspend fun saveScenarioContent(scenario: Scenario) {
        db.withTransaction {
            val current = scenarios.getById(scenario.id) ?: return@withTransaction
            if (current.name == scenario.name && current.description == scenario.description) return@withTransaction
            scenarios.upsert(
                current.copy(name = scenario.name, description = scenario.description, updatedAt = now())
            )
            touchProject(scenario.projectId)
        }
    }

    suspend fun setScenarioImage(id: String, imagePath: String?) {
        db.withTransaction {
            val current = scenarios.getById(id) ?: return@withTransaction
            scenarios.upsert(current.copy(imagePath = imagePath, updatedAt = now()))
            touchProject(current.projectId)
        }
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

    /** Guarda la relación y sustituye sus etapas en una sola operación. */
    suspend fun saveRelationship(rel: CharacterRelationship, newStages: List<RelationshipStage>) {
        db.withTransaction {
            relationships.upsert(rel.toEntity())
            stages.deleteFor(rel.id)
            stages.upsertAll(
                newStages.mapIndexed { index, stage ->
                    stage.copy(relationshipId = rel.id, order = index).toEntity()
                }
            )
            touchProject(rel.projectId)
        }
    }

    suspend fun saveSecret(secret: Secret) {
        db.withTransaction {
            secrets.upsert(secret.copy(updatedAt = now()).toEntity())
            secrets.deleteLinks(secret.id)
            secrets.upsertLinks(
                secret.links.distinctBy { it.eventId }
                    .map { SecretEventEntity(secret.id, it.eventId, it.role.id, it.note) }
            )
            touchProject(secret.projectId)
        }
    }

    suspend fun deleteSecret(projectId: String, id: String) {
        secrets.deleteById(id)
        touchProject(projectId)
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
        storyLineId: String? = null,
        title: String? = null
    ): String {
        return db.withTransaction {
            val timestamp = now()
            val id = newId()
            val types = EventTypeKind.fromIds(typeIds)
            val category = types.firstOrNull()?.suggestedCategory ?: EventCategory.NARRATIVE
            val eventTitle = title?.trim()?.ifBlank { null }
                ?: types.firstOrNull { it != EventTypeKind.CUSTOM }?.label
                ?: "Nuevo acontecimiento"
            val main = ensureMainStoryLine(projectId)
            val lineIds = listOfNotNull(storyLineId ?: main.id).distinct()
            val current = events.getAll(projectId)
            val actList = acts.getAll(projectId)
            // Sin acto explícito se sigue escribiendo donde termina la historia, no en el Acto I.
            val targetAct = actId ?: current.lastOrNull()?.actId ?: actList.firstOrNull()?.id
            val position = EventOrder.insertionIndex(
                current.map { it.actId },
                actList.map { it.id },
                targetAct
            )
            events.upsert(
                Event(
                    id = id,
                    projectId = projectId,
                    title = eventTitle,
                    summary = "",
                    developmentText = "",
                    eventTypeIds = typeIds.ifEmpty { listOf(EventTypeKind.CUSTOM.id) },
                    category = category,
                    importance = Importance.MEDIUM,
                    actId = targetAct,
                    storyLineIds = lineIds,
                    characterIds = emptyList(),
                    canvasX = canvasX,
                    canvasY = canvasY,
                    temporalOrder = position,
                    durationType = DurationKind.INSTANT,
                    durationStart = null,
                    durationEnd = null,
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    scenarioId = null
                ).toEntity()
            )
            eventStoryLines.upsertAll(lineIds.map { EventStoryLineCrossRef(id, it) })
            writeCompactTemporalOrder(current.map { it.id }.toMutableList().apply { add(position, id) })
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

    /**
     * Guardado del editor. La posición en el lienzo y el orden se leen de la base, porque el
     * borrador puede llevar rato abierto. Si cambia el acto, el acontecimiento se recoloca en él.
     */
    suspend fun saveEventContent(event: Event) {
        db.withTransaction {
            val current = events.getById(event.id) ?: return@withTransaction
            val stored = current.toModel(
                storyLineIds = eventStoryLines.storyLineIdsForEvent(event.id),
                characterIds = eventCharacters.characterIdsForEvent(event.id)
            )
            val next = event.copy(
                canvasX = current.canvasX,
                canvasY = current.canvasY,
                temporalOrder = current.temporalOrder
            ).withSanitizedDuration()
            if (EditDiff.sameEvent(stored, next)) return@withTransaction
            upsertEvent(next)
            val act = event.actId
            if (act != null && act != current.actId) moveEventToAct(event.projectId, event.id, act)
        }
    }

    suspend fun updateEventCanvasPosition(id: String, x: Float, y: Float, projectId: String) {
        events.updateCanvasPosition(id, x, y)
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
            moves.forEach { (id, x, y) -> events.updateCanvasPosition(id, x, y) }
            touchProject(projectId)
        }
    }

    suspend fun setEventsAct(projectId: String, eventIds: List<String>, actId: String) {
        db.withTransaction {
            val timestamp = now()
            eventIds.distinct().forEach { id -> events.updateAct(id, projectId, actId, timestamp) }
            touchProject(projectId)
        }
    }

    /** Lleva un acontecimiento a otro acto y lo coloca al final de ese acto en la cronología. */
    suspend fun moveEventToAct(projectId: String, eventId: String, actId: String) {
        db.withTransaction {
            events.updateAct(eventId, projectId, actId, now())
            val rest = events.getAll(projectId).filter { it.id != eventId }
            val index = EventOrder.insertionIndex(
                rest.map { it.actId },
                acts.getAll(projectId).map { it.id },
                actId
            )
            writeCompactTemporalOrder(rest.map { it.id }.toMutableList().apply { add(index, eventId) })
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
            orderBefore = all.map { it.id },
            secretLinks = secrets.linksForEvents(wanted.toList()).groupBy(
                keySelector = { it.secretId },
                valueTransform = { SecretLink(it.eventId, SecretRole.fromId(it.role), it.note) }
            ),
            stages = stages.getForEvents(wanted.toList()).map { it.toModel() }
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
            restoreSecretLinks(projectId, snapshot)
            restoreStages(projectId, snapshot)
            val order = snapshot.orderBefore.ifEmpty { events.getAll(projectId).map { it.id } }
            writeCompactTemporalOrder(order)
            touchProject(projectId)
        }
    }

    // Entre borrar y deshacer pudo desaparecer el secreto o la relación: solo se restaura lo que aún existe.
    private suspend fun restoreSecretLinks(projectId: String, snapshot: DeletedEventsSnapshot) {
        if (snapshot.secretLinks.isEmpty()) return
        val alive = secrets.observe(projectId).first().map { it.id }.toSet()
        secrets.upsertLinks(
            snapshot.secretLinks.filterKeys { it in alive }.flatMap { (secretId, links) ->
                links.map { SecretEventEntity(secretId, it.eventId, it.role.id, it.note) }
            }
        )
    }

    private suspend fun restoreStages(projectId: String, snapshot: DeletedEventsSnapshot) {
        if (snapshot.stages.isEmpty()) return
        val alive = stages.observe(projectId).first().associateBy { it.id }
        stages.upsertAll(
            snapshot.stages.mapNotNull { stage -> alive[stage.id]?.copy(eventId = stage.eventId) }
        )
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
            scenarios = scenarios.getAll(projectId).map { it.toModel() },
            notes = notes.observe(projectId).first().map { it.toModel() }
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
        idsInOrder.forEachIndexed { index, id -> events.updateTemporalOrder(id, index) }
    }

    suspend fun upsertNote(note: Note) {
        notes.upsert(note.copy(updatedAt = now()).toEntity())
        touchProject(note.projectId)
    }

    suspend fun saveNoteContent(note: Note) {
        db.withTransaction {
            val current = notes.getById(note.id) ?: return@withTransaction
            if (current.title == note.title && current.text == note.text) return@withTransaction
            notes.upsert(current.copy(title = note.title, text = note.text, updatedAt = now()))
            touchProject(note.projectId)
        }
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
        scriptConfig: ScriptConfig = ScriptConfig.NARRATIVE,
        stageList: List<RelationshipStage> = emptyList(),
        secretList: List<Secret> = emptyList()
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
        stages.upsertAll(stageList.map { it.toEntity() })
        secretList.forEach { secret ->
            secrets.upsert(secret.toEntity())
            secrets.upsertLinks(secret.links.map { SecretEventEntity(secret.id, it.eventId, it.role.id, it.note) })
        }
        scriptConfigs.upsert(scriptConfig.toEntity(project.id))
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
        fun now(): Long = System.currentTimeMillis()
    }
}
