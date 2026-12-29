package com.shadow.storyvault.data.backup

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import android.util.Log
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shadow.storyvault.data.image.ImageStore
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.repository.IdeaRepository
import com.shadow.storyvault.data.repository.SaveQueue
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface RestoreResult {
    data class Done(val projects: List<String>, val ideas: Int, val repeatedIdeas: Int, val missingImages: Int) : RestoreResult
    data object NotABackup : RestoreResult
    data object Newer : RestoreResult
    data object Failed : RestoreResult
}

/**
 * Copia de historias completas: un .zip con las tablas en JSON y las imágenes aparte.
 *
 * Recuperar nunca sustituye nada. Cada historia entra como una copia nueva, con identificadores
 * nuevos, y o entra entera o no entra. La copia de la Biblioteca conserva su formato de siempre.
 */
class ProjectBackup(
    private val context: Context,
    private val db: StoryVaultDatabase,
    private val ideas: IdeaRepository,
    private val images: ImageStore,
    private val saves: SaveQueue
) {
    /** Una columna que apunta a otra tabla. Si lo apuntado no está: opcional → vacío; obligatoria → la fila sobra. */
    private class Ref(val column: String, val table: String, val optional: Boolean = false)

    private class Table(
        val name: String,
        /** Filas que pertenecen a un proyecto; `?` es su id. */
        val where: String,
        val refs: List<Ref> = emptyList(),
        val ownId: Boolean = true,
        val image: Boolean = false
    )

    private val ofProject = listOf(Ref("projectId", "projects"))

    /** En orden: cada tabla va detrás de aquellas a las que apunta. */
    private val tables = listOf(
        Table("projects", "id = ?", image = true),
        Table("acts", "projectId = ?", ofProject),
        Table("story_lines", "projectId = ?", ofProject),
        Table("characters", "projectId = ?", ofProject, image = true),
        Table("scenarios", "projectId = ?", ofProject, image = true),
        Table("events", "projectId = ?", ofProject + Ref("actId", "acts", true) + Ref("scenarioId", "scenarios", true)),
        Table(
            "event_story_lines", "eventId IN (SELECT id FROM events WHERE projectId = ?)",
            listOf(Ref("eventId", "events"), Ref("storyLineId", "story_lines")), ownId = false
        ),
        Table(
            "event_characters", "eventId IN (SELECT id FROM events WHERE projectId = ?)",
            listOf(Ref("eventId", "events"), Ref("characterId", "characters")), ownId = false
        ),
        Table("notes", "projectId = ?", ofProject),
        Table("connections", "projectId = ?", ofProject + Ref("sourceEventId", "events") + Ref("targetEventId", "events")),
        Table("event_relations", "projectId = ?", ofProject + Ref("sourceEventId", "events") + Ref("targetEventId", "events")),
        Table(
            "character_relationships", "projectId = ?",
            ofProject + Ref("characterAId", "characters") + Ref("characterBId", "characters")
        ),
        Table(
            "relationship_stages", "relationshipId IN (SELECT id FROM character_relationships WHERE projectId = ?)",
            listOf(Ref("relationshipId", "character_relationships"), Ref("eventId", "events", true))
        ),
        Table("secrets", "projectId = ?", ofProject),
        Table(
            "secret_events", "secretId IN (SELECT id FROM secrets WHERE projectId = ?)",
            listOf(Ref("secretId", "secrets"), Ref("eventId", "events")), ownId = false
        ),
        Table("script_configs", "projectId = ?", ofProject, ownId = false)
    )

    // ---------------------------------------------------------------- Guardar

    /** @param projectId una sola historia, o null para guardarlo todo, Biblioteca incluida. */
    suspend fun export(target: Uri, projectId: String? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(target, "wt") ?: return@withContext false
            out.use { write(it, projectId) }
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo guardar la copia", e)
            false
        }
    }

    suspend fun write(out: OutputStream, projectId: String? = null) = withContext(Dispatchers.IO) {
        saves.drain()
        val temp = File.createTempFile("copia", ".json", context.cacheDir)
        try {
            val used = LinkedHashSet<String>()
            // Todo se lee en una transacción: la copia es de un único instante.
            db.withTransaction {
                val sql = db.openHelper.writableDatabase
                val projects = if (projectId != null) listOf(projectId) else sql.query("SELECT id FROM projects").use { c ->
                    buildList<String> { while (c.moveToNext()) add(c.getString(0)) }
                }
                JsonWriter(temp.bufferedWriter()).use { json ->
                    json.beginObject()
                    tables.forEach { table ->
                        json.name(table.name).beginArray()
                        projects.forEach { id ->
                            sql.query("SELECT * FROM `${table.name}` WHERE ${table.where}", arrayOf<Any?>(id)).use { c ->
                                while (c.moveToNext()) {
                                    json.row(c)
                                    if (table.image) c.getString(c.getColumnIndexOrThrow(IMAGE))?.let(used::add)
                                }
                            }
                        }
                        json.endArray()
                    }
                    json.endObject()
                }
            }
            ZipOutputStream(out.buffered()).use { zip ->
                zip.entry(MANIFEST) { zip.write("""{"format":"$FORMAT","version":$VERSION,"createdAt":${System.currentTimeMillis()}}""".toByteArray()) }
                zip.entry(DATA) { temp.inputStream().use { it.copyTo(zip) } }
                if (projectId == null) zip.entry(LIBRARY) { zip.write(ideas.exportBackup().toByteArray()) }
                used.forEach { path ->
                    images.resolve(path)?.let { file -> zip.entry("images/${file.name}") { file.inputStream().use { it.copyTo(zip) } } }
                }
            }
        } finally {
            temp.delete()
        }
    }

    private inline fun ZipOutputStream.entry(name: String, body: () -> Unit) {
        putNextEntry(ZipEntry(name)); body(); closeEntry()
    }

    private fun JsonWriter.row(c: Cursor) {
        beginObject()
        for (i in 0 until c.columnCount) {
            name(c.getColumnName(i))
            when (c.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> nullValue()
                Cursor.FIELD_TYPE_INTEGER -> value(c.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i).let { if (it.isFinite()) value(it) else value(0L) }
                else -> value(c.getString(i))
            }
        }
        endObject()
    }

    // -------------------------------------------------------------- Recuperar

    suspend fun restore(source: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val input = try {
            context.contentResolver.openInputStream(source)
        } catch (e: Exception) {
            null
        } ?: return@withContext RestoreResult.Failed
        input.use { read(it) }
    }

    suspend fun read(input: InputStream): RestoreResult = withContext(Dispatchers.IO) {
        saves.drain()
        val dir = File(context.cacheDir, "recuperar-${UUID.randomUUID()}").apply { mkdirs() }
        val placed = ArrayList<String>()
        try {
            val stream = input.buffered()
            if (!isZip(stream)) return@withContext restoreLibrary(stream)
            unpack(stream, dir)
            val manifest = File(dir, MANIFEST).takeIf { it.exists() }?.let { readManifest(it) }
            if (manifest?.first != FORMAT || !File(dir, DATA).exists()) return@withContext RestoreResult.NotABackup
            if (manifest.second > VERSION) return@withContext RestoreResult.Newer
            val rows = readTables(File(dir, DATA))
            if (rows["projects"].isNullOrEmpty() && !File(dir, LIBRARY).exists()) return@withContext RestoreResult.NotABackup

            var missing = 0
            // De la ruta en la copia a la nueva ruta en la aplicación.
            val imagePaths = HashMap<String, String?>()
            fun place(path: String): String? {
                // Con containsKey: getOrPut repetiría la cuenta de una imagen que ya se sabe que falta.
                if (imagePaths.containsKey(path)) return imagePaths[path]
                val file = File(dir, "img-" + path.substringAfterLast('/'))
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                if (file.exists()) BitmapFactory.decodeFile(file.path, bounds)
                val found = if (bounds.outWidth <= 0) { missing++; null } else images.adopt(file).also(placed::add)
                imagePaths[path] = found
                return found
            }

            val (names, library) = db.withTransaction {
                insert(db.openHelper.writableDatabase, rows, ::place) to
                    File(dir, LIBRARY).takeIf { it.exists() }?.let { ideas.importBackup(it.readText()) }
            }
            RestoreResult.Done(names, library?.imported?.size ?: 0, library?.skippedDuplicates ?: 0, missing)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo recuperar la copia", e)
            placed.forEach(images::delete)
            if (e is BadBackup) RestoreResult.NotABackup else RestoreResult.Failed
        } finally {
            dir.deleteRecursively()
        }
    }

    private suspend fun restoreLibrary(stream: InputStream): RestoreResult {
        val raw = stream.readAtMost(MAX_DATA)?.toString(Charsets.UTF_8) ?: return RestoreResult.NotABackup
        val result = (if (raw.trimStart().startsWith("{")) ideas.importBackup(raw) else null) ?: return RestoreResult.NotABackup
        return RestoreResult.Done(emptyList(), result.imported.size, result.skippedDuplicates, 0)
    }

    private fun isZip(stream: InputStream): Boolean {
        stream.mark(4)
        val head = ByteArray(2)
        val n = stream.read(head)
        stream.reset()
        return n == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
    }

    /** Solo se aceptan los nombres que esta clase escribe; ninguno decide dónde se guarda nada. */
    private fun unpack(stream: InputStream, dir: File) {
        var total = 0L
        var count = 0
        ZipInputStream(stream).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++count > MAX_ENTRIES) throw BadBackup("Demasiados archivos")
                val name = entry.name
                val target = when {
                    name == MANIFEST || name == DATA || name == LIBRARY -> File(dir, name)
                    IMAGE_NAME.matches(name) -> File(dir, "img-" + name.substringAfter('/'))
                    else -> continue
                }
                val limit = if (target.name.startsWith("img-")) MAX_IMAGE else MAX_DATA
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var size = 0L
                    while (true) {
                        val n = zip.read(buffer)
                        if (n < 0) break
                        size += n
                        total += n
                        if (size > limit || total > MAX_TOTAL) throw BadBackup("Demasiado grande")
                        out.write(buffer, 0, n)
                    }
                }
            }
        }
    }

    private fun readManifest(file: File): Pair<String, Int>? = bad {
        JsonReader(file.bufferedReader()).use { r ->
            var format = ""
            var version = 0
            r.beginObject()
            while (r.hasNext()) when (r.nextName()) {
                "format" -> format = r.nextString()
                "version" -> version = r.nextInt()
                else -> r.skipValue()
            }
            r.endObject()
            format to version
        }
    }

    private fun readTables(file: File): Map<String, List<Map<String, Any?>>> = bad {
        val known = tables.map { it.name }.toSet()
        val result = HashMap<String, List<Map<String, Any?>>>()
        JsonReader(file.bufferedReader()).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                val table = r.nextName()
                if (table !in known) { r.skipValue(); continue }
                val rows = ArrayList<Map<String, Any?>>()
                r.beginArray()
                while (r.hasNext()) {
                    val row = HashMap<String, Any?>()
                    r.beginObject()
                    while (r.hasNext()) {
                        val column = r.nextName()
                        when (r.peek()) {
                            JsonToken.STRING -> row[column] = r.nextString()
                            JsonToken.NUMBER -> row[column] = Num(r.nextString())
                            JsonToken.NULL -> { r.nextNull(); row[column] = null }
                            else -> r.skipValue()
                        }
                    }
                    r.endObject()
                    rows += row
                }
                r.endArray()
                result[table] = rows
            }
            r.endObject()
        }
        result
    }

    private class Num(val raw: String)
    private class Column(val name: String, val type: String, val required: Boolean)

    private fun insert(sql: SupportSQLiteDatabase, rows: Map<String, List<Map<String, Any?>>>, place: (String) -> String?): List<String> {
        val taken = sql.query("SELECT name FROM projects").use { c ->
            buildSet<String> { while (c.moveToNext()) add(c.getString(0)) }
        }.toMutableSet()
        val names = ArrayList<String>()
        // Por tabla: identificador en la copia → identificador nuevo.
        val ids = HashMap<String, HashMap<String, String>>()
        tables.forEach { table ->
            val columns = sql.query("PRAGMA table_info(`${table.name}`)").use { c ->
                buildList<Column> { while (c.moveToNext()) add(Column(c.getString(1), c.getString(2), c.getInt(3) == 1)) }
            }
            val mine = ids.getOrPut(table.name) { HashMap() }
            val refs = table.refs.associateBy { it.column }
            row@ for (row in rows[table.name].orEmpty()) {
                val values = ContentValues()
                for (column in columns) {
                    val raw = row[column.name]
                    val ref = refs[column.name]
                    when {
                        ref != null -> {
                            val to = ids[ref.table]?.get(raw as? String)
                            if (to == null && !ref.optional) continue@row
                            values.put(column.name, to)
                        }
                        table.ownId && column.name == "id" -> {
                            val old = raw as? String ?: continue@row
                            val new = UUID.randomUUID().toString()
                            // Un id repetido en la copia no puede ser de dos cosas a la vez.
                            if (mine.putIfAbsent(old, new) != null) continue@row
                            values.put("id", new)
                        }
                        table.image && column.name == IMAGE -> values.put(IMAGE, (raw as? String)?.let(place))
                        else -> values.putTyped(column, raw)
                    }
                }
                if (table.name == "projects") {
                    val name = uniqueName(values.getAsString("name").ifBlank { "Sin título" }, taken)
                    values.put("name", name)
                    taken += name
                    names += name
                }
                // IGNORE solo descarta pares repetidos; todo lo demás lleva identificador nuevo.
                // Las columnas van entre comillas: «order» es palabra reservada.
                sql.execSQL(
                    "INSERT OR IGNORE INTO `${table.name}` (${columns.joinToString { "`${it.name}`" }}) VALUES (${columns.joinToString { "?" }})",
                    Array(columns.size) { values.get(columns[it].name) }
                )
            }
        }
        return names
    }

    /** Lo que falte (una copia de otra versión) o no cuadre toma un valor neutro. */
    private fun ContentValues.putTyped(column: Column, raw: Any?) {
        val name = column.name
        when (column.type) {
            "INTEGER" -> {
                val n = (raw as? Num)?.raw?.let { it.toLongOrNull() ?: it.toDoubleOrNull()?.toLong() }
                if (n == null && !column.required) putNull(name) else put(name, n ?: 0L)
            }
            "REAL" -> {
                val n = (raw as? Num)?.raw?.toDoubleOrNull()?.takeIf { it.isFinite() }
                if (n == null && !column.required) putNull(name) else put(name, n ?: 0.0)
            }
            else -> {
                val text = raw as? String
                if (text == null && !column.required) putNull(name) else put(name, text.orEmpty())
            }
        }
    }

    private fun uniqueName(name: String, taken: Set<String>): String {
        if (name !in taken) return name
        val copy = "$name (copia)"
        if (copy !in taken) return copy
        return generateSequence(2) { it + 1 }.map { "$name (copia $it)" }.first { it !in taken }
    }

    private class BadBackup(message: String, cause: Throwable? = null) : IOException(message, cause)

    private inline fun <T> bad(block: () -> T): T = try {
        block()
    } catch (e: Exception) {
        throw BadBackup("Contenido ilegible", e)
    }

    private fun InputStream.readAtMost(limit: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toByteArray()
            out.write(buffer, 0, n)
            if (out.size() > limit) return null
        }
    }

    companion object {
        const val MIME = "application/zip"
        internal const val FORMAT = "storyvault-historias"
        internal const val VERSION = 1
        internal const val MANIFEST = "manifest.json"
        internal const val DATA = "historias.json"
        internal const val LIBRARY = "biblioteca.json"
        private const val IMAGE = "imagePath"
        private const val TAG = "ProjectBackup"
        private const val MAX_ENTRIES = 20_000
        private const val MAX_DATA = 128L * 1024 * 1024
        private const val MAX_IMAGE = 32L * 1024 * 1024
        private const val MAX_TOTAL = 2L * 1024 * 1024 * 1024
        private val IMAGE_NAME = Regex("images/[A-Za-z0-9_-]{1,80}\\.[A-Za-z0-9]{1,5}")

        fun fileName(project: String?, date: String): String {
            val what = project?.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")?.trim()?.take(60)?.ifBlank { null } ?: "todo"
            return "StoryVault - $what - $date.zip"
        }
    }
}
