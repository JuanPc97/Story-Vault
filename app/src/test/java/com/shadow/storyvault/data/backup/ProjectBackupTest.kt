package com.shadow.storyvault.data.backup

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.shadow.storyvault.data.image.ImageStore
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.repository.IdeaRepository
import com.shadow.storyvault.data.repository.SaveQueue
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaSeed
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ProjectBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val images = ImageStore(context)

    private inner class Device {
        val db = Room.inMemoryDatabaseBuilder(context, StoryVaultDatabase::class.java).allowMainThreadQueries().build()
        val repo = VaultRepository(db)
        val ideas = IdeaRepository(db)
        val backup = ProjectBackup(context, db, ideas, images, SaveQueue())

        suspend fun export(id: String? = null) = ByteArrayOutputStream().also { backup.write(it, id) }.toByteArray()
        suspend fun restore(bytes: ByteArray) = backup.read(ByteArrayInputStream(bytes))

        private fun tables() = db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite%' AND name NOT LIKE 'room%' AND name NOT LIKE 'android%'"
        ).use { c -> buildList<String> { while (c.moveToNext()) add(c.getString(0)) } }

        /** Cada celda de cada tabla. */
        fun dump(): Map<String, List<List<String?>>> = tables().associateWith { t ->
            db.openHelper.readableDatabase.query("SELECT * FROM `$t`").use { c ->
                buildList { while (c.moveToNext()) add((0 until c.columnCount).map { if (c.isNull(it)) null else c.getString(it) }) }
            }.sortedBy { it.toString() }
        }

        fun assertHealthy() {
            db.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        }
    }

    private val a = Device()
    private val b = Device()

    @Before fun log() { ShadowLog.stream = System.out }

    @After fun close() { a.db.close(); b.db.close() }

    private fun picture(): String {
        val file = File(context.cacheDir, "foto.jpg")
        file.outputStream().use { Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return images.adopt(file)
    }

    private suspend fun fill(): String {
        val id = a.repo.seedDemoProject()
        a.repo.setCharacterImage(a.repo.observeCharacters(id).first().first { it.name.startsWith("Marina") }.id, picture())
        a.repo.updateProjectImage(id, picture())
        a.ideas.createPreparedIdea(IdeaSeed("Premisa «rara» 🧵", "línea\n\"dos\"", IdeaCategory.PLOT, listOf("#x")))
        return id
    }

    /** Lo mismo dicho sin identificadores: así se comparan el original y su copia. */
    private suspend fun story(d: Device, id: String): String {
        val r = d.repo
        val chars = r.observeCharacters(id).first().associateBy { it.id }
        val places = r.observeScenarios(id).first().associateBy { it.id }
        val lines = r.observeStoryLines(id).first().associateBy { it.id }
        val acts = r.observeActs(id).first().associateBy { it.id }
        val events = r.observeEvents(id).first().associateBy { it.id }
        val rels = r.observeRelationships(id).first().associateBy { it.id }
        return buildString {
            events.values.sortedBy { it.temporalOrder }.forEach { e ->
                appendLine(
                    listOf(
                        e.title, e.summary, e.developmentText, e.canvasX, e.canvasY, e.temporalOrder, e.importance, e.category, e.eventTypeIds,
                        e.markerIds, e.durationType, e.durationStart, e.durationEnd, e.createdAt, acts[e.actId]?.name, places[e.scenarioId]?.name,
                        e.characterIds.map { chars.getValue(it).name }.sorted(), e.storyLineIds.map { lines.getValue(it).name }.sorted()
                    )
                )
            }
            chars.values.sortedBy { it.name }.forEach { appendLine(it.copy(id = "", projectId = "", imagePath = it.imagePath?.let { "sí" })) }
            places.values.sortedBy { it.name }.forEach { appendLine(it.copy(id = "", projectId = "")) }
            lines.values.sortedBy { it.order }.forEach { appendLine(it.copy(id = "", projectId = "")) }
            r.observeNotes(id).first().sortedBy { it.text }.forEach { appendLine(it.copy(id = "", projectId = "")) }
            r.observeConnections(id).first().map { "${events[it.sourceEventId]?.title}>${events[it.targetEventId]?.title} ${it.type}" }.sorted().forEach(::appendLine)
            r.observeEventRelations(id).first().map { "${events[it.sourceEventId]?.title}>${events[it.targetEventId]?.title} ${it.type}" }.sorted().forEach(::appendLine)
            rels.values.map { "${chars[it.characterAId]?.name}-${chars[it.characterBId]?.name} ${it.type} ${it.description}" }.sorted().forEach(::appendLine)
            r.observeRelationshipStages(id).first().map { "${rels[it.relationshipId]?.type} ${events[it.eventId]?.title} ${it.label} ${it.note} ${it.order}" }.sorted().forEach(::appendLine)
            r.observeSecrets(id).first().map { s -> "${s.title} ${s.truth} ${s.kind} " + s.links.map { "${events[it.eventId]?.title} ${it.role} ${it.note}" }.sorted() }.sorted().forEach(::appendLine)
        }
    }

    @Test
    fun otroDispositivo_recibeLaHistoriaEntera() = runBlocking {
        val id = fill()
        val result = b.restore(a.export()) as RestoreResult.Done
        assertEquals(listOf("La estación de las tres campanas"), result.projects)
        assertEquals(1, result.ideas)
        assertEquals(0, result.missingImages)
        val copy = b.repo.observeProjects().first().single()
        val before = story(a, id)
        assertTrue(before.lines().size > 40)
        assertEquals(before, story(b, copy.id))
        assertEquals(a.repo.observeProjects().first().single().copy(id = "", imagePath = ""), copy.copy(id = "", imagePath = ""))
        assertNotNull(images.resolve(copy.imagePath))
        assertEquals("Premisa «rara» 🧵", b.ideas.observeIdeas().first().single().title)
        b.assertHealthy()
    }

    @Test
    fun recuperarSobreLoExistente_noTocaNadaYCreaUnaCopiaAparte() = runBlocking {
        val id = fill()
        val before = a.dump()
        val backup = a.export()
        a.restore(backup)
        val result = a.restore(backup) as RestoreResult.Done
        assertEquals(listOf("La estación de las tres campanas (copia 2)"), result.projects)
        assertEquals("la Biblioteca no se duplica", 0, result.ideas)
        val after = a.dump()
        before.forEach { (table, rows) -> assertTrue(table, after.getValue(table).containsAll(rows)) }
        assertEquals(3, a.repo.observeProjects().first().size)
        a.assertHealthy()
        // Borrar la copia no se lleva la imagen ni las filas del original.
        val copy = a.repo.observeProjects().first().first { it.name.endsWith("(copia 2)") }
        assertNotEquals(a.repo.observeProjects().first().first { it.id == id }.imagePath, copy.imagePath)
        a.repo.deleteProject(copy.id)
        assertEquals(13, a.repo.observeEvents(id).first().size)
    }

    @Test
    fun unaSolaHistoria_noArrastraLasDemasNiLaBiblioteca() = runBlocking {
        fill()
        val other = a.repo.createProject("Sal")
        val result = b.restore(a.export(other)) as RestoreResult.Done
        assertEquals(listOf("Sal"), result.projects)
        assertEquals(0, b.ideas.observeIdeas().first().size)
        assertEquals(3, b.repo.observeActs(b.repo.observeProjects().first().single().id).first().size)
    }

    @Test
    fun laCopiaDeSoloBiblioteca_sigueSirviendo() = runBlocking {
        fill()
        val result = b.restore(a.ideas.exportBackup().toByteArray()) as RestoreResult.Done
        assertEquals(1, result.ideas)
        assertTrue(result.projects.isEmpty())
    }

    private fun edit(zip: ByteArray, change: (String, ByteArray) -> Pair<String, ByteArray>?): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { o ->
            ZipInputStream(ByteArrayInputStream(zip)).use { i ->
                while (true) {
                    val e = i.nextEntry ?: break
                    val (name, body) = change(e.name, i.readBytes()) ?: continue
                    o.putNextEntry(ZipEntry(name)); o.write(body); o.closeEntry()
                }
            }
        }
        return out.toByteArray()
    }

    @Test
    fun archivosAjenosODañados_seRechazanSinCambiarNada() = runBlocking {
        fill()
        val good = a.export()
        val before = b.dump()
        val files = context.filesDir.walk().count()
        assertEquals(RestoreResult.NotABackup, b.restore(ByteArray(0)))
        assertEquals(RestoreResult.NotABackup, b.restore("hola".toByteArray()))
        assertEquals(RestoreResult.NotABackup, b.restore("{\"a\":1}".toByteArray()))
        assertEquals(RestoreResult.NotABackup, b.restore(edit(good) { n, _ -> n to "{{{".toByteArray() }))
        assertEquals(RestoreResult.NotABackup, b.restore(edit(good) { n, d -> if (n == ProjectBackup.MANIFEST) null else n to d }))
        assertEquals(
            RestoreResult.Newer,
            b.restore(edit(good) { n, d -> n to if (n == ProjectBackup.MANIFEST) String(d).replace("\"version\":1", "\"version\":99").toByteArray() else d })
        )
        assertFalse(b.restore(good.copyOf(good.size / 3)) is RestoreResult.Done)
        assertEquals(before, b.dump())
        assertEquals("no quedan imágenes sueltas", files, context.filesDir.walk().count())
        assertTrue(context.cacheDir.listFiles().orEmpty().none { it.name.startsWith("recuperar-") || it.name.startsWith("copia") })
    }

    @Test
    fun rutasMaliciosas_noEscribenFuera() = runBlocking {
        fill()
        val outside = File(context.filesDir, "intruso.txt")
        val zip = edit(a.export()) { n, d -> if (n == ProjectBackup.LIBRARY) "images/../../files/intruso.txt" to d else n to d }
        assertTrue(b.restore(zip) is RestoreResult.Done)
        assertFalse(outside.exists())
        // Una ruta ajena dentro de los datos tampoco sirve para apropiarse de un archivo.
        val steal = edit(a.export()) { n, d ->
            n to if (n == ProjectBackup.DATA) String(d).replace(Regex("images\\\\?/[A-Za-z0-9-]+\\.jpg"), "../databases/storyvault.db").toByteArray() else d
        }
        val result = b.restore(steal) as RestoreResult.Done
        assertEquals("una sola ruta ajena, aunque la usen dos fichas", 1, result.missingImages)
        assertTrue(b.repo.observeProjects().first().any { it.imagePath == null })
        b.assertHealthy()
    }

    @Test
    fun referenciasRotas_seDescartanSinRomperElResto() = runBlocking {
        fill()
        val events = a.repo.observeEvents(a.repo.observeProjects().first().single().id).first()
        val gone = events.first { it.title == "Nilo se niega" }.id
        val zip = edit(a.export()) { n, d ->
            // El acontecimiento desaparece de su tabla, pero siguen apuntando a él.
            n to if (n == ProjectBackup.DATA) String(d).replaceFirst("\"id\":\"$gone\"", "\"id\":null").toByteArray() else d
        }
        val result = b.restore(zip) as RestoreResult.Done
        val id = b.repo.observeProjects().first().single().id
        assertEquals(1, result.projects.size)
        assertEquals(12, b.repo.observeEvents(id).first().size)
        assertEquals("la etapa se queda sin acontecimiento", 5, b.repo.observeRelationshipStages(id).first().size)
        b.assertHealthy()
    }
}
