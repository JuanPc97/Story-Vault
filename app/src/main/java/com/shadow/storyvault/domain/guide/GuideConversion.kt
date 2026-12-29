package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette
import java.util.UUID

data class GuideEventDraft(
    val id: String,
    val title: String,
    val summary: String,
    val development: String = "",
    val slot: GuidePlotSlot,
    val suggestedCategory: EventCategory,
    val typeIds: List<String> = emptyList(),
    val markerIds: List<String> = emptyList(),
    val actIndex: Int = 0,
    val temporalOrder: Int = 0,
    val laboratory: Boolean = false,
    val ledgerCharacterIds: List<String> = emptyList()
)

data class GuideConversionDraft(
    val conversionAvailable: Boolean = false,
    val projectName: String,
    val projectSummary: String,
    val characters: List<GuideCharacterDraft>,
    val scenarioName: String,
    val scenarioDescription: String,
    val events: List<GuideEventDraft>,
    val actNames: List<String>,
    val storyLineName: String,
    val storyLineKind: StoryLineKind,
    val summaryNote: String = "",
) {
    val characterCount: Int get() = characters.size
    val scenarioCount: Int get() = if (scenarioName.isNotBlank()) 1 else 0
    val actCount: Int get() = actNames.size
    val eventCount: Int get() = events.size
}

data class GuideProjectBlueprint(
    val project: Project,
    val acts: List<Act>,
    val storyLines: List<StoryLine>,
    val characters: List<Character>,
    val scenarios: List<Scenario>,
    val events: List<Event>,
    val notes: List<Note>,
    val relations: List<EventRelation>,
    val characterRelationships: List<CharacterRelationship> = emptyList()
)

/**
 * Evita un segundo convert mientras el primero sigue en curso.
 */
object GuideConvertGate {
    fun accept(converting: Boolean, canConvert: Boolean): Boolean =
        !converting && canConvert
}

object GuideConversion {

    const val DEFAULT_PROJECT_NAME = "Nueva historia"
    const val SUMMARY_NOTE_TITLE = "Resumen de la Guía"
    const val LEFTOVER_NOTE_TITLE = "Ideas iniciales de la Guía"
    const val MAIN_STORY_LINE = "Historia principal"
    const val SHORT_TITLE_LIMIT = 72

    val defaultActNames: List<String> = listOf(
        "Acto 1 — Inicio",
        "Acto 2 — Desarrollo",
        "Acto 3 — Resolución"
    )

    fun canConvert(session: GuideSession): Boolean {
        val prepared = LaboratoryProjectConversion.prepare(session)
        if (ScriptGuide.displayValue(prepared, GuideIds.IDEA_TITLE).isNotBlank()) return true
        if (ScriptGuide.displayValue(prepared, GuideIds.IDEA_PREMISE).isNotBlank()) return true
        if (prepared.characters.any { it.role == GuideCharacterRole.PROTAGONIST && it.hasContent() }) {
            return true
        }
        if (LaboratoryProjectConversion.hasConvertibleHistory(prepared)) return true
        return collectEventDrafts(prepared).isNotEmpty()
    }

    fun toDraft(session: GuideSession): GuideConversionDraft {
        val prepared = LaboratoryProjectConversion.prepare(session)
        val title = ScriptGuide.displayValue(prepared, GuideIds.IDEA_TITLE)
            .ifBlank { DEFAULT_PROJECT_NAME }
        val premise = ScriptGuide.displayValue(prepared, GuideIds.IDEA_PREMISE)
        val place = ScriptGuide.displayValue(prepared, GuideIds.WORLD_PLACE)
        val worldType = ScriptGuide.displayValue(prepared, GuideIds.WORLD_TYPE)
        val rules = ScriptGuide.displayValue(prepared, GuideIds.WORLD_RULES)
        val elements = ScriptGuide.displayValue(prepared, GuideIds.WORLD_ELEMENTS)
        val scale = ScriptGuide.displayValue(prepared, GuideIds.WORLD_SCALE)

        val scenarioDescription = listOf(worldType, scale, elements, rules)
            .filter { it.isNotBlank() }
            .joinToString("\n")

        val events = collectEventDrafts(prepared)
        val summaryNote = ScriptGuide.summaryText(prepared)

        return GuideConversionDraft(
            conversionAvailable = canConvert(prepared),
            projectName = title,
            projectSummary = premise,
            characters = prepared.characters.filter { it.hasContent() },
            scenarioName = place,
            scenarioDescription = scenarioDescription,
            events = events,
            actNames = defaultActNames,
            storyLineName = MAIN_STORY_LINE,
            storyLineKind = StoryLineKind.MAIN,
            summaryNote = summaryNote
        )
    }

    fun buildBlueprint(
        session: GuideSession,
        newId: () -> String = { UUID.randomUUID().toString() },
        now: () -> Long = { System.currentTimeMillis() }
    ): GuideProjectBlueprint? {
        if (!canConvert(session)) return null
        val prepared = LaboratoryProjectConversion.prepare(session)
        val draft = toDraft(prepared)
        val timestamp = now()
        val projectId = newId()

        val project = Project(
            id = projectId,
            name = draft.projectName,
            imagePath = null,
            createdAt = timestamp,
            updatedAt = timestamp
        )

        val acts = draft.actNames.mapIndexed { index, name ->
            Act(id = newId(), projectId = projectId, name = name, order = index)
        }

        val mainLine = StoryLine(
            id = newId(),
            projectId = projectId,
            name = MAIN_STORY_LINE,
            type = StoryLineKind.MAIN,
            order = 0,
            color = StoryLinePalette.colorAt(0),
            visible = true
        )

        val namesById = assignConversionNames(draft.characters)
        val characters = draft.characters.map { character ->
            mapCharacter(
                character,
                prepared,
                projectId,
                newId(),
                namesById.getValue(character.id)
            )
        }

        val scenarios = if (draft.scenarioName.isNotBlank()) {
            listOf(
                Scenario(
                    id = newId(),
                    projectId = projectId,
                    name = draft.scenarioName,
                    description = draft.scenarioDescription,
                    imagePath = null,
                    createdAt = timestamp,
                    updatedAt = timestamp
                )
            )
        } else {
            emptyList()
        }

        val draftToProject = draft.characters.mapIndexed { index, characterDraft ->
            characterDraft.id to characters[index].id
        }.toMap()
        val events = draft.events.map { eventDraft ->
            val act = acts.getOrNull(eventDraft.actIndex) ?: acts.first()
            Event(
                id = newId(),
                projectId = projectId,
                title = eventDraft.title,
                summary = eventDraft.summary,
                developmentText = eventDraft.development,
                eventTypeIds = eventDraft.typeIds.ifEmpty { listOf(EventTypeKind.CUSTOM.id) },
                category = eventDraft.suggestedCategory,
                importance = importanceFor(eventDraft.slot),
                actId = act.id,
                storyLineIds = listOf(mainLine.id),
                characterIds = LaboratoryProjectConversion.projectCharacterIds(
                    prepared,
                    eventDraft.ledgerCharacterIds,
                    draftToProject
                ),
                canvasX = 80f + eventDraft.temporalOrder * 240f,
                canvasY = 140f,
                temporalOrder = eventDraft.temporalOrder,
                durationType = DurationKind.INSTANT,
                durationStart = null,
                durationEnd = null,
                createdAt = timestamp,
                updatedAt = timestamp,
                scenarioId = null,
                markerIds = eventDraft.markerIds
            )
        }

        val goalLine = LaboratoryProjectConversion.goalSummaryLine(prepared)
        val summaryText = listOf(draft.summaryNote, goalLine)
            .filter { !it.isNullOrBlank() }
            .joinToString("\n\n")
        val notes = buildList {
            if (summaryText.isNotBlank()) {
                add(
                    Note(
                        id = newId(),
                        projectId = projectId,
                        title = SUMMARY_NOTE_TITLE,
                        text = summaryText,
                        canvasX = null,
                        canvasY = null,
                        createdAt = timestamp,
                        updatedAt = timestamp
                    )
                )
            }
        }

        val relations = conservativeRelations(projectId, events, draft.events, newId, timestamp) +
            LaboratoryProjectConversion.historyRelations(
                projectId = projectId,
                events = events,
                drafts = draft.events,
                newId = newId,
                now = timestamp
            )
        val characterRelationships = LaboratoryProjectConversion.characterRelationships(
            projectId = projectId,
            session = prepared,
            draftToProject = draftToProject,
            newId = newId
        )

        return GuideProjectBlueprint(
            project = project,
            acts = acts,
            storyLines = listOf(mainLine),
            characters = characters,
            scenarios = scenarios,
            events = events,
            notes = notes,
            relations = relations,
            characterRelationships = characterRelationships
        )
    }

    internal fun splitEventTexts(
        title: String,
        brief: String,
        developed: String = "",
        fallbackTitle: String
    ): Triple<String, String, String> {
        val rawTitle = title.trim()
        val briefText = brief.trim()
        val developedText = developed.trim()
        val eventTitle = when {
            rawTitle.isNotBlank() -> rawTitle
            briefText.isNotBlank() && isShortTitle(briefText) -> briefText
            else -> fallbackTitle
        }
        val eventSummary = when {
            briefText.isBlank() -> ""
            eventTitle == briefText -> ""
            else -> briefText
        }
        val eventDev = when {
            developedText.isBlank() -> ""
            developedText == eventSummary || developedText == eventTitle -> ""
            else -> developedText
        }
        return Triple(eventTitle, eventSummary, eventDev)
    }

    internal fun actIndexFor(slot: GuidePlotSlot): Int = when (slot) {
        GuidePlotSlot.OPENING -> 0
        GuidePlotSlot.DEVELOPMENT,
        GuidePlotSlot.TURNING_POINT,
        GuidePlotSlot.CRISIS -> 1
        GuidePlotSlot.CLIMAX,
        GuidePlotSlot.ENDING -> 2
    }

    internal fun inferType(slot: GuidePlotSlot, title: String, summary: String, choiceId: String): EventTypeKind {
        typeByChoiceId[choiceId]?.let { return it }
        val haystack = "$title $summary $choiceId".lowercase()
        return when {
            containsAny(haystack, "muerte", "muere", "muerto", "mata") -> EventTypeKind.DEATH
            containsAny(haystack, "persecuci", "persigue") -> EventTypeKind.CHASE
            containsAny(haystack, "batalla") -> EventTypeKind.BATTLE
            containsAny(haystack, "lucha", "pelea", "combate") -> EventTypeKind.FIGHT
            containsAny(haystack, "revelaci", "revela") -> EventTypeKind.REVELATION
            containsAny(haystack, "descubr") -> EventTypeKind.DISCOVERY
            containsAny(haystack, "discusi", "discut") -> EventTypeKind.ARGUMENT
            containsAny(haystack, "misterio") -> EventTypeKind.MYSTERY
            containsAny(haystack, "traici") -> EventTypeKind.BETRAYAL
            else -> slotDefaultType(slot)
        }
    }

    internal fun markersFor(slot: GuidePlotSlot, type: EventTypeKind, title: String, summary: String): List<String> {
        val haystack = "$title $summary".lowercase()
        val markers = mutableListOf<NarrativeMarker>()
        if (slot == GuidePlotSlot.CLIMAX) markers += NarrativeMarker.CLIMAX
        if (type == EventTypeKind.DEATH || containsAny(haystack, "muerte", "muere", "muerto")) {
            markers += NarrativeMarker.DEATH
        }
        if (slot == GuidePlotSlot.TURNING_POINT || type == EventTypeKind.TWIST) {
            markers += NarrativeMarker.PLOT_TWIST
        }
        if (type == EventTypeKind.MYSTERY || containsAny(haystack, "misterio")) {
            markers += NarrativeMarker.MYSTERY
        }
        return markers.distinct().map { it.id }
    }

    private fun collectEventDrafts(session: GuideSession): List<GuideEventDraft> {
        val events = mutableListOf<GuideEventDraft>()
        session.plotBeats.filter { it.hasContent() }.forEach { beat ->
            val extra = extraForSlot(session, beat.slot)
            val (title, summary, development) = splitEventTexts(
                title = beat.title,
                brief = beat.summary,
                developed = extra,
                fallbackTitle = beat.slot.label
            )
            events += eventDraft(
                id = beat.id,
                title = title,
                summary = summary,
                development = development,
                slot = beat.slot,
                choiceId = beat.choiceId
            )
        }
        climaxDraft(session)?.let { events += it }
        endingDraft(session)?.let { events += it }
        events += LaboratoryProjectConversion.historyDrafts(session)
        return events.mapIndexed { index, draft -> draft.copy(temporalOrder = index) }
    }

    private fun climaxDraft(session: GuideSession): GuideEventDraft? {
        val momentLabel = ScriptGuide.resolvedChoiceLabel(session, GuideIds.CLIMAX_MOMENT)
        val momentExtra = ScriptGuide.answerOf(session, GuideIds.CLIMAX_MOMENT).text.trim()
        val momentDisplay = ScriptGuide.displayValue(session, GuideIds.CLIMAX_MOMENT)
        val stakes = ScriptGuide.displayValue(session, GuideIds.CLIMAX_STAKES)
        val decision = ScriptGuide.displayValue(session, GuideIds.CLIMAX_DECISION)
        val proves = ScriptGuide.displayValue(session, GuideIds.CLIMAX_PROVES)
        val outcome = ScriptGuide.displayValue(session, GuideIds.CLIMAX_OUTCOME)
        val brief = listOf(
            stakes.takeIf { it.isNotBlank() }?.let { "En juego: $it" },
            decision.takeIf { it.isNotBlank() }?.let { "Decisión: $it" },
            proves.takeIf { it.isNotBlank() }?.let { "Demuestra: $it" },
            outcome.takeIf { it.isNotBlank() }?.let { "Resultado: $it" }
        ).filterNotNull().joinToString("\n")
        if (momentDisplay.isBlank() && brief.isBlank()) return null
        val titleSource = momentLabel.ifBlank { momentDisplay }
        val developed = momentExtra.takeIf { it.isNotBlank() && it != titleSource }.orEmpty()
        val (title, summary, development) = splitEventTexts(
            title = if (isShortTitle(titleSource) || momentLabel.isNotBlank()) titleSource else "",
            brief = if (titleSource.isNotBlank() && !isShortTitle(titleSource) && momentLabel.isBlank()) {
                listOf(titleSource, brief).filter { it.isNotBlank() }.joinToString("\n")
            } else {
                brief
            },
            developed = developed,
            fallbackTitle = GuidePlotSlot.CLIMAX.label
        )
        val choiceId = ScriptGuide.answerOf(session, GuideIds.CLIMAX_MOMENT).selectedIds.firstOrNull().orEmpty()
        return eventDraft(
            id = "convert-climax",
            title = title,
            summary = summary,
            development = development,
            slot = GuidePlotSlot.CLIMAX,
            choiceId = choiceId
        )
    }

    private fun endingDraft(session: GuideSession): GuideEventDraft? {
        val type = ScriptGuide.displayValue(session, GuideIds.ENDING_TYPE)
        val state = ScriptGuide.displayValue(session, GuideIds.ENDING_STATE)
        val result = ScriptGuide.displayValue(session, GuideIds.ENDING_CONFLICT)
        val arc = ScriptGuide.displayValue(session, GuideIds.ENDING_ARC)
        val consequences = ScriptGuide.displayValue(session, GuideIds.ENDING_CONSEQUENCES)
        val brief = listOf(
            result,
            state.takeIf { it.isNotBlank() }?.let { "Estado: $it" },
            arc.takeIf { it.isNotBlank() }?.let { "Evolución: $it" },
            consequences.takeIf { it.isNotBlank() }?.let { "Consecuencias: $it" }
        ).filterNotNull().filter { it.isNotBlank() }.joinToString("\n")
        if (type.isBlank() && brief.isBlank()) return null
        val (title, summary, development) = splitEventTexts(
            title = type,
            brief = brief,
            fallbackTitle = GuidePlotSlot.ENDING.label
        )
        val choiceId = ScriptGuide.answerOf(session, GuideIds.ENDING_TYPE).selectedIds.firstOrNull().orEmpty()
        return eventDraft(
            id = "convert-ending",
            title = title,
            summary = summary,
            development = development,
            slot = GuidePlotSlot.ENDING,
            choiceId = choiceId
        )
    }

    internal fun eventDraft(
        id: String,
        title: String,
        summary: String,
        development: String,
        slot: GuidePlotSlot,
        choiceId: String,
        laboratory: Boolean = false,
        ledgerCharacterIds: List<String> = emptyList(),
        actIndex: Int? = null
    ): GuideEventDraft {
        val type = inferType(slot, title, summary, choiceId)
        return GuideEventDraft(
            id = id,
            title = title,
            summary = summary,
            development = development,
            slot = slot,
            suggestedCategory = type.suggestedCategory,
            typeIds = listOf(type.id),
            markerIds = markersFor(slot, type, title, summary),
            actIndex = actIndex ?: actIndexFor(slot),
            laboratory = laboratory,
            ledgerCharacterIds = ledgerCharacterIds
        )
    }

    private fun extraForSlot(session: GuideSession, slot: GuidePlotSlot): String = when (slot) {
        GuidePlotSlot.OPENING -> ScriptGuide.answerOf(session, GuideIds.PLOT_INCIDENT).text.trim()
            .ifBlank { ScriptGuide.answerOf(session, GuideIds.PLOT_TRIGGER).text.trim() }
        GuidePlotSlot.TURNING_POINT -> ScriptGuide.answerOf(session, GuideIds.PLOT_TURNING).text.trim()
        GuidePlotSlot.CRISIS -> ScriptGuide.answerOf(session, GuideIds.PLOT_CRISIS).text.trim()
        else -> ""
    }

    internal fun assignConversionNames(drafts: List<GuideCharacterDraft>): Map<String, String> {
        val unnamedBases = drafts
            .filter { it.name.trim().isBlank() }
            .groupingBy { conversionBaseName(it) }
            .eachCount()
        val seen = mutableMapOf<String, Int>()
        return drafts.associate { draft ->
            val explicit = draft.name.trim()
            if (explicit.isNotBlank()) {
                draft.id to explicit
            } else {
                val base = conversionBaseName(draft)
                val total = unnamedBases[base] ?: 1
                if (total <= 1) {
                    draft.id to base
                } else {
                    val n = (seen[base] ?: 0) + 1
                    seen[base] = n
                    draft.id to if (n == 1) base else "$base $n"
                }
            }
        }
    }

    internal fun conversionBaseName(draft: GuideCharacterDraft): String {
        draft.name.trim().takeIf { it.isNotBlank() }?.let { return it }
        return draft.functionLabel.trim().ifBlank { roleFallbackName(draft.role) }
    }

    internal fun roleFallbackName(role: GuideCharacterRole): String = when (role) {
        GuideCharacterRole.PROTAGONIST -> "Protagonista"
        GuideCharacterRole.ANTAGONIST -> "Antagonista"
        GuideCharacterRole.ALLY -> "Aliado"
        GuideCharacterRole.OTHER -> "Personaje"
    }

    private fun mapCharacter(
        draft: GuideCharacterDraft,
        session: GuideSession,
        projectId: String,
        id: String,
        name: String
    ): Character {
        val protagonist = draft.role == GuideCharacterRole.PROTAGONIST
        val antagonist = draft.role == GuideCharacterRole.ANTAGONIST
        val weakness = if (protagonist) ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_WEAKNESS) else ""
        val inner = if (protagonist) ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_INNER) else ""
        val stageArc = if (protagonist) ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_ARC) else ""
        val method = if (antagonist) ScriptGuide.displayValue(session, GuideIds.CONFLICT_ANTAGONIST_METHOD) else ""
        val model = if (antagonist) ScriptGuide.displayValue(session, GuideIds.CONFLICT_ANTAGONIST_MODEL) else ""
        val notes = listOfNotNull(
            draft.functionLabel.trim().takeIf { it.isNotBlank() }?.let { "Función: $it" },
            draft.relationToProtagonist.trim().takeIf { it.isNotBlank() }?.let { "Relación: $it" },
            inner.takeIf { it.isNotBlank() }?.let { "Conflicto interno: $it" },
            model.takeIf { it.isNotBlank() }?.let { "Modelo: $it" },
            method.takeIf { it.isNotBlank() }?.let { "Método: $it" }
        ).joinToString("\n")
        val role = when (draft.role) {
            GuideCharacterRole.PROTAGONIST -> "Protagonista"
            GuideCharacterRole.ANTAGONIST -> "Antagonista"
            GuideCharacterRole.ALLY -> "Aliado"
            GuideCharacterRole.OTHER -> draft.functionLabel.trim().ifBlank { "Personaje" }
        }
        return Character(
            id = id,
            projectId = projectId,
            name = name,
            imagePath = null,
            age = null,
            role = role,
            description = draft.description.trim(),
            personality = draft.personality.trim(),
            goal = draft.goal.trim(),
            motivation = draft.motivation.trim(),
            fear = weakness,
            arc = draft.possibleArc.trim().ifBlank { stageArc },
            notes = notes
        )
    }

    private fun conservativeRelations(
        projectId: String,
        events: List<Event>,
        drafts: List<GuideEventDraft>,
        newId: () -> String,
        now: Long
    ): List<EventRelation> {
        if (events.size != drafts.size) return emptyList()
        fun idOf(slot: GuidePlotSlot): String? {
            val index = drafts.indexOfLast { it.slot == slot && !it.laboratory }
            return events.getOrNull(index)?.id
        }
        val pairs = listOf(
            idOf(GuidePlotSlot.CRISIS) to idOf(GuidePlotSlot.CLIMAX),
            idOf(GuidePlotSlot.CLIMAX) to idOf(GuidePlotSlot.ENDING)
        )
        return pairs.mapNotNull { (source, target) ->
            if (source.isNullOrBlank() || target.isNullOrBlank() || source == target) return@mapNotNull null
            EventRelation(
                id = newId(),
                projectId = projectId,
                sourceEventId = source,
                targetEventId = target,
                type = EventRelationType.CONSEQUENCE,
                label = null,
                createdAt = now
            )
        }
    }

    private fun importanceFor(slot: GuidePlotSlot): Importance = when (slot) {
        GuidePlotSlot.CLIMAX -> Importance.HIGH
        GuidePlotSlot.TURNING_POINT, GuidePlotSlot.CRISIS -> Importance.HIGH
        else -> Importance.MEDIUM
    }

    private fun slotDefaultType(slot: GuidePlotSlot): EventTypeKind = when (slot) {
        GuidePlotSlot.OPENING -> EventTypeKind.INCIDENT
        GuidePlotSlot.DEVELOPMENT -> EventTypeKind.OBSTACLE
        GuidePlotSlot.TURNING_POINT -> EventTypeKind.TWIST
        GuidePlotSlot.CRISIS -> EventTypeKind.ESCALATION
        GuidePlotSlot.CLIMAX -> EventTypeKind.CLIMAX
        GuidePlotSlot.ENDING -> EventTypeKind.RESOLUTION
    }

    private fun isShortTitle(text: String): Boolean =
        text.length <= SHORT_TITLE_LIMIT && '\n' !in text

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private val typeByChoiceId: Map<String, EventTypeKind> = mapOf(
        "death" to EventTypeKind.DEATH,
        "chase" to EventTypeKind.CHASE,
        "battle" to EventTypeKind.BATTLE,
        "clash" to EventTypeKind.FIGHT,
        "revelation" to EventTypeKind.REVELATION,
        "reveal" to EventTypeKind.REVELATION,
        "discovery" to EventTypeKind.DISCOVERY,
        "discoveryTurn" to EventTypeKind.DISCOVERY,
        "mysteryCli" to EventTypeKind.MYSTERY,
        "betrayalTurn" to EventTypeKind.BETRAYAL,
        "verbal" to EventTypeKind.ARGUMENT,
        "defeat" to EventTypeKind.DEFEAT,
        "sacrificeCli" to EventTypeKind.SACRIFICE
    )
}
