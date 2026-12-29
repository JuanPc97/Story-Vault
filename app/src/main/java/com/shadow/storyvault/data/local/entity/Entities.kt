package com.shadow.storyvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val imagePath: String?,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "") val synopsis: String = "",
    @ColumnInfo(defaultValue = "active") val status: String = "active"
)

/** Recuento por proyecto para la estantería. No es una tabla. */
data class ProjectSummaryRow(
    val projectId: String,
    val events: Int,
    val written: Int,
    val characters: Int,
    val scenarios: Int,
    val notes: Int,
    val lastEvent: String?
)

@Entity(
    tableName = "acts",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index(value = ["projectId", "order"])]
)
data class ActEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val order: Int
)

@Entity(
    tableName = "story_lines",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class StoryLineEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val type: String,
    val order: Int,
    val color: Long,
    val visible: Boolean
)

@Entity(
    tableName = "characters",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class CharacterEntity(
    @PrimaryKey val id: String,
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
    @ColumnInfo(defaultValue = "") val backstory: String = ""
)

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"),
        Index(value = ["projectId", "temporalOrder"]),
        Index("scenarioId")
    ]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val summary: String,
    val developmentText: String,
    val eventTypes: String,
    val category: String,
    val importance: Int,
    val actId: String?,
    val canvasX: Float,
    val canvasY: Float,
    val temporalOrder: Int,
    val durationType: String,
    val durationStart: Float?,
    val durationEnd: Float?,
    val createdAt: Long,
    val updatedAt: Long,
    val scenarioId: String? = null,
    val markers: String = ""
)

@Entity(
    tableName = "event_story_lines",
    primaryKeys = ["eventId", "storyLineId"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StoryLineEntity::class,
            parentColumns = ["id"],
            childColumns = ["storyLineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("storyLineId"), Index("eventId")]
)
data class EventStoryLineCrossRef(
    val eventId: String,
    val storyLineId: String
)

@Entity(
    tableName = "event_characters",
    primaryKeys = ["eventId", "characterId"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("characterId"), Index("eventId")]
)
data class EventCharacterCrossRef(
    val eventId: String,
    val characterId: String
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String?,
    val text: String,
    val canvasX: Float?,
    val canvasY: Float?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "connections",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("sourceEventId"), Index("targetEventId")]
)
data class ConnectionEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sourceEventId: String,
    val targetEventId: String,
    val relationshipType: String
)

@Entity(
    tableName = "character_relationships",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("characterAId"), Index("characterBId")]
)
data class CharacterRelationshipEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val characterAId: String,
    val characterBId: String,
    val type: String,
    val description: String?
)

/** Un momento en la evolución de una relación, con el acontecimiento que la cambió si lo hay. */
@Entity(
    tableName = "relationship_stages",
    foreignKeys = [
        ForeignKey(
            entity = CharacterRelationshipEntity::class,
            parentColumns = ["id"],
            childColumns = ["relationshipId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("relationshipId"), Index("eventId")]
)
data class RelationshipStageEntity(
    @PrimaryKey val id: String,
    val relationshipId: String,
    val eventId: String?,
    val label: String,
    val note: String,
    val sortOrder: Int
)

/** Algo que la historia oculta o promete: misterio, anticipación o promesa al lector. */
@Entity(
    tableName = "secrets",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class SecretEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val truth: String,
    val kind: String,
    val createdAt: Long,
    val updatedAt: Long
)

/** Dónde se siembra una pista (`clue`) o se revela la verdad (`reveal`). */
@Entity(
    tableName = "secret_events",
    primaryKeys = ["secretId", "eventId"],
    foreignKeys = [
        ForeignKey(
            entity = SecretEntity::class,
            parentColumns = ["id"],
            childColumns = ["secretId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId")]
)
data class SecretEventEntity(
    val secretId: String,
    val eventId: String,
    val role: String,
    val note: String
)

@Entity(
    tableName = "scenarios",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ScenarioEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val description: String,
    val imagePath: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "event_relations",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("sourceEventId"), Index("targetEventId")]
)
data class EventRelationEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sourceEventId: String,
    val targetEventId: String,
    val relationType: String,
    val label: String?,
    val createdAt: Long
)

@Entity(
    tableName = "script_configs",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ScriptConfigEntity(
    @PrimaryKey val projectId: String,
    val showActs: Boolean,
    val showTitles: Boolean,
    val showDevelopment: Boolean,
    val showSummary: Boolean,
    val showCategory: Boolean,
    val showEventType: Boolean,
    val showCharacters: Boolean,
    val showScenario: Boolean,
    val showRelations: Boolean,
    val showMarkers: Boolean,
    val preset: String
)

@Entity(tableName = "ideas")
data class IdeaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val favorite: Boolean,
    val tags: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "idea_sections",
    foreignKeys = [
        ForeignKey(
            entity = IdeaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ideaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ideaId"), Index(value = ["ideaId", "sortOrder"])]
)
data class IdeaSectionEntity(
    @PrimaryKey val id: String,
    val ideaId: String,
    val name: String,
    val content: String,
    val sortOrder: Int,
    val custom: Boolean
)
