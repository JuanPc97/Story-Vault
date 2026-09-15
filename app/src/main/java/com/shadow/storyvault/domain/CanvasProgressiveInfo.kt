package com.shadow.storyvault.domain

enum class CanvasZoomBand { VERY_FAR, FAR, MEDIUM, VERY_CLOSE }

data class CanvasCardContent(
    val showTitle: Boolean,
    val showType: Boolean,
    val showCategory: Boolean,
    val showSummary: Boolean,
    val showCharacters: Boolean,
    val showScenario: Boolean,
    val showAct: Boolean,
    val showMarkers: Boolean,
    val showImportanceDots: Boolean
)

/**
 * Qué mostrar en una carta del lienzo según el zoom.
 * No cambia la escala existente: alejar es la vista de conjunto.
 */
object CanvasProgressiveInfo {
    fun band(scale: Float): CanvasZoomBand = when {
        scale >= 1.55f -> CanvasZoomBand.VERY_CLOSE
        scale >= 0.92f -> CanvasZoomBand.MEDIUM
        scale >= 0.52f -> CanvasZoomBand.FAR
        else -> CanvasZoomBand.VERY_FAR
    }

    fun content(
        scale: Float,
        characterCount: Int,
        hasScenario: Boolean
    ): CanvasCardContent = content(band(scale), characterCount, hasScenario)

    fun content(
        band: CanvasZoomBand,
        characterCount: Int,
        hasScenario: Boolean
    ): CanvasCardContent = when (band) {
        CanvasZoomBand.VERY_FAR -> CanvasCardContent(
            showTitle = false,
            showType = false,
            showCategory = true,
            showSummary = false,
            showCharacters = false,
            showScenario = false,
            showAct = false,
            showMarkers = false,
            showImportanceDots = false
        )
        CanvasZoomBand.FAR -> CanvasCardContent(
            showTitle = true,
            showType = false,
            showCategory = true,
            showSummary = false,
            showCharacters = false,
            showScenario = false,
            showAct = false,
            showMarkers = false,
            showImportanceDots = true
        )
        CanvasZoomBand.MEDIUM -> {
            val crowded = characterCount > 3 && hasScenario
            CanvasCardContent(
                showTitle = true,
                showType = false,
                showCategory = true,
                showSummary = false,
                showCharacters = characterCount > 0,
                showScenario = hasScenario && !crowded,
                showAct = true,
                showMarkers = false,
                showImportanceDots = true
            )
        }
        CanvasZoomBand.VERY_CLOSE -> CanvasCardContent(
            showTitle = true,
            showType = true,
            showCategory = true,
            showSummary = true,
            showCharacters = true,
            showScenario = true,
            showAct = true,
            showMarkers = true,
            showImportanceDots = true
        )
    }

    fun charactersLine(names: List<String>, maxVisible: Int = 3): String? {
        val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return null
        val shown = clean.take(maxVisible)
        val extra = clean.size - shown.size
        val body = shown.joinToString(" · ")
        return if (extra > 0) "👤 $body +$extra" else "👤 $body"
    }

    fun scenarioLine(name: String?): String? {
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return "📍 $clean"
    }
}
