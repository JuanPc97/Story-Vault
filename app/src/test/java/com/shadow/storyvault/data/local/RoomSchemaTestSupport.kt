package com.shadow.storyvault.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager

internal data class ExportedTableSchema(
    val tableName: String,
    val createSql: String,
    val columnNames: List<String>,
    val indexNames: List<String>,
    val indexSql: List<String>
)

internal data class ExportedRoomSchema(
    val version: Int,
    val identityHash: String,
    val tables: List<ExportedTableSchema>,
    val setupQueries: List<String>
)

internal object RoomSchemaTestSupport {
    private val quotedValue = Regex(""""([^"]*)"""")
    private val createSqlValue = Regex(""""createSql"\s*:\s*"([^"]+)"""")
    private val tableNameValue = Regex(""""tableName"\s*:\s*"([^"]+)"""")
    private val columnNameValue = Regex(""""columnName"\s*:\s*"([^"]+)"""")
    private val indexNameValue = Regex(""""name"\s*:\s*"(index_[^"]+)"""")

    fun loadSchemaJson(version: Int): String {
        val resourceName = "com.shadow.storyvault.data.local.StoryVaultDatabase/$version.json"
        val fromClasspath = Thread.currentThread().contextClassLoader
            ?.getResourceAsStream(resourceName)
            ?: RoomSchemaTestSupport::class.java.classLoader?.getResourceAsStream(resourceName)
        if (fromClasspath != null) {
            return fromClasspath.bufferedReader().use { it.readText() }
        }
        val candidates = listOf(
            File("schemas/$resourceName"),
            File("app/schemas/$resourceName")
        )
        return candidates.first { it.exists() }.readText()
    }

    fun parse(json: String): ExportedRoomSchema {
        val databaseJson = json.substringAfter("\"database\"")
        val version = Regex(""""version"\s*:\s*(\d+)""").find(databaseJson)?.groupValues?.get(1)?.toInt()
            ?: error("Missing schema version")
        val identityHash = Regex(""""identityHash"\s*:\s*"([^"]+)"""")
            .find(databaseJson)?.groupValues?.get(1)
            ?: error("Missing identityHash")
        val entitiesBlock = databaseJson.substringAfter("\"entities\"").substringBefore("\"setupQueries\"")
        val tableNames = tableNameValue.findAll(entitiesBlock).map { it.groupValues[1] }.toList()
        val entityChunks = entitiesBlock.split(Regex(""""tableName"\s*:\s*""")).drop(1)
        check(entityChunks.size == tableNames.size) { "Entity count mismatch" }
        val tables = tableNames.mapIndexed { index, tableName ->
            val chunk = entityChunks[index]
            val sqls = createSqlValue.findAll(chunk).map { unescapeJson(it.groupValues[1]) }.toList()
            val createSql = sqls.first { it.contains("CREATE TABLE") }
                .replace("\${TABLE_NAME}", tableName)
            val indexSql = sqls.filter { it.contains("CREATE INDEX") }
                .map { it.replace("\${TABLE_NAME}", tableName) }
            val columnNames = columnNameValue.findAll(chunk.substringBefore("\"primaryKey\""))
                .map { it.groupValues[1] }
                .toList()
            val indexNames = indexNameValue.findAll(chunk).map { it.groupValues[1] }.toList()
            check(createSql.contains("`$tableName`")) { "Parsed CREATE TABLE for $tableName was $createSql" }
            check(indexNames.size == indexSql.size) { "Index mismatch while parsing $tableName" }
            ExportedTableSchema(tableName, createSql, columnNames, indexNames, indexSql)
        }
        val setupBlock = json.substringAfter("\"setupQueries\"").substringAfter("[")
            .substringBefore("]")
        val setupQueries = quotedValue.findAll(setupBlock).map { unescapeJson(it.groupValues[1]) }.toList()
        return ExportedRoomSchema(version, identityHash, tables, setupQueries)
    }

    fun applySchema(connection: Connection, schema: ExportedRoomSchema) {
        connection.createStatement().use { statement ->
            statement.execute("PRAGMA foreign_keys=ON")
            schema.tables.forEach { table ->
                statement.execute(table.createSql)
                table.indexSql.forEach { statement.execute(it) }
            }
            schema.setupQueries.forEach { statement.execute(it) }
            statement.execute("PRAGMA user_version=${schema.version}")
        }
    }

    fun openMemorySqlite(): Connection {
        Class.forName("org.sqlite.JDBC")
        return DriverManager.getConnection("jdbc:sqlite::memory:")
    }

    fun insertV3SampleData(connection: Connection) {
        connection.createStatement().use { statement ->
            v3SampleInserts().forEach { statement.execute(it) }
        }
    }

    fun v3SampleInserts(): List<String> = listOf(
        """INSERT INTO `projects` (`id`,`name`,`imagePath`,`createdAt`,`updatedAt`)
            VALUES ('p1','Novela',NULL,100,200)""",
        """INSERT INTO `acts` (`id`,`projectId`,`name`,`order`)
            VALUES ('a1','p1','Acto 1',0)""",
        """INSERT INTO `story_lines` (`id`,`projectId`,`name`,`type`,`order`,`color`,`visible`)
            VALUES ('sl1','p1','Principal','main',0,1,1)""",
        """INSERT INTO `characters` (`id`,`projectId`,`name`,`imagePath`,`age`,`role`,`description`,`personality`,`goal`,`motivation`,`fear`,`arc`,`notes`)
            VALUES ('c1','p1','Ana',NULL,'30','protagonist','desc','pers','goal','mot','fear','arc','notes')""",
        """INSERT INTO `characters` (`id`,`projectId`,`name`,`imagePath`,`age`,`role`,`description`,`personality`,`goal`,`motivation`,`fear`,`arc`,`notes`)
            VALUES ('c2','p1','Beto',NULL,'28','ally','d2','p2','g2','m2','f2','a2','n2')""",
        """INSERT INTO `scenarios` (`id`,`projectId`,`name`,`description`,`imagePath`,`createdAt`,`updatedAt`)
            VALUES ('sc1','p1','Ciudad','Una ciudad',NULL,100,200)""",
        """INSERT INTO `events` (`id`,`projectId`,`title`,`summary`,`developmentText`,`eventTypes`,`category`,`importance`,`actId`,`canvasX`,`canvasY`,`temporalOrder`,`durationType`,`durationStart`,`durationEnd`,`createdAt`,`updatedAt`,`scenarioId`,`markers`)
            VALUES ('e1','p1','Inicio','sum','dev','plot','key',3,'a1',1.5,2.5,0,'none',NULL,NULL,100,200,'sc1','mark')""",
        """INSERT INTO `events` (`id`,`projectId`,`title`,`summary`,`developmentText`,`eventTypes`,`category`,`importance`,`actId`,`canvasX`,`canvasY`,`temporalOrder`,`durationType`,`durationStart`,`durationEnd`,`createdAt`,`updatedAt`,`scenarioId`,`markers`)
            VALUES ('e2','p1','Giro','sum2','dev2','plot','key',2,'a1',8.0,9.0,1,'none',NULL,NULL,110,210,'sc1','')""",
        """INSERT INTO `event_story_lines` (`eventId`,`storyLineId`) VALUES ('e1','sl1')""",
        """INSERT INTO `event_characters` (`eventId`,`characterId`) VALUES ('e1','c1')""",
        """INSERT INTO `notes` (`id`,`projectId`,`title`,`text`,`canvasX`,`canvasY`,`createdAt`,`updatedAt`)
            VALUES ('n1','p1','Nota','texto',3.0,4.0,100,200)""",
        """INSERT INTO `connections` (`id`,`projectId`,`sourceEventId`,`targetEventId`,`relationshipType`)
            VALUES ('cn1','p1','e1','e2','leads_to')""",
        """INSERT INTO `character_relationships` (`id`,`projectId`,`characterAId`,`characterBId`,`type`,`description`)
            VALUES ('cr1','p1','c1','c2','ally','amigos')""",
        """INSERT INTO `event_relations` (`id`,`projectId`,`sourceEventId`,`targetEventId`,`relationType`,`label`,`createdAt`)
            VALUES ('er1','p1','e1','e2','cause','porque',100)""",
        """INSERT INTO `script_configs` (`projectId`,`showActs`,`showTitles`,`showDevelopment`,`showSummary`,`showCategory`,`showEventType`,`showCharacters`,`showScenario`,`showRelations`,`showMarkers`,`preset`)
            VALUES ('p1',1,1,1,1,1,1,1,1,1,1,'full')"""
    )

    fun captureExecSql(migration: Migration): List<String> {
        val captured = mutableListOf<String>()
        migration.migrate(recordingDatabase(captured))
        return captured
    }

    fun migrateWithJdbc(connection: Connection, migration: Migration): List<String> {
        val captured = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args!![0] as String
                    captured += sql
                    if (args.size == 1) {
                        connection.createStatement().use { it.execute(sql) }
                    } else {
                        val bindArgs = args[1] as Array<*>
                        connection.prepareStatement(sql).use { statement ->
                            bindArgs.forEachIndexed { index, value ->
                                statement.setObject(index + 1, value)
                            }
                            statement.execute()
                        }
                    }
                    null
                }
                "isOpen" -> !connection.isClosed
                "inTransaction" -> false
                "isReadOnly" -> false
                "close" -> null
                else -> throw UnsupportedOperationException("Not needed for MIGRATION_3_4: ${method.name}")
            }
        } as SupportSQLiteDatabase
        migration.migrate(db)
        return captured
    }

    fun queryScalar(connection: Connection, sql: String): String? =
        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rs -> if (rs.next()) rs.getString(1) else null }
        }

    fun queryStrings(connection: Connection, sql: String): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rs ->
                buildList {
                    while (rs.next()) add(rs.getString(1))
                }
            }
        }

    fun userIndexes(connection: Connection, table: String): List<String> =
        queryStrings(
            connection,
            """
            SELECT name FROM sqlite_master
            WHERE type='index' AND tbl_name='$table'
              AND name NOT LIKE 'sqlite_autoindex%'
            ORDER BY name
            """.trimIndent()
        )

    fun tableExists(connection: Connection, table: String): Boolean =
        queryScalar(
            connection,
            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='$table'"
        ) != "0"

    fun columnNames(connection: Connection, table: String): List<String> =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(`$table`)").use { rs ->
                buildList {
                    while (rs.next()) add(rs.getString("name"))
                }
            }
        }

    private fun recordingDatabase(captured: MutableList<String>): SupportSQLiteDatabase =
        Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    captured += args!![0] as String
                    null
                }
                "isOpen" -> true
                "inTransaction" -> false
                "isReadOnly" -> false
                "close" -> null
                else -> throw UnsupportedOperationException("Not needed for MIGRATION_3_4: ${method.name}")
            }
        } as SupportSQLiteDatabase

    private fun unescapeJson(value: String): String =
        value.replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
}
