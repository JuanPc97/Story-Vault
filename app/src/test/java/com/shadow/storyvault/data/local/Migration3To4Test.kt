package com.shadow.storyvault.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Migration3To4Test {

    @Test
    fun migrate3To4_keepsV3Data_andMatchesV4IdeaSchema() {
        val v3 = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(3))
        val v4 = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(4))
        assertEquals(3, v3.version)
        assertEquals(4, v4.version)
        assertTrue(v3.tables.none { it.tableName == "ideas" || it.tableName == "idea_sections" })

        RoomSchemaTestSupport.openMemorySqlite().use { connection ->
            RoomSchemaTestSupport.applySchema(connection, v3)
            RoomSchemaTestSupport.insertV3SampleData(connection)

            val executed = RoomSchemaTestSupport.migrateWithJdbc(connection, MIGRATION_3_4)
            val joined = executed.joinToString("\n")
            assertTrue(executed.any { it.contains("CREATE TABLE") && it.contains("`ideas`") })
            assertTrue(executed.any { it.contains("CREATE TABLE") && it.contains("`idea_sections`") })
            assertTrue(executed.any { it.contains("`index_idea_sections_ideaId`") })
            assertTrue(executed.any { it.contains("`index_idea_sections_ideaId_sortOrder`") })
            assertFalse(joined.contains("index_ideas_category"))
            assertFalse(joined.contains("index_ideas_status"))
            assertFalse(joined.contains("index_ideas_updatedAt"))
            assertFalse(joined.contains("DROP TABLE"))
            assertFalse(joined.contains("ALTER TABLE"))

            connection.createStatement().use { statement ->
                v4.setupQueries.forEach { statement.execute(it) }
                statement.execute("PRAGMA user_version=4")
            }

            assertEquals("4", RoomSchemaTestSupport.queryScalar(connection, "PRAGMA user_version"))
            assertEquals(
                v4.identityHash,
                RoomSchemaTestSupport.queryScalar(
                    connection,
                    "SELECT identity_hash FROM room_master_table WHERE id=42"
                )
            )

            val ideas = v4.tables.single { it.tableName == "ideas" }
            val ideaSections = v4.tables.single { it.tableName == "idea_sections" }
            assertTrue(RoomSchemaTestSupport.tableExists(connection, "ideas"))
            assertTrue(RoomSchemaTestSupport.tableExists(connection, "idea_sections"))
            assertEquals(ideas.columnNames, RoomSchemaTestSupport.columnNames(connection, "ideas"))
            assertEquals(
                ideaSections.columnNames,
                RoomSchemaTestSupport.columnNames(connection, "idea_sections")
            )
            assertEquals(emptyList<String>(), ideas.indexNames)
            assertEquals(emptyList<String>(), RoomSchemaTestSupport.userIndexes(connection, "ideas"))
            assertEquals(
                listOf("index_idea_sections_ideaId", "index_idea_sections_ideaId_sortOrder"),
                ideaSections.indexNames.sorted()
            )
            assertEquals(
                listOf("index_idea_sections_ideaId", "index_idea_sections_ideaId_sortOrder"),
                RoomSchemaTestSupport.userIndexes(connection, "idea_sections")
            )

            v4.tables.forEach { expected ->
                assertTrue(RoomSchemaTestSupport.tableExists(connection, expected.tableName))
                assertEquals(
                    expected.columnNames,
                    RoomSchemaTestSupport.columnNames(connection, expected.tableName)
                )
                assertEquals(
                    expected.indexNames.sorted(),
                    RoomSchemaTestSupport.userIndexes(connection, expected.tableName)
                )
            }

            assertEquals("Novela", scalar(connection, "SELECT name FROM projects WHERE id='p1'"))
            assertEquals("Acto 1", scalar(connection, "SELECT name FROM acts WHERE id='a1'"))
            assertEquals("Principal", scalar(connection, "SELECT name FROM story_lines WHERE id='sl1'"))
            assertEquals("Ana", scalar(connection, "SELECT name FROM characters WHERE id='c1'"))
            assertEquals("Beto", scalar(connection, "SELECT name FROM characters WHERE id='c2'"))
            assertEquals("Ciudad", scalar(connection, "SELECT name FROM scenarios WHERE id='sc1'"))
            assertEquals("Inicio", scalar(connection, "SELECT title FROM events WHERE id='e1'"))
            assertEquals("mark", scalar(connection, "SELECT markers FROM events WHERE id='e1'"))
            assertEquals("sc1", scalar(connection, "SELECT scenarioId FROM events WHERE id='e1'"))
            assertEquals("Giro", scalar(connection, "SELECT title FROM events WHERE id='e2'"))
            assertEquals("1", scalar(connection, "SELECT COUNT(*) FROM event_story_lines WHERE eventId='e1' AND storyLineId='sl1'"))
            assertEquals("1", scalar(connection, "SELECT COUNT(*) FROM event_characters WHERE eventId='e1' AND characterId='c1'"))
            assertEquals("Nota", scalar(connection, "SELECT title FROM notes WHERE id='n1'"))
            assertEquals("leads_to", scalar(connection, "SELECT relationshipType FROM connections WHERE id='cn1'"))
            assertEquals("ally", scalar(connection, "SELECT type FROM character_relationships WHERE id='cr1'"))
            assertEquals("porque", scalar(connection, "SELECT label FROM event_relations WHERE id='er1'"))
            assertEquals("full", scalar(connection, "SELECT preset FROM script_configs WHERE projectId='p1'"))
            assertEquals("1", scalar(connection, "SELECT showMarkers FROM script_configs WHERE projectId='p1'"))

            connection.createStatement().use { statement ->
                statement.execute(
                    """
                    INSERT INTO `ideas`
                    (`id`,`title`,`description`,`category`,`status`,`favorite`,`tags`,`createdAt`,`updatedAt`)
                    VALUES ('i1','Premisa','','free','idea',0,'',1,1)
                    """.trimIndent()
                )
                statement.execute(
                    """
                    INSERT INTO `idea_sections`
                    (`id`,`ideaId`,`name`,`content`,`sortOrder`,`custom`)
                    VALUES ('s1','i1','Notas','',0,1)
                    """.trimIndent()
                )
            }
            assertEquals("Premisa", scalar(connection, "SELECT title FROM ideas WHERE id='i1'"))
            assertEquals("Notas", scalar(connection, "SELECT name FROM idea_sections WHERE id='s1'"))
        }
    }

    private fun scalar(connection: java.sql.Connection, sql: String): String =
        RoomSchemaTestSupport.queryScalar(connection, sql)
            ?: throw AssertionError("No row for $sql")
}
