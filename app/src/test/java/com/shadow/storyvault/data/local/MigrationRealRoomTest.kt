package com.shadow.storyvault.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.ProjectStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Una instalación existente, en disco y con contenido, se abre con el código actual. Room valida el
 * esquema completo al abrir; además se compara cada celda de cada tabla antigua antes y después.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class MigrationRealRoomTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "instalacion-antigua.db"

    @After
    fun clean() { context.deleteDatabase(name) }

    private fun createOld(version: Int) = InstalacionAntigua.crear(context, name, version)

    private fun dump(db: SQLiteDatabase, table: String, columns: List<String>) = InstalacionAntigua.volcar(db, table, columns)

    private fun openCurrent() = Room.databaseBuilder(context, StoryVaultDatabase::class.java, name)
        .addMigrations(*ALL_MIGRATIONS).allowMainThreadQueries().build()

    private fun check(from: Int) = runBlocking {
        val before = createOld(from)
        val room = openCurrent()
        val repo = VaultRepository(room)
        val project = repo.observeProjects().first().single()
        assertEquals("Novela", project.name)
        assertEquals("", project.synopsis)
        assertEquals(ProjectStatus.ACTIVE, project.status)
        assertEquals(402, repo.getEvents("p1").size)
        val people = repo.observeCharacters("p1").first()
        assertEquals(setOf("Ana", "Beto"), people.map { it.name }.toSet())
        assertTrue(people.all { it.backstory.isEmpty() })
        assertTrue(repo.observeSecrets("p1").first().isEmpty())
        assertTrue(repo.observeRelationshipStages("p1").first().isEmpty())
        room.close()

        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            assertEquals(5, db.version)
            before.forEach { (table, rows) ->
                val columns = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(from))
                    .tables.single { it.tableName == table }.columnNames
                assertEquals("Cambió la tabla $table", rows, dump(db, table, columns))
            }
            db.rawQuery("PRAGMA foreign_key_check", null).use { assertEquals(0, it.count) }
            db.rawQuery("PRAGMA integrity_check", null).use { it.moveToFirst(); assertEquals("ok", it.getString(0)) }
        }
    }

    @Test fun de4a5_conservaCadaCelda() = check(4)
    @Test fun de3a5_conservaCadaCelda() = check(3)
    @Test fun de2a5_conservaCadaCelda() = check(2)
    @Test fun de1a5_conservaCadaCelda() = check(1)

    @Test
    fun trasMigrar_loNuevoFuncionaYRespetaLasCascadas() = runBlocking {
        createOld(4)
        var room = openCurrent()
        var db = room.openHelper.writableDatabase
        db.execSQL("INSERT INTO relationship_stages (id,relationshipId,eventId,label,note,sortOrder) VALUES ('st1','cr1','e1','Desconfianza','',0)")
        db.execSQL("INSERT INTO secrets (id,projectId,title,truth,kind,createdAt,updatedAt) VALUES ('m1','p1','¿Quién?','Beto','mystery',1,1)")
        db.execSQL("INSERT INTO secret_events (secretId,eventId,role,note) VALUES ('m1','e1','clue','')")
        room.close()
        room = openCurrent() // Segunda apertura: ya no hay migración, lo guardado sigue.
        val repo = VaultRepository(room)
        assertEquals("e1", repo.observeRelationshipStages("p1").first().single().eventId)
        assertEquals(setOf("e1"), repo.observeSecrets("p1").first().single().clueEventIds.toSet())
        db = room.openHelper.writableDatabase
        db.execSQL("DELETE FROM events WHERE id='e1'")
        assertNull(repo.observeRelationshipStages("p1").first().single().eventId)
        assertTrue(repo.observeSecrets("p1").first().single().links.isEmpty())
        room.close()
    }
}
