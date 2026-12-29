package com.shadow.storyvault.ui

import android.view.KeyEvent
import android.view.inspector.WindowInspector
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.shadow.storyvault.MainActivity
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.prefs.ThemeMode
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaSeed
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.ui.Capturas.capturar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Recorre la aplicación real de punta a punta y deja una captura de cada pantalla. */
abstract class Recorrido {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    protected fun text(t: String) = rule.onAllNodesWithText(t, substring = true).onFirst()
    protected fun desc(t: String) = rule.onAllNodesWithContentDescription(t, substring = true).onFirst()
    protected fun tab(t: String) = rule.onAllNodes(hasText(t) and isSelectable()).onFirst()
    protected fun awaitText(t: String) = try {
        rule.waitUntil(8000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        rule.capturar("fallo_${t.take(12)}")
        throw AssertionError("No apareció «$t»", e)
    }

    protected fun seed(theme: ThemeMode) = runBlocking {
        val c = (rule.activity.application as StoryVaultApplication).container
        c.preferences.setThemeMode(theme)
        val demo = c.repository.seedDemoProject()
        listOf("Los inviernos de Alba", "Cartas a un faro apagado", "Sal", "La casa que contaba los pasos").forEachIndexed { i, n ->
            val id = c.repository.createProject(n)
            if (i == 2) c.repository.updateProjectDetails(id, "", ProjectStatus.PAUSED)
        }
        c.preferences.setLastProjectId(demo)
        IdeaCategory.entries.take(8).forEachIndexed { i, cat ->
            c.ideaRepository.createPreparedIdea(
                IdeaSeed("Idea de ejemplo ${i + 1}", "Una puerta que solo se abre cuando alguien miente.", cat, listOf("#puertas"))
            )
        }
    }

    protected fun recorrido(p: String) {
        awaitText("tres campanas")
        rule.capturar("${p}_01_inicio")
        tab("Biblioteca").performClick(); awaitText("Idea de ejemplo"); rule.capturar("${p}_02_biblioteca")
        tab("Taller").performClick(); awaitText("Laboratorio"); rule.capturar("${p}_03_taller")
        text("Laboratorio").performClick(); awaitText("Incidente"); rule.capturar("${p}_04_laboratorio")
        desc("Volver").performClick()
        tab("Historias").performClick(); awaitText("Continuar")
        text("tres campanas").performClick()
        awaitText("Sigue donde lo dejaste"); awaitText("detalle por mirar"); rule.capturar("${p}_05_panel")
        tab("Lienzo").performClick(); awaitText("La tercera campana"); rule.capturar("${p}_06_lienzo")
        tab("Tiempo").performClick(); awaitText("Telar"); rule.capturar("${p}_07_telar")
        tab("Escaleta").performClick(); rule.capturar("${p}_08_escaleta")
        tab("Presencia").performClick(); rule.capturar("${p}_09_presencia")
        tab("Elenco").performClick(); awaitText("Marina"); rule.capturar("${p}_10_elenco")
        tab("Textos").performClick(); awaitText("Guion"); rule.capturar("${p}_11_notas")
        tab("Guion").performClick(); rule.capturar("${p}_12_guion")
        tab("Panel").performClick(); awaitText("Revisión")
        rule.onAllNodes(hasText("Revisión") and hasClickAction()).onFirst().performClick(); rule.capturar("${p}_13_revision")
        desc("Volver").performClick(); awaitText("Misterios")
        text("Misterios y promesas").performClick(); rule.capturar("${p}_14_misterios")
    }

    protected fun taller(p: String) {
        awaitText("tres campanas")
        desc("Ajustes").performClick(); awaitText("Guardar una copia de todo"); rule.capturar("${p}_40_ajustes"); cerrarHoja()
        tab("Taller").performClick(); awaitText("Laboratorio")
        text("Laboratorio").performClick(); awaitText("Incidente"); rule.capturar("${p}_41_laboratorio")
        text("Presentación de la historia").performClick(); awaitText("Cuéntalo aquí")
        rule.onAllNodes(hasSetTextAction() and hasText("Cuéntalo aquí", substring = true)).onFirst().performTextInput("Una casa junto al faro.")
        rule.capturar("${p}_42_laboratorio_editor")
        desc("Volver").performClick(); awaitText("Una casa junto al faro."); rule.capturar("${p}_43_laboratorio_escrito")
        desc("Volver").performClick(); awaitText("Mezclador")
        text("Mezclador").performClick(); awaitText("Las elijo yo")
        text("Idea de ejemplo 8").performClick(); text("Idea de ejemplo 7").performClick(); rule.capturar("${p}_44_mezclador")
        text("Mezclar").performClick(); awaitText("misma historia"); rule.capturar("${p}_45_mezcla")
        desc("Volver").performClick(); rule.waitForIdle(); desc("Volver").performClick(); awaitText("Preguntas creativas")
        text("Preguntas creativas").performClick(); awaitText("atascado"); rule.capturar("${p}_46_preguntas")
        text("Conflicto").performClick(); awaitText("Guardar como idea"); rule.capturar("${p}_47_pregunta")
        desc("Volver").performClick(); awaitText("atascado"); desc("Volver").performClick(); awaitText("Mezclador")
        tab("Historias").performClick(); abrir()
        tab("Elenco").performClick(); awaitText("Marina Soler")
        desc("Personaje").performClick(); awaitText("quién es"); rule.capturar("${p}_48_nuevo_personaje")
        text("Vamos a descubrirlo").performClick(); awaitText("papel tiene"); rule.capturar("${p}_49_asistente")
        // Lo escrito en el Laboratorio está en disco, no solo en pantalla.
        runBlocking {
            val c = (rule.activity.application as StoryVaultApplication).container
            c.saves.drain()
            assertTrue(c.preferences.laboratoryDraft.first().orEmpty().contains("Una casa junto al faro."))
        }
    }

    /** La hoja vive en su propia ventana: se cierra con el gesto de atrás de esa ventana. */
    protected fun cerrarHoja() {
        rule.runOnUiThread {
            val window = WindowInspector.getGlobalWindowViews().last()
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { window.dispatchKeyEvent(KeyEvent(it, KeyEvent.KEYCODE_BACK)) }
        }
        rule.waitForIdle()
    }

    protected fun abrir() {
        awaitText("tres campanas")
        text("tres campanas").performClick(); awaitText("Sigue donde lo dejaste")
    }

    protected fun editores(p: String) {
        awaitText("tres campanas")
        tab("Biblioteca").performClick(); awaitText("Idea de ejemplo"); rule.capturar("${p}_15_biblioteca")
        text("Filtrar").performClick(); awaitText("Solo favoritas"); rule.capturar("${p}_16_filtros")
        text("Solo favoritas").performClick(); rule.waitForIdle()
        text("Quitar todo").performClick(); rule.waitForIdle()
        cerrarHoja()
        text("Idea de ejemplo 8").performClick(); awaitText("Apartados"); rule.capturar("${p}_17_idea")
        desc("Volver").performClick(); awaitText("Idea de ejemplo")
        desc("Idea").performClick(); awaitText("Escribir sin más"); rule.capturar("${p}_18_categorias")
        desc("Volver").performClick(); awaitText("Idea de ejemplo"); tab("Historias").performClick()
        abrir()
        tab("Elenco").performClick(); awaitText("Marina")
        tab("Vínculos").performClick(); awaitText("Hermanos"); rule.capturar("${p}_20_vinculos")
        desc("Nilo Varga").performClick(); rule.capturar("${p}_21_vinculos_nilo")
        text("Confianza difícil").performClick(); awaitText("Cómo cambia"); rule.capturar("${p}_22_vinculo_hoja")
        text("Guardar").performClick()
        tab("Lugares").performClick(); awaitText("Taller de Marina"); rule.capturar("${p}_23_lugares")
        text("Mercado de las Horas").performClick(); awaitText("Qué ocurre aquí"); rule.capturar("${p}_24_lugar")
        desc("Volver").performClick()
        tab("Personajes").performClick(); awaitText("Marina Soler")
        text("Marina Soler").performClick(); awaitText("Personalidad"); rule.capturar("${p}_25_personaje")
        tab("Vínculos").performClick(); awaitText("Aliados"); rule.capturar("${p}_26_personaje_vinculos")
        tab("Recorrido").performClick(); awaitText("Con Nilo"); rule.capturar("${p}_27_personaje_recorrido")
        text("El farolero de la estación").performClick(); awaitText("En una frase"); rule.capturar("${p}_28_escena")
        if (rule.onAllNodes(hasText("Escena") and isSelectable()).fetchSemanticsNodes().isNotEmpty()) tab("Contexto").performClick()
        awaitText("Quién está"); rule.capturar("${p}_29_contexto")
        tab("Conexiones").performClick(); awaitText("Con otros"); rule.capturar("${p}_30_conexiones")
        desc("Volver").performClick(); awaitText("Recorrido")
        desc("Volver").performClick(); awaitText("Marina Soler")
        tab("Textos").performClick(); awaitText("Un idioma"); text("Un idioma").performClick(); awaitText("Cada tañido")
        rule.capturar("${p}_31_nota")
        desc("Volver").performClick(); awaitText("Un idioma")
        desc("Buscar").performClick(); awaitText("Busca en toda")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("silbato"); awaitText("Leo Soler")
        rule.capturar("${p}_32_buscar")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourEditoresTest : Recorrido() {
    @Test fun claro() { seed(ThemeMode.LIGHT); editores("ed") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourEditoresOscuroTest : Recorrido() {
    @Test fun oscuro() { seed(ThemeMode.DARK); editores("edo") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1100dp-h760dp-land-240dpi")
class TourEditoresAnchoTest : Recorrido() {
    @Test fun ancho() { seed(ThemeMode.LIGHT); editores("eda") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourTallerTest : Recorrido() {
    @Test fun claro() { seed(ThemeMode.LIGHT); taller("ta") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourTallerOscuroTest : Recorrido() {
    @Test fun oscuro() { seed(ThemeMode.DARK); taller("tao") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1100dp-h760dp-land-240dpi")
class TourTallerAnchoTest : Recorrido() {
    @Test fun ancho() { seed(ThemeMode.LIGHT); taller("taa") }
}

/** Escribir y volver al instante no pierde nada, en ninguno de los cuatro editores. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class EscribirYVolverTest : Recorrido() {
    private val container get() = (rule.activity.application as StoryVaultApplication).container
    private val project get() = runBlocking { container.repository.observeProjects().first().first { "campanas" in it.name }.id }

    private fun escribir(actual: String, nuevo: String) {
        // Sin esperar al guardado automático: se teclea y se vuelve atrás.
        rule.mainClock.autoAdvance = false
        rule.onAllNodes(hasSetTextAction() and hasText(actual, substring = true)).onFirst().performTextReplacement(nuevo)
        rule.mainClock.advanceTimeByFrame()
        desc("Volver").performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        runBlocking { container.saves.drain() }
    }

    @Test fun todos() {
        seed(ThemeMode.LIGHT); abrir()
        val repo = container.repository
        tab("Elenco").performClick(); awaitText("Marina Soler")
        text("Marina Soler").performClick(); awaitText("Personalidad")
        escribir("Precisa, obstinada", "Otra personalidad"); awaitText("Marina Soler")
        tab("Lugares").performClick(); awaitText("Taller de Marina")
        text("Taller de Marina").performClick(); awaitText("Qué ocurre aquí")
        escribir("Huele a aceite", "Otra descripción"); awaitText("Mercado de las Horas")
        tab("Textos").performClick(); awaitText("Un idioma"); text("Un idioma").performClick(); awaitText("Cada tañido")
        escribir("Cada tañido", "Otra nota"); awaitText("Olor del mercado")
        tab("Tiempo").performClick(); awaitText("Telar"); tab("Escaleta").performClick(); awaitText("El farolero")
        text("El farolero").performClick(); awaitText("En una frase")
        escribir("Nilo no pregunta", "Otra escena")
        runBlocking {
            val p = project
            assertEquals("Otra personalidad", repo.observeCharacters(p).first().first { it.name == "Marina Soler" }.personality)
            assertEquals("Otra descripción", repo.observeScenarios(p).first().first { it.name == "Taller de Marina" }.description)
            assertEquals("Otra nota", repo.observeNotes(p).first().first { it.title == "¿Un idioma?" }.text)
            val e = repo.observeEvents(p).first().first { it.title.startsWith("El farolero") }
            assertEquals("Otra escena", e.developmentText)
            assertEquals(2, e.characterIds.size); assertEquals(2, e.storyLineIds.size)
        }
    }
}

/** De la plantilla a una historia, y de las preguntas a un personaje. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TallerCompletoTest : Recorrido() {
    private val container get() = (rule.activity.application as StoryVaultApplication).container

    @Test fun elLaboratorioSeConvierteEnHistoria() {
        seed(ThemeMode.LIGHT); awaitText("tres campanas")
        val before = runBlocking { container.repository.observeProjects().first().map { it.id }.toSet() }
        tab("Taller").performClick(); awaitText("Laboratorio"); text("Laboratorio").performClick(); awaitText("Incidente")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("La isla que se mueve")
        text("Incidente inicial").performClick(); awaitText("Cuéntalo aquí")
        rule.onAllNodes(hasSetTextAction() and hasText("Cuéntalo aquí", substring = true)).onFirst().performTextInput("La isla no amanece donde estaba.")
        desc("Volver").performClick(); awaitText("La isla no amanece")
        text("Crear historia").performClick(); awaitText("¿Crear la historia?")
        rule.onAllNodesWithText("Crear").onLast().performClick()
        rule.waitUntil(8000) { runBlocking { container.repository.observeProjects().first().size } > before.size }
        runBlocking {
            val all = container.repository.observeProjects().first()
            assertTrue("no toca las demás", all.map { it.id }.containsAll(before))
            val created = all.single { it.id !in before }
            assertEquals("La isla que se mueve", created.name)
            val events = container.repository.observeEvents(created.id).first()
            assertTrue(events.any { "La isla no amanece donde estaba." in it.developmentText + it.summary })
            assertEquals(3, events.mapNotNull { it.actId }.distinct().size)
        }
    }

}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class AsistenteCompletoTest : Recorrido() {
    private val container get() = (rule.activity.application as StoryVaultApplication).container

    @Test fun elAsistenteCreaUnPersonaje() {
        seed(ThemeMode.LIGHT); abrir()
        tab("Elenco").performClick(); awaitText("Marina Soler"); desc("Personaje").performClick(); awaitText("quién es")
        text("Vamos a descubrirlo").performClick(); awaitText("papel tiene")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Abril")
        text("Protagonista").performClick(); text("Continuar").performClick(); awaitText("Arquetipo")
        desc("Sorpréndeme").performClick(); awaitText("alguien así"); text("Me sirve").performClick(); awaitText("2 de 7")
        repeat(6) { text("Continuar").performClick(); rule.waitForIdle() }
        awaitText("Crear personaje")
        rule.capturar("ta_50_asistente_resultado")
        text("Crear personaje").performScrollTo().performClick()
        val project = runBlocking { container.repository.observeProjects().first().first { "campanas" in it.name }.id }
        rule.waitUntil(8000) { runBlocking { container.repository.observeCharacters(project).first().any { it.name == "Abril" } } }
    }
}

// Cada variante en su clase: así van en procesos distintos y a la vez.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourVacioTest : Recorrido() {
    @Test fun vacio() { awaitText("Empieza una historia"); rule.capturar("00_vacio") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourClaroTest : Recorrido() {
    @Test fun claro() { seed(ThemeMode.LIGHT); recorrido("claro") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class TourOscuroTest : Recorrido() {
    @Test fun oscuro() { seed(ThemeMode.DARK); recorrido("oscuro") }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1100dp-h760dp-land-240dpi")
class TourAnchoTest : Recorrido() {
    @Test fun ancho() { seed(ThemeMode.LIGHT); recorrido("ancho") }
}
