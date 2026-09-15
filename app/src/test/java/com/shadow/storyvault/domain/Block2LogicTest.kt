package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block2LogicTest {

    @Test
    fun noteConversion_goesToSummaryOnly() {
        val content = NoteToEvent.content("Texto de prueba", "Texto de prueba")
        assertEquals("Texto de prueba", content.title)
        assertEquals("Texto de prueba", content.summary)
        assertEquals("", content.developmentText)
    }

    @Test
    fun noteConversion_blankTitleUsesFallback() {
        val content = NoteToEvent.content("  ", "Cuerpo")
        assertEquals("Idea convertida", content.title)
        assertEquals("Cuerpo", content.summary)
        assertEquals("", content.developmentText)
    }

    @Test
    fun temporalOrder_dragCAfterE() {
        val ids = listOf("A", "B", "C", "D", "E")
        val moved = TemporalOrder.move(ids, "C", 4)
        assertEquals(listOf("A", "B", "D", "E", "C"), moved)
    }

    @Test
    fun temporalOrder_chevronSwap() {
        val ids = listOf("A", "B", "C")
        assertEquals(listOf("B", "A", "C"), TemporalOrder.move(ids, "A", 1))
        assertEquals(listOf("A", "C", "B"), TemporalOrder.move(ids, "C", 1))
    }

    @Test
    fun duration_startEqualsEndIsInstant() {
        val result = NarrativeDuration.sanitize(DurationKind.SPAN, 2f, 2f)
        assertEquals(DurationKind.INSTANT, result.first)
        assertEquals(null, result.second)
        assertEquals(null, result.third)
    }

    @Test
    fun duration_endBeforeStartIsRejected() {
        val result = NarrativeDuration.sanitize(DurationKind.SPAN, 4f, 2f)
        assertEquals(DurationKind.INSTANT, result.first)
    }

    @Test
    fun duration_spanDrivesLength() {
        val (start, end) = NarrativeDuration.withSpan(5f, 2f)
        assertEquals(5f, start)
        assertEquals(7f, end)
        assertEquals(2f, NarrativeDuration.spanOf(start, end))
        assertTrue(NarrativeDuration.showsAsDuration(DurationKind.SPAN, start, end))
        assertFalse(NarrativeDuration.showsAsDuration(DurationKind.INSTANT, start, end))
    }

    @Test
    fun duration_negativeStartClamped() {
        val result = NarrativeDuration.sanitize(DurationKind.SPAN, -1f, 3f)
        assertEquals(DurationKind.SPAN, result.first)
        assertEquals(0f, result.second)
        assertEquals(3f, result.third)
    }

    @Test
    fun duration_displayHidesFloatGarbage() {
        assertEquals("6.0", NarrativeDuration.formatSpan(5.999999f))
        assertEquals("7.0", NarrativeDuration.formatSpan(6.999999f))
        assertEquals("7.5", NarrativeDuration.formatSpan(7.5f))
        assertEquals("6.0", NarrativeDuration.formatSpan(6.0f))
        val (start, end) = NarrativeDuration.withSpan(0f, 5.999999f)
        assertEquals(0f, start)
        assertEquals(6f, end)
        assertEquals("6.0", NarrativeDuration.formatSpan(NarrativeDuration.spanOf(start, end)))
        assertFalse(NarrativeDuration.formatSpan(5.999999f).contains("999"))
    }

    @Test
    fun duration_repeatedStepDoesNotAccumulateResidue() {
        var start = 0f
        var span = 2f
        repeat(8) {
            val dirty = span + 0.5f + 1e-6f
            val pair = NarrativeDuration.withSpan(start, dirty)
            start = pair.first
            span = pair.second - pair.first
        }
        assertEquals(6f, span, 0.0001f)
        assertEquals("6.0", NarrativeDuration.formatSpan(span))
        repeat(8) {
            val dirty = span - 0.5f - 1e-6f
            val pair = NarrativeDuration.withSpan(start, dirty)
            start = pair.first
            span = pair.second - pair.first
        }
        assertEquals(2f, span, 0.0001f)
        assertEquals("2.0", NarrativeDuration.formatSpan(span))
    }

    @Test
    fun temporalOrder_fifteenEventsStartToEndAndBack() {
        val ids = (0 until 15).map { "E$it" }
        val toEnd = TemporalOrder.move(ids, "E0", 14)
        assertEquals("E0", toEnd.last())
        assertEquals((1 until 15).map { "E$it" } + "E0", toEnd)
        val toStart = TemporalOrder.move(toEnd, "E0", 0)
        assertEquals(ids, toStart)
        val small = TemporalOrder.move(ids, "E7", 8)
        assertEquals("E8", small[7])
        assertEquals("E7", small[8])
    }

    @Test
    fun timelineAutoScroll_centerStillNearEdgeSlowExtremeFaster() {
        val width = 1000f
        val edge = 80f
        val min = 100f
        val max = 800f
        assertEquals(0f, TimelineAutoScroll.speedPxPerSec(500f, width, edge, min, max))
        assertEquals(0f, TimelineAutoScroll.speedPxPerSec(200f, width, edge, min, max))
        val nearRight = TimelineAutoScroll.speedPxPerSec(width - edge + 8f, width, edge, min, max)
        val farRight = TimelineAutoScroll.speedPxPerSec(width - 2f, width, edge, min, max)
        val nearLeft = TimelineAutoScroll.speedPxPerSec(edge - 8f, width, edge, min, max)
        val farLeft = TimelineAutoScroll.speedPxPerSec(2f, width, edge, min, max)
        assertTrue(nearRight > 0f)
        assertTrue(farRight > nearRight)
        assertTrue(farRight <= max + 0.01f)
        assertTrue(nearLeft < 0f)
        assertTrue(farLeft < nearLeft)
        assertTrue(-farLeft <= max + 0.01f)
    }

    @Test
    fun canvasPlacement_tenEventsAreNotStacked() {
        val w = 176f
        val h = 118f
        val occupied = mutableListOf<CanvasPlacement.Rect>()
        val placed = mutableListOf<Pair<Float, Float>>()
        repeat(10) {
            val (x, y) = CanvasPlacement.findFree(80f, 90f, w, h, occupied)
            assertFalse(CanvasPlacement.isStacked(x, y, w, h, occupied))
            occupied += CanvasPlacement.Rect(x, y, w, h)
            placed += x to y
        }
        assertEquals(10, placed.distinct().size)
        val first = placed.first()
        placed.drop(1).forEach { (x, y) ->
            val dx = kotlin.math.abs(x - first.first)
            val dy = kotlin.math.abs(y - first.second)
            assertTrue(dx < w * 6f && dy < h * 6f)
        }
    }

    @Test
    fun canvasPlacement_usesCanvasCoordinatesNotScreen() {
        val occupied = listOf(CanvasPlacement.Rect(400f, 200f, 176f, 118f))
        val free = CanvasPlacement.findFree(400f, 200f, 176f, 118f, occupied)
        assertFalse(free.first == 400f && free.second == 200f)
        assertFalse(CanvasPlacement.isStacked(free.first, free.second, 176f, 118f, occupied))
    }

    @Test
    fun pinch_zoomKeepsWorldPointUnderFocal() {
        val panX = 48f
        val panY = 72f
        val scale = 1.1f
        val focalX = 220f
        val focalY = 340f
        val worldX = CanvasNavTransform.worldX(focalX, panX, scale)
        val worldY = CanvasNavTransform.worldY(focalY, panY, scale)
        val newScale = 1.6f
        val pan = CanvasNavTransform.panForZoomAround(
            panX, panY, scale, newScale, focalX, focalY, focalX, focalY
        )
        assertEquals(worldX, CanvasNavTransform.worldX(focalX, pan.x, newScale), 0.001f)
        assertEquals(worldY, CanvasNavTransform.worldY(focalY, pan.y, newScale), 0.001f)
    }

    @Test
    fun pinch_twoFingerMoveKeepsOriginalFocalWorld() {
        val panX = 20f
        val panY = 30f
        val scale = 1f
        val fromX = 100f
        val fromY = 120f
        val toX = 130f
        val toY = 150f
        val worldX = CanvasNavTransform.worldX(fromX, panX, scale)
        val worldY = CanvasNavTransform.worldY(fromY, panY, scale)
        val pan = CanvasNavTransform.panForZoomAround(
            panX, panY, scale, 1.25f, fromX, fromY, toX, toY
        )
        assertEquals(worldX, CanvasNavTransform.worldX(toX, pan.x, 1.25f), 0.001f)
        assertEquals(worldY, CanvasNavTransform.worldY(toY, pan.y, 1.25f), 0.001f)
    }

    @Test
    fun pinch_secondFingerCentroidMustNotBeAppliedAsPan() {
        val panX = 48f
        val panY = 72f
        val jumped = CanvasNavTransform.panForZoomAround(
            panX, panY, 1f, 1f, 100f, 200f, 160f, 230f
        )
        assertTrue(jumped.x != panX || jumped.y != panY)
    }

    @Test
    fun markup_wrapPlacesCursorInsideMarkers() {
        val edit = Markup.wrapSelection("hola", 0, 4, "**")
        assertEquals("**hola**", edit.text)
        assertEquals(2, edit.selection.start)
        assertEquals(6, edit.selection.end)
    }

    @Test
    fun markup_headingAndListPrefixes() {
        val heading = Markup.toggleLinePrefix("Escena", 0, "# ")
        assertEquals("# Escena", heading.text)
        val list = Markup.toggleLinePrefix("item", 0, "- ")
        assertEquals("- item", list.text)
        val undone = Markup.toggleLinePrefix(list.text, 2, "- ")
        assertEquals("item", undone.text)
    }

    @Test
    fun script_defaultOmitsSummaryAndDoesNotInvent() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(
            title = "La tercera campana",
            summary = "Marina oye un tañido.",
            development = "Marina sostiene el reloj."
        )
        val text = ScriptFormatter.format(project, listOf(act), listOf(event), ScriptConfig())
        assertTrue(text.contains("LA TERCERA CAMPANA".uppercase()) || text.contains("La tercera campana"))
        assertTrue(text.contains("Marina sostiene el reloj."))
        assertFalse(text.contains("Marina oye un tañido."))
        assertFalse(text.contains("Narrativa"))
    }

    @Test
    fun script_summaryToggleInsertsBeforeDevelopment() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(
            title = "Titulo",
            summary = "RESUMEN_MARCA",
            development = "DESARROLLO_MARCA"
        )
        val withSummary = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(event),
            ScriptConfig(showSummary = true)
        )
        val summaryAt = withSummary.indexOf("RESUMEN_MARCA")
        val developmentAt = withSummary.indexOf("DESARROLLO_MARCA")
        assertTrue(summaryAt >= 0)
        assertTrue(developmentAt > summaryAt)
        val without = ScriptFormatter.format(project, listOf(act), listOf(event), ScriptConfig())
        assertFalse(without.contains("RESUMEN_MARCA"))
        assertTrue(without.contains("DESARROLLO_MARCA"))
    }

    @Test
    fun script_hidesActsWhenDisabled() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto Secreto", 0)
        val event = sampleEvent(title = "Evento", summary = "", development = "Texto")
        val hidden = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(event),
            ScriptConfig(showActs = false)
        )
        assertFalse(hidden.contains("ACTO SECRETO"))
        val shown = ScriptFormatter.format(project, listOf(act), listOf(event), ScriptConfig())
        assertTrue(shown.contains("ACTO SECRETO"))
    }

    private fun sampleEvent(
        title: String,
        summary: String,
        development: String
    ) = Event(
        id = "e1",
        projectId = "p",
        title = title,
        summary = summary,
        developmentText = development,
        eventTypeIds = listOf(EventTypeKind.INTRODUCTION.id),
        category = EventCategory.NARRATIVE,
        importance = Importance.MEDIUM,
        actId = "a1",
        storyLineIds = listOf("s1"),
        characterIds = emptyList(),
        canvasX = 0f,
        canvasY = 0f,
        temporalOrder = 0,
        durationType = DurationKind.INSTANT,
        durationStart = null,
        durationEnd = null,
        createdAt = 0,
        updatedAt = 0
    )
}
