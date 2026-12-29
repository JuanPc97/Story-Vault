package com.shadow.storyvault.data.model

import com.shadow.storyvault.data.local.Converters
import com.shadow.storyvault.data.local.entity.ActEntity
import com.shadow.storyvault.data.local.entity.CharacterEntity
import com.shadow.storyvault.data.local.entity.CharacterRelationshipEntity
import com.shadow.storyvault.data.local.entity.ConnectionEntity
import com.shadow.storyvault.data.local.entity.EventEntity
import com.shadow.storyvault.data.local.entity.EventRelationEntity
import com.shadow.storyvault.data.local.entity.NoteEntity
import com.shadow.storyvault.data.local.entity.ProjectEntity
import com.shadow.storyvault.data.local.entity.ProjectSummaryRow
import com.shadow.storyvault.data.local.entity.RelationshipStageEntity
import com.shadow.storyvault.data.local.entity.SecretEntity
import com.shadow.storyvault.data.local.entity.SecretEventEntity
import com.shadow.storyvault.data.local.entity.ScenarioEntity
import com.shadow.storyvault.data.local.entity.ScriptConfigEntity
import com.shadow.storyvault.data.local.entity.StoryLineEntity
import com.shadow.storyvault.data.local.entity.IdeaEntity
import com.shadow.storyvault.data.local.entity.IdeaSectionEntity
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeDuration
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.ScriptPreset
import com.shadow.storyvault.domain.SecretKind
import com.shadow.storyvault.domain.SecretRole
import com.shadow.storyvault.domain.StoryLineKind

data class Project(
    val id: String,
    val name: String,
    val imagePath: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val synopsis: String = "",
    val status: ProjectStatus = ProjectStatus.ACTIVE
)

data class ProjectSummary(
    val events: Int = 0,
    val written: Int = 0,
    val characters: Int = 0,
    val scenarios: Int = 0,
    val notes: Int = 0,
    val lastEvent: String? = null
)

data class Act(
    val id: String,
    val projectId: String,
    val name: String,
    val order: Int
)

data class StoryLine(
    val id: String,
    val projectId: String,
    val name: String,
    val type: StoryLineKind,
    val order: Int,
    val color: Long,
    val visible: Boolean
)

data class Character(
    val id: String,
    val projectId: String,
    val name: String,
    val imagePath: String?,
    val age: String?,
    val role: String?,
    val description: String,
    val personality: String,
    val goal: String,
    val motivation: String,
    val fear: String,
    val arc: String,
    val notes: String,
    val backstory: String = ""
)

data class Scenario(
    val id: String,
    val projectId: String,
    val name: String,
    val description: String,
    val imagePath: String?,
    val createdAt: Long,
    val updatedAt: Long
)

data class Event(
    val id: String,
    val projectId: String,
    val title: String,
    val summary: String,
    val developmentText: String,
    val eventTypeIds: List<String>,
    val category: EventCategory,
    val importance: Importance,
    val actId: String?,
    val storyLineIds: List<String>,
    val characterIds: List<String>,
    val canvasX: Float,
    val canvasY: Float,
    val temporalOrder: Int,
    val durationType: DurationKind,
    val durationStart: Float?,
    val durationEnd: Float?,
    val createdAt: Long,
    val updatedAt: Long,
    val scenarioId: String? = null,
    val markerIds: List<String> = emptyList()
) {
    val narrativeSpan: Float
        get() = NarrativeDuration.spanOf(durationStart, durationEnd)

    val isDuration: Boolean
        get() = NarrativeDuration.showsAsDuration(durationType, durationStart, durationEnd)

    fun withSanitizedDuration(): Event {
        val (type, start, end) = NarrativeDuration.sanitize(durationType, durationStart, durationEnd)
        return copy(durationType = type, durationStart = start, durationEnd = end)
    }

    companion object {
        val NarrativeOrder: Comparator<Event> =
            compareBy<Event> { it.temporalOrder }.thenBy { it.createdAt }.thenBy { it.id }
    }
}

data class Note(
    val id: String,
    val projectId: String,
    val title: String?,
    val text: String,
    val canvasX: Float?,
    val canvasY: Float?,
    val createdAt: Long,
    val updatedAt: Long
) {
    val isOnCanvas: Boolean get() = canvasX != null && canvasY != null
}

data class Connection(
    val id: String,
    val projectId: String,
    val sourceEventId: String,
    val targetEventId: String,
    val type: ConnectionKind
)

data class EventRelation(
    val id: String,
    val projectId: String,
    val sourceEventId: String,
    val targetEventId: String,
    val type: EventRelationType,
    val label: String?,
    val createdAt: Long
)

data class CharacterRelationship(
    val id: String,
    val projectId: String,
    val characterAId: String,
    val characterBId: String,
    val type: String,
    val description: String?
)

data class RelationshipStage(
    val id: String,
    val relationshipId: String,
    val eventId: String?,
    val label: String,
    val note: String,
    val order: Int
)

data class SecretLink(
    val eventId: String,
    val role: SecretRole,
    val note: String = ""
)

data class Secret(
    val id: String,
    val projectId: String,
    val title: String,
    val truth: String,
    val kind: SecretKind,
    val createdAt: Long,
    val updatedAt: Long,
    val links: List<SecretLink> = emptyList()
) {
    val clueEventIds: List<String> get() = links.filter { it.role == SecretRole.CLUE }.map { it.eventId }
    val revealEventId: String? get() = links.firstOrNull { it.role == SecretRole.REVEAL }?.eventId
}

data class IdeaSection(
    val id: String,
    val ideaId: String,
    val name: String,
    val content: String,
    val order: Int,
    val custom: Boolean
)

data class Idea(
    val id: String,
    val title: String,
    val description: String,
    val category: IdeaCategory,
    val status: IdeaStatus,
    val favorite: Boolean,
    val tags: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
    val sections: List<IdeaSection> = emptyList()
)

fun ProjectEntity.toModel() = Project(
    id, name, imagePath, createdAt, updatedAt, synopsis, ProjectStatus.fromId(status)
)

fun ProjectSummaryRow.toModel() = ProjectSummary(events, written, characters, scenarios, notes, lastEvent)

fun RelationshipStageEntity.toModel() = RelationshipStage(id, relationshipId, eventId, label, note, sortOrder)

fun RelationshipStage.toEntity() = RelationshipStageEntity(id, relationshipId, eventId, label, note, order)

fun SecretEntity.toModel(links: List<SecretEventEntity>) = Secret(
    id = id,
    projectId = projectId,
    title = title,
    truth = truth,
    kind = SecretKind.fromId(kind),
    createdAt = createdAt,
    updatedAt = updatedAt,
    links = links.map { SecretLink(it.eventId, SecretRole.fromId(it.role), it.note) }
)

fun Secret.toEntity() = SecretEntity(id, projectId, title, truth, kind.id, createdAt, updatedAt)

fun ActEntity.toModel() = Act(id, projectId, name, order)

fun StoryLineEntity.toModel() = StoryLine(
    id, projectId, name, StoryLineKind.fromId(type), order, color, visible
)

fun CharacterEntity.toModel() = Character(
    id, projectId, name, imagePath, age, role,
    description, personality, goal, motivation, fear, arc, notes, backstory
)

fun ScenarioEntity.toModel() = Scenario(
    id, projectId, name, description, imagePath, createdAt, updatedAt
)

fun EventEntity.toModel(
    storyLineIds: List<String>,
    characterIds: List<String>
) = Event(
    id = id,
    projectId = projectId,
    title = title,
    summary = summary,
    developmentText = developmentText,
    eventTypeIds = Converters.decodeTypes(eventTypes),
    category = EventCategory.fromId(category),
    importance = Importance.fromLevel(importance),
    actId = actId,
    storyLineIds = storyLineIds,
    characterIds = characterIds,
    canvasX = canvasX,
    canvasY = canvasY,
    temporalOrder = temporalOrder,
    durationType = DurationKind.fromId(durationType),
    durationStart = durationStart,
    durationEnd = durationEnd,
    createdAt = createdAt,
    updatedAt = updatedAt,
    scenarioId = scenarioId,
    markerIds = Converters.decodeTypes(markers)
)

fun NoteEntity.toModel() = Note(id, projectId, title, text, canvasX, canvasY, createdAt, updatedAt)

fun ConnectionEntity.toModel() = Connection(
    id, projectId, sourceEventId, targetEventId, ConnectionKind.fromId(relationshipType)
)

fun EventRelationEntity.toModel() = EventRelation(
    id, projectId, sourceEventId, targetEventId, EventRelationType.fromId(relationType), label, createdAt
)

fun ScriptConfigEntity.toModel() = ScriptConfig(
    showActs = showActs,
    showTitles = showTitles,
    showDevelopment = showDevelopment,
    showSummary = showSummary,
    showCategory = showCategory,
    showEventType = showEventType,
    showCharacters = showCharacters,
    showScenario = showScenario,
    showRelations = showRelations,
    showMarkers = showMarkers,
    preset = ScriptPreset.fromId(preset)
).matchedPreset()

fun CharacterRelationshipEntity.toModel() = CharacterRelationship(
    id, projectId, characterAId, characterBId, type, description
)

fun Project.toEntity() = ProjectEntity(
    id, name, imagePath, createdAt, updatedAt, synopsis, status.id
)

fun Act.toEntity() = ActEntity(id, projectId, name, order)

fun StoryLine.toEntity() = StoryLineEntity(
    id, projectId, name, type.id, order, color, visible
)

fun Character.toEntity() = CharacterEntity(
    id, projectId, name, imagePath, age, role,
    description, personality, goal, motivation, fear, arc, notes, backstory
)

fun Scenario.toEntity() = ScenarioEntity(
    id, projectId, name, description, imagePath, createdAt, updatedAt
)

fun Event.toEntity() = EventEntity(
    id = id,
    projectId = projectId,
    title = title,
    summary = summary,
    developmentText = developmentText,
    eventTypes = Converters.encodeTypes(eventTypeIds),
    category = category.id,
    importance = importance.level,
    actId = actId,
    canvasX = canvasX,
    canvasY = canvasY,
    temporalOrder = temporalOrder,
    durationType = durationType.id,
    durationStart = durationStart,
    durationEnd = durationEnd,
    createdAt = createdAt,
    updatedAt = updatedAt,
    scenarioId = scenarioId,
    markers = Converters.encodeTypes(markerIds)
)

fun Note.toEntity() = NoteEntity(id, projectId, title, text, canvasX, canvasY, createdAt, updatedAt)

fun Connection.toEntity() = ConnectionEntity(
    id, projectId, sourceEventId, targetEventId, type.id
)

fun EventRelation.toEntity() = EventRelationEntity(
    id, projectId, sourceEventId, targetEventId, type.id, label, createdAt
)

fun ScriptConfig.toEntity(projectId: String) = ScriptConfigEntity(
    projectId = projectId,
    showActs = showActs,
    showTitles = showTitles,
    showDevelopment = showDevelopment,
    showSummary = showSummary,
    showCategory = showCategory,
    showEventType = showEventType,
    showCharacters = showCharacters,
    showScenario = showScenario,
    showRelations = showRelations,
    showMarkers = showMarkers,
    preset = preset.id
)

fun CharacterRelationship.toEntity() = CharacterRelationshipEntity(
    id, projectId, characterAId, characterBId, type, description
)

fun IdeaEntity.toModel(sections: List<IdeaSection>) = Idea(
    id = id,
    title = title,
    description = description,
    category = IdeaCategory.fromId(category),
    status = IdeaStatus.fromId(status),
    favorite = favorite,
    tags = Converters.decodeTypes(tags),
    createdAt = createdAt,
    updatedAt = updatedAt,
    sections = sections.sortedBy { it.order }
)

fun IdeaSectionEntity.toModel() = IdeaSection(
    id, ideaId, name, content, sortOrder, custom
)

fun Idea.toEntity() = IdeaEntity(
    id = id,
    title = title,
    description = description,
    category = category.id,
    status = status.id,
    favorite = favorite,
    tags = Converters.encodeTypes(tags),
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun IdeaSection.toEntity() = IdeaSectionEntity(
    id = id,
    ideaId = ideaId,
    name = name,
    content = content,
    sortOrder = order,
    custom = custom
)
