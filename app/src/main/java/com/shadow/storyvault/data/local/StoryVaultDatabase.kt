package com.shadow.storyvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shadow.storyvault.data.local.dao.ActDao
import com.shadow.storyvault.data.local.dao.CharacterDao
import com.shadow.storyvault.data.local.dao.CharacterRelationshipDao
import com.shadow.storyvault.data.local.dao.ConnectionDao
import com.shadow.storyvault.data.local.dao.EventCharacterDao
import com.shadow.storyvault.data.local.dao.EventDao
import com.shadow.storyvault.data.local.dao.EventRelationDao
import com.shadow.storyvault.data.local.dao.EventStoryLineDao
import com.shadow.storyvault.data.local.dao.IdeaDao
import com.shadow.storyvault.data.local.dao.IdeaSectionDao
import com.shadow.storyvault.data.local.dao.NoteDao
import com.shadow.storyvault.data.local.dao.ProjectDao
import com.shadow.storyvault.data.local.dao.RelationshipStageDao
import com.shadow.storyvault.data.local.dao.ScenarioDao
import com.shadow.storyvault.data.local.dao.ScriptConfigDao
import com.shadow.storyvault.data.local.dao.SecretDao
import com.shadow.storyvault.data.local.dao.StoryLineDao
import com.shadow.storyvault.data.local.entity.ActEntity
import com.shadow.storyvault.data.local.entity.CharacterEntity
import com.shadow.storyvault.data.local.entity.CharacterRelationshipEntity
import com.shadow.storyvault.data.local.entity.ConnectionEntity
import com.shadow.storyvault.data.local.entity.EventCharacterCrossRef
import com.shadow.storyvault.data.local.entity.EventEntity
import com.shadow.storyvault.data.local.entity.EventRelationEntity
import com.shadow.storyvault.data.local.entity.EventStoryLineCrossRef
import com.shadow.storyvault.data.local.entity.IdeaEntity
import com.shadow.storyvault.data.local.entity.IdeaSectionEntity
import com.shadow.storyvault.data.local.entity.NoteEntity
import com.shadow.storyvault.data.local.entity.ProjectEntity
import com.shadow.storyvault.data.local.entity.RelationshipStageEntity
import com.shadow.storyvault.data.local.entity.ScenarioEntity
import com.shadow.storyvault.data.local.entity.ScriptConfigEntity
import com.shadow.storyvault.data.local.entity.SecretEntity
import com.shadow.storyvault.data.local.entity.SecretEventEntity
import com.shadow.storyvault.data.local.entity.StoryLineEntity

@Database(
    entities = [
        ProjectEntity::class,
        ActEntity::class,
        StoryLineEntity::class,
        CharacterEntity::class,
        EventEntity::class,
        EventStoryLineCrossRef::class,
        EventCharacterCrossRef::class,
        NoteEntity::class,
        ConnectionEntity::class,
        CharacterRelationshipEntity::class,
        ScenarioEntity::class,
        EventRelationEntity::class,
        ScriptConfigEntity::class,
        IdeaEntity::class,
        IdeaSectionEntity::class,
        RelationshipStageEntity::class,
        SecretEntity::class,
        SecretEventEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class StoryVaultDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun actDao(): ActDao
    abstract fun storyLineDao(): StoryLineDao
    abstract fun characterDao(): CharacterDao
    abstract fun eventDao(): EventDao
    abstract fun eventStoryLineDao(): EventStoryLineDao
    abstract fun eventCharacterDao(): EventCharacterDao
    abstract fun noteDao(): NoteDao
    abstract fun connectionDao(): ConnectionDao
    abstract fun characterRelationshipDao(): CharacterRelationshipDao
    abstract fun scenarioDao(): ScenarioDao
    abstract fun eventRelationDao(): EventRelationDao
    abstract fun scriptConfigDao(): ScriptConfigDao
    abstract fun relationshipStageDao(): RelationshipStageDao
    abstract fun secretDao(): SecretDao
    abstract fun ideaDao(): IdeaDao
    abstract fun ideaSectionDao(): IdeaSectionDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `scenarios` (
                `id` TEXT NOT NULL,
                `projectId` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `imagePath` TEXT,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_scenarios_projectId` ON `scenarios` (`projectId`)")

        db.execSQL("ALTER TABLE `events` ADD COLUMN `scenarioId` TEXT DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_scenarioId` ON `events` (`scenarioId`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `event_relations` (
                `id` TEXT NOT NULL,
                `projectId` TEXT NOT NULL,
                `sourceEventId` TEXT NOT NULL,
                `targetEventId` TEXT NOT NULL,
                `relationType` TEXT NOT NULL,
                `label` TEXT,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_relations_projectId` ON `event_relations` (`projectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_relations_sourceEventId` ON `event_relations` (`sourceEventId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_relations_targetEventId` ON `event_relations` (`targetEventId`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `script_configs` (
                `projectId` TEXT NOT NULL,
                `showActs` INTEGER NOT NULL,
                `showTitles` INTEGER NOT NULL,
                `showDevelopment` INTEGER NOT NULL,
                `showSummary` INTEGER NOT NULL,
                `showCategory` INTEGER NOT NULL,
                `showEventType` INTEGER NOT NULL,
                `showCharacters` INTEGER NOT NULL,
                `showScenario` INTEGER NOT NULL,
                `showRelations` INTEGER NOT NULL,
                `preset` TEXT NOT NULL,
                PRIMARY KEY(`projectId`),
                FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `events` ADD COLUMN `markers` TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "ALTER TABLE `script_configs` ADD COLUMN `showMarkers` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ideas` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `favorite` INTEGER NOT NULL,
                `tags` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `idea_sections` (
                `id` TEXT NOT NULL,
                `ideaId` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `custom` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`ideaId`) REFERENCES `ideas`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_idea_sections_ideaId` ON `idea_sections` (`ideaId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_idea_sections_ideaId_sortOrder` ON `idea_sections` (`ideaId`, `sortOrder`)"
        )
    }
}

/** Solo añade: columnas con valor por defecto y tablas nuevas. No reescribe ninguna fila existente. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `projects` ADD COLUMN `synopsis` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `projects` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'active'")
        db.execSQL("ALTER TABLE `characters` ADD COLUMN `backstory` TEXT NOT NULL DEFAULT ''")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `relationship_stages` (
                `id` TEXT NOT NULL,
                `relationshipId` TEXT NOT NULL,
                `eventId` TEXT,
                `label` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`relationshipId`) REFERENCES `character_relationships`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_stages_relationshipId` ON `relationship_stages` (`relationshipId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_stages_eventId` ON `relationship_stages` (`eventId`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `secrets` (
                `id` TEXT NOT NULL,
                `projectId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `truth` TEXT NOT NULL,
                `kind` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_secrets_projectId` ON `secrets` (`projectId`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `secret_events` (
                `secretId` TEXT NOT NULL,
                `eventId` TEXT NOT NULL,
                `role` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                PRIMARY KEY(`secretId`, `eventId`),
                FOREIGN KEY(`secretId`) REFERENCES `secrets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_secret_events_eventId` ON `secret_events` (`eventId`)")
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
