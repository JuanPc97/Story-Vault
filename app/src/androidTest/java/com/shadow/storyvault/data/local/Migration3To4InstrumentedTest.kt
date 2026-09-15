package com.shadow.storyvault.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration3To4InstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        StoryVaultDatabase::class.java
    )

    @Test
    fun migrate3To4_roomAcceptsSchema_andKeepsExistingRows() {
        helper.createDatabase(TEST_DB, 3).apply {
            insertV3Rows()
            close()
        }

        helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4).use { db ->
            assertEquals(4, db.version)
            assertTrue(tableExists(db, "ideas"))
            assertTrue(tableExists(db, "idea_sections"))
            assertEquals(emptyList<String>(), userIndexes(db, "ideas"))
            assertEquals(
                listOf("index_idea_sections_ideaId", "index_idea_sections_ideaId_sortOrder"),
                userIndexes(db, "idea_sections")
            )
            assertFalse(userIndexes(db, "ideas").any { it.startsWith("index_ideas_") })

            assertEquals("Novela", string(db, "SELECT name FROM projects WHERE id='p1'"))
            assertEquals("Acto 1", string(db, "SELECT name FROM acts WHERE id='a1'"))
            assertEquals("Principal", string(db, "SELECT name FROM story_lines WHERE id='sl1'"))
            assertEquals("Ana", string(db, "SELECT name FROM characters WHERE id='c1'"))
            assertEquals("Beto", string(db, "SELECT name FROM characters WHERE id='c2'"))
            assertEquals("Ciudad", string(db, "SELECT name FROM scenarios WHERE id='sc1'"))
            assertEquals("Inicio", string(db, "SELECT title FROM events WHERE id='e1'"))
            assertEquals("mark", string(db, "SELECT markers FROM events WHERE id='e1'"))
            assertEquals("Giro", string(db, "SELECT title FROM events WHERE id='e2'"))
            assertEquals(1L, long(db, "SELECT COUNT(*) FROM event_story_lines"))
            assertEquals(1L, long(db, "SELECT COUNT(*) FROM event_characters"))
            assertEquals("Nota", string(db, "SELECT title FROM notes WHERE id='n1'"))
            assertEquals("leads_to", string(db, "SELECT relationshipType FROM connections WHERE id='cn1'"))
            assertEquals("ally", string(db, "SELECT type FROM character_relationships WHERE id='cr1'"))
            assertEquals("porque", string(db, "SELECT label FROM event_relations WHERE id='er1'"))
            assertEquals("full", string(db, "SELECT preset FROM script_configs WHERE projectId='p1'"))
        }
    }

    private fun SupportSQLiteDatabase.insertV3Rows() {
        execSQL("""INSERT INTO `projects` (`id`,`name`,`imagePath`,`createdAt`,`updatedAt`) VALUES ('p1','Novela',NULL,100,200)""")
        execSQL("""INSERT INTO `acts` (`id`,`projectId`,`name`,`order`) VALUES ('a1','p1','Acto 1',0)""")
        execSQL("""INSERT INTO `story_lines` (`id`,`projectId`,`name`,`type`,`order`,`color`,`visible`) VALUES ('sl1','p1','Principal','main',0,1,1)""")
        execSQL("""INSERT INTO `characters` (`id`,`projectId`,`name`,`imagePath`,`age`,`role`,`description`,`personality`,`goal`,`motivation`,`fear`,`arc`,`notes`) VALUES ('c1','p1','Ana',NULL,'30','protagonist','desc','pers','goal','mot','fear','arc','notes')""")
        execSQL("""INSERT INTO `characters` (`id`,`projectId`,`name`,`imagePath`,`age`,`role`,`description`,`personality`,`goal`,`motivation`,`fear`,`arc`,`notes`) VALUES ('c2','p1','Beto',NULL,'28','ally','d2','p2','g2','m2','f2','a2','n2')""")
        execSQL("""INSERT INTO `scenarios` (`id`,`projectId`,`name`,`description`,`imagePath`,`createdAt`,`updatedAt`) VALUES ('sc1','p1','Ciudad','Una ciudad',NULL,100,200)""")
        execSQL("""INSERT INTO `events` (`id`,`projectId`,`title`,`summary`,`developmentText`,`eventTypes`,`category`,`importance`,`actId`,`canvasX`,`canvasY`,`temporalOrder`,`durationType`,`durationStart`,`durationEnd`,`createdAt`,`updatedAt`,`scenarioId`,`markers`) VALUES ('e1','p1','Inicio','sum','dev','plot','key',3,'a1',1.5,2.5,0,'none',NULL,NULL,100,200,'sc1','mark')""")
        execSQL("""INSERT INTO `events` (`id`,`projectId`,`title`,`summary`,`developmentText`,`eventTypes`,`category`,`importance`,`actId`,`canvasX`,`canvasY`,`temporalOrder`,`durationType`,`durationStart`,`durationEnd`,`createdAt`,`updatedAt`,`scenarioId`,`markers`) VALUES ('e2','p1','Giro','sum2','dev2','plot','key',2,'a1',8.0,9.0,1,'none',NULL,NULL,110,210,'sc1','')""")
        execSQL("""INSERT INTO `event_story_lines` (`eventId`,`storyLineId`) VALUES ('e1','sl1')""")
        execSQL("""INSERT INTO `event_characters` (`eventId`,`characterId`) VALUES ('e1','c1')""")
        execSQL("""INSERT INTO `notes` (`id`,`projectId`,`title`,`text`,`canvasX`,`canvasY`,`createdAt`,`updatedAt`) VALUES ('n1','p1','Nota','texto',3.0,4.0,100,200)""")
        execSQL("""INSERT INTO `connections` (`id`,`projectId`,`sourceEventId`,`targetEventId`,`relationshipType`) VALUES ('cn1','p1','e1','e2','leads_to')""")
        execSQL("""INSERT INTO `character_relationships` (`id`,`projectId`,`characterAId`,`characterBId`,`type`,`description`) VALUES ('cr1','p1','c1','c2','ally','amigos')""")
        execSQL("""INSERT INTO `event_relations` (`id`,`projectId`,`sourceEventId`,`targetEventId`,`relationType`,`label`,`createdAt`) VALUES ('er1','p1','e1','e2','cause','porque',100)""")
        execSQL("""INSERT INTO `script_configs` (`projectId`,`showActs`,`showTitles`,`showDevelopment`,`showSummary`,`showCategory`,`showEventType`,`showCharacters`,`showScenario`,`showRelations`,`showMarkers`,`preset`) VALUES ('p1',1,1,1,1,1,1,1,1,1,1,'full')""")
    }

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
        db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { cursor ->
            return cursor.moveToFirst() && cursor.getInt(0) > 0
        }
    }

    private fun userIndexes(db: SupportSQLiteDatabase, table: String): List<String> {
        db.query(
            """
            SELECT name FROM sqlite_master
            WHERE type='index' AND tbl_name=?
              AND name NOT LIKE 'sqlite_autoindex%'
            ORDER BY name
            """.trimIndent(),
            arrayOf(table)
        ).use { cursor ->
            return buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }
    }

    private fun string(db: SupportSQLiteDatabase, sql: String): String {
        db.query(sql).use { cursor ->
            check(cursor.moveToFirst()) { "No row for $sql" }
            return cursor.getString(0)
        }
    }

    private fun long(db: SupportSQLiteDatabase, sql: String): Long {
        db.query(sql).use { cursor ->
            check(cursor.moveToFirst()) { "No row for $sql" }
            return cursor.getLong(0)
        }
    }

    private companion object {
        const val TEST_DB = "migration-3-4-test"
    }
}
