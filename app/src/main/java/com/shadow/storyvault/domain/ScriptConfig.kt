package com.shadow.storyvault.domain

enum class ScriptPreset(val id: String, val label: String) {
    NARRATIVE("narrativo", "Narrativo"),
    TECHNICAL("tecnico", "Técnico"),
    CUSTOM("personalizado", "Personalizado");

    companion object {
        fun fromId(id: String?): ScriptPreset =
            entries.find { it.id == id } ?: NARRATIVE
    }
}

/**
 * Qué partes de los eventos aparecen en el guion de trabajo.
 * No inventa texto: solo muestra u oculta datos ya existentes.
 * Se guarda por proyecto, no de forma global.
 */
data class ScriptConfig(
    val showActs: Boolean = true,
    val showTitles: Boolean = true,
    val showDevelopment: Boolean = true,
    val showSummary: Boolean = false,
    val showCategory: Boolean = false,
    val showEventType: Boolean = false,
    val showCharacters: Boolean = false,
    val showScenario: Boolean = false,
    val showRelations: Boolean = false,
    val showMarkers: Boolean = false,
    val preset: ScriptPreset = ScriptPreset.NARRATIVE
) {
    fun withFlag(transform: ScriptConfig.() -> ScriptConfig): ScriptConfig {
        return transform().copy(preset = ScriptPreset.CUSTOM).matchedPreset()
    }

    fun matchedPreset(): ScriptConfig {
        return when {
            sameFlagsAs(NARRATIVE) -> copy(preset = ScriptPreset.NARRATIVE)
            sameFlagsAs(TECHNICAL) -> copy(preset = ScriptPreset.TECHNICAL)
            else -> copy(preset = ScriptPreset.CUSTOM)
        }
    }

    fun sameFlagsAs(other: ScriptConfig): Boolean =
        showActs == other.showActs &&
            showTitles == other.showTitles &&
            showDevelopment == other.showDevelopment &&
            showSummary == other.showSummary &&
            showCategory == other.showCategory &&
            showEventType == other.showEventType &&
            showCharacters == other.showCharacters &&
            showScenario == other.showScenario &&
            showRelations == other.showRelations &&
            showMarkers == other.showMarkers

    companion object {
        val NARRATIVE = ScriptConfig(
            showActs = true,
            showTitles = true,
            showDevelopment = true,
            showSummary = false,
            showCategory = false,
            showEventType = false,
            showCharacters = false,
            showScenario = false,
            showRelations = false,
            showMarkers = false,
            preset = ScriptPreset.NARRATIVE
        )

        val TECHNICAL = ScriptConfig(
            showActs = true,
            showTitles = true,
            showDevelopment = true,
            showSummary = true,
            showCategory = true,
            showEventType = true,
            showCharacters = true,
            showScenario = true,
            showRelations = false,
            showMarkers = false,
            preset = ScriptPreset.TECHNICAL
        )

        fun fromPreset(preset: ScriptPreset, current: ScriptConfig = NARRATIVE): ScriptConfig =
            when (preset) {
                ScriptPreset.NARRATIVE -> NARRATIVE
                ScriptPreset.TECHNICAL -> TECHNICAL
                ScriptPreset.CUSTOM -> current.copy(preset = ScriptPreset.CUSTOM)
            }
    }
}
