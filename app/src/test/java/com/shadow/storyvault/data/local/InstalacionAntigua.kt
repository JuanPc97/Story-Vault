package com.shadow.storyvault.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase

/** Crea en disco la base de una versión anterior, con contenido, tal como quedó en el móvil. */
internal object InstalacionAntigua {
    private val insert = Regex("INSERT INTO `(\\w+)` \\(([^)]*)\\)\\s*VALUES \\((.*)\\)", RegexOption.DOT_MATCHES_ALL)

    fun crear(context: Context, name: String, version: Int, sinActo: Boolean = true): Map<String, List<List<String?>>> {
        val schema = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(version))
        val columns = schema.tables.associate { it.tableName to it.columnNames }
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.tables.forEach { t -> db.execSQL(t.createSql); t.indexSql.forEach(db::execSQL) }
            schema.setupQueries.forEach(db::execSQL)
            // Las versiones 1 y 2 tenían menos tablas y columnas: se escribe solo lo que existía.
            RoomSchemaTestSupport.v3SampleInserts().forEach { sql ->
                val (table, names, values) = insert.find(sql)!!.destructured
                val known = columns[table] ?: return@forEach
                val pairs = names.split(',').map { it.trim('`', ' ') }.zip(values.split(',')).filter { it.first in known }
                db.execSQL("INSERT INTO `$table` (${pairs.joinToString { "`${it.first}`" }}) VALUES (${pairs.joinToString { it.second }})")
            }
            if (version >= 4) {
                db.execSQL("INSERT INTO ideas (id,title,description,category,status,favorite,tags,createdAt,updatedAt) VALUES ('i1','Premisa','Ñandú «raro»','free','idea',1,'a,b',1,2)")
                db.execSQL("INSERT INTO idea_sections (id,ideaId,name,content,sortOrder,custom) VALUES ('s1','i1','Notas','texto',0,1)")
            }
            // Volumen y texto que suele romper cosas: comillas, saltos, emoji y nulos.
            db.beginTransaction()
            repeat(400) { i ->
                val row = linkedMapOf<String, Any?>(
                    "id" to "x$i", "projectId" to "p1", "title" to "Título '$i' 🧵", "summary" to "línea\n\"dos\"",
                    "developmentText" to "texto ".repeat(i % 50), "eventTypes" to "plot", "category" to "key", "importance" to 2,
                    "actId" to if (sinActo && i % 3 == 0) null else "a1", "canvasX" to i * 1.5, "canvasY" to -i * 2.0,
                    "temporalOrder" to i + 2, "durationType" to "none", "createdAt" to 1, "updatedAt" to 1000L + i, "markers" to ""
                ).filterKeys { it in columns.getValue("events") }
                db.execSQL(
                    "INSERT INTO events (${row.keys.joinToString()}) VALUES (${row.keys.joinToString { "?" }})", row.values.toTypedArray()
                )
                db.execSQL("INSERT INTO event_characters (eventId,characterId) VALUES ('x$i','c${1 + i % 2}')")
                db.execSQL("INSERT INTO event_story_lines (eventId,storyLineId) VALUES ('x$i','sl1')")
            }
            db.setTransactionSuccessful()
            db.endTransaction()
            db.version = version
            return columns.mapValues { (table, names) -> volcar(db, table, names) }
        }
    }

    fun volcar(db: SQLiteDatabase, table: String, columns: List<String>): List<List<String?>> =
        db.rawQuery("SELECT ${columns.joinToString { "`$it`" }} FROM `$table`", null).use { c ->
            buildList { while (c.moveToNext()) add(columns.indices.map { if (c.isNull(it)) null else c.getString(it) }) }
        }.sortedBy { it.toString() }
}
