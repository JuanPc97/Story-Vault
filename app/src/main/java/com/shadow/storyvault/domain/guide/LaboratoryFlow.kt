package com.shadow.storyvault.domain.guide

enum class LaboratoryStepKind {
    FIELD,
    STAGE
}

data class LaboratoryStep(
    val id: String,
    val question: String,
    val helper: String = "",
    val fieldId: String? = null,
    val stage: GuideStage? = null,
    val kind: LaboratoryStepKind = LaboratoryStepKind.FIELD
)

/**
 * Camino lineal del Laboratorio: una decisión por pantalla.
 * No ranking, no grafo: solo orden de navegación.
 */
object LaboratoryFlow {

    const val STEP_CHARACTERS = "stage.characters"
    const val STEP_PLOT = "stage.plot"
    const val STEP_SUMMARY = "stage.summary"

    private val questionByField = mapOf(
        GuideIds.IDEA_TYPE to "¿Qué quieres crear?",
        GuideIds.IDEA_NUCLEUS to "¿Qué hay en el centro de esta historia?",
        GuideIds.PROTAGONIST_ARCHETYPE to "¿Quién protagoniza esto?"
    )

    private val helperByField = mapOf(
        GuideIds.IDEA_TYPE to "Elige una opción para empezar."
    )

    private val allSteps: List<LaboratoryStep> by lazy { buildSteps() }

    fun steps(): List<LaboratoryStep> = allSteps

    fun first(): LaboratoryStep = allSteps.first()

    fun current(session: GuideSession): LaboratoryStep =
        stepOf(session.currentStepId) ?: firstOfStage(session.current)

    fun next(session: GuideSession): LaboratoryStep? =
        allSteps.getOrNull(index(session) + 1)

    fun previous(session: GuideSession): LaboratoryStep? =
        allSteps.getOrNull(index(session) - 1)

    fun index(session: GuideSession): Int {
        val id = current(session).id
        val found = allSteps.indexOfFirst { it.id == id }
        return if (found >= 0) found else 0
    }

    fun stepOf(id: String): LaboratoryStep? =
        if (id.isBlank()) first() else allSteps.find { it.id == id }

    fun firstOfStage(stage: GuideStage): LaboratoryStep =
        allSteps.firstOrNull { stageOf(it) == stage } ?: first()

    fun stageOf(step: LaboratoryStep): GuideStage =
        step.stage
            ?: step.fieldId?.let { GuideContent.field(it)?.stage }
            ?: GuideStage.IDEA

    fun coveredFieldIds(): Set<String> {
        val ids = linkedSetOf<String>()
        allSteps.forEach { step ->
            when (step.kind) {
                LaboratoryStepKind.FIELD -> step.fieldId?.let { ids += it }
                LaboratoryStepKind.STAGE -> step.stage?.let { stage ->
                    ids += GuideContent.fieldsFor(stage).map { it.id }
                }
            }
        }
        return ids
    }

    private fun buildSteps(): List<LaboratoryStep> {
        val ideaAndCast = listOf(
            GuideIds.IDEA_TYPE,
            GuideIds.IDEA_NUCLEUS,
            GuideIds.IDEA_THEMES,
            GuideIds.IDEA_TITLE,
            GuideIds.IDEA_PREMISE,
            GuideIds.PROTAGONIST_ARCHETYPE,
            GuideIds.PROTAGONIST_GOAL,
            GuideIds.PROTAGONIST_MOTIVATION,
            GuideIds.PROTAGONIST_WEAKNESS,
            GuideIds.PROTAGONIST_INNER,
            GuideIds.PROTAGONIST_ARC,
            GuideIds.WORLD_TYPE,
            GuideIds.WORLD_SCALE,
            GuideIds.WORLD_PLACE,
            GuideIds.WORLD_ELEMENTS,
            GuideIds.WORLD_RULES,
            GuideIds.CONFLICT_MAIN,
            GuideIds.CONFLICT_WANT,
            GuideIds.CONFLICT_BLOCK,
            GuideIds.CONFLICT_STAKES,
            GuideIds.CONFLICT_ANTAGONIST_MODEL,
            GuideIds.CONFLICT_ANTAGONIST_NAME,
            GuideIds.CONFLICT_ANTAGONIST_GOAL,
            GuideIds.CONFLICT_ANTAGONIST_MOTIVATION,
            GuideIds.CONFLICT_ANTAGONIST_METHOD,
            GuideIds.CONFLICT_ANTAGONIST_RELATION
        )
        val climax = listOf(
            GuideIds.CLIMAX_MOMENT,
            GuideIds.CLIMAX_STAKES,
            GuideIds.CLIMAX_DECISION,
            GuideIds.CLIMAX_PROVES,
            GuideIds.CLIMAX_OUTCOME
        )
        val ending = listOf(
            GuideIds.ENDING_TYPE,
            GuideIds.ENDING_STATE,
            GuideIds.ENDING_CONFLICT,
            GuideIds.ENDING_ARC,
            GuideIds.ENDING_CONSEQUENCES,
            GuideIds.ENDING_OPEN
        )
        return buildList {
            addAll(ideaAndCast.map { fieldStep(it) })
            add(
                LaboratoryStep(
                    id = STEP_CHARACTERS,
                    question = "¿Quién más habita esta historia?",
                    helper = "Añade solo quien te sirva. Nada es obligatorio.",
                    stage = GuideStage.CHARACTERS,
                    kind = LaboratoryStepKind.STAGE
                )
            )
            add(
                LaboratoryStep(
                    id = STEP_PLOT,
                    question = "¿Cómo se mueve la historia?",
                    helper = "Anota los acontecimientos, no el guion completo.",
                    stage = GuideStage.PLOT,
                    kind = LaboratoryStepKind.STAGE
                )
            )
            addAll(climax.map { fieldStep(it) })
            addAll(ending.map { fieldStep(it) })
            add(
                LaboratoryStep(
                    id = STEP_SUMMARY,
                    question = "Resumen",
                    helper = "Solo aparece lo que has elegido o escrito.",
                    stage = GuideStage.SUMMARY,
                    kind = LaboratoryStepKind.STAGE
                )
            )
        }
    }

    private fun fieldStep(fieldId: String): LaboratoryStep {
        val field = GuideContent.field(fieldId)
            ?: error("LaboratoryFlow: falta el campo $fieldId")
        return LaboratoryStep(
            id = field.id,
            question = questionByField[field.id] ?: field.label,
            helper = helperByField[field.id] ?: field.helper,
            fieldId = field.id,
            stage = field.stage,
            kind = LaboratoryStepKind.FIELD
        )
    }
}
