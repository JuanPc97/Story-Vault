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
 * Camino visible del Laboratorio: Fundación breve → Construcción cíclica → Revisión.
 * No ranking, no grafo: solo orden de navegación. El motor causal vive en History.
 */
object LaboratoryFlow {

    const val STEP_CHARACTERS = "stage.characters"
    const val STEP_PLOT = "stage.plot"
    const val STEP_SUMMARY = "stage.summary"
    const val STEP_READY = "stage.ready"
    const val STEP_CONSTRUCTION = STEP_PLOT
    const val STEP_REVIEW = STEP_SUMMARY

    private const val DECISION_HELPER =
        "Esto orientará las posibilidades que verás al construir."

    private val questionByField = mapOf(
        GuideIds.IDEA_TITLE to "¿Cómo se llama esta historia?",
        GuideIds.IDEA_TYPE to "¿Qué tono o género la define?",
        GuideIds.IDEA_THEMES to "¿Qué temas quieres explorar?",
        GuideIds.IDEA_NUCLEUS to "¿Qué hay en el centro de esta historia?",
        GuideIds.PROTAGONIST_ARCHETYPE to "¿Quién protagoniza esto?",
        GuideIds.PROTAGONIST_GOAL to "¿Qué quiere el protagonista?",
        GuideIds.WORLD_TYPE to "¿Dónde ocurre?"
    )

    private val helperByField = mapOf(
        GuideIds.IDEA_TITLE to "El único nombre que hace falta ahora. Puedes cambiarlo después.",
        GuideIds.IDEA_TYPE to DECISION_HELPER,
        GuideIds.IDEA_THEMES to "Opcional. Elige solo si te inspira; si no, decide después.",
        GuideIds.IDEA_NUCLEUS to DECISION_HELPER,
        GuideIds.PROTAGONIST_ARCHETYPE to "Un tipo, no una ficha completa. El resto puede surgir al construir.",
        GuideIds.PROTAGONIST_GOAL to DECISION_HELPER,
        GuideIds.WORLD_TYPE to "Opcional. El marco basta; no hace falta el mapa entero."
    )

    private val allSteps: List<LaboratoryStep> by lazy { buildSteps() }

    private val extraSteps: List<LaboratoryStep> by lazy {
        listOf(
            LaboratoryStep(
                id = STEP_CHARACTERS,
                question = "¿Quién más hace falta ahora?",
                helper = "Añade solo el papel que esta decisión necesita.",
                stage = GuideStage.CHARACTERS,
                kind = LaboratoryStepKind.STAGE
            )
        )
    }

    fun steps(): List<LaboratoryStep> = allSteps

    fun first(): LaboratoryStep = allSteps.first()

    fun current(session: GuideSession): LaboratoryStep =
        stepOf(session.currentStepId) ?: firstOfStage(session.current)

    fun next(session: GuideSession): LaboratoryStep? {
        val id = current(session).id
        if (id == STEP_CHARACTERS) return stepOf(STEP_CONSTRUCTION)
        return allSteps.getOrNull(linearIndex(id) + 1)
    }

    fun previous(session: GuideSession): LaboratoryStep? {
        val id = current(session).id
        if (id == STEP_CHARACTERS) return stepOf(STEP_CONSTRUCTION)
        return allSteps.getOrNull(linearIndex(id) - 1)
    }

    fun index(session: GuideSession): Int = linearIndex(current(session).id)

    fun stepOf(id: String): LaboratoryStep? =
        if (id.isBlank()) first()
        else allSteps.find { it.id == id } ?: extraSteps.find { it.id == id }

    fun firstOfStage(stage: GuideStage): LaboratoryStep =
        allSteps.firstOrNull { stageOf(it) == stage }
            ?: extraSteps.firstOrNull { stageOf(it) == stage }
            ?: first()

    fun stageOf(step: LaboratoryStep): GuideStage =
        step.stage
            ?: step.fieldId?.let { GuideContent.field(it)?.stage }
            ?: GuideStage.IDEA

    fun coveredFieldIds(): Set<String> =
        allSteps.mapNotNull { it.fieldId }.toSet()

    private fun linearIndex(stepId: String): Int {
        val found = allSteps.indexOfFirst { it.id == stepId }
        if (found >= 0) return found
        if (stepId == STEP_CHARACTERS) {
            val construction = allSteps.indexOfFirst { it.id == STEP_CONSTRUCTION }
            return if (construction >= 0) construction else 0
        }
        return 0
    }

    private fun buildSteps(): List<LaboratoryStep> {
        val foundation = listOf(
            GuideIds.IDEA_TITLE,
            GuideIds.IDEA_TYPE,
            GuideIds.IDEA_THEMES,
            GuideIds.IDEA_NUCLEUS,
            GuideIds.PROTAGONIST_ARCHETYPE,
            GuideIds.PROTAGONIST_GOAL,
            GuideIds.WORLD_TYPE
        )
        return buildList {
            addAll(foundation.map { fieldStep(it) })
            add(
                LaboratoryStep(
                    id = STEP_READY,
                    question = "Tu historia ya tiene una base.",
                    helper = "A partir de aquí construirás acontecimiento a acontecimiento.",
                    stage = GuideStage.IDEA,
                    kind = LaboratoryStepKind.STAGE
                )
            )
            add(
                LaboratoryStep(
                    id = STEP_CONSTRUCTION,
                    question = "¿Qué necesita la historia ahora?",
                    helper = "Elige qué ocurre ahora. Cada decisión cambia la siguiente pregunta.",
                    stage = GuideStage.PLOT,
                    kind = LaboratoryStepKind.STAGE
                )
            )
            add(
                LaboratoryStep(
                    id = STEP_REVIEW,
                    question = "Tu historia",
                    helper = "Un mapa de lo construido. Los huecos son avisos, no tareas.",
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
