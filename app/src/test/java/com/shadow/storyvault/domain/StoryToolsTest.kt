package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.SecretLink
import com.shadow.storyvault.data.model.StoryLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryToolsTest {
    private val acts = listOf(Act("a1", "p", "I", 0), Act("a2", "p", "II", 1), Act("a3", "p", "III", 2))

    private fun event(
        id: String, order: Int, act: String? = "a1", cast: List<String> = emptyList(), lines: List<String> = emptyList(),
        types: List<String> = emptyList(), text: String = "texto", place: String? = null
    ) = Event(
        id = id, projectId = "p", title = id, summary = "", developmentText = text, eventTypeIds = types, category = EventCategory.NARRATIVE,
        importance = Importance.MEDIUM, actId = act, storyLineIds = lines, characterIds = cast, canvasX = 0f, canvasY = 0f,
        temporalOrder = order, durationType = DurationKind.INSTANT, durationStart = null, durationEnd = null, createdAt = 0, updatedAt = 0,
        scenarioId = place
    )

    private fun person(id: String) = Character(id, "p", id, null, null, null, "", "", "", "", "", "", "")

    private fun review(
        events: List<Event>, relations: List<EventRelation> = emptyList(), secrets: List<Secret> = emptyList(),
        cast: List<Character> = emptyList(), lines: List<StoryLine> = emptyList(), places: List<Scenario> = emptyList()
    ) = StoryReview.analyze(ReviewInput(acts, events, lines, cast, places, relations, emptyList(), secrets))

    private fun cause(a: String, b: String) = EventRelation("$a-$b", "p", a, b, EventRelationType.CAUSE, null, 0)

    private fun secret(vararg links: SecretLink) = Secret("s", "p", "Quién fue", "", SecretKind.MYSTERY, 0, 0, links.toList())

    // --- Orden

    @Test
    fun unAcontecimientoNuevo_vaDetrasDelUltimoDeSuActo() {
        val order = listOf("a1", "a1", "a2", "a3")
        val ids = acts.map { it.id }
        assertEquals(2, EventOrder.insertionIndex(order, ids, "a1"))
        assertEquals(3, EventOrder.insertionIndex(order, ids, "a2"))
        assertEquals("acto vacío: antes del siguiente", 1, EventOrder.insertionIndex(listOf("a1", "a3"), ids, "a2"))
        assertEquals(4, EventOrder.insertionIndex(order, ids, null))
    }

    @Test
    fun soltarEntreDosActos_respetaElPropioEnLaFrontera() {
        assertEquals("a2", EventOrder.actAt("a2", "a1", "a2"))
        assertEquals("a1", EventOrder.actAt("a3", "a1", "a1"))
        assertEquals("a1", EventOrder.actAt("a3", null, "a1"))
        assertNull(EventOrder.actAt(null, null, null))
    }

    // --- Revisión

    @Test
    fun causaPosteriorAlEfecto_esContradiccion_salvoEnUnFlashback() {
        val events = listOf(event("x", 0), event("y", 1))
        assertTrue(review(events, listOf(cause("y", "x"))).single().contradiction)
        assertTrue(review(events, listOf(cause("x", "y"))).isEmpty())
        val back = listOf(event("x", 0), event("y", 1, types = listOf(EventTypeKind.FLASHBACK.id)))
        assertTrue(review(back, listOf(cause("y", "x"))).isEmpty())
    }

    @Test
    fun secretos_segunTenganPistasYRevelacion() {
        val events = listOf(event("x", 0), event("y", 1), event("z", 2))
        fun key(vararg l: SecretLink) = review(events, secrets = listOf(secret(*l))).map { it.key.split(":")[1] }
        assertEquals(listOf("empty"), key())
        assertEquals(listOf("open"), key(SecretLink("x", SecretRole.CLUE)))
        assertEquals(listOf("unplanted"), key(SecretLink("y", SecretRole.REVEAL)))
        assertEquals(listOf("late"), key(SecretLink("x", SecretRole.CLUE), SecretLink("z", SecretRole.CLUE), SecretLink("y", SecretRole.REVEAL)))
        assertEquals(emptyList<String>(), key(SecretLink("x", SecretRole.CLUE), SecretLink("y", SecretRole.REVEAL)))
    }

    @Test
    fun ausencias_soloCuentanEnHistoriasConCuerpo() {
        val short = (0..4).map { event("e$it", it, cast = if (it < 2) listOf("m") else emptyList()) }
        assertTrue(review(short, cast = listOf(person("m"))).isEmpty())
        val long = (0..8).map { event("e$it", it, cast = if (it < 2) listOf("m") else emptyList()) }
        assertEquals("cast:gap:m", review(long, cast = listOf(person("m"))).single().key)
        assertEquals("cast:unused:n", review(short, cast = listOf(person("n"))).single().key)
    }

    @Test
    fun unaHistoriaVacia_noRecibeReproches() {
        assertTrue(review(emptyList(), secrets = listOf(secret()), cast = listOf(person("m"))).isEmpty())
    }

    // --- Avance

    @Test
    fun avance_cuentaPalabrasDeProsaYNoMarcas() {
        assertEquals(5, StoryProgress.countWords("# Andén vacío\n- **Usted** repara tiempo —"))
        assertEquals(0, StoryProgress.countWords("  \n - ** "))
        val p = StoryProgress.of(acts, listOf(event("x", 0, text = "uno dos"), event("y", 1, "a2", text = "")))
        assertEquals(2, p.words); assertEquals(1, p.written); assertEquals(0.5f, p.fraction)
        assertEquals(listOf(1, 1, 0), p.acts.map { it.total })
    }

    // --- Vínculos

    @Test
    fun elMatiz_seDeduceDeLoQueEscribeElAutor() {
        mapOf(
            "Hermanos" to RelationTone.FAMILY, "Enemigas" to RelationTone.CONFLICT, "Exnovios" to RelationTone.OTHER,
            "novios" to RelationTone.ROMANCE, "Mentor" to RelationTone.AFFINITY, "Amor-odio" to RelationTone.CONFLICT,
            "Compañeros" to RelationTone.AFFINITY, "Deuda" to RelationTone.OTHER, "" to RelationTone.OTHER
        ).forEach { (text, tone) -> assertEquals(text, tone, RelationTone.of(text)) }
        // Las sugerencias de la propia aplicación no deberían quedar todas sin matiz.
        assertTrue(RelationMap.suggestions.count { RelationTone.of(it) != RelationTone.OTHER } >= 7)
    }

    @Test
    fun elMapa_esEstableYNoAmontonaANadie() {
        val ids = (1..12).map { "c$it" }
        val links = listOf("c1" to "c2", "c1" to "c3", "c4" to "c5", "c9" to "c9", "c1" to "ausente")
        val map = RelationMap.layout(ids, links)
        assertEquals(map, RelationMap.layout(ids, links))
        assertEquals(ids.toSet(), map.keys)
        assertTrue(map.values.all { it.x in 0f..1f && it.y in 0f..1f })
        for (i in ids.indices) for (j in i + 1 until ids.size) {
            val a = map.getValue(ids[i]); val b = map.getValue(ids[j])
            assertTrue("${ids[i]} y ${ids[j]}", kotlin.math.hypot(a.x - b.x, a.y - b.y) > 0.1f)
        }
        assertTrue(RelationMap.layout(emptyList(), emptyList()).isEmpty())
        assertEquals(RelationMap.Point(0.5f, 0.5f), RelationMap.layout(listOf("solo"), emptyList())["solo"])
    }

    @Test
    fun elencoGrande_elMapaEnsenaALosMasUnidos() {
        val ids = (1..40).map { "c%02d".format(it) }
        val links = (2..20).map { RelationMap.pair("c01", "c%02d".format(it)) }.toSet() + RelationMap.pair("c39", "c40")
        val shared = mapOf(RelationMap.pair("c40", "c01") to 9, RelationMap.pair("c40", "c02") to 1)
        assertEquals("si caben, salen todos", ids.take(14), RelationMap.onMap(ids.take(14), links, shared, null))
        val general = RelationMap.onMap(ids, links, shared, null)
        assertEquals(RelationMap.MAP_LIMIT, general.size); assertTrue("c01" in general)
        assertEquals("lo declarado y lo compartido, nadie más", listOf("c01", "c02", "c39", "c40"), RelationMap.onMap(ids, links, shared, "c40"))
        assertEquals("quien no tiene nada sale solo", listOf("c35"), RelationMap.onMap(ids, links, shared, "c35"))
    }

    @Test
    fun escenasCompartidas_cuentanCadaParejaUnaVez() {
        val shared = RelationMap.sharedScenes(listOf(event("x", 0, cast = listOf("b", "a", "b")), event("y", 1, cast = listOf("a", "b", "c"))))
        assertEquals(2, shared[RelationMap.pair("b", "a")])
        assertEquals(1, shared[RelationMap.pair("c", "a")])
    }

    // --- Lienzo

    @Test
    fun ordenarPorActos_noSolapaCartas() {
        val events = (0..10).map { event("e$it", it, act = listOf("a1", "a2", null)[it % 3]) }
        val at = CanvasLayout.arrangeByAct(events, acts, 200f, 120f, 40f, 40f)
        assertEquals(events.map { it.id }.toSet(), at.map { it.first }.toSet())
        val boxes = at.map { (_, p) -> CanvasLayout.box(p.first, p.second, 200f, 120f) }
        for (i in boxes.indices) for (j in i + 1 until boxes.size) assertFalse(boxes[i].intersects(boxes[j]))
    }

    @Test
    fun encuadrar_dejaTodoALaVista() {
        val content = CanvasLayout.Box(-300f, 50f, 2700f, 1500f)
        val v = CanvasLayout.fit(content, 1000f, 1800f, 40f, 0.05f)
        assertTrue(content.left * v.scale + v.panX >= 39f && content.right * v.scale + v.panX <= 961f)
        assertTrue(content.top * v.scale + v.panY >= 39f && content.bottom * v.scale + v.panY <= 1761f)
        assertEquals("no amplía lo pequeño", 1f, CanvasLayout.fit(CanvasLayout.Box(0f, 0f, 10f, 10f), 1000f, 1000f, 0f, 0.05f).scale)
    }
}
