package com.shadow.storyvault.domain.guide

/**
 * Historia en construcción del Laboratorio.
 * [help] es metadato de presentación de la plantilla, no contenido narrativo.
 */
data class LaboratoryEvent(
    val id: String,
    val actIndex: Int,
    val order: Int,
    val title: String,
    val content: String,
    val help: String
) {
    val hasContent: Boolean get() = content.isNotBlank()
}

data class LaboratoryStory(
    val title: String = "",
    val events: List<LaboratoryEvent> = emptyList()
) {
    fun event(id: String): LaboratoryEvent? = events.find { it.id == id }

    fun eventsInAct(actIndex: Int): List<LaboratoryEvent> =
        events.filter { it.actIndex == actIndex }.sortedBy { it.order }
}

object LaboratoryActs {
    const val BEGINNING = 0
    const val MIDDLE = 1
    const val ENDING = 2

    val indices: IntRange = BEGINNING..ENDING

    val names: List<String> = listOf(
        "Acto I — Inicio",
        "Acto II — Nudo",
        "Acto III — Desenlace"
    )

    val shortNames: List<String> = listOf("Inicio", "Nudo", "Desenlace")

    fun name(actIndex: Int): String = names.getOrElse(actIndex) { "Acto" }

    fun shortName(actIndex: Int): String = shortNames.getOrElse(actIndex) { "Acto" }
}

object LaboratoryTemplate {
    const val NEW_EVENT_TITLE = "Nuevo acontecimiento"

    val expectedTitles: List<String> = listOf(
        "Presentación de la historia",
        "Incidente inicial",
        "Primer objetivo",
        "Primer obstáculo",
        "Complicación o revelación",
        "Punto de inflexión",
        "Confrontación final",
        "Resolución",
        "Cierre"
    )

    fun initial(): LaboratoryStory = LaboratoryStory(
        title = "",
        events = listOf(
            beat("lab-t1", 0, 0, expectedTitles[0], "Presenta al protagonista, su mundo y su situación inicial."),
            beat("lab-t2", 0, 1, expectedTitles[1], "Algo sucede y pone en marcha la historia."),
            beat("lab-t3", 0, 2, expectedTitles[2], "Aparece un objetivo, una necesidad o una razón para actuar."),
            beat("lab-t4", 1, 0, expectedTitles[3], "Surge una dificultad que complica el objetivo."),
            beat("lab-t5", 1, 1, expectedTitles[4], "Aparece información o un acontecimiento que cambia la situación."),
            beat("lab-t6", 1, 2, expectedTitles[5], "Una decisión o acontecimiento conduce al conflicto decisivo."),
            beat("lab-t7", 2, 0, expectedTitles[6], "El protagonista se enfrenta al conflicto principal."),
            beat("lab-t8", 2, 1, expectedTitles[7], "Se muestra el resultado del conflicto y sus consecuencias."),
            beat("lab-t9", 2, 2, expectedTitles[8], "Se presenta la nueva situación tras los acontecimientos de la historia.")
        )
    )

    private fun beat(
        id: String,
        actIndex: Int,
        order: Int,
        title: String,
        help: String
    ): LaboratoryEvent = LaboratoryEvent(
        id = id,
        actIndex = actIndex,
        order = order,
        title = title,
        content = "",
        help = help
    )
}

object LaboratoryStoryOps {

    fun setTitle(story: LaboratoryStory, title: String): LaboratoryStory =
        story.copy(title = title)

    fun setEventTitle(story: LaboratoryStory, id: String, title: String): LaboratoryStory =
        update(story, id) { it.copy(title = title) }

    fun setEventContent(story: LaboratoryStory, id: String, content: String): LaboratoryStory =
        update(story, id) { it.copy(content = content) }

    fun addEvent(
        story: LaboratoryStory,
        actIndex: Int,
        id: String,
        title: String = LaboratoryTemplate.NEW_EVENT_TITLE
    ): LaboratoryStory {
        val act = actIndex.coerceIn(LaboratoryActs.BEGINNING, LaboratoryActs.ENDING)
        val event = LaboratoryEvent(
            id = id,
            actIndex = act,
            order = Int.MAX_VALUE,
            title = title,
            content = "",
            help = ""
        )
        return story.copy(events = reindex(story.events + event))
    }

    fun removeEvent(story: LaboratoryStory, id: String): LaboratoryStory =
        story.copy(events = reindex(story.events.filter { it.id != id }))

    fun moveUp(story: LaboratoryStory, id: String): LaboratoryStory {
        val event = story.event(id) ?: return story
        val siblings = story.eventsInAct(event.actIndex)
        val index = siblings.indexOfFirst { it.id == id }
        if (index <= 0) return story
        return swapOrder(story, siblings[index - 1].id, id)
    }

    fun moveDown(story: LaboratoryStory, id: String): LaboratoryStory {
        val event = story.event(id) ?: return story
        val siblings = story.eventsInAct(event.actIndex)
        val index = siblings.indexOfFirst { it.id == id }
        if (index < 0 || index >= siblings.lastIndex) return story
        return swapOrder(story, id, siblings[index + 1].id)
    }

    fun moveToAct(story: LaboratoryStory, id: String, actIndex: Int): LaboratoryStory {
        val event = story.event(id) ?: return story
        val act = actIndex.coerceIn(LaboratoryActs.BEGINNING, LaboratoryActs.ENDING)
        if (event.actIndex == act) return story
        return story.copy(
            events = reindex(
                story.events.map { current ->
                    if (current.id == id) {
                        current.copy(actIndex = act, order = Int.MAX_VALUE)
                    } else {
                        current
                    }
                }
            )
        )
    }

    fun reindex(events: List<LaboratoryEvent>): List<LaboratoryEvent> =
        LaboratoryActs.indices.flatMap { act ->
            events.filter { it.actIndex == act }
                .sortedWith(compareBy<LaboratoryEvent> { it.order }.thenBy { it.id })
                .mapIndexed { index, event -> event.copy(actIndex = act, order = index) }
        }

    private fun update(
        story: LaboratoryStory,
        id: String,
        transform: (LaboratoryEvent) -> LaboratoryEvent
    ): LaboratoryStory = story.copy(
        events = story.events.map { if (it.id == id) transform(it) else it }
    )

    private fun swapOrder(story: LaboratoryStory, firstId: String, secondId: String): LaboratoryStory {
        val first = story.event(firstId) ?: return story
        val second = story.event(secondId) ?: return story
        return story.copy(
            events = reindex(
                story.events.map { event ->
                    when (event.id) {
                        firstId -> event.copy(order = second.order)
                        secondId -> event.copy(order = first.order)
                        else -> event
                    }
                }
            )
        )
    }
}

object LaboratoryCodec {
    const val HEADER = "SVLAB1"

    fun encode(story: LaboratoryStory): String {
        val ordered = story.events.sortedWith(
            compareBy<LaboratoryEvent> { it.actIndex }.thenBy { it.order }.thenBy { it.id }
        )
        return buildString {
            append(HEADER)
            append('\n')
            append(escape(story.title))
            append('\n')
            append(ordered.size)
            append('\n')
            ordered.forEach { event ->
                append(escape(event.id))
                append('\t')
                append(event.actIndex)
                append('\t')
                append(event.order)
                append('\t')
                append(escape(event.title))
                append('\t')
                append(escape(event.content))
                append('\t')
                append(escape(event.help))
                append('\n')
            }
        }
    }

    fun decode(raw: String?): LaboratoryStory? {
        if (raw.isNullOrBlank()) return null
        val lines = raw.split('\n')
        if (lines.size < 3 || lines[0] != HEADER) return null
        val title = unescape(lines[1])
        val count = lines[2].toIntOrNull() ?: return null
        if (count < 0) return null
        val events = ArrayList<LaboratoryEvent>(count)
        for (index in 0 until count) {
            val line = lines.getOrNull(3 + index) ?: return null
            val parts = line.split('\t')
            if (parts.size != 6) return null
            val actIndex = parts[1].toIntOrNull() ?: return null
            val order = parts[2].toIntOrNull() ?: return null
            events += LaboratoryEvent(
                id = unescape(parts[0]),
                actIndex = actIndex,
                order = order,
                title = unescape(parts[3]),
                content = unescape(parts[4]),
                help = unescape(parts[5])
            )
        }
        return LaboratoryStory(title = title, events = LaboratoryStoryOps.reindex(events))
    }

    fun loadOrTemplate(raw: String?): LaboratoryStory = decode(raw) ?: LaboratoryTemplate.initial()

    private fun escape(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\t' -> append("\\t")
                else -> append(char)
            }
        }
    }

    private fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                when (value[index + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    '\\' -> out.append('\\')
                    else -> out.append(value[index + 1])
                }
                index += 2
            } else {
                out.append(char)
                index += 1
            }
        }
        return out.toString()
    }
}
