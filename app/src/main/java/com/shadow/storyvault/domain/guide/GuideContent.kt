package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.narrative.NarrativeBank

/**
 * Definición de campos y acceso a bancos. Ampliar bancos en GuideBanks, no en la UI.
 * El contenido vive en [NarrativeBank] para que otras herramientas lo reutilicen.
 */
object GuideContent {

    val fields: List<GuideFieldDef> = listOf(
        GuideFieldDef(
            id = GuideIds.IDEA_TITLE,
            stage = GuideStage.IDEA,
            type = GuideFieldType.FREE_TEXT,
            label = "Título provisional",
            hint = "Un nombre de trabajo para tu historia",
            helper = "Puedes dejarlo vacío o cambiarlo después. No tiene que ser el título final."
        ),
        GuideFieldDef(
            id = GuideIds.IDEA_TYPE,
            stage = GuideStage.IDEA,
            type = GuideFieldType.MULTI_SELECT,
            label = "Género o tipo",
            helper = "Elige uno o varios si te ayuda a situar el tono. No es una etiqueta fija.",
            bankId = GuideIds.BANK_STORY_TYPE,
            customAllowed = true,
            searchHint = "Buscar género…",
            searchFrom = 8
        ),
        GuideFieldDef(
            id = GuideIds.IDEA_NUCLEUS,
            stage = GuideStage.IDEA,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Núcleo de la historia",
            helper = "Qué mueve el relato, en una frase. Puedes dejarlo en blanco si aún no lo tienes.",
            bankId = GuideIds.BANK_NUCLEUS,
            customAllowed = true,
            searchHint = "Buscar núcleo…",
            searchFrom = 8
        ),
        GuideFieldDef(
            id = GuideIds.IDEA_THEMES,
            stage = GuideStage.IDEA,
            type = GuideFieldType.MULTI_SELECT,
            label = "Temas",
            helper = "Los temas son ideas a explorar, no mensajes que debas defender. Elige solo si te inspiran.",
            bankId = GuideIds.BANK_THEME,
            customAllowed = true,
            searchHint = "Buscar tema…",
            searchFrom = 8
        ),
        GuideFieldDef(
            id = GuideIds.IDEA_PREMISE,
            stage = GuideStage.IDEA,
            type = GuideFieldType.FREE_TEXT,
            label = "Premisa",
            hint = "¿De qué trata, en tus palabras?",
            helper = "Un párrafo suelto basta. No hace falta que esté bien escrito.",
            minLines = 4
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_ARCHETYPE,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Arquetipo",
            helper = "Un arquetipo no es una jaula: sugiere el tipo de tensión que suele generar. Puedes mezclarlo o dejarlo vacío.",
            bankId = GuideIds.BANK_ARCHETYPE,
            customAllowed = true,
            searchHint = "Buscar arquetipo…",
            searchFrom = 8
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_GOAL,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Objetivo",
            hint = "Desarrolla qué quiere conseguir",
            helper = "Lo que persigue de forma visible. Puede cambiar más adelante.",
            bankId = GuideIds.BANK_GOAL,
            customAllowed = true,
            searchHint = "Buscar objetivo…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_MOTIVATION,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Motivación",
            hint = "¿Por qué le importa tanto?",
            helper = "El motor interno. Puede no coincidir con lo que dice en voz alta.",
            bankId = GuideIds.BANK_MOTIVATION,
            customAllowed = true,
            searchHint = "Buscar motivación…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_WEAKNESS,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Debilidad",
            hint = "Qué le complica la vida por dentro o por cómo es",
            helper = "Una debilidad narrativa: un modo de ser que genera problemas, no solo un límite físico.",
            bankId = GuideIds.BANK_WEAKNESS,
            customAllowed = true,
            searchHint = "Buscar debilidad…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_INNER,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Conflicto interno",
            hint = "Qué le frena por dentro",
            helper = "La tirantez entre dos necesidades. No hace falta que la resuelva del todo.",
            bankId = GuideIds.BANK_INNER,
            customAllowed = true,
            searchHint = "Buscar conflicto interno…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PROTAGONIST_ARC,
            stage = GuideStage.PROTAGONIST,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Arco",
            hint = "Cómo podría cambiar —o no cambiar— a lo largo de la historia",
            helper = "Una dirección posible, no un contrato. También vale que se niegue a cambiar.",
            bankId = GuideIds.BANK_ARC,
            customAllowed = true,
            customTitle = "Crear mi propio arco",
            customHint = "Nombre o trazo de tu arco",
            searchHint = "Buscar arco…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.WORLD_TYPE,
            stage = GuideStage.WORLD,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Tipo de mundo",
            helper = "Sirve tanto un piso de barrio como un imperio. Elige el marco, no el mapa entero.",
            bankId = GuideIds.BANK_WORLD,
            customAllowed = true,
            searchHint = "Buscar tipo de mundo…"
        ),
        GuideFieldDef(
            id = GuideIds.WORLD_SCALE,
            stage = GuideStage.WORLD,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Escala",
            helper = "De una habitación a varios planetas. La escala decide qué se siente cerca.",
            bankId = GuideIds.BANK_SCALE,
            customAllowed = true
        ),
        GuideFieldDef(
            id = GuideIds.WORLD_PLACE,
            stage = GuideStage.WORLD,
            type = GuideFieldType.FREE_TEXT,
            label = "Lugar principal",
            hint = "Dónde ocurre lo esencial"
        ),
        GuideFieldDef(
            id = GuideIds.WORLD_ELEMENTS,
            stage = GuideStage.WORLD,
            type = GuideFieldType.MULTI_SELECT,
            label = "Elementos especiales",
            helper = "Solo lo que de verdad pesa en la historia. No hace falta llenar el mundo.",
            bankId = GuideIds.BANK_ELEMENTS,
            customAllowed = true,
            searchHint = "Buscar elemento…",
            searchFrom = 8
        ),
        GuideFieldDef(
            id = GuideIds.WORLD_RULES,
            stage = GuideStage.WORLD,
            type = GuideFieldType.FREE_TEXT,
            label = "Reglas importantes",
            hint = "Costumbres, límites o leyes que importan a la historia",
            helper = "Preguntas opcionales, no un examen. Anota solo lo que te sirva.",
            minLines = 3,
            helperQuestions = listOf(
                "¿Qué puede y no puede hacer la gente?",
                "¿Qué tiene un coste?",
                "¿Qué está prohibido?",
                "¿Qué pasa si se rompen las reglas?",
                "¿Quién controla el poder?",
                "¿Qué diferencia a unos personajes de otros?"
            )
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_MAIN,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Conflicto principal",
            hint = "Desarrolla el choque central",
            helper = "El conflicto es el choque que mueve la historia. No hace falta rellenar todos los campos.",
            bankId = GuideIds.BANK_CONFLICT,
            customAllowed = true,
            searchHint = "Buscar tipo de conflicto…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_WANT,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Qué quiere el protagonista",
            hint = "Puedes retomar el objetivo o precisarlo",
            minLines = 2,
            referenceFieldId = GuideIds.PROTAGONIST_GOAL
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_BLOCK,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Qué se lo impide",
            hint = "El obstáculo concreto",
            bankId = GuideIds.BANK_BLOCK,
            customAllowed = true,
            searchHint = "Buscar obstáculo…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_STAKES,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Qué está en juego",
            hint = "Qué se pierde si falla",
            bankId = GuideIds.BANK_STAKES,
            customAllowed = true,
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_MODEL,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Modelo de antagonismo",
            helper = "Una forma posible de oposición. Puede ser una persona, un grupo o un sistema.",
            bankId = GuideIds.BANK_ANTAGONIST,
            customAllowed = true,
            searchHint = "Buscar antagonismo…"
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_NAME,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Antagonismo: quién se opone",
            hint = "Nombre o idea; se podrá completar después"
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_GOAL,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Qué quiere esa oposición",
            hint = "Su objetivo, si ya lo tienes"
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_MOTIVATION,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Por qué se opone",
            hint = "Motivación de esa fuerza o persona"
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_METHOD,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Método",
            hint = "Cómo se impone: ley, mentira, fuerza, abandono, seducción…"
        ),
        GuideFieldDef(
            id = GuideIds.CONFLICT_ANTAGONIST_RELATION,
            stage = GuideStage.CONFLICT,
            type = GuideFieldType.FREE_TEXT,
            label = "Relación con el protagonista",
            hint = "Cómo se conocen o se cruzan"
        ),
        GuideFieldDef(
            id = GuideIds.CHARACTERS_NEEDED,
            stage = GuideStage.CHARACTERS,
            type = GuideFieldType.MULTI_SELECT,
            label = "Quién podría necesitar la historia",
            helper = "Inspiración para decidir a quién añadir. No obliga a crear a todos ni a usarlos.",
            bankId = GuideIds.BANK_NEEDED,
            customAllowed = true,
            searchHint = "Buscar función…"
        ),
        GuideFieldDef(
            id = GuideIds.PLOT_TRIGGER,
            stage = GuideStage.PLOT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Cómo empieza a moverse",
            hint = "El empujón inicial, si ya lo intuyes",
            helper = "Un detonante posible. Puedes saltarlo o escribir el tuyo.",
            bankId = GuideIds.BANK_TRIGGER,
            customAllowed = true,
            searchHint = "Buscar detonante…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PLOT_INCIDENT,
            stage = GuideStage.PLOT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Incidente detonante",
            hint = "El momento en que la vida de antes ya no sirve",
            bankId = GuideIds.BANK_INCIDENT,
            customAllowed = true,
            searchHint = "Buscar incidente…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PLOT_TURNING,
            stage = GuideStage.PLOT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Punto de giro",
            hint = "Qué reordena el camino a mitad de relato",
            bankId = GuideIds.BANK_TURNING,
            customAllowed = true,
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.PLOT_CRISIS,
            stage = GuideStage.PLOT,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Crisis",
            hint = "El borde anterior al clímax, si te sirve pensarlo ya",
            bankId = GuideIds.BANK_CRISIS,
            customAllowed = true,
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CLIMAX_MOMENT,
            stage = GuideStage.CLIMAX,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Enfrentamiento o momento decisivo",
            hint = "Describe el instante",
            helper = "El tipo de clímax es una pista de escenario, no una receta.",
            bankId = GuideIds.BANK_CLIMAX,
            customAllowed = true,
            searchHint = "Buscar clímax…",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CLIMAX_STAKES,
            stage = GuideStage.CLIMAX,
            type = GuideFieldType.FREE_TEXT,
            label = "Qué está en juego",
            hint = "En este momento concreto",
            minLines = 2,
            referenceFieldId = GuideIds.CONFLICT_STAKES
        ),
        GuideFieldDef(
            id = GuideIds.CLIMAX_DECISION,
            stage = GuideStage.CLIMAX,
            type = GuideFieldType.FREE_TEXT,
            label = "Decisión del protagonista",
            hint = "Qué elige cuando ya no puede esperar",
            helper = "Qué debe decidir, no solo qué golpea.",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CLIMAX_PROVES,
            stage = GuideStage.CLIMAX,
            type = GuideFieldType.FREE_TEXT,
            label = "Qué demuestra del protagonista",
            hint = "Qué queda claro sobre quién es, en ese instante",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.CLIMAX_OUTCOME,
            stage = GuideStage.CLIMAX,
            type = GuideFieldType.FREE_TEXT,
            label = "Resultado o consecuencia",
            hint = "Qué cambia justo después",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_TYPE,
            stage = GuideStage.ENDING,
            type = GuideFieldType.SINGLE_SELECT,
            label = "Tipo de final",
            helper = "El tono del cierre. Puedes cambiarlo cuando conozcas mejor a quien lo vive.",
            bankId = GuideIds.BANK_ENDING,
            customAllowed = true,
            searchHint = "Buscar tipo de final…"
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_STATE,
            stage = GuideStage.ENDING,
            type = GuideFieldType.SELECT_PLUS_TEXT,
            label = "Cómo queda el protagonista",
            hint = "En qué estado interno o vital termina",
            bankId = GuideIds.BANK_ENDING_STATE,
            customAllowed = true,
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_CONFLICT,
            stage = GuideStage.ENDING,
            type = GuideFieldType.FREE_TEXT,
            label = "Resultado del conflicto",
            hint = "Cómo queda el choque principal",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_ARC,
            stage = GuideStage.ENDING,
            type = GuideFieldType.FREE_TEXT,
            label = "Evolución",
            hint = "En qué punto queda el protagonista",
            minLines = 2,
            referenceFieldId = GuideIds.PROTAGONIST_ARC
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_CONSEQUENCES,
            stage = GuideStage.ENDING,
            type = GuideFieldType.FREE_TEXT,
            label = "Consecuencias",
            hint = "Qué queda cambiado en las personas o el lugar",
            minLines = 2
        ),
        GuideFieldDef(
            id = GuideIds.ENDING_OPEN,
            stage = GuideStage.ENDING,
            type = GuideFieldType.FREE_TEXT,
            label = "Elementos abiertos",
            hint = "Qué dejas sin cerrar, si algo",
            minLines = 2
        )
    )

    val requiredBankIds: Set<String> = setOf(
        GuideIds.BANK_STORY_TYPE,
        GuideIds.BANK_NUCLEUS,
        GuideIds.BANK_THEME,
        GuideIds.BANK_ARCHETYPE,
        GuideIds.BANK_GOAL,
        GuideIds.BANK_MOTIVATION,
        GuideIds.BANK_WEAKNESS,
        GuideIds.BANK_INNER,
        GuideIds.BANK_ARC,
        GuideIds.BANK_WORLD,
        GuideIds.BANK_SCALE,
        GuideIds.BANK_ELEMENTS,
        GuideIds.BANK_CONFLICT,
        GuideIds.BANK_BLOCK,
        GuideIds.BANK_STAKES,
        GuideIds.BANK_ANTAGONIST,
        GuideIds.BANK_NEEDED,
        GuideIds.BANK_TRIGGER,
        GuideIds.BANK_INCIDENT,
        GuideIds.BANK_TURNING,
        GuideIds.BANK_CRISIS,
        GuideIds.BANK_CLIMAX,
        GuideIds.BANK_ENDING,
        GuideIds.BANK_ENDING_STATE
    )

    val minOptionsByBank: Map<String, Int> = mapOf(
        GuideIds.BANK_STORY_TYPE to 20,
        GuideIds.BANK_NUCLEUS to 12,
        GuideIds.BANK_THEME to 20,
        GuideIds.BANK_ARCHETYPE to 20,
        GuideIds.BANK_GOAL to 14,
        GuideIds.BANK_MOTIVATION to 10,
        GuideIds.BANK_WEAKNESS to 12,
        GuideIds.BANK_INNER to 10,
        GuideIds.BANK_ARC to 10,
        GuideIds.BANK_WORLD to 12,
        GuideIds.BANK_SCALE to 6,
        GuideIds.BANK_ELEMENTS to 16,
        GuideIds.BANK_CONFLICT to 12,
        GuideIds.BANK_BLOCK to 10,
        GuideIds.BANK_STAKES to 8,
        GuideIds.BANK_ANTAGONIST to 10,
        GuideIds.BANK_NEEDED to 12,
        GuideIds.BANK_TRIGGER to 10,
        GuideIds.BANK_INCIDENT to 8,
        GuideIds.BANK_TURNING to 8,
        GuideIds.BANK_CRISIS to 6,
        GuideIds.BANK_CLIMAX to 12,
        GuideIds.BANK_ENDING to 10,
        GuideIds.BANK_ENDING_STATE to 8
    )

    fun fieldsFor(stage: GuideStage): List<GuideFieldDef> =
        fields.filter { it.stage == stage }

    fun field(id: String): GuideFieldDef? =
        fields.find { it.id == id }

    fun bank(bankId: String): List<GuideChoice> =
        NarrativeBank.bank(bankId)

    fun choice(bankId: String, choiceId: String): GuideChoice? =
        NarrativeBank.choice(bankId, choiceId)

    fun allBanks(): Map<String, List<GuideChoice>> = NarrativeBank.all()

    fun categoriesOf(bankId: String): List<String> =
        NarrativeBank.categoriesOf(bankId)

    fun grouped(choices: List<GuideChoice>): List<Pair<String, List<GuideChoice>>> =
        NarrativeBank.grouped(choices)

    fun matches(choice: GuideChoice, query: String): Boolean =
        NarrativeBank.matches(choice, query)

    fun search(bankId: String, query: String): List<GuideChoice> =
        NarrativeBank.search(bankId, query)

    fun customChoice(title: String, description: String = ""): GuideChoice =
        GuideChoice(
            id = GuideIds.CUSTOM,
            icon = "✏️",
            title = title.ifBlank { "Mi propia opción" },
            description = description,
            custom = true,
            tags = listOf("custom")
        )
}
