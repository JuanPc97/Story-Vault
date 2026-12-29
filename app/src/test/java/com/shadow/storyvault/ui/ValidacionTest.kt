package com.shadow.storyvault.ui

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.local.InstalacionAntigua
import com.shadow.storyvault.data.local.RoomSchemaTestSupport
import com.shadow.storyvault.data.prefs.ThemeMode
import com.shadow.storyvault.domain.LibraryViewMode
import com.shadow.storyvault.domain.guide.LaboratoryCodec
import com.shadow.storyvault.domain.guide.LaboratoryEvent
import com.shadow.storyvault.domain.guide.LaboratoryStory
import com.shadow.storyvault.ui.Capturas.capturar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

abstract class Validacion : Recorrido() {
    protected val container get() = ApplicationProvider.getApplicationContext<StoryVaultApplication>().container
    protected fun demo() = runBlocking { container.repository.observeProjects().first().first { "campanas" in it.name }.id }
    protected fun esperar(what: String, ok: () -> Boolean) = try { rule.waitUntil(8000) { rule.waitForIdle(); ok() } } catch (e: Throwable) { throw AssertionError("No ocurrió: $what", e) }
    protected fun caja(t: String): Rect = rule.onAllNodes(hasText(t, substring = true)).onFirst().fetchSemanticsNode().boundsInRoot
}

/** El móvil del autor: base v4, preferencias, imágenes y borrador, abiertos con la aplicación nueva. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class ActualizarInstalacionTest : Validacion() {
    private lateinit var before: Map<String, List<List<String?>>>
    private val draft = LaboratoryCodec.encode(LaboratoryStory("Borrador mío", listOf(LaboratoryEvent("l1", 0, 0, "La llegada", "Nadie la espera.", ""))))

    // Antes de que arranque la actividad.
    @get:Rule(order = -2)
    val instalada = object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            InstalacionAntigua.crear(context, "storyvault.db", 4, sinActo = false)
            File(context.filesDir, "images").mkdirs()
            Bitmap.createBitmap(60, 40, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF00AA55.toInt()) }
                .compress(Bitmap.CompressFormat.JPEG, 90, File(context.filesDir, "images/vieja.jpg").outputStream())
            SQLiteDatabase.openDatabase(context.getDatabasePath("storyvault.db").path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                db.execSQL("UPDATE projects SET imagePath='images/vieja.jpg'"); db.execSQL("UPDATE characters SET imagePath='images/vieja.jpg' WHERE id='c1'")
                val schema = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(4))
                before = schema.tables.associate { it.tableName to InstalacionAntigua.volcar(db, it.tableName, it.columnNames) }
            }
            runBlocking {
                val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
                PreferenceDataStoreFactory.create(scope = scope) { context.preferencesDataStoreFile("storyvault_prefs") }.edit {
                    it[stringPreferencesKey("theme_mode")] = "dark"; it[stringPreferencesKey("last_project_id")] = "p1"
                    it[booleanPreferencesKey("script_show_summary")] = true; it[booleanPreferencesKey("script_show_acts")] = false
                    it[stringPreferencesKey("library_view_mode")] = "list"; it[stringPreferencesKey("laboratory_draft")] = draft
                }
                scope.coroutineContext.job.cancelAndJoin()
            }
        }
    }

    @Test fun seAbreEnteraYNoPierdeNada() {
        awaitText("Novela"); rule.capturar("v_actualizada_inicio")
        tab("Biblioteca").performClick(); awaitText("Premisa")
        tab("Taller").performClick(); awaitText("Laboratorio"); text("Laboratorio").performClick(); awaitText("La llegada"); awaitText("Nadie la espera.")
        desc("Volver").performClick(); awaitText("Mezclador"); tab("Historias").performClick(); awaitText("Novela")
        text("Novela").performClick(); awaitText("Lo que llevas escrito"); rule.capturar("v_actualizada_panel")
        tab("Lienzo").performClick(); rule.waitForIdle(); tab("Tiempo").performClick(); awaitText("Telar")
        tab("Elenco").performClick(); awaitText("Ana"); rule.capturar("v_actualizada_elenco")
        tab("Vínculos").performClick(); awaitText("amigos"); tab("Lugares").performClick(); awaitText("Ciudad")
        tab("Textos").performClick(); awaitText("Nota"); tab("Guion").performClick(); rule.waitForIdle()
        runBlocking {
            container.saves.drain()
            val p = container.preferences
            assertEquals(ThemeMode.DARK, p.themeMode.first()); assertEquals("p1", p.lastProjectId.first())
            assertEquals(LibraryViewMode.LIST, p.libraryViewMode.first()); assertEquals(draft, p.laboratoryDraft.first())
            assertTrue(p.scriptConfig.first().let { it.showSummary && !it.showActs })
            assertTrue(container.imageStore.resolve("images/vieja.jpg") != null)
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        SQLiteDatabase.openDatabase(context.getDatabasePath("storyvault.db").path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            assertEquals(5, db.version)
            val schema = RoomSchemaTestSupport.parse(RoomSchemaTestSupport.loadSchemaJson(4))
            schema.tables.forEach { t ->
                val now = InstalacionAntigua.volcar(db, t.tableName, t.columnNames)
                assertEquals("Mirar no debe cambiar ${t.tableName}", before.getValue(t.tableName), now)
            }
        }
    }
}

/** Tiempos y estabilidad con una historia de meses de trabajo. En JVM: sirven para comparar, no para un móvil. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class HistoriaGrandeTest : Validacion() {
    private fun crear(events: Int, people: Int): String = runBlocking {
        val repo = container.repository
        val id = repo.createProject("Saga de $events")
        repo.ensureTimelineIntegrity(id)
        val db = container.database.openHelper.writableDatabase
        val acts = db.query("SELECT id FROM acts WHERE projectId=?", arrayOf<Any?>(id)).use { c -> buildList<String> { while (c.moveToNext()) add(c.getString(0)) } }
        val line = db.query("SELECT id FROM story_lines WHERE projectId=?", arrayOf<Any?>(id)).use { c -> c.moveToFirst(); c.getString(0) }
        db.beginTransaction()
        repeat(people) { db.execSQL("INSERT INTO characters (id,projectId,name,description,personality,goal,motivation,fear,arc,notes,backstory) VALUES ('$id-c$it','$id','Persona ${"%03d".format(it)}','d','','','','','','','')") }
        repeat(people) { db.execSQL("INSERT INTO scenarios (id,projectId,name,description,createdAt,updatedAt) VALUES ('$id-s$it','$id','Lugar $it','x',1,1)") }
        repeat(events) { i ->
            db.execSQL(
                "INSERT INTO events (id,projectId,title,summary,developmentText,eventTypes,category,importance,actId,canvasX,canvasY,temporalOrder,durationType,createdAt,updatedAt,scenarioId,markers) VALUES (?,?,?,?,?,'plot','narrative',2,?,?,?,?,'instant',1,1,?,'')",
                arrayOf<Any?>("$id-e$i", id, "Suceso $i", "Resumen $i", "palabra ".repeat(300), acts[i * acts.size / events], (i % 25) * 600f, (i / 25) * 420f, i, "$id-s${i % people}")
            )
            db.execSQL("INSERT INTO event_story_lines (eventId,storyLineId) VALUES ('$id-e$i','$line')")
            listOf(i % people, i * 7 % people, i * 13 % people).distinct().forEach { db.execSQL("INSERT INTO event_characters (eventId,characterId) VALUES ('$id-e$i','$id-c$it')") }
            if (i > 0) db.execSQL("INSERT INTO connections (id,projectId,sourceEventId,targetEventId,relationshipType) VALUES ('$id-k$i','$id','$id-e${i - 1}','$id-e$i','causal')")
        }
        repeat(people) { db.execSQL("INSERT INTO character_relationships (id,projectId,characterAId,characterBId,type,description) VALUES ('$id-r$it','$id','$id-c$it','$id-c${(it * 3 + 1) % people}','Aliados','')") }
        db.setTransactionSuccessful(); db.endTransaction()
        container.database.invalidationTracker.refreshVersionsAsync()
        repo.updateProjectDetails(id, "", com.shadow.storyvault.domain.ProjectStatus.ACTIVE)
        id
    }

    @Test fun abrirYRecorrer() {
        awaitText("Empieza una historia")
        val report = StringBuilder()
        listOf(30 to 8, 600 to 80).forEach { (n, people) ->
            val id = crear(n, people)
            val times = LinkedHashMap<String, Long>()
            fun medir(what: String, wait: String, action: () -> Unit) {
                val t = System.nanoTime(); action(); awaitText(wait); rule.waitForIdle(); times[what] = (System.nanoTime() - t) / 1_000_000
            }
            awaitText("Saga de $n")
            medir("panel", "Lo que llevas escrito") { text("Saga de $n").performClick() }
            medir("lienzo", "Suceso") { tab("Lienzo").performClick() }
            rule.capturar("v_grande_${n}_lienzo")
            medir("telar", "Telar") { tab("Tiempo").performClick() }; rule.capturar("v_grande_${n}_telar")
            medir("escaleta", "Suceso 1") { tab("Escaleta").performClick() }
            medir("presencia", "Persona") { tab("Presencia").performClick() }; rule.capturar("v_grande_${n}_presencia")
            medir("elenco", "Persona") { tab("Elenco").performClick() }
            medir("vínculos", "Vínculos") { tab("Vínculos").performClick() }; rule.capturar("v_grande_${n}_vinculos")
            if (people > 14) {
                text("Señalar a alguien").performClick(); awaitText("¿A quién?"); text("Persona 007").performClick()
                awaitText("Vínculos de Persona 007"); rule.capturar("v_grande_${n}_vinculos_uno"); text("Ver el conjunto").performClick(); awaitText("con más vínculos")
            }
            medir("guion", "Suceso 0") { tab("Textos").performClick(); tab("Guion").performClick() }
            medir("buscar", "Resumen ${n - 1}") { desc("Buscar").performClick(); awaitText("Busca en toda"); rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Resumen ${n - 1}") }
            desc("Volver").performClick(); rule.waitForIdle(); desc("Volver").performClick(); awaitText("StoryVault")
            val t = System.nanoTime()
            val bytes = java.io.ByteArrayOutputStream().also { out -> runBlocking { container.backup.write(out, id) } }.toByteArray()
            times["guardar copia"] = (System.nanoTime() - t) / 1_000_000
            val t2 = System.nanoTime()
            runBlocking { container.backup.read(bytes.inputStream()) }
            times["recuperar copia"] = (System.nanoTime() - t2) / 1_000_000
            report.append("$n acontecimientos: $times · copia ${bytes.size / 1024} KB\n")
        }
        println("TIEMPOS\n$report")
        File(System.getProperty("storyvault.capturas")!!, "tiempos.txt").writeText(report.toString())
    }
}

/** Un acontecimiento con un texto descomunal: la historia tiene que seguir abriéndose. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TextoEnormeTest : Validacion() {
    private fun con(bytes: Int) {
        seed(ThemeMode.LIGHT); awaitText("tres campanas")
        val id = demo()
        runBlocking {
            val e = container.repository.getEvents(id).first()
            container.repository.upsertEvent(e.copy(developmentText = "a".repeat(bytes)))
            assertEquals(bytes, container.repository.getEvents(id).first { it.id == e.id }.developmentText.length)
        }
        abrir(); tab("Tiempo").performClick(); awaitText("Telar")
    }
    @Test fun novecientosKB() = con(900_000)
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TextoMayorQueUnaFilaTest : Validacion() {
    @Test fun tresMegas() {
        seed(ThemeMode.LIGHT); awaitText("tres campanas")
        val id = demo()
        runBlocking {
            val e = container.repository.getEvents(id).first()
            container.repository.upsertEvent(e.copy(developmentText = "a".repeat(3_000_000)))
            assertEquals(3_000_000, container.repository.getEvents(id).first { it.id == e.id }.developmentText.length)
        }
        abrir()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class GirarPantallaTest : Validacion() {
    @Test fun loEscritoSobreviveYSeSigueEnElMismoSitio() {
        seed(ThemeMode.LIGHT); abrir()
        tab("Tiempo").performClick(); awaitText("Telar"); tab("Escaleta").performClick(); awaitText("El farolero")
        text("El farolero").performClick(); awaitText("En una frase")
        rule.onAllNodes(hasSetTextAction() and hasText("Nilo no pregunta", substring = true)).onFirst().performTextReplacement("Escrito antes de girar")
        rule.activityRule.scenario.recreate()
        awaitText("Escrito antes de girar"); awaitText("En una frase")
        runBlocking {
            container.saves.drain()
            assertEquals("Escrito antes de girar", container.repository.getEvents(demo()).first { it.title.startsWith("El farolero") }.developmentText)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class GestosTest : Validacion() {
    private fun lugar(t: String) = runBlocking { container.repository.getEvents(demo()).first { it.title == t }.let { Offset(it.canvasX, it.canvasY) } }
    private val raiz get() = rule.onAllNodes(isRoot()).onFirst()
    private fun carta(t: String) = desc(t).fetchSemanticsNode().boundsInRoot

    @Test fun lienzoYTelar() {
        seed(ThemeMode.LIGHT); abrir(); tab("Lienzo").performClick(); esperar("lienzo") { runCatching { carta("La tercera campana") }.isSuccess }
        rule.waitForIdle()
        // Arrastrar una carta la mueve y lo guarda.
        val antes = lugar("La tercera campana"); val c = carta("La tercera campana").center
        raiz.performTouchInput { down(c); repeat(8) { moveBy(Offset(0f, 25f)) }; up() }
        esperar("la carta se guarda en su nuevo sitio") { lugar("La tercera campana").y > antes.y + 50 }
        // Desplazar el fondo mueve la vista, no las cartas.
        val guardado = lugar("La tercera campana"); val a = carta("La tercera campana")
        val vacio = Offset(raiz.fetchSemanticsNode().size.width * 0.3f, raiz.fetchSemanticsNode().size.height * 0.24f)
        raiz.performTouchInput { down(vacio); repeat(6) { moveBy(Offset(12f, 10f)) }; up() }
        rule.waitForIdle()
        val b = carta("La tercera campana")
        assertTrue("la vista se desplaza: $a -> $b", b.left > a.left + 30); assertEquals(guardado, lugar("La tercera campana"))
        // Pellizcar acerca.
        raiz.performTouchInput {
            down(0, vacio + Offset(-60f, 0f)); down(1, vacio + Offset(60f, 0f))
            repeat(8) { updatePointerBy(0, Offset(-6f, 0f)); updatePointerBy(1, Offset(6f, 0f)); move() }
            up(0); up(1)
        }
        rule.waitForIdle(); rule.capturar("v_gestos_lienzo")
        val anchos = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { "campana" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() || "Nilo" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() }.map { it.boundsInRoot.width }
        assertTrue("el pellizco amplía: ${b.width} -> $anchos", anchos.max() > b.width * 1.3f)
        // En el telar, mantener pulsada una carta y llevarla dos puestos a la derecha.
        tab("Tiempo").performClick(); awaitText("Telar")
        fun orden() = runBlocking { container.repository.getEvents(demo()).map { it.title } }
        val o = orden(); val uno = caja(o[0]); val dos = caja(o[1])
        raiz.performTouchInput {
            down(uno.center); advanceEventTime(700); val paso = (dos.left - uno.left) * 1.05f / 10
            repeat(10) { moveBy(Offset(paso, 0f)) }; advanceEventTime(50); up()
        }
        esperar("el telar cambia el orden") { orden()[0] == o[1] && orden()[1] == o[0] }
        assertEquals("no se pierde ninguno", o.toSet(), orden().toSet())
        rule.capturar("v_gestos_telar")
    }
}

/** Cada control que se toca debe tener nombre y un tamaño que se acierte con el dedo. */
abstract class Accesibilidad : Validacion() {
    private val faults = LinkedHashSet<String>()
    private fun nombre(n: SemanticsNode): String {
        val c = n.config
        return (c.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + c.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            listOfNotNull(c.getOrNull(SemanticsProperties.EditableText)?.text)).joinToString(" ").trim()
    }
    protected fun auditar(where: String) {
        rule.capturar("v_${this::class.simpleName}_$where")
        val d = rule.density.density
        rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { n ->
            val root = n.root?.let { Rect(0f, 0f, rule.activity.window.decorView.width.toFloat(), rule.activity.window.decorView.height.toFloat()) } ?: return@forEach
            val b = n.boundsInRoot
            if (b.width <= 0 || b.height <= 0 || b.left <= 0 || b.top <= 0 || b.right >= root.right || b.bottom >= root.bottom) return@forEach
            val label = nombre(n)
            if (label.isEmpty() && n.config.getOrNull(SemanticsProperties.EditableText) == null) faults += "$where: sin nombre en $b"
            // Una carta del tablero mide lo que diga el zoom; se acerca, o se abre desde la escaleta.
            if (where == "lienzo" && label.length > 12) return@forEach
            val t = n.touchBoundsInRoot
            if (t.width / d < 47.5f || t.height / d < 47.5f) faults += "$where: «${label.take(30)}» mide ${(t.width / d).toInt()}×${(t.height / d).toInt()} dp"
        }
    }
    protected fun recorrer() {
        seed(ThemeMode.LIGHT); awaitText("tres campanas"); auditar("inicio")
        tab("Biblioteca").performClick(); awaitText("Idea de ejemplo"); auditar("biblioteca")
        tab("Taller").performClick(); awaitText("Laboratorio"); auditar("taller")
        text("Laboratorio").performClick(); awaitText("Título de la historia"); auditar("laboratorio"); desc("Volver").performClick(); awaitText("Laboratorio")
        tab("Historias").performClick(); abrir(); auditar("panel")
        tab("Lienzo").performClick(); rule.waitForIdle(); auditar("lienzo")
        tab("Tiempo").performClick(); awaitText("Telar"); auditar("telar")
        tab("Escaleta").performClick(); rule.waitForIdle(); auditar("escaleta")
        tab("Presencia").performClick(); rule.waitForIdle(); auditar("presencia")
        tab("Elenco").performClick(); awaitText("Marina"); auditar("elenco")
        tab("Vínculos").performClick(); rule.waitForIdle(); auditar("vinculos")
        tab("Lugares").performClick(); awaitText("Estación"); auditar("lugares")
        tab("Personajes").performClick(); awaitText("Marina Soler"); text("Marina Soler").performClick(); awaitText("Papel"); auditar("personaje")
        desc("Volver").performClick(); awaitText("Marina Soler")
        tab("Textos").performClick(); awaitText("Un idioma"); auditar("notas"); tab("Guion").performClick(); rule.waitForIdle(); auditar("guion")
        File(System.getProperty("storyvault.capturas")!!, "accesibilidad_${this::class.simpleName}.txt").writeText(faults.joinToString("\n"))
        assertTrue(faults.joinToString("\n"), faults.isEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class AccesibilidadTest : Accesibilidad() { @Test fun normal() = recorrer() }

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h568dp-320dpi")
class PantallaPequenaLetraGrandeTest : Accesibilidad() {
    @get:Rule(order = -2) val letra = object : ExternalResource() { override fun before() { RuntimeEnvironment.setFontScale(1.8f) } }
    @Test fun pequena() = recorrer()
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp-land-320dpi")
class MovilTumbadoTest : Accesibilidad() { @Test fun tumbado() = recorrer() }

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class GuardadoFallidoTest : Validacion() {
    @Test fun seAvisaYLosSiguientesSeGuardan() {
        seed(ThemeMode.LIGHT); awaitText("tres campanas")
        container.saves.submit { throw android.database.sqlite.SQLiteFullException("sin espacio") }
        awaitText("No se ha podido guardar"); rule.capturar("v_guardado_fallido")
        text("Entendido").performClick(); rule.waitForIdle()
        var after = false
        runBlocking { container.saves.submit { after = true }; container.saves.drain() }
        assertTrue(after); assertTrue(!container.saves.failed.value)
    }
}
