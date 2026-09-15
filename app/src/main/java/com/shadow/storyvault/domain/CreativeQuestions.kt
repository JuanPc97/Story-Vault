package com.shadow.storyvault.domain

import kotlin.random.Random

enum class QuestionCategory(
    val id: String,
    val emoji: String,
    val label: String,
    val ideaCategory: IdeaCategory
) {
    CHARACTERS("characters", "👤", "Personajes", IdeaCategory.CHARACTER),
    CONFLICT("conflict", "⚔️", "Conflicto", IdeaCategory.CONFLICT),
    RELATIONS("relations", "❤️", "Relaciones", IdeaCategory.RELATION),
    WORLD("world", "🌎", "Mundo", IdeaCategory.WORLD),
    PLOT("plot", "📖", "Trama", IdeaCategory.PLOT),
    SCENES("scenes", "🎬", "Escenas", IdeaCategory.SCENE),
    THEMES("themes", "🧠", "Temas", IdeaCategory.THEME),
    ANTAGONISTS("antagonists", "👿", "Antagonistas", IdeaCategory.CHARACTER),
    TWISTS("twists", "🔀", "Giros", IdeaCategory.TWIST),
    ENDING("ending", "🏁", "Final", IdeaCategory.PLOT);

    companion object {
        fun fromId(id: String): QuestionCategory =
            entries.find { it.id == id } ?: CHARACTERS
    }
}

data class CreativeQuestion(
    val id: String,
    val category: QuestionCategory,
    val text: String
)

data class QuestionBrowseState(
    val category: QuestionCategory? = null,
    val current: CreativeQuestion? = null,
    val previousIds: List<String> = emptyList(),
    val answers: Map<String, String> = emptyMap()
) {
    val canGoPrevious: Boolean get() = previousIds.isNotEmpty()
    val answer: String get() = current?.let { answers[it.id] }.orEmpty()
}

object CreativeQuestions {
    val all: List<CreativeQuestion> = buildBank()

    fun forCategory(category: QuestionCategory): List<CreativeQuestion> =
        all.filter { it.category == category }

    fun byId(id: String): CreativeQuestion? =
        all.find { it.id == id }

    fun start(category: QuestionCategory, random: Random = Random.Default): QuestionBrowseState {
        val question = pick(forCategory(category), excludeIds = emptySet(), random) ?: return QuestionBrowseState()
        return QuestionBrowseState(category = category, current = question)
    }

    fun another(state: QuestionBrowseState, random: Random = Random.Default): QuestionBrowseState {
        val category = state.category ?: state.current?.category ?: return state
        val current = state.current ?: return start(category, random)
        val next = pick(forCategory(category), excludeIds = setOf(current.id), random) ?: current
        return advance(state, next, category)
    }

    fun randomAny(state: QuestionBrowseState, random: Random = Random.Default): QuestionBrowseState {
        val current = state.current
        val next = pick(all, excludeIds = setOfNotNull(current?.id), random) ?: return state
        return advance(state, next, next.category)
    }

    fun previous(state: QuestionBrowseState): QuestionBrowseState {
        val lastId = state.previousIds.lastOrNull() ?: return state
        val previous = byId(lastId) ?: return state.copy(previousIds = state.previousIds.dropLast(1))
        return state.copy(
            category = previous.category,
            current = previous,
            previousIds = state.previousIds.dropLast(1)
        )
    }

    fun setAnswer(state: QuestionBrowseState, text: String): QuestionBrowseState {
        val id = state.current?.id ?: return state
        return state.copy(answers = state.answers + (id to text))
    }

    fun toSeed(question: CreativeQuestion, answer: String): IdeaSeed =
        IdeaSeed(
            title = question.text,
            description = answer.trim(),
            category = question.category.ideaCategory
        )

    fun suggestedCategory(question: CreativeQuestion): IdeaCategory =
        question.category.ideaCategory

    private fun advance(
        state: QuestionBrowseState,
        next: CreativeQuestion,
        category: QuestionCategory
    ): QuestionBrowseState {
        val current = state.current
        if (current == null || current.id == next.id) {
            return state.copy(category = category, current = next)
        }
        return state.copy(
            category = category,
            current = next,
            previousIds = state.previousIds + current.id
        )
    }

    private fun pick(
        pool: List<CreativeQuestion>,
        excludeIds: Set<String>,
        random: Random
    ): CreativeQuestion? {
        if (pool.isEmpty()) return null
        val available = pool.filter { it.id !in excludeIds }
        val source = available.ifEmpty { pool }
        return source[random.nextInt(source.size)]
    }

    private fun buildBank(): List<CreativeQuestion> = buildList {
        addAll(
            qs(
                QuestionCategory.CHARACTERS,
                "¿Qué característica de este personaje suele hacer que los demás lo malinterpreten?",
                "¿Qué mentira se cuenta a sí mismo para poder seguir adelante?",
                "¿Qué objeto no soltaría ni aunque le fuera la vida?",
                "¿Qué cumplido le resulta más incómodo y por qué?",
                "¿En qué momento cotidiano se le ve realmente vulnerable?",
                "¿Qué haría si nadie pudiera juzgarlo jamás?",
                "¿Qué recuerdo menor lo cambia de humor en un instante?",
                "¿Qué parte de su pasado niega incluso cuando está solo?",
                "¿A quién imita sin darse cuenta?",
                "¿Qué regla personal rompería por la persona equivocada?",
                "¿Qué talento esconde porque le parece peligroso o vergonzoso?",
                "¿Cómo se comporta cuando no consigue lo que quiere a la primera?",
                "¿Qué detalle de su cuerpo o voz delata lo que siente?",
                "¿Qué versión de sí mismo finge ser en público?",
                "¿Qué le da envidia de alguien a quien dice no envidiar?",
                "¿Qué promesa antigua todavía condiciona sus decisiones?"
            )
        )
        addAll(
            qs(
                QuestionCategory.CONFLICT,
                "¿Qué perdería cada lado si cediera ahora mismo?",
                "¿Quién cree que tiene razón y con qué prueba frágil lo sostiene?",
                "¿Qué malentendido podría terminar la pelea… y por qué nadie lo aclara?",
                "¿En qué momento este conflicto dejó de ser por el motivo original?",
                "¿Qué aliado inesperado empeoraría las cosas al intentar ayudar?",
                "¿Qué precio tendría una tregua de una sola noche?",
                "¿Qué secreto, si saliera, obligaría a ambos bandos a cambiar de enemigo?",
                "¿Dónde ocurre el choque para que duela más?",
                "¿Qué regla del mundo impide una solución fácil?",
                "¿Quién se beneficia de que el conflicto no se resuelva?",
                "¿Qué pequeño gesto cotidiano reabre la herida?",
                "¿Cuál es la línea que nadie ha cruzado todavía?",
                "¿Qué pasaría si el más débil ganara de verdad?",
                "¿Qué tienen en común los enemigos y se niegan a ver?",
                "¿Qué recurso escaso convierte una discusión en guerra?",
                "¿Quién tendría que pedir perdón primero… y por qué no puede?"
            )
        )
        addAll(
            qs(
                QuestionCategory.RELATIONS,
                "¿Qué se deben el uno al otro que ninguno nombra en voz alta?",
                "¿En qué momento dejaron de ser lo que decían ser?",
                "¿Qué secreto comparte esta relación y a quién perjudicaría?",
                "¿Qué costumbre pequeña mantiene unida a esta pareja de almas?",
                "¿Quién tiene más poder aquí y cómo lo disimula?",
                "¿Qué harían juntos si no existiera el resto del mundo?",
                "¿Qué frase dicha una vez todavía determina el tono de cada encuentro?",
                "¿Cómo se traicionarían si creyeran que es por el bien del otro?",
                "¿Qué celos no son románticos y aun así lo envenenan todo?",
                "¿Qué recuerdan distinto del mismo día?",
                "¿Quién necesita más al otro y quién finge que no?",
                "¿Qué regla no escrita rige esta amistad o rivalidad?",
                "¿En qué lugar se comportan de forma que nadie más reconoce?",
                "¿Qué sacrificio ya hicieron y todavía no han perdonado?",
                "¿Qué pasaría si uno de los dos dijera la verdad completa?",
                "¿Qué terceras personas usan esta relación para sus propios fines?"
            )
        )
        addAll(
            qs(
                QuestionCategory.WORLD,
                "¿Qué costumbre cotidiana revelaría que este mundo no es el nuestro?",
                "¿Qué está prohibido de forma tan natural que nadie discute el porqué?",
                "¿Quién paga el precio invisible de que este lugar funcione?",
                "¿Qué recurso marca la diferencia entre vivir y solo sobrevivir?",
                "¿Qué rumor sobre el origen del mundo se enseña a los niños?",
                "¿Qué frontera no aparece en ningún mapa y todos respetan?",
                "¿Cómo se celebra aquí una victoria… y qué se esconde detrás de la fiesta?",
                "¿Qué tecnología o magia ordinaria asustaría a un visitante?",
                "¿Qué lugar público es en realidad un campo de poder?",
                "¿Qué mentira oficial mantiene la paz?",
                "¿Cómo cambia el clima, la luz o el tiempo el carácter de la gente?",
                "¿Qué oficio despreciado es imprescindible?",
                "¿Qué objeto cotidiano tiene aquí un significado sagrado o peligroso?",
                "¿Qué pasaría si alguien de fuera rompiera una norma menor?",
                "¿Qué ruina o barrio evitan incluso los valientes?",
                "¿Qué historia del pasado reciente todavía divide a las familias?"
            )
        )
        addAll(
            qs(
                QuestionCategory.PLOT,
                "¿Qué quiere el protagonista que, si lo consigue, lo empeore todo?",
                "¿Cuál es el primer error que pone en marcha la historia?",
                "¿Quién cambia de bando demasiado tarde?",
                "¿Qué plazo real (no metafórico) aprieta cada decisión?",
                "¿Qué información llega al lector antes que al héroe… o al revés?",
                "¿Qué victoria intermedia resulta ser una trampa?",
                "¿Qué personaje secundario podría cargar con el peso de la trama?",
                "¿Qué promesa del principio todavía no se ha cobrado?",
                "¿Dónde se cruza el objetivo personal con el problema del mundo?",
                "¿Qué tendría que perder el protagonista para no poder volver atrás?",
                "¿Qué plan B es peor que el fracaso?",
                "¿Quién cree que está escribiendo la historia y se equivoca?",
                "¿Qué coincidencia evitas… y qué causa concreta usas en su lugar?",
                "¿Qué escena haría que el público temiera el final feliz?",
                "¿Qué hilo menor plantado al principio merece un eco más adelante?",
                "¿Qué coste tiene avanzar que nadie quiere calcular todavía?"
            )
        )
        addAll(
            qs(
                QuestionCategory.SCENES,
                "¿Qué detalle sensorial haría memorable este lugar en diez segundos?",
                "¿Quién entra tarde y cambia el tono de la habitación?",
                "¿Qué objeto sobre la mesa no debería estar ahí?",
                "¿Qué se oye detrás de la pared o más allá de la esquina?",
                "¿Qué quiere cada persona presente… y qué finge querer?",
                "¿En qué momento la conversación deja de ser segura?",
                "¿Qué gesto pequeño sustituye a una confesión?",
                "¿Cómo termina la escena si nadie dice lo que piensa?",
                "¿Qué cambia en el espacio cuando se apaga la luz o llega la lluvia?",
                "¿Quién observa sin participar y por qué no interviene?",
                "¿Qué olor, sabor o temperatura delata que algo va mal?",
                "¿Qué salida existe y quién la bloquea, a propósito o no?",
                "¿Qué frase dicha al pasar será recordada más tarde?",
                "¿Qué pasaría si esta escena durara tres minutos más de lo cómodo?",
                "¿Qué rastro queda cuando todos se han ido?",
                "¿Cómo se vería esta misma escena desde el punto de vista del extraño?"
            )
        )
        addAll(
            qs(
                QuestionCategory.THEMES,
                "¿Qué pregunta no tiene respuesta limpia en esta historia?",
                "¿Qué valor se predica aquí y quién lo contradice con actos?",
                "¿A quién le conviene que la gente crea en esta idea?",
                "¿Qué versión del mismo tema defendería el antagonista?",
                "¿Dónde se ve el tema en un gesto mínimo, no en un discurso?",
                "¿Qué precio tiene ser leal en este relato?",
                "¿Qué libertad se ofrece… y qué se pide a cambio?",
                "¿Qué herida colectiva se disfraza de tradición?",
                "¿Qué sería una victoria moral y una derrota práctica?",
                "¿Qué mentira piadosa sostiene a una comunidad?",
                "¿Cómo se transmite el tema a un personaje que aún no lo entiende?",
                "¿Qué objeto o lugar encarna la idea sin nombrarla?",
                "¿Qué sucedería si el tema se llevara hasta una consecuencia extrema?",
                "¿Quién cambia de opinión sobre esta idea y qué lo obliga?",
                "¿Qué duda debería quedarle al lector al cerrar el libro?",
                "¿Qué dos temas se estorban entre sí en la misma escena?"
            )
        )
        addAll(
            qs(
                QuestionCategory.ANTAGONISTS,
                "¿Qué quiere el antagonista que, en otro relato, lo convertiría en héroe?",
                "¿A quién protege de verdad, aunque use métodos inaceptables?",
                "¿Qué herida antigua explica su forma de hacer daño?",
                "¿En qué es más competente que el protagonista… y lo sabe?",
                "¿Qué regla propia no rompería ni para ganar?",
                "¿Cómo se presenta ante los que lo admiran?",
                "¿Qué ofrecería al héroe si creyera que puede comprarlo?",
                "¿Quién lo teme por una razón distinta a la oficial?",
                "¿Qué detalle humano lo hace imposible de odiar del todo?",
                "¿Qué victoria anterior lo convenció de que su camino es el correcto?",
                "¿Cómo reacciona cuando alguien le demuestra que se equivoca?",
                "¿Qué perdería si depusiera las armas mañana?",
                "¿Quién lo conoce de antes de convertirse en amenaza?",
                "¿Qué método evita porque le parece indigno… hasta que no?",
                "¿Qué imagen de sí mismo no soporta que le rompan?",
                "¿Si ganara, qué mundo construiría y a quién dejaría fuera?"
            )
        )
        addAll(
            qs(
                QuestionCategory.TWISTS,
                "¿Qué creencia del lector es más fácil de invertir sin trampear?",
                "¿Qué pista ya visible cambiaría de sentido con una sola revelación?",
                "¿Quién no es quien dice ser… y quién lo sabe desde el principio?",
                "¿Qué alianza se rompe en el peor momento posible?",
                "¿Qué objeto o carta no significaba lo que todos pensaban?",
                "¿Qué muerte, huida o traición fue ensayada?",
                "¿Qué coincidencia aparente tiene un autor humano dentro de la historia?",
                "¿Qué secreto del protagonista, no del villano, reordena todo?",
                "¿Qué lugar «seguro» resulta ser el centro del problema?",
                "¿Qué victoria se consiguió con la información equivocada?",
                "¿Cómo se entera el personaje de la verdad: de golpe, a medias o demasiado tarde?",
                "¿Qué giro pequeño (no espectacular) bastaría para cambiar el rumbo?",
                "¿Qué testigo mentiría por una razón que el lector aún no conoce?",
                "¿Qué regla del mundo se revela ahora y obliga a reinterpretar el pasado?",
                "¿Qué personaje secundario estaba midiendo a todos desde el primer acto?",
                "¿Qué pasaría si la revelación llegara y nadie pudiera usarla?"
            )
        )
        addAll(
            qs(
                QuestionCategory.ENDING,
                "¿Qué se resuelve de verdad y qué se deja deliberadamente abierto?",
                "¿Quién no puede volver a casa… y qué significa «casa» ahora?",
                "¿Qué precio visible queda en el cuerpo, el lugar o la relación?",
                "¿Qué personaje menor merece la última mirada?",
                "¿El objetivo inicial sigue importando cuando se alcanza?",
                "¿Qué verdad se dice tarde, cuando ya no arregla nada?",
                "¿Qué objeto del principio reaparece cambiado?",
                "¿Quién gana el conflicto externo y quién pierde el interno?",
                "¿Qué costumbre del mundo sigue igual, para que duela más el cambio personal?",
                "¿Qué promesa se cumple de una forma que nadie deseaba?",
                "¿Cómo se despide este relato de su idea central sin discurso?",
                "¿Qué escena posterior (no escrita) teme el protagonista?",
                "¿Qué silencio final dice más que un monólogo?",
                "¿Si el villano desaparece, qué vacío queda en su lugar?",
                "¿Qué elige el protagonista cuando ya no hay reloj ni amenaza?",
                "¿Qué imagen debería quedarse el lector cuando cierre la última página?"
            )
        )
    }

    private fun qs(category: QuestionCategory, vararg texts: String): List<CreativeQuestion> =
        texts.mapIndexed { index, text ->
            CreativeQuestion(
                id = "${category.id}-${(index + 1).toString().padStart(2, '0')}",
                category = category,
                text = text
            )
        }
}
