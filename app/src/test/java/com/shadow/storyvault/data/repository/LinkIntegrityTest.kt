package com.shadow.storyvault.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.shadow.storyvault.data.local.StoryVaultDatabase
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.domain.StoryLineKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Editar una ficha o una línea no puede soltar los vínculos que cuelgan de ella.
 * Se prueba con Room real: `INSERT OR REPLACE` borra la fila y arrastra en cascada los cruces.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class LinkIntegrityTest {
    private lateinit var db: StoryVaultDatabase
    private lateinit var repo: VaultRepository

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, StoryVaultDatabase::class.java).build()
        repo = VaultRepository(db)
    }

    @After
    fun close() = db.close()

    private suspend fun links(id: String): Map<String, Pair<Set<String>, Set<String>>> =
        repo.getEvents(id).associate { it.id to (it.storyLineIds.toSet() to it.characterIds.toSet()) }

    @Test
    fun editarUnPersonaje_conservaSusAcontecimientos() = runBlocking {
        val id = repo.seedDemoProject()
        val before = links(id)
        val marina = repo.observeCharacters(id).first().first { it.name.startsWith("Marina") }
        repo.upsertCharacter(marina.copy(age = "29"))
        assertEquals(before, links(id))
    }

    @Test
    fun renombrarUnaLinea_conservaSusAcontecimientos() = runBlocking {
        val id = repo.seedDemoProject()
        val before = links(id)
        repo.upsertStoryLine(repo.getStoryLines(id).first().copy(name = "Otra"))
        assertEquals(before, links(id))
    }

    @Test
    fun moverVariosDeActo_conservaPersonajesYLineas() = runBlocking {
        val id = repo.seedDemoProject()
        val before = links(id)
        val act = repo.observeActs(id).first().last().id
        repo.setEventsAct(id, repo.getEvents(id).take(3).map(Event::id), act)
        assertEquals(before, links(id))
    }

    @Test
    fun moverVariosDeLinea_conservaPersonajes() = runBlocking {
        val id = repo.seedDemoProject()
        val before = links(id).mapValues { it.value.second }
        val line = repo.getStoryLines(id).last().id
        repo.setEventsStoryLine(id, repo.getEvents(id).take(3).map(Event::id), line)
        assertEquals(before, links(id).mapValues { it.value.second })
    }

    @Test
    fun borrarUnaLinea_noVaciaLasDemas() = runBlocking {
        val id = repo.seedDemoProject()
        val extra = repo.addStoryLine(id, "Temporal", StoryLineKind.CUSTOM)
        val before = links(id)
        repo.deleteStoryLine(id, extra)
        assertEquals(before, links(id))
    }

    @Test
    fun abrirUnProyecto_noMarcaTodoComoRecienEditado() = runBlocking {
        val id = repo.seedDemoProject()
        val before = repo.getEvents(id).associate { it.id to it.updatedAt }
        assertTrue(before.isNotEmpty())
        Thread.sleep(5)
        repo.ensureTimelineIntegrity(id)
        assertEquals(before, repo.getEvents(id).associate { it.id to it.updatedAt })
    }
}
