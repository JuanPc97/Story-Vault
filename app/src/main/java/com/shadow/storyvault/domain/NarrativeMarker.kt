package com.shadow.storyvault.domain

/**
 * Función narrativa especial. Distinto del tipo de evento:
 * el tipo describe la escena; el marcador señala un hito.
 * Un evento puede tener ninguno, uno o varios. Ninguno es obligatorio.
 */
enum class NarrativeMarker(
    val id: String,
    val label: String,
    val emoji: String
) {
    KEY_EVENT("key_event", "Evento clave", "⭐"),
    PLOT_TWIST("plot_twist", "Plot Twist", "❗"),
    CLIMAX("climax", "Clímax", "🔥"),
    DEATH("death", "Muerte", "💀"),
    MYSTERY("mystery", "Misterio", "❓"),
    GOAL("goal", "Objetivo", "🎯");

    val chipLabel: String get() = "$emoji $label"

    companion object {
        fun fromId(id: String): NarrativeMarker? = entries.find { it.id == id }

        fun fromIds(ids: List<String>): List<NarrativeMarker> =
            ids.mapNotNull { fromId(it) }

        fun formatLine(ids: List<String>): String? {
            val markers = fromIds(ids)
            if (markers.isEmpty()) return null
            return markers.joinToString(" · ") { it.chipLabel }
        }

        fun formatIcons(ids: List<String>): String? {
            val markers = fromIds(ids)
            if (markers.isEmpty()) return null
            return markers.joinToString(" ") { it.emoji }
        }
    }
}
