package com.shadow.storyvault.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.shadow.storyvault.data.local.entity.ActEntity
import com.shadow.storyvault.data.local.entity.CharacterEntity
import com.shadow.storyvault.data.local.entity.CharacterRelationshipEntity
import com.shadow.storyvault.data.local.entity.ConnectionEntity
import com.shadow.storyvault.data.local.entity.EventCharacterCrossRef
import com.shadow.storyvault.data.local.entity.EventEntity
import com.shadow.storyvault.data.local.entity.EventStoryLineCrossRef
import com.shadow.storyvault.data.local.entity.NoteEntity
import com.shadow.storyvault.data.local.entity.ProjectEntity
import com.shadow.storyvault.data.local.entity.ProjectSummaryRow
import com.shadow.storyvault.data.local.entity.RelationshipStageEntity
import com.shadow.storyvault.data.local.entity.SecretEntity
import com.shadow.storyvault.data.local.entity.SecretEventEntity
import com.shadow.storyvault.data.local.entity.ScenarioEntity
import com.shadow.storyvault.data.local.entity.ScriptConfigEntity
import com.shadow.storyvault.data.local.entity.StoryLineEntity
import com.shadow.storyvault.data.local.entity.EventRelationEntity
import com.shadow.storyvault.data.local.entity.IdeaEntity
import com.shadow.storyvault.data.local.entity.IdeaSectionEntity
import kotlinx.coroutines.flow.Flow

/*
 * Todas las escrituras usan @Upsert y nunca REPLACE. En SQLite, REPLACE borra la fila y la vuelve
 * a insertar: con claves foráneas ON DELETE CASCADE eso arrastra los cruces que cuelgan de ella
 * (editar un personaje lo quitaba de todos sus acontecimientos).
 */
@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Upsert
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE projects SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, name: String, updatedAt: Long)

    @Query("UPDATE projects SET imagePath = :imagePath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateImage(id: String, imagePath: String?, updatedAt: Long)

    @Query("UPDATE projects SET synopsis = :synopsis, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDetails(id: String, synopsis: String, status: String, updatedAt: Long)

    @Query(
        """
        SELECT p.id AS projectId,
            (SELECT COUNT(*) FROM events e WHERE e.projectId = p.id) AS events,
            (SELECT COUNT(*) FROM events e WHERE e.projectId = p.id AND e.developmentText != '') AS written,
            (SELECT COUNT(*) FROM characters c WHERE c.projectId = p.id) AS characters,
            (SELECT COUNT(*) FROM scenarios s WHERE s.projectId = p.id) AS scenarios,
            (SELECT COUNT(*) FROM notes n WHERE n.projectId = p.id) AS notes,
            (SELECT e.title FROM events e WHERE e.projectId = p.id ORDER BY e.updatedAt DESC, e.temporalOrder DESC LIMIT 1) AS lastEvent
        FROM projects p
        """
    )
    fun observeSummaries(): Flow<List<ProjectSummaryRow>>

    @Query("UPDATE projects SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: String, updatedAt: Long)
}

@Dao
interface ActDao {
    @Query("SELECT * FROM acts WHERE projectId = :projectId ORDER BY `order` ASC")
    fun observe(projectId: String): Flow<List<ActEntity>>

    @Query("SELECT * FROM acts WHERE projectId = :projectId ORDER BY `order` ASC")
    suspend fun getAll(projectId: String): List<ActEntity>

    @Upsert
    suspend fun upsert(entity: ActEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ActEntity>)

    @Update
    suspend fun update(entity: ActEntity)

    @Query("DELETE FROM acts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE events SET actId = :newActId WHERE actId = :oldActId")
    suspend fun reassignEvents(oldActId: String, newActId: String?)
}

@Dao
interface StoryLineDao {
    @Query("SELECT * FROM story_lines WHERE projectId = :projectId ORDER BY `order` ASC")
    fun observe(projectId: String): Flow<List<StoryLineEntity>>

    @Query("SELECT * FROM story_lines WHERE projectId = :projectId ORDER BY `order` ASC")
    suspend fun getAll(projectId: String): List<StoryLineEntity>

    @Upsert
    suspend fun upsert(entity: StoryLineEntity)

    @Upsert
    suspend fun upsertAll(entities: List<StoryLineEntity>)

    @Query("DELETE FROM story_lines WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE story_lines SET visible = :visible WHERE id = :id")
    suspend fun setVisible(id: String, visible: Boolean)
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters WHERE projectId = :projectId ORDER BY name ASC")
    fun observe(projectId: String): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE id = :id")
    fun observeById(id: String): Flow<CharacterEntity?>

    @Query("SELECT * FROM characters WHERE projectId = :projectId ORDER BY name ASC")
    suspend fun getAll(projectId: String): List<CharacterEntity>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getById(id: String): CharacterEntity?

    @Upsert
    suspend fun upsert(entity: CharacterEntity)

    @Upsert
    suspend fun upsertAll(entities: List<CharacterEntity>)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE projectId = :projectId ORDER BY temporalOrder ASC, createdAt ASC, id ASC")
    fun observe(projectId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    fun observeById(id: String): Flow<EventEntity?>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE projectId = :projectId ORDER BY temporalOrder ASC, createdAt ASC, id ASC")
    suspend fun getAll(projectId: String): List<EventEntity>

    @Query("SELECT COALESCE(MAX(temporalOrder), -1) FROM events WHERE projectId = :projectId")
    suspend fun maxTemporalOrder(projectId: String): Int

    @Upsert
    suspend fun upsert(entity: EventEntity)

    @Upsert
    suspend fun upsertAll(entities: List<EventEntity>)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE events SET canvasX = :x, canvasY = :y WHERE id = :id")
    suspend fun updateCanvasPosition(id: String, x: Float, y: Float)

    @Query("UPDATE events SET actId = :actId, updatedAt = :updatedAt WHERE id = :id AND projectId = :projectId")
    suspend fun updateAct(id: String, projectId: String, actId: String, updatedAt: Long)

    /** Reordenar no es editar: no toca `updatedAt`, que alimenta «lo último en lo que trabajaste». */
    @Query("UPDATE events SET temporalOrder = :order WHERE id = :id AND temporalOrder != :order")
    suspend fun updateTemporalOrder(id: String, order: Int)

    @Query("UPDATE events SET scenarioId = NULL, updatedAt = :updatedAt WHERE scenarioId = :scenarioId")
    suspend fun clearScenario(scenarioId: String, updatedAt: Long)
}

@Dao
interface EventStoryLineDao {
    @Query("SELECT * FROM event_story_lines")
    fun observeAll(): Flow<List<EventStoryLineCrossRef>>

    @Query(
        """
        SELECT esl.* FROM event_story_lines esl
        INNER JOIN events e ON e.id = esl.eventId
        WHERE e.projectId = :projectId
        """
    )
    fun observeForProject(projectId: String): Flow<List<EventStoryLineCrossRef>>

    @Query(
        """
        SELECT esl.* FROM event_story_lines esl
        INNER JOIN events e ON e.id = esl.eventId
        WHERE e.projectId = :projectId
        """
    )
    suspend fun getForProject(projectId: String): List<EventStoryLineCrossRef>

    @Query("SELECT * FROM event_story_lines WHERE eventId = :eventId")
    fun observeForEvent(eventId: String): Flow<List<EventStoryLineCrossRef>>

    @Query("SELECT storyLineId FROM event_story_lines WHERE eventId = :eventId")
    suspend fun storyLineIdsForEvent(eventId: String): List<String>

    @Query("SELECT eventId FROM event_story_lines WHERE storyLineId = :storyLineId")
    suspend fun eventIdsForStoryLine(storyLineId: String): List<String>

    @Upsert
    suspend fun upsert(ref: EventStoryLineCrossRef)

    @Upsert
    suspend fun upsertAll(refs: List<EventStoryLineCrossRef>)

    @Query("DELETE FROM event_story_lines WHERE eventId = :eventId")
    suspend fun deleteForEvent(eventId: String)

    @Query("DELETE FROM event_story_lines WHERE eventId = :eventId AND storyLineId = :storyLineId")
    suspend fun delete(eventId: String, storyLineId: String)
}

@Dao
interface EventCharacterDao {
    @Query(
        """
        SELECT ec.* FROM event_characters ec
        INNER JOIN events e ON e.id = ec.eventId
        WHERE e.projectId = :projectId
        """
    )
    fun observeForProject(projectId: String): Flow<List<EventCharacterCrossRef>>

    @Query(
        """
        SELECT ec.* FROM event_characters ec
        INNER JOIN events e ON e.id = ec.eventId
        WHERE e.projectId = :projectId
        """
    )
    suspend fun getForProject(projectId: String): List<EventCharacterCrossRef>

    @Query("SELECT characterId FROM event_characters WHERE eventId = :eventId")
    suspend fun characterIdsForEvent(eventId: String): List<String>

    @Query("SELECT characterId FROM event_characters WHERE eventId = :eventId")
    fun observeCharacterIdsForEvent(eventId: String): Flow<List<String>>

    @Query("SELECT eventId FROM event_characters WHERE characterId = :characterId")
    fun observeEventIdsForCharacter(characterId: String): Flow<List<String>>

    @Upsert
    suspend fun upsert(ref: EventCharacterCrossRef)

    @Upsert
    suspend fun upsertAll(refs: List<EventCharacterCrossRef>)

    @Query("DELETE FROM event_characters WHERE eventId = :eventId")
    suspend fun deleteForEvent(eventId: String)

    @Query("DELETE FROM event_characters WHERE characterId = :characterId")
    suspend fun deleteForCharacter(characterId: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observe(projectId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: String): NoteEntity?

    @Upsert
    suspend fun upsert(entity: NoteEntity)

    @Upsert
    suspend fun upsertAll(entities: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE notes SET canvasX = :x, canvasY = :y, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCanvasPosition(id: String, x: Float, y: Float, updatedAt: Long)
}

@Dao
interface ConnectionDao {
    @Query("SELECT * FROM connections WHERE projectId = :projectId")
    fun observe(projectId: String): Flow<List<ConnectionEntity>>

    @Query("SELECT * FROM connections WHERE projectId = :projectId")
    suspend fun getAll(projectId: String): List<ConnectionEntity>

    @Query(
        """
        SELECT * FROM connections
        WHERE sourceEventId = :eventId OR targetEventId = :eventId
        """
    )
    suspend fun getForEvent(eventId: String): List<ConnectionEntity>

    @Upsert
    suspend fun upsert(entity: ConnectionEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ConnectionEntity>)

    @Query("DELETE FROM connections WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM connections WHERE sourceEventId = :eventId OR targetEventId = :eventId")
    suspend fun deleteForEvent(eventId: String)
}

@Dao
interface CharacterRelationshipDao {
    @Query("SELECT * FROM character_relationships WHERE projectId = :projectId")
    fun observe(projectId: String): Flow<List<CharacterRelationshipEntity>>

    @Query(
        """
        SELECT * FROM character_relationships
        WHERE characterAId = :characterId OR characterBId = :characterId
        """
    )
    fun observeForCharacter(characterId: String): Flow<List<CharacterRelationshipEntity>>

    @Upsert
    suspend fun upsert(entity: CharacterRelationshipEntity)

    @Upsert
    suspend fun upsertAll(entities: List<CharacterRelationshipEntity>)

    @Query("DELETE FROM character_relationships WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM character_relationships WHERE characterAId = :characterId OR characterBId = :characterId")
    suspend fun deleteForCharacter(characterId: String)
}

@Dao
interface ScenarioDao {
    @Query("SELECT * FROM scenarios WHERE projectId = :projectId ORDER BY name ASC")
    fun observe(projectId: String): Flow<List<ScenarioEntity>>

    @Query("SELECT * FROM scenarios WHERE id = :id")
    fun observeById(id: String): Flow<ScenarioEntity?>

    @Query("SELECT * FROM scenarios WHERE projectId = :projectId ORDER BY name ASC")
    suspend fun getAll(projectId: String): List<ScenarioEntity>

    @Query("SELECT * FROM scenarios WHERE id = :id")
    suspend fun getById(id: String): ScenarioEntity?

    @Upsert
    suspend fun upsert(entity: ScenarioEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ScenarioEntity>)

    @Query("DELETE FROM scenarios WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EventRelationDao {
    @Query("SELECT * FROM event_relations WHERE projectId = :projectId")
    fun observe(projectId: String): Flow<List<EventRelationEntity>>

    @Query("SELECT * FROM event_relations WHERE projectId = :projectId")
    suspend fun getAll(projectId: String): List<EventRelationEntity>

    @Query(
        """
        SELECT * FROM event_relations
        WHERE sourceEventId = :eventId OR targetEventId = :eventId
        """
    )
    suspend fun getForEvent(eventId: String): List<EventRelationEntity>

    @Query(
        """
        SELECT * FROM event_relations
        WHERE sourceEventId = :eventId OR targetEventId = :eventId
        """
    )
    fun observeForEvent(eventId: String): Flow<List<EventRelationEntity>>

    @Query(
        """
        SELECT * FROM event_relations
        WHERE sourceEventId = :sourceEventId AND targetEventId = :targetEventId
        LIMIT 1
        """
    )
    suspend fun findPair(sourceEventId: String, targetEventId: String): EventRelationEntity?

    @Upsert
    suspend fun upsert(entity: EventRelationEntity)

    @Upsert
    suspend fun upsertAll(entities: List<EventRelationEntity>)

    @Query("DELETE FROM event_relations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM event_relations WHERE sourceEventId = :eventId OR targetEventId = :eventId")
    suspend fun deleteForEvent(eventId: String)
}

@Dao
interface RelationshipStageDao {
    @Query(
        """
        SELECT s.* FROM relationship_stages s
        INNER JOIN character_relationships r ON r.id = s.relationshipId
        WHERE r.projectId = :projectId
        ORDER BY s.relationshipId, s.sortOrder
        """
    )
    fun observe(projectId: String): Flow<List<RelationshipStageEntity>>

    @Query("SELECT * FROM relationship_stages WHERE relationshipId = :relationshipId ORDER BY sortOrder")
    suspend fun getFor(relationshipId: String): List<RelationshipStageEntity>

    @Query("SELECT * FROM relationship_stages WHERE eventId IN (:eventIds)")
    suspend fun getForEvents(eventIds: List<String>): List<RelationshipStageEntity>

    @Upsert
    suspend fun upsertAll(entities: List<RelationshipStageEntity>)

    @Query("DELETE FROM relationship_stages WHERE relationshipId = :relationshipId")
    suspend fun deleteFor(relationshipId: String)
}

@Dao
interface SecretDao {
    @Query("SELECT * FROM secrets WHERE projectId = :projectId ORDER BY createdAt ASC, id ASC")
    fun observe(projectId: String): Flow<List<SecretEntity>>

    @Query(
        """
        SELECT se.* FROM secret_events se
        INNER JOIN secrets s ON s.id = se.secretId
        WHERE s.projectId = :projectId
        """
    )
    fun observeLinks(projectId: String): Flow<List<SecretEventEntity>>

    @Query("SELECT * FROM secret_events WHERE eventId IN (:eventIds)")
    suspend fun linksForEvents(eventIds: List<String>): List<SecretEventEntity>

    @Upsert
    suspend fun upsert(entity: SecretEntity)

    @Upsert
    suspend fun upsertLinks(entities: List<SecretEventEntity>)

    @Query("DELETE FROM secret_events WHERE secretId = :secretId")
    suspend fun deleteLinks(secretId: String)

    @Query("DELETE FROM secrets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ScriptConfigDao {
    @Query("SELECT * FROM script_configs WHERE projectId = :projectId")
    fun observe(projectId: String): Flow<ScriptConfigEntity?>

    @Query("SELECT * FROM script_configs WHERE projectId = :projectId")
    suspend fun get(projectId: String): ScriptConfigEntity?

    @Upsert
    suspend fun upsert(entity: ScriptConfigEntity)
}

@Dao
interface IdeaDao {
    @Query("SELECT * FROM ideas ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<IdeaEntity>>

    @Query("SELECT * FROM ideas WHERE id = :id")
    fun observeById(id: String): Flow<IdeaEntity?>

    @Query("SELECT * FROM ideas WHERE id = :id")
    suspend fun getById(id: String): IdeaEntity?

    @Query("SELECT * FROM ideas ORDER BY updatedAt DESC")
    suspend fun getAll(): List<IdeaEntity>

    @Upsert
    suspend fun upsert(entity: IdeaEntity)

    @Upsert
    suspend fun upsertAll(entities: List<IdeaEntity>)

    @Query("DELETE FROM ideas WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE ideas SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)
}

@Dao
interface IdeaSectionDao {
    @Query("SELECT * FROM idea_sections ORDER BY ideaId ASC, sortOrder ASC")
    fun observeAll(): Flow<List<IdeaSectionEntity>>

    @Query("SELECT * FROM idea_sections WHERE ideaId = :ideaId ORDER BY sortOrder ASC")
    fun observeForIdea(ideaId: String): Flow<List<IdeaSectionEntity>>

    @Query("SELECT * FROM idea_sections WHERE ideaId = :ideaId ORDER BY sortOrder ASC")
    suspend fun getForIdea(ideaId: String): List<IdeaSectionEntity>

    @Query("SELECT * FROM idea_sections ORDER BY ideaId ASC, sortOrder ASC")
    suspend fun getAll(): List<IdeaSectionEntity>

    @Upsert
    suspend fun upsert(entity: IdeaSectionEntity)

    @Upsert
    suspend fun upsertAll(entities: List<IdeaSectionEntity>)

    @Query("DELETE FROM idea_sections WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM idea_sections WHERE ideaId = :ideaId")
    suspend fun deleteForIdea(ideaId: String)
}
