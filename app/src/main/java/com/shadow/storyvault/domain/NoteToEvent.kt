package com.shadow.storyvault.domain

/**
 * Al convertir una nota en evento, el texto pasa a Resumen.
 * Desarrollo queda vacío para no duplicar el mismo contenido en el guion.
 */
data class NoteToEventContent(
    val title: String,
    val summary: String,
    val developmentText: String
)

object NoteToEvent {
    fun content(noteTitle: String?, noteText: String): NoteToEventContent {
        val title = noteTitle?.ifBlank { null } ?: "Idea convertida"
        return NoteToEventContent(
            title = title,
            summary = noteText,
            developmentText = ""
        )
    }
}
