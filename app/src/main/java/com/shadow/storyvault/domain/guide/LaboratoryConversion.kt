package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette
import java.util.UUID

/**
 * Convierte la plantilla editable del Laboratorio en un proyecto normal.
 * El acto de cada acontecimiento es el que tiene el usuario, no PlotStage.
 */
object LaboratoryConversion {

    const val DEFAULT_PROJECT_NAME = GuideConversion.DEFAULT_PROJECT_NAME

    fun blueprint(
        story: LaboratoryStory,
        newId: () -> String = { UUID.randomUUID().toString() },
        now: () -> Long = { System.currentTimeMillis() }
    ): GuideProjectBlueprint {
        val timestamp = now()
        val projectId = newId()
        val project = Project(
            id = projectId,
            name = story.title.trim().ifBlank { DEFAULT_PROJECT_NAME },
            imagePath = null,
            createdAt = timestamp,
            updatedAt = timestamp
        )
        val acts = LaboratoryActs.names.mapIndexed { index, name ->
            Act(id = newId(), projectId = projectId, name = name, order = index)
        }
        val mainLine = StoryLine(
            id = newId(),
            projectId = projectId,
            name = GuideConversion.MAIN_STORY_LINE,
            type = StoryLineKind.MAIN,
            order = 0,
            color = StoryLinePalette.colorAt(0),
            visible = true
        )
        val ordered = LaboratoryActs.indices.flatMap { act -> story.eventsInAct(act) }
        val events = ordered.mapIndexed { temporalOrder, event ->
            val act = acts.getOrElse(event.actIndex) { acts.first() }
            Event(
                id = newId(),
                projectId = projectId,
                title = event.title,
                summary = event.content,
                developmentText = "",
                eventTypeIds = listOf(EventTypeKind.CUSTOM.id),
                category = EventCategory.NARRATIVE,
                importance = Importance.MEDIUM,
                actId = act.id,
                storyLineIds = listOf(mainLine.id),
                characterIds = emptyList(),
                canvasX = 80f + temporalOrder * 240f,
                canvasY = 140f + event.actIndex * 180f,
                temporalOrder = temporalOrder,
                durationType = DurationKind.INSTANT,
                durationStart = null,
                durationEnd = null,
                createdAt = timestamp,
                updatedAt = timestamp,
                scenarioId = null,
                markerIds = emptyList()
            )
        }
        return GuideProjectBlueprint(
            project = project,
            acts = acts,
            storyLines = listOf(mainLine),
            characters = emptyList(),
            scenarios = emptyList(),
            events = events,
            notes = emptyList(),
            relations = emptyList(),
            characterRelationships = emptyList()
        )
    }
}
