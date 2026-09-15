package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario

data class ScriptDocument(
    val projectName: String,
    val subtitle: String,
    val emptyMessage: String?,
    val blocks: List<ScriptBlock>
)

sealed interface ScriptBlock {
    data class ActHeader(val name: String) : ScriptBlock
    data class EventItem(
        val title: String?,
        val secondary: String?,
        val charactersLine: String?,
        val scenarioLine: String?,
        val relationLines: List<String>,
        val markersLine: String?,
        val summary: String?,
        val development: String?
    ) : ScriptBlock
}

/**
 * Vista textual derivada. No interpreta ni inventa: solo ordena
 * los campos del usuario según temporalOrder y la configuración.
 */
object ScriptFormatter {
    fun build(
        project: Project,
        acts: List<Act>,
        events: List<Event>,
        config: ScriptConfig = ScriptConfig(),
        characters: List<Character> = emptyList(),
        scenarios: List<Scenario> = emptyList(),
        relations: List<EventRelation> = emptyList()
    ): ScriptDocument {
        val subtitle = "Guion de trabajo · orden de la línea temporal"
        if (events.isEmpty()) {
            return ScriptDocument(
                projectName = project.name,
                subtitle = subtitle,
                emptyMessage = "Todavía no hay eventos. El guion se escribe solo a partir de lo que coloques en el lienzo y en la línea temporal.",
                blocks = emptyList()
            )
        }

        val actsById = acts.associateBy { it.id }
        val orderedActs = acts.sortedBy { it.order }
        val sorted = events.sortedWith(Event.NarrativeOrder)
        val assigned = sorted.filter { it.storyLineIds.isNotEmpty() }
        val pending = sorted.filter { it.storyLineIds.isEmpty() }
        val blocks = mutableListOf<ScriptBlock>()
        val context = EventContext(sorted, characters, scenarios, relations)

        fun appendEvents(list: List<Event>) {
            list.forEach { blocks += eventItem(it, config, context) }
        }

        if (config.showActs) {
            val grouped = LinkedHashMap<String?, MutableList<Event>>()
            orderedActs.forEach { grouped[it.id] = mutableListOf() }
            grouped[null] = mutableListOf()
            assigned.forEach { event ->
                val key = if (event.actId != null && actsById.containsKey(event.actId)) event.actId else null
                grouped.getOrPut(key) { mutableListOf() }.add(event)
            }
            orderedActs.forEach { act ->
                val actEvents = grouped[act.id].orEmpty()
                if (actEvents.isEmpty()) return@forEach
                blocks += ScriptBlock.ActHeader(act.name)
                appendEvents(actEvents)
            }
            val unassigned = grouped[null].orEmpty()
            if (unassigned.isNotEmpty()) {
                blocks += ScriptBlock.ActHeader("Sin acto")
                appendEvents(unassigned)
            }
        } else {
            appendEvents(assigned)
        }

        if (pending.isNotEmpty()) {
            blocks += ScriptBlock.ActHeader(EventRelations.PENDING_SCRIPT_HEADER)
            appendEvents(pending)
        }

        return ScriptDocument(
            projectName = project.name,
            subtitle = subtitle,
            emptyMessage = null,
            blocks = blocks
        )
    }

    fun format(
        project: Project,
        acts: List<Act>,
        events: List<Event>,
        config: ScriptConfig = ScriptConfig(),
        characters: List<Character> = emptyList(),
        scenarios: List<Scenario> = emptyList(),
        relations: List<EventRelation> = emptyList()
    ): String {
        val doc = build(project, acts, events, config, characters, scenarios, relations)
        return buildString {
            appendLine(doc.projectName.uppercase())
            appendLine()
            appendLine(doc.subtitle)
            appendLine()
            doc.emptyMessage?.let {
                append(it)
                return@buildString
            }
            doc.blocks.forEach { block ->
                when (block) {
                    is ScriptBlock.ActHeader -> {
                        appendLine(actSeparator(block.name))
                        appendLine()
                    }
                    is ScriptBlock.EventItem -> {
                        block.title?.let { appendLine(it) }
                        block.secondary?.let { appendLine(it) }
                        block.scenarioLine?.let { appendLine(it) }
                        block.relationLines.forEach { appendLine(it) }
                        block.markersLine?.let { appendLine(it) }
                        block.summary?.let {
                            appendLine()
                            appendLine(it)
                        }
                        block.development?.let {
                            appendLine()
                            appendLine(Markup.toPlainText(it).trim())
                        }
                        block.charactersLine?.let {
                            appendLine()
                            appendLine(it)
                        }
                        appendLine()
                        appendLine("────────────")
                        appendLine()
                    }
                }
            }
        }.trimEnd()
    }

    private data class EventContext(
        val eventsById: Map<String, Event>,
        val charactersById: Map<String, Character>,
        val scenariosById: Map<String, Scenario>,
        val relations: List<EventRelation>
    ) {
        constructor(
            events: List<Event>,
            characters: List<Character>,
            scenarios: List<Scenario>,
            relations: List<EventRelation>
        ) : this(
            events.associateBy { it.id },
            characters.associateBy { it.id },
            scenarios.associateBy { it.id },
            relations
        )
    }

    private fun eventItem(
        event: Event,
        config: ScriptConfig,
        context: EventContext
    ): ScriptBlock.EventItem {
        val secondaryParts = buildList {
            if (config.showCategory) add(event.category.label)
            if (config.showEventType) {
                val types = EventTypeKind.fromIds(event.eventTypeIds)
                if (types.isNotEmpty()) add(types.joinToString(" · ") { it.label })
            }
        }
        val characterNames = event.characterIds.mapNotNull { id ->
            context.charactersById[id]?.name?.takeIf { it.isNotBlank() }
        }
        val scenarioName = event.scenarioId
            ?.let { context.scenariosById[it]?.name }
            ?.takeIf { it.isNotBlank() }
        val relationLines = if (config.showRelations) {
            context.relations.mapNotNull { rel ->
                relationLine(event, rel, context)
            }
        } else {
            emptyList()
        }
        return ScriptBlock.EventItem(
            title = if (config.showTitles) event.title.ifBlank { "Sin título" } else null,
            secondary = secondaryParts.joinToString(" · ").ifBlank { null },
            charactersLine = if (config.showCharacters && characterNames.isNotEmpty()) {
                "Personajes: ${characterNames.joinToString(", ")}"
            } else {
                null
            },
            scenarioLine = if (config.showScenario && scenarioName != null) {
                "Escenario: $scenarioName"
            } else {
                null
            },
            relationLines = relationLines,
            markersLine = if (config.showMarkers) {
                NarrativeMarker.formatLine(event.markerIds)?.let { "Marcadores: $it" }
            } else {
                null
            },
            summary = if (config.showSummary && event.summary.isNotBlank()) event.summary.trim() else null,
            development = if (config.showDevelopment && event.developmentText.isNotBlank()) {
                event.developmentText.trim()
            } else {
                null
            }
        )
    }

    private fun relationLine(
        event: Event,
        relation: EventRelation,
        context: EventContext
    ): String? {
        val type = relation.type.label
        return when (event.id) {
            relation.targetEventId -> {
                val source = titleOf(relation.sourceEventId, context)
                """Relación: $type de "$source""""
            }
            relation.sourceEventId -> {
                val target = titleOf(relation.targetEventId, context)
                """Relación: $type hacia "$target""""
            }
            else -> null
        }
    }

    private fun titleOf(eventId: String, context: EventContext): String {
        val title = context.eventsById[eventId]?.title?.trim().orEmpty()
        return title.ifBlank { "Sin título" }
    }

    private fun actSeparator(name: String): String {
        val bar = "━".repeat(name.length.coerceIn(8, 28))
        return "$bar\n${name.uppercase()}\n$bar"
    }
}
