package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.narrative.ChoiceLink
import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.FitKind
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.domain.narrative.NarrativeSignal

/**
 * Bancos narrativos offline. Inspiración, no respuestas obligatorias.
 */
object GuideBanks {

    fun all(): Map<String, List<GuideChoice>> = mapOf(
        GuideIds.BANK_STORY_TYPE to storyTypes,
        GuideIds.BANK_NUCLEUS to nuclei,
        GuideIds.BANK_THEME to themes,
        GuideIds.BANK_ARCHETYPE to archetypes,
        GuideIds.BANK_GOAL to goals,
        GuideIds.BANK_MOTIVATION to motivations,
        GuideIds.BANK_WEAKNESS to weaknesses,
        GuideIds.BANK_INNER to innerConflicts,
        GuideIds.BANK_ARC to arcs,
        GuideIds.BANK_WORLD to worldTypes,
        GuideIds.BANK_SCALE to worldScales,
        GuideIds.BANK_ELEMENTS to worldElements,
        GuideIds.BANK_CONFLICT to conflicts,
        GuideIds.BANK_BLOCK to obstacles,
        GuideIds.BANK_STAKES to stakes,
        GuideIds.BANK_ANTAGONIST to antagonistModels,
        GuideIds.BANK_NEEDED to charactersNeeded,
        GuideIds.BANK_TRIGGER to plotTriggers,
        GuideIds.BANK_INCIDENT to incitingIncidents,
        GuideIds.BANK_TURNING to turningPoints,
        GuideIds.BANK_CRISIS to crises,
        GuideIds.BANK_CLIMAX to climaxMoments,
        GuideIds.BANK_ENDING to endingTypes,
        GuideIds.BANK_ENDING_STATE to endingStates,
        GuideIds.BANK_FUNCTION to narrativeFunctions,
        GuideIds.BANK_PERSONALITY to personalityTraits
    )

    val storyTypes = listOf(
        c("adventure", "⚔️", "Aventura", "Un viaje, una búsqueda o un reto que pone a prueba a quien lo vive.", "Tono y ritmo", listOf("viaje", "reto"), relatedBanks = listOf(GuideIds.BANK_TRIGGER), signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.GROWTH)),
        c("action", "💥", "Acción", "El cuerpo y el instante mandan: persecuciones, choques, decisiones rápidas.", "Tono y ritmo", listOf("ritmo")),
        c("thriller", "😰", "Thriller", "La presión no afloja. Cada paso acerca una amenaza que ya está en marcha.", "Tono y ritmo", listOf("tensión"), signals = listOf(NarrativeSignal.FEAR)),
        c(
            "mystery", "🔍", "Misterio", "Algo oculto que hay que descubrir o entender.", "Tono y ritmo",
            listOf("secreto"), relatedIds = listOf("truth"),
            signals = listOf(NarrativeSignal.INVESTIGATION, NarrativeSignal.SECRET, NarrativeSignal.DISCOVERY, NarrativeSignal.TRUTH),
            links = listOf(
                to(GuideIds.BANK_NUCLEUS, "hiddenTruth"),
                to(GuideIds.BANK_GOAL, "truth"),
                to(GuideIds.BANK_CLIMAX, "mysteryCli"),
                to(GuideIds.BANK_CLIMAX, "reveal", FitKind.INTERESTING),
                to(GuideIds.BANK_INCIDENT, "secretOpens")
            )
        ),
        c("horror", "😱", "Terror", "Miedo, amenaza o lo que no se puede controlar.", "Tono y ritmo", listOf("miedo"), signals = listOf(NarrativeSignal.FEAR)),
        c("comedy", "😄", "Comedia", "Situaciones que se resuelven con humor, malentendido o absurdo.", "Tono y ritmo", listOf("humor")),
        c("tragedy", "🕯️", "Tragedia", "El coste es irreversible. Lo que se pierde no se disimula.", "Tono y ritmo", listOf("pérdida"), signals = listOf(NarrativeSignal.LOSS)),
        c("drama", "💔", "Drama", "Relaciones y decisiones con peso emocional.", "Emoción y vínculo", listOf("relaciones")),
        c("romance", "💗", "Romance", "El deseo de estar con alguien —o de no estarlo— mueve la historia.", "Emoción y vínculo", listOf("amor"), signals = listOf(NarrativeSignal.LOVE)),
        c("comingOfAge", "🌱", "Coming of age", "Dejar una versión de uno mismo para entrar en otra, a menudo a destiempo.", "Emoción y vínculo", listOf("crecimiento"), relatedIds = listOf("identity"), signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.IDENTITY)),
        c("fantasy", "🌙", "Fantasía", "Un mundo con reglas distintas a las cotidianas.", "Mundo e imaginación", listOf("magia"), relatedIds = listOf("fantastic"), signals = listOf(NarrativeSignal.WONDER)),
        c("scifi", "🚀", "Ciencia ficción", "Tecnología, futuro u otras realidades posibles.", "Mundo e imaginación", listOf("futuro"), relatedIds = listOf("future"), signals = listOf(NarrativeSignal.WONDER, NarrativeSignal.DISCOVERY)),
        c("dystopia", "🏙️", "Distopía", "Una sociedad que promete orden y cobra un precio alto.", "Mundo e imaginación", listOf("sistema"), relatedIds = listOf("system"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.CORRUPTION)),
        c("historical", "📜", "Histórico", "Un pasado concreto, con sus costumbres, límites y silencios.", "Mundo e imaginación", listOf("pasado"), relatedIds = listOf("historical")),
        c("western", "🤠", "Western", "Territorio abierto, ley frágil y gente que se define por lo que hace.", "Mundo e imaginación", listOf("frontera"), signals = listOf(NarrativeSignal.FREEDOM)),
        c(
            "crime", "🕶️", "Crimen", "Alguien cruza una línea. El relato sigue el acto, la huida o la investigación.",
            "Orden y poder", listOf("ley"),
            signals = listOf(NarrativeSignal.INVESTIGATION, NarrativeSignal.JUSTICE)
        ),
        c(
            "police", "🚓", "Policíaco", "Quien investiga tiene un método, un límite y algo que no quiere ver.",
            "Orden y poder", listOf("investigación"),
            signals = listOf(NarrativeSignal.INVESTIGATION, NarrativeSignal.JUSTICE)
        ),
        c("political", "🏛️", "Política", "El poder se negocia, se hereda o se arrebata. Las ideas tienen cuerpo.", "Orden y poder", listOf("poder"), signals = listOf(NarrativeSignal.POWER)),
        c("war", "🪖", "Bélico", "La guerra no es solo el frente: es qué se vuelve normal y qué ya no se puede volver a ser.", "Orden y poder", listOf("guerra"), signals = listOf(NarrativeSignal.SURVIVAL, NarrativeSignal.LOSS)),
        c("survival", "🏕️", "Supervivencia", "Aguantar es el objetivo. El entorno o el grupo no perdonan el error.", "Prueba y marco", listOf("aguantar"), relatedIds = listOf("survive"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("competition", "🏆", "Competición", "Solo uno puede ganar, o eso cree todo el mundo.", "Prueba y marco", listOf("rivalidad"), signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.AMBITION)),
        c("sports", "⚽", "Deportivo", "El cuerpo, el equipo y la mirada ajena se juegan en un terreno con reglas claras.", "Prueba y marco", listOf("equipo"), signals = listOf(NarrativeSignal.RIVALRY)),
        c("school", "🎒", "Escolar", "Un recinto con jerarquías propias, donde lo íntimo y lo público se pisan.", "Prueba y marco", listOf("escuela"), relatedIds = listOf("schoolWorld")),
        c("travel", "🧳", "Viaje", "El desplazamiento cambia a quien se mueve, no solo el paisaje.", "Prueba y marco", listOf("camino"), signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.GROWTH)),
        c("philosophical", "🧠", "Filosófico", "La historia pregunta algo que no se resuelve solo con un golpe o un beso.", "Prueba y marco", listOf("idea"))
    )

    val nuclei = listOf(
        c(
            "hiddenTruth", "🔎", "Descubrir una verdad oculta",
            "Hay algo que no se dice. La historia avanza cuando esa verdad se acerca.",
            "Búsqueda", listOf("verdad"), relatedIds = listOf("truth", "mystery"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.SECRET, NarrativeSignal.DISCOVERY),
            links = listOf(
                to(GuideIds.BANK_INCIDENT, "secretOpens"),
                to(GuideIds.BANK_TURNING, "revelation"),
                to(GuideIds.BANK_CLIMAX, "reveal")
            )
        ),
        c("findPlace", "🧭", "Encontrar el propio lugar", "No encaja, o ya no. Quiere un sitio donde no tenga que fingir tanto.", "Búsqueda", listOf("pertenencia"), relatedIds = listOf("belong", "identity"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.IDENTITY)),
        c("whoAmI", "🪞", "Descubrir quién eres", "La pregunta no es qué hacer, sino quién es —o quién ha sido todo este tiempo.", "Búsqueda", listOf("identidad"), relatedIds = listOf("identity"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("findSomeone", "👤", "Encontrar a alguien", "Una persona falta, se esconde o no quiere ser hallada.", "Búsqueda", listOf("encuentro")),
        c("recoverLost", "📦", "Recuperar algo perdido", "Un objeto, un derecho, una memoria o una vida que ya no está donde debería.", "Búsqueda", listOf("pérdida"), signals = listOf(NarrativeSignal.LOSS)),
        c("overcomeLoss", "🕊️", "Superar una pérdida", "Algo o alguien se fue. El relato no es solo el duelo: es qué se hace con el hueco.", "Herida", listOf("duelo"), relatedIds = listOf("loss"), signals = listOf(NarrativeSignal.LOSS)),
        c("facePast", "⏳", "Enfrentarse al pasado", "Lo que quedó atrás no se quedó quieto. Hay que mirarlo o se come el presente.", "Herida", listOf("pasado")),
        c("revenge", "🗡️", "Vengarse", "Alguien quiere saldar una cuenta. El precio suele ser quién se vuelve en el camino.", "Herida", listOf("venganza"), relatedIds = listOf("vengeance"), signals = listOf(NarrativeSignal.REVENGE)),
        c("protectSomeone", "🛡️", "Proteger a alguien", "Hay una persona —o un grupo— que no puede valerse sola, o eso cree el protagonista.", "Impulso", listOf("cuidado"), relatedIds = listOf("protect"), signals = listOf(NarrativeSignal.RESPONSIBILITY, NarrativeSignal.SACRIFICE)),
        c("reachDream", "🌟", "Alcanzar un sueño", "Quiere algo concreto y visible. El coste aparece cuando el sueño pide más de lo previsto.", "Impulso", listOf("ambición"), signals = listOf(NarrativeSignal.AMBITION)),
        c("proveWorth", "🏅", "Demostrar el propio valor", "Necesita que alguien —o él mismo— deje de dudar de lo que vale.", "Impulso", listOf("orgullo"), relatedIds = listOf("prove"), signals = listOf(NarrativeSignal.AMBITION)),
        c("escape", "🚪", "Escapar", "Salir de un lugar, un vínculo, un destino o una mentira que ya no sostiene.", "Impulso", listOf("huida"), relatedIds = listOf("escape"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("surviveNucleus", "🔥", "Sobrevivir", "Seguir vivo, o seguir siendo uno mismo, cuando el entorno no lo pone fácil.", "Impulso", listOf("supervivencia"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("changeSociety", "⚖️", "Cambiar una sociedad", "Las reglas del sitio duelen. Quiere moverlas, aunque no sepa por qué empezar.", "Ruptura", listOf("justicia"), relatedIds = listOf("system"), signals = listOf(NarrativeSignal.JUSTICE, NarrativeSignal.POWER)),
        c("breakRule", "🚫", "Romper una regla", "Hay una norma —escrita o no— que ya no puede respetar.", "Ruptura", listOf("transgresión"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("stopDisaster", "🚨", "Impedir una catástrofe", "Si nadie actúa, algo irreversible ocurre. El reloj ya corre.", "Ruptura", listOf("urgencia"), signals = listOf(NarrativeSignal.RESPONSIBILITY))
    )

    val themes = listOf(
        c("identity", "🪞", "Identidad", "Quién soy cuando nadie me dice cómo debo ser —o cuando todos lo hacen.", "Uno mismo", listOf("yo"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("belonging", "🏠", "Pertenencia", "El deseo de ser parte de algo y el precio de no serlo.", "Uno mismo", listOf("grupo"), signals = listOf(NarrativeSignal.BELONGING)),
        c("growth", "🌿", "Crecimiento", "Dejar una piel. No siempre duele menos por ser necesario.", "Uno mismo", listOf("cambio"), signals = listOf(NarrativeSignal.GROWTH)),
        c("loneliness", "🌑", "Soledad", "Estar sin otros, o estar con otros y seguir solo.", "Uno mismo", listOf("aislamiento"), signals = listOf(NarrativeSignal.BELONGING)),
        c("memory", "🧵", "Memoria", "Lo que se recuerda, lo que se inventa y lo que se niega para seguir adelante.", "Uno mismo", listOf("pasado")),
        c("friendship", "🤝", "Amistad", "Elegir a alguien que no es familia y ver qué resiste esa elección.", "Vínculos", listOf("lealtad"), signals = listOf(NarrativeSignal.FRIENDSHIP)),
        c("family", "👨‍👩‍👧", "Familia", "Los lazos que no se eligen del todo y las deudas que dejan.", "Vínculos", listOf("hogar"), signals = listOf(NarrativeSignal.FAMILY)),
        c("trust", "🤲", "Confianza", "Creer en alguien —o en uno mismo— cuando ya hubo motivos para no hacerlo.", "Vínculos", listOf("fe")),
        c("betrayal", "🗡️", "Traición", "Alguien cruza una línea que el otro creía sagrada.", "Vínculos", listOf("ruptura")),
        c("loveTheme", "💗", "Amor", "El deseo de estar cerca, y lo que se tuerce cuando ese deseo no es simple.", "Vínculos", listOf("deseo"), signals = listOf(NarrativeSignal.LOVE)),
        c("freedom", "🕊️", "Libertad", "Poder irse, poder elegir, poder no deberle la vida a nadie.", "Poder y orden", listOf("autonomía"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("power", "👑", "Poder", "Quién manda, quién obedece y qué se vuelve invisible cuando eso se normaliza.", "Poder y orden", listOf("mando"), signals = listOf(NarrativeSignal.POWER)),
        c("corruption", "🪙", "Corrupción", "Un sistema —o una persona— que ya no distingue el bien del beneficio.", "Poder y orden", listOf("podrido"), signals = listOf(NarrativeSignal.CORRUPTION)),
        c("justice", "⚖️", "Justicia", "Qué se considera justo, quién lo decide y a quién no le alcanza.", "Poder y orden", listOf("ley"), signals = listOf(NarrativeSignal.JUSTICE)),
        c("inequality", "📉", "Desigualdad", "No todos parten del mismo sitio. La historia puede mostrar el desnivel sin dar un sermón.", "Poder y orden", listOf("clase"), signals = listOf(NarrativeSignal.JUSTICE)),
        c("responsibility", "🎒", "Responsabilidad", "Cargar con lo que uno hizo, o con lo que le tocó sin pedirlo.", "Poder y orden", listOf("deber"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("sacrifice", "🕯️", "Sacrificio", "Soltar algo valioso para que otra cosa —o alguien— se salve.", "Coste", listOf("entrega"), signals = listOf(NarrativeSignal.SACRIFICE)),
        c("ambition", "🏔️", "Ambición", "Querer más. La pregunta es qué se pisa por el camino.", "Coste", listOf("ascenso"), signals = listOf(NarrativeSignal.AMBITION)),
        c("revengeTheme", "⚡", "Venganza", "Saldar una herida haciendo otra. Casi nunca cierra lo que promete.", "Coste", listOf("cuenta"), signals = listOf(NarrativeSignal.REVENGE)),
        c("loss", "🍂", "Pérdida", "Lo que se va y lo que queda ocupando su sitio.", "Coste", listOf("ausencia"), signals = listOf(NarrativeSignal.LOSS)),
        c("fearTheme", "😨", "Miedo", "Lo que paraliza, lo que avisa y lo que se disfraza de prudencia.", "Coste", listOf("amenaza"), signals = listOf(NarrativeSignal.FEAR)),
        c("hope", "🌅", "Esperanza", "Seguir actuando como si aún mereciera la pena. No es ingenuidad automática.", "Destino y verdad", listOf("porvenir")),
        c("fate", "🔮", "Destino", "¿Había un camino escrito, o solo lo parece cuando se mira atrás?", "Destino y verdad", listOf("sino")),
        c("freeWill", "🛤️", "Libre albedrío", "Elegir de verdad, o descubrir que las opciones ya venían recortadas.", "Destino y verdad", listOf("elección"), signals = listOf(NarrativeSignal.FREEDOM)),
        c(
            "truthTheme", "💡", "Verdad", "Saber duele. Callar también. El tema es qué se hace con lo que se sabe.",
            "Destino y verdad", listOf("saber"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.DISCOVERY)
        ),
        c("legacy", "🌳", "Legado", "Lo que se hereda y lo que se deja. A veces sin querer.", "Destino y verdad", listOf("herencia"))
    )

    val archetypes = listOf(
        c("chosen", "✨", "El elegido", "El mundo le señala. El conflicto suele ser no haberlo pedido, o no estar a la altura.", "Arquetipos clásicos", listOf("destino"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("outcast", "👤", "El marginado", "Vive al margen y busca un lugar o un reconocimiento.", "Arquetipos clásicos", listOf("exclusión"), relatedIds = listOf("belong"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.IDENTITY)),
        c("ordinary", "🪞", "El común", "Alguien ordinario ante algo que no pedía.", "Arquetipos clásicos", listOf("cotidiano")),
        c("accidental", "🎲", "El héroe accidental", "Cayó en el centro de la historia. El conflicto es que no se siente el protagonista.", "Arquetipos clásicos", listOf("azar")),
        c("heir", "👑", "El heredero", "Recibe un nombre, un cargo o una deuda. El conflicto es qué hace con lo que no eligió.", "Arquetipos clásicos", listOf("linaje"), signals = listOf(NarrativeSignal.FAMILY, NarrativeSignal.RESPONSIBILITY)),
        c("adventurer", "🗺️", "El aventurero", "Sale a buscar movimiento. El conflicto aparece cuando el viaje pide raíces o lealtad.", "Arquetipos clásicos", listOf("viaje"), signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.FREEDOM)),
        c("rebel", "🔥", "El rebelde", "Se enfrenta a las reglas o al orden establecido.", "Arquetipos de conflicto", listOf("ruptura"), signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.POWER)),
        c("survivor", "🪨", "El superviviente", "Ya pasó por algo que lo marcó. El conflicto es que sobrevivir no es lo mismo que vivir.", "Arquetipos de conflicto", listOf("cicatriz"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("notHero", "🚫", "No quiere ser héroe", "Puede actuar, pero se resiste al papel. El conflicto es entre huir y asumir.", "Arquetipos de conflicto", listOf("rechazo")),
        c("fleePast", "🚪", "Huye de su pasado", "Construyó una vida encima de algo que no quiere que salga. El conflicto lo persigue.", "Arquetipos de conflicto", listOf("secreto"), signals = listOf(NarrativeSignal.SECRET)),
        c("lostSomething", "📭", "Perdió algo", "Parte de un hueco. El conflicto es si recupera, reemplaza o acepta que no vuelve.", "Arquetipos de conflicto", listOf("ausencia"), signals = listOf(NarrativeSignal.LOSS)),
        c("proveWorthArc", "🏅", "Quiere demostrar su valor", "Actúa para que lo vean. El conflicto es que la prueba nunca le basta.", "Arquetipos de conflicto", listOf("orgullo"), signals = listOf(NarrativeSignal.AMBITION)),
        c("findPlaceArc", "🧭", "Busca su lugar", "No termina de encajar. El conflicto es entre adaptarse y no traicionarse.", "Arquetipos de conflicto", listOf("pertenencia"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.IDENTITY)),
        c("uncomprehending", "❔", "Empieza sin comprender el mundo", "Entra en un sistema que otros dan por sabido. El conflicto es el desconcierto —y lo que descubre.", "Arquetipos de conflicto", listOf("aprendizaje"), signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.WONDER)),
        c(
            "naive", "🌱", "El ingenuo", "Cree de más, o no ha visto aún el coste. El conflicto lo educa, a veces con dureza.",
            "Arquetipos de personalidad", listOf("fe"),
            signals = listOf(NarrativeSignal.WONDER, NarrativeSignal.GROWTH),
            links = listOf(
                to(GuideIds.BANK_TRIGGER, "death", FitKind.CONTRAST),
                to(GuideIds.BANK_CRISIS, "unbearableTruth", FitKind.CONTRAST)
            )
        ),
        c("idealist", "🌈", "El idealista", "Tiene una idea de cómo debería ser el mundo. El conflicto es el choque con cómo es.", "Arquetipos de personalidad", listOf("principio"), signals = listOf(NarrativeSignal.JUSTICE)),
        c("cynic", "🚬", "El cínico", "Ya no espera gran cosa. El conflicto es que algo —o alguien— le pide volver a creer.", "Arquetipos de personalidad", listOf("desencanto")),
        c("coward", "🐰", "El cobarde", "Sabe qué habría que hacer y no se atreve. El conflicto es el miedo, no la ignorancia.", "Arquetipos de personalidad", listOf("miedo"), signals = listOf(NarrativeSignal.FEAR)),
        c("obsessed", "🎯", "El obsesionado", "Una idea lo ocupa entero. El conflicto es lo que destruye a su alrededor —y en él.", "Arquetipos de personalidad", listOf("fijación"), signals = listOf(NarrativeSignal.AMBITION)),
        c(
            "investigator", "🕵️", "El investigador",
            "Necesita saber. El conflicto es que la verdad no es neutral y alguien no quiere que salga.",
            "Arquetipos de personalidad", listOf("pregunta"),
            signals = listOf(NarrativeSignal.INVESTIGATION, NarrativeSignal.DISCOVERY, NarrativeSignal.TRUTH),
            links = listOf(
                to(GuideIds.BANK_GOAL, "truth"),
                to(GuideIds.BANK_CLIMAX, "mysteryCli", FitKind.INTERESTING)
            )
        ),
        c("outsider", "🪟", "El outsider", "Mira desde fuera, por origen, oficio o carácter. El conflicto es si entra o si su distancia es su fuerza.", "Arquetipos de personalidad", listOf("distancia"), signals = listOf(NarrativeSignal.IDENTITY, NarrativeSignal.BELONGING)),
        c("prodigy", "⚡", "El prodigio", "Puede lo que otros no. El conflicto es la expectativa, el aislamiento o el miedo a fallar.", "Arquetipos de personalidad", listOf("talento"), relatedIds = listOf("prideWeak", "perfection", "abandonment", "distrust"), signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.GROWTH)),
        c("antihero", "🐺", "El antihéroe", "Actúa, pero no por las razones limpias que se esperan. El conflicto es moral, no solo externo.", "Arquetipos de personalidad", listOf("gris"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("protector", "🛡️", "El protector", "Carga con la responsabilidad de cuidar a otros.", "Arquetipos de personalidad", listOf("cuidado"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("seeker", "🔭", "El buscador", "Necesita respuestas, un sentido o una verdad.", "Arquetipos de personalidad", listOf("búsqueda"), signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.TRUTH))
    )

    val goals = listOf(
        c("belong", "🎯", "Encontrar su lugar", "Pertenecer, ser aceptado o dejar de estar fuera.", "Querer un sitio", listOf("pertenencia"), signals = listOf(NarrativeSignal.BELONGING)),
        c("home", "🏡", "Volver a casa", "Regresar a un lugar, una persona o una versión de la vida que se quedó atrás.", "Querer un sitio", listOf("regreso"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.FAMILY)),
        c("beSeen", "👁️", "Ser visto de verdad", "Que alguien lo reconozca sin el disfraz que usa para aguantar.", "Querer un sitio", listOf("reconocimiento"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("protect", "🛡️", "Proteger a alguien", "Evitar que otra persona, o un grupo, salga herido.", "Cuidar o impedir", listOf("cuidado"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("prevent", "🚨", "Impedir una catástrofe", "Detener algo que, si ocurre, ya no tiene arreglo.", "Cuidar o impedir", listOf("urgencia"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("stopSomeone", "✋", "Detener a alguien", "Impedir que otra persona cumpla su plan, aunque el plan tenga razones.", "Cuidar o impedir", listOf("oposición")),
        c(
            "truth", "🔍", "Descubrir la verdad", "Saber qué ocurrió o quién miente.",
            "Saber y enmendar", listOf("verdad"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.INVESTIGATION, NarrativeSignal.DISCOVERY)
        ),
        c("repair", "⚖️", "Reparar un error", "Enmendar algo que hizo o que dejó pasar.", "Saber y enmendar", listOf("culpa"), signals = listOf(NarrativeSignal.MORAL_COST, NarrativeSignal.RESPONSIBILITY)),
        c("forgive", "🤍", "Perdonar o ser perdonado", "Cerrar una deuda moral. No siempre es reconciliación.", "Saber y enmendar", listOf("perdón"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("escape", "🚪", "Escapar de una situación", "Salir de un lugar, un vínculo o una amenaza.", "Salir o alcanzar", listOf("huida"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("dream", "🌟", "Alcanzar un sueño", "Conseguir algo que se ha imaginado durante mucho tiempo.", "Salir o alcanzar", listOf("deseo"), signals = listOf(NarrativeSignal.AMBITION)),
        c("win", "🏆", "Ganar", "Imponerse en una prueba, una rivalidad o una carrera contra otros.", "Salir o alcanzar", listOf("victoria"), signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.RIVALRY)),
        c("findPerson", "👣", "Encontrar a alguien", "Localizar a una persona que falta, se esconde o no quiere ser hallada.", "Salir o alcanzar", listOf("búsqueda")),
        c("recover", "📦", "Recuperar algo perdido", "Un objeto, un derecho, un nombre o una memoria.", "Salir o alcanzar", listOf("pérdida"), signals = listOf(NarrativeSignal.LOSS)),
        c("revengeGoal", "🗡️", "Vengarse", "Hacer pagar a quien hizo daño. El objetivo es claro; el coste, no.", "Cambiar el tablero", listOf("venganza"), signals = listOf(NarrativeSignal.REVENGE)),
        c("breakRuleGoal", "🚫", "Romper una regla", "Cruzar una línea que el mundo —o él mismo— consideraba sagrada.", "Cambiar el tablero", listOf("transgresión"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("changeWorld", "🌍", "Cambiar las reglas del sitio", "Mover una costumbre, una ley o un silencio colectivo.", "Cambiar el tablero", listOf("reforma"), signals = listOf(NarrativeSignal.JUSTICE, NarrativeSignal.POWER)),
        c("survive", "🔥", "Sobrevivir", "Llegar al otro lado. A veces eso ya es todo el objetivo.", "Cambiar el tablero", listOf("aguante"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("prove", "🏅", "Demostrar su valor", "Convencer a otros —o a sí mismo— de que puede.", "Cambiar el tablero", listOf("prueba"), signals = listOf(NarrativeSignal.AMBITION)),
        c("facePastGoal", "⏳", "Enfrentarse al pasado", "Dejar de huir de algo que ya ocurrió.", "Cambiar el tablero", listOf("pasado"))
    )

    val motivations = listOf(
        c("love", "💗", "Amor", "Lo hace por alguien a quien quiere, o por el miedo a perderlo.", "Afecto", listOf("vínculo"), signals = listOf(NarrativeSignal.LOVE)),
        c("loyalty", "🤝", "Lealtad", "Debe algo a una persona, un grupo o una promesa.", "Afecto", listOf("deber"), signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.RESPONSIBILITY)),
        c("belongMot", "🏠", "Pertenencia", "Quiere dejar de estar fuera, aunque el grupo pida un precio.", "Afecto", listOf("grupo"), signals = listOf(NarrativeSignal.BELONGING)),
        c("fear", "😨", "Miedo", "Actúa para que no ocurra lo que ya imagina —o lo que ya vivió.", "Sombra", listOf("amenaza"), signals = listOf(NarrativeSignal.FEAR)),
        c("guilt", "⚖️", "Culpa", "Arrastra algo que hizo o que no impidió. Quiere enmendarlo o esconderlo.", "Sombra", listOf("deuda"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("shame", "🙈", "Vergüenza", "No soporta ser visto de cierta manera. Actúa para tapar o para desmentir.", "Sombra", listOf("imagen")),
        c("curiosity", "🔭", "Curiosidad", "No puede dejar una pregunta sin respuesta, aunque la respuesta duela.", "Impulso", listOf("pregunta"), signals = listOf(NarrativeSignal.DISCOVERY)),
        c("justiceMot", "⚖️", "Justicia", "Cree que algo es injusto y no puede mirar hacia otro lado.", "Impulso", listOf("principio"), signals = listOf(NarrativeSignal.JUSTICE)),
        c("ambitionMot", "🏔️", "Ambición", "Quiere subir, destacar o no quedarse donde está.", "Impulso", listOf("ascenso"), signals = listOf(NarrativeSignal.AMBITION)),
        c("duty", "📜", "Deber", "Hay un rol, un juramento o una herencia que lo obliga.", "Impulso", listOf("obligación"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("hopeMot", "🌅", "Esperanza", "Cree que aún se puede salvar algo. Esa fe lo mueve más que el odio.", "Impulso", listOf("fe")),
        c("survivalMot", "🔥", "Supervivencia", "Si no actúa, no sigue. El cuerpo manda sobre el principio.", "Impulso", listOf("urgencia"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("pride", "🦁", "Orgullo", "No puede quedar por debajo. El yo herido empuja más que el plan.", "Impulso", listOf("ego"), signals = listOf(NarrativeSignal.AMBITION)),
        c("redemption", "🕯️", "Redención", "Quiere merecer otra vez —a los ojos de alguien, o a los suyos.", "Impulso", listOf("enmienda"), signals = listOf(NarrativeSignal.MORAL_COST, NarrativeSignal.GROWTH))
    )

    val weaknesses = listOf(
        c("prideWeak", "🦁", "Orgullo", "Le cuesta pedir ayuda o admitir que se equivocó. El orgullo lo deja solo.", "Carácter", listOf("ego")),
        c("distrust", "🔒", "Desconfianza", "No se abre. Protege, pero también aísla y retrasa alianzas necesarias.", "Carácter", listOf("muro")),
        c("naiveWeak", "🌱", "Ingenuidad", "Cree demasiado pronto. El mundo se aprovecha —o le duele la corrección.", "Carácter", listOf("fe")),
        c("rigidity", "📐", "Rigidez", "Solo ve una forma correcta de hacer las cosas. Se rompe cuando el plan falla.", "Carácter", listOf("control")),
        c("peoplePleasing", "😊", "Querer caerle bien a todos", "Cede para no molestar. Acaba sin un deseo propio visible.", "Carácter", listOf("aprobación")),
        c("impulsiveness", "⚡", "Impulsividad", "Actúa antes de pensar. Gana tiempo y pierde el terreno que importaba.", "Carácter", listOf("prisa")),
        c("indecision", "🤷", "Indecisión", "Ve demasiados lados. Cuando elige, a veces ya es tarde.", "Carácter", listOf("duda")),
        c("cowardice", "🐰", "Miedo a actuar", "Sabe qué habría que hacer y se queda quieto. El vacío lo persigue.", "Herida", listOf("parálisis"), signals = listOf(NarrativeSignal.FEAR)),
        c("abandonment", "🧳", "Miedo al abandono", "Se aferra o se va primero. Las relaciones se tensan alrededor de esa alarma.", "Herida", listOf("apego"), signals = listOf(NarrativeSignal.BELONGING)),
        c("guiltWeak", "⚖️", "Culpa que no suelta", "Se castiga en el presente por algo del pasado. No se permite ganar del todo.", "Herida", listOf("deuda"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("selfSacrifice", "🕯️", "Sacrificio excesivo", "Se pone siempre el último. Cuidar se vuelve una forma de desaparecer.", "Herida", listOf("borrado"), signals = listOf(NarrativeSignal.SACRIFICE)),
        c("envy", "👀", "Envidia", "Mira lo que tiene el otro y eso nubla lo que sí puede hacer.", "Herida", listOf("comparación")),
        c("secrecy", "🤫", "Guardarse demasiado", "Calla para protegerse. El secreto se vuelve un segundo antagonista.", "Herida", listOf("silencio"), signals = listOf(NarrativeSignal.SECRET)),
        c("perfection", "✨", "Perfeccionismo", "Si no sale impecable, no sale. El miedo al error lo frena más que el error.", "Herida", listOf("control")),
        c("cynicismWeak", "🚬", "Cinismo", "Ya no espera nada bueno. Esa armadura le impide pedir —y recibir— ayuda.", "Herida", listOf("desencanto")),
        c("temper", "🔥", "Ira fácil", "Revienta cuando duele. Repara peor de lo que ataca.", "Herida", listOf("rabia"))
    )

    val innerConflicts = listOf(
        c("identity", "🪞", "Duda sobre quién es", "No está seguro de su lugar ni de su propia imagen.", "Identidad", listOf("yo"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("whoTheyWant", "🎭", "Quién soy vs quién esperan", "El rol que le piden no cabe con la persona que está siendo.", "Identidad", listOf("máscara"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("belongVsSelf", "🧩", "Pertenecer vs ser uno mismo", "Para entrar hay que recortarse. Para no recortarse, se queda fuera.", "Identidad", listOf("grupo"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.IDENTITY)),
        c("duty", "💔", "Deseo contra deber", "Lo que quiere choca con lo que cree que debe hacer.", "Deber", listOf("obligación"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("loveVsDuty", "💗", "Amor contra deber", "Cuidar a alguien concreto choca con una lealtad más ancha —o al revés.", "Deber", listOf("vínculo"), signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.RESPONSIBILITY)),
        c("safetyVsFreedom", "🕊️", "Seguridad contra libertad", "Quedarse protege. Irse abre el aire —y el riesgo.", "Deber", listOf("elección"), signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.FEAR)),
        c("truthVsLoyalty", "🤐", "Verdad contra lealtad", "Decir lo que sabe hiere a alguien a quien no quiere herir.", "Deber", listOf("secreto"), signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.FRIENDSHIP)),
        c("forgiveVsJustice", "⚖️", "Perdonar contra hacer justicia", "Cerrar en paz o saldar la cuenta. Las dos cosas no caben igual.", "Deber", listOf("cuenta"), signals = listOf(NarrativeSignal.JUSTICE, NarrativeSignal.MORAL_COST)),
        c("silence", "😶", "Algo que no se atreve a decir", "Callar le protege y, a la vez, lo encierra.", "Sombra", listOf("tabú"), signals = listOf(NarrativeSignal.SECRET)),
        c("guilt", "⚖️", "Culpa por una decisión", "Un error pasado sigue mandando en el presente.", "Sombra", listOf("deuda"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("twoLoves", "💔", "Dos lealtades incompatibles", "Ayudar a uno implica fallarle al otro. No hay empate limpio.", "Sombra", listOf("división"), signals = listOf(NarrativeSignal.LOVE)),
        c("wantVsFear", "😨", "Quererlo y temerlo", "El objetivo que persigue es también lo que más le asusta conseguir.", "Sombra", listOf("ambivalencia"), signals = listOf(NarrativeSignal.FEAR)),
        c("deserve", "🕯️", "No sentirse merecedor", "Puede avanzar, pero una parte suya cree que no le toca ganar.", "Sombra", listOf("valor"), signals = listOf(NarrativeSignal.IDENTITY))
    )

    val arcs = listOf(
        c("naiveMature", "🌱", "Ingenuo → maduro", "Empieza sin ver el coste. Termina sabiendo —y eligiendo igual, o distinto.", "Crecer", listOf("aprendizaje"), signals = listOf(NarrativeSignal.GROWTH)),
        c("cowardBrave", "🐰", "Cobarde → valiente", "El miedo no desaparece: deja de mandar en el momento que importa.", "Crecer", listOf("coraje"), signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.FEAR)),
        c("cynicHope", "🌅", "Cínico → esperanzado", "Vuelve a apostar por alguien o por algo, sabiendo que puede doler.", "Crecer", listOf("fe"), signals = listOf(NarrativeSignal.GROWTH)),
        c("selfishGive", "🤲", "Egoísta → generoso", "Deja de calcular solo su salida. El otro entra en la cuenta.", "Crecer", listOf("entrega"), signals = listOf(NarrativeSignal.GROWTH)),
        c("rigidFlex", "🌊", "Rígido → flexible", "Aprende que hay más de un modo correcto, o que el suyo ya no sirve.", "Crecer", listOf("apertura"), signals = listOf(NarrativeSignal.GROWTH)),
        c("victimAgent", "🚶", "Víctima → agente", "Deja de que las cosas le pasen y empieza a decidir, aunque sea tarde.", "Crecer", listOf("agencia"), signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.FREEDOM)),
        c("aloneTogether", "🤝", "Aislado → conectado", "Acepta depender un poco. Eso no lo debilita: lo hace alcanzable.", "Crecer", listOf("vínculo"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.FRIENDSHIP)),
        c("maskTrue", "🎭", "Máscara → rostro", "Suelta el papel que lo protegía y se deja ver, con el riesgo que eso implica.", "Crecer", listOf("verdad"), signals = listOf(NarrativeSignal.IDENTITY, NarrativeSignal.TRUTH)),
        c("fall", "📉", "Caída", "Empieza con una virtud o una fe y la pierde. El arco es descendente a propósito.", "Oscurecer", listOf("corrupción"), signals = listOf(NarrativeSignal.CORRUPTION, NarrativeSignal.MORAL_COST)),
        c("harden", "🧊", "Se endurece", "Para aguantar, se cierra. Sobrevive, pero algo tierno no vuelve.", "Oscurecer", listOf("armadura"), signals = listOf(NarrativeSignal.LOSS)),
        c("obsessionWin", "🎯", "La obsesión gana", "Consigue lo que buscaba y se queda más solo —o menos humano— que al empezar.", "Oscurecer", listOf("precio"), signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.MORAL_COST)),
        c("circle", "🔁", "Vuelve al inicio, cambiado", "El lugar o la situación se parecen. Él no.", "Otro dibujo", listOf("retorno")),
        c("refuseChange", "🧱", "Podría cambiar y no lo hace", "Tiene la ocasión. La deja pasar. Eso también es un arco.", "Otro dibujo", listOf("estancamiento")),
        c("twoSteps", "↔️", "Avanza y retrocede", "No hay una línea limpia. Gana algo y recae. El movimiento es el relato.", "Otro dibujo", listOf("vaivén"))
    )

    val worldTypes = listOf(
        c("contemporary", "🏙️", "Realista contemporáneo", "El mundo de hoy, reconocible, sin reglas extrañas.", "Cercano", listOf("hoy")),
        c("urban", "🚦", "Urbano", "La ciudad manda: densidades, ruidos, clases y atajos que solo conoce quien vive ahí.", "Cercano", listOf("ciudad")),
        c("rural", "🌾", "Rural", "Pocas personas, mucha mirada. El paisaje y el rumor pesan más que la muchedumbre.", "Cercano", listOf("pueblo")),
        c("schoolWorld", "🎒", "Escolar o académico", "Un recinto con sus propias leyes, jerarquías y calendarios.", "Cercano", listOf("aula")),
        c("isolated", "🏚️", "Aislado o cerrado", "Un espacio reducido, un pueblo, un edificio, una isla.", "Cercano", listOf("encierro")),
        c("historical", "📜", "Histórico", "Un pasado concreto, con sus costumbres y límites.", "Otro tiempo", listOf("pasado")),
        c("alternate", "🔀", "Historia alternativa", "El pasado tomó otra rama. Lo familiar está torcido de un modo preciso.", "Otro tiempo", listOf("y si")),
        c("future", "🚀", "Futuro u otra realidad", "Tecnología, otro planeta o una sociedad distinta.", "Otro tiempo", listOf("después"), signals = listOf(NarrativeSignal.WONDER, NarrativeSignal.DISCOVERY)),
        c("scifiWorld", "🛸", "Ciencia ficción", "La técnica o la ciencia cambian lo que una persona puede hacer —y lo que puede perder.", "Otro tiempo", listOf("ciencia"), signals = listOf(NarrativeSignal.WONDER, NarrativeSignal.DISCOVERY)),
        c("fantastic", "🌙", "Fantástico", "Un lugar con reglas propias, no necesariamente mágicas.", "Irreal", listOf("maravilla"), signals = listOf(NarrativeSignal.WONDER)),
        c("fantasyWorld", "🐉", "Fantasía", "Magia, criaturas u órdenes que no existen aquí, con su propia lógica interna.", "Irreal", listOf("magia"), signals = listOf(NarrativeSignal.WONDER)),
        c("supernatural", "👻", "Sobrenatural", "Lo invisible se cuela en lo cotidiano. El mundo de todos los días ya no basta.", "Irreal", listOf("más allá"), signals = listOf(NarrativeSignal.WONDER, NarrativeSignal.FEAR)),
        c("dystopiaWorld", "🧱", "Distopía", "Un orden que se vende como necesario y se sostiene con miedo o con olvido.", "Irreal", listOf("control"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.CORRUPTION)),
        c("postapo", "☢️", "Postapocalíptico", "Después del corte. Queda escasez, memoria y la pregunta de qué se reconstruye.", "Irreal", listOf("después"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("mythic", "⚡", "Mítico o legendario", "El tono es de relato fundacional: dioses, héroes o pueblos que se explican a sí mismos.", "Irreal", listOf("mito"), signals = listOf(NarrativeSignal.WONDER))
    )

    val worldScales = listOf(
        c("room", "🚪", "Una habitación", "Casi todo ocurre en un espacio mínimo. El resto del mundo se intuye.", "Íntimo", listOf("encierro")),
        c("house", "🏠", "Una casa o un edificio", "Pasillos, puertas, vecinos. El mapa se recorre a pie.", "Íntimo", listOf("interior")),
        c("street", "🛣️", "Una calle o un barrio", "La gente se conoce de vista. Salir del barrio ya es una decisión.", "Cercano", listOf("barrio")),
        c("town", "🏘️", "Un pueblo o una ciudad", "Hay centros y márgenes. Moverse cuesta tiempo, dinero o valor.", "Cercano", listOf("ciudad")),
        c("region", "🗺️", "Una región o un país", "Viajes, fronteras internas, noticias que llegan tarde.", "Amplio", listOf("territorio")),
        c("world", "🌍", "El mundo entero", "Lo que ocurre aquí tiene eco lejos. El mapa es político o emocionalmente grande.", "Amplio", listOf("planeta")),
        c("planet", "🪐", "Un planeta u otro mundo", "Un solo mundo, pero no el nuestro —o ya no el que conocíamos.", "Más allá", listOf("otro")),
        c("worlds", "✨", "Varios planetas o reinos", "Hay que cruzar. Cada lugar tiene reglas y el viaje es parte del relato.", "Más allá", listOf("plural"))
    )

    val worldElements = listOf(
        c("magic", "🪄", "Magia", "Hay fuerzas que no son tecnología. Importa quién las usa y qué cuestan.", "Fuerzas", listOf("poder"), signals = listOf(NarrativeSignal.WONDER)),
        c("tech", "⚙️", "Tecnología distintiva", "Un invento, una red o una máquina cambia lo que se puede vigilar, curar o destruir.", "Fuerzas", listOf("ingenio")),
        c("powers", "⚡", "Poderes personales", "Alguien puede lo que el resto no. Eso crea miedo, envidia o deber.", "Fuerzas", listOf("don"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.WONDER)),
        c("creatures", "🐾", "Criaturas", "Hay seres que no son humanos —o no del todo. Hay que convivir, cazarlos o entenderlos.", "Fuerzas", listOf("otro"), signals = listOf(NarrativeSignal.WONDER)),
        c("religion", "⛪", "Religión o culto", "Una fe organiza el calendario, la culpa y a veces la ley.", "Fuerzas", listOf("fe")),
        c("deadline", "⏰", "Un plazo que aprieta", "Hay un tiempo limitado para actuar.", "Presión", listOf("reloj")),
        c("ruledPlace", "🗺️", "Un lugar con reglas propias", "El sitio impone normas que no se pueden ignorar.", "Presión", listOf("norma")),
        c(
            "secret", "🤫", "Un secreto evitado", "Algo que casi todos callan.",
            "Presión", listOf("silencio"),
            signals = listOf(NarrativeSignal.SECRET)
        ),
        c("unfairLaw", "⚖️", "Una ley o costumbre injusta", "El orden vigente perjudica a alguien.", "Presión", listOf("injusticia"), signals = listOf(NarrativeSignal.JUSTICE)),
        c("hostile", "🌧️", "Un entorno hostil", "El clima, el terreno o el contexto dificultan vivir.", "Presión", listOf("clima"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("warEl", "🪖", "Guerra o ocupación", "La violencia organizada es el fondo, no solo un episodio.", "Poder organizado", listOf("conflicto"), signals = listOf(NarrativeSignal.SURVIVAL, NarrativeSignal.LOSS)),
        c("politics", "🏛️", "Política visible", "Hay facciones, votaciones, cortes o pasillos donde se decide el destino ajeno.", "Poder organizado", listOf("facciones"), signals = listOf(NarrativeSignal.POWER)),
        c("government", "🏢", "Gobierno o Estado", "Una autoridad formal: impuestos, policía, exilio, papeles.", "Poder organizado", listOf("estado"), signals = listOf(NarrativeSignal.POWER)),
        c("corporations", "💼", "Corporaciones", "El poder lleva logo. El trabajo y la vigilancia se mezclan.", "Poder organizado", listOf("empresa"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.CORRUPTION)),
        c("orgs", "🕸️", "Organizaciones", "Redes con nombre: sindicatos, órdenes, agencias, bandas.", "Poder organizado", listOf("red"), signals = listOf(NarrativeSignal.POWER)),
        c("secretSocieties", "🕯️", "Sociedades secretas", "Alguien se reúne donde no se debe. Entrar o salir tiene coste.", "Poder organizado", listOf("oculto"), signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.POWER)),
        c("academies", "🎓", "Academias o escuelas", "Se enseña un saber —o un poder— y se elige quién entra.", "Grupos", listOf("formación")),
        c("guilds", "🛠️", "Gremios", "El oficio da identidad, protección y enemigos.", "Grupos", listOf("oficio"), signals = listOf(NarrativeSignal.BELONGING)),
        c("clans", "🐺", "Clanes", "La sangre o el juramento manda más que la ley del afuera.", "Grupos", listOf("sangre"), signals = listOf(NarrativeSignal.FAMILY, NarrativeSignal.BELONGING)),
        c("families", "👨‍👩‍👧", "Familias poderosas", "Apellidos que abren puertas y cierran otras.", "Grupos", listOf("linaje"), signals = listOf(NarrativeSignal.FAMILY, NarrativeSignal.POWER)),
        c("closedGroup", "👥", "Una comunidad cerrada", "Cuesta entrar, salir o ser distinto.", "Grupos", listOf("cerco"), signals = listOf(NarrativeSignal.BELONGING))
    )

    val conflicts = listOf(
        c("person", "👥", "Contra otra persona", "Alguien con un objetivo opuesto o incompatible.", "Frente a alguien", listOf("rival"), signals = listOf(NarrativeSignal.RIVALRY)),
        c("self", "👤", "Contra sí mismo", "El mayor obstáculo está dentro del protagonista.", "Frente a alguien", listOf("interior"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("familyCon", "👨‍👩‍👧", "Familiar", "El choque ocurre en casa: herencia, silencio, favoritismo, cuidado que asfixia.", "Frente a alguien", listOf("hogar"), signals = listOf(NarrativeSignal.FAMILY)),
        c("society", "🏙️", "Contra la sociedad", "No es una sola persona: es la mirada, la costumbre o el rechazo colectivo.", "Frente al orden", listOf("norma"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.BELONGING)),
        c("system", "🏛️", "Contra un sistema", "Una institución, una norma o un grupo de poder.", "Frente al orden", listOf("institución"), signals = listOf(NarrativeSignal.POWER)),
        c("politicalCon", "🗳️", "Político", "El conflicto se juega en el poder público: bandos, cargos, leyes.", "Frente al orden", listOf("poder"), signals = listOf(NarrativeSignal.POWER)),
        c("ideological", "📢", "Ideológico", "No solo quieren cosas distintas: creen verdades incompatibles.", "Frente al orden", listOf("idea")),
        c("moral", "⚖️", "Moral", "Las dos opciones pueden defenderse. Elegir ya es perder algo importante.", "Frente al orden", listOf("ética"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("environment", "🌎", "Contra el entorno", "El lugar, el tiempo o las circunstancias aprietan.", "Frente a lo que no negocia", listOf("medio"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("nature", "🌊", "Contra la naturaleza", "Tormenta, enfermedad, bestia, desierto. No se le puede convencer.", "Frente a lo que no negocia", listOf("tierra"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("time", "⏳", "Contra el tiempo", "Si tarda, algo irreversible ocurre.", "Frente a lo que no negocia", listOf("plazo")),
        c("survivalCon", "🔥", "Supervivencia", "El conflicto es aguantar: el cuerpo, el grupo o el invierno no esperan.", "Frente a lo que no negocia", listOf("aguante"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("fateCon", "🔮", "Contra el destino", "Hay una profecía, una herencia o una sentencia que parece inevitable.", "Frente a lo que no negocia", listOf("sino")),
        c("techCon", "🤖", "Contra la tecnología", "Una máquina, una red o un progreso se vuelve amenaza o jaula.", "Frente a lo que no negocia", listOf("artefacto")),
        c("supernaturalCon", "👻", "Contra lo sobrenatural", "Hay una fuerza que no juega con reglas humanas.", "Frente a lo que no negocia", listOf("más allá"), signals = listOf(NarrativeSignal.FEAR, NarrativeSignal.WONDER)),
        c("competitionCon", "🏆", "Competición", "Ganar implica que otro pierda. Las reglas pueden ser justas o no.", "Frente a lo que no negocia", listOf("rivalidad"), signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.AMBITION))
    )

    val obstacles = listOf(
        c("external", "🧱", "Un obstáculo externo", "Algo o alguien concreto se interpone.", "Fuera", listOf("muro")),
        c(
            "rivalBlock", "⚔️", "Un rival activo", "Otra persona trabaja en contra, no solo el azar.",
            "Fuera", listOf("oposición"),
            signals = listOf(NarrativeSignal.RIVALRY),
            seats = listOf(NarrativeSeat.RIVAL)
        ),
        c("distance", "🗺️", "Distancia o aislamiento", "No puede llegar, no puede salir, o la ayuda está demasiado lejos.", "Fuera", listOf("espacio")),
        c("lawBlock", "📜", "La ley o la costumbre", "Lo que quiere es ilegal, impensable o vergonzoso en ese sitio.", "Fuera", listOf("norma")),
        c("loyalty", "💔", "Una lealtad dividida", "Ayudar a uno implica herir a otro.", "Dentro y entre", listOf("división")),
        c(
            "secret", "😶", "Un secreto", "La verdad, si sale, lo cambia todo.",
            "Dentro y entre", listOf("silencio"),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.TRUTH)
        ),
        c("rule", "⛓️", "Una regla que no puede romper", "Hay un límite propio o ajeno que lo ata.", "Dentro y entre", listOf("voto")),
        c("fear", "😨", "Su propio miedo", "Sabe qué hacer y aun así no se atreve.", "Dentro y entre", listOf("parálisis"), signals = listOf(NarrativeSignal.FEAR)),
        c("lack", "🫙", "Falta de medios", "No tiene dinero, aliados, saber o tiempo. El deseo no basta.", "Dentro y entre", listOf("escasez")),
        c("reputation", "👂", "La mirada ajena", "Si actúa, alguien lo verá y pagará un precio social.", "Dentro y entre", listOf("fama")),
        c("body", "🫀", "El cuerpo o la mente", "Una herida, una enfermedad, una adicción o un bloqueo interno lo limita.", "Dentro y entre", listOf("cuerpo")),
        c("deadlineBlock", "⏰", "Un plazo que se acaba", "Cada escena gasta minutos que no vuelven.", "Dentro y entre", listOf("reloj")),
        c("betrayalBlock", "🗡️", "Alguien en quien confiaba", "El apoyo se vuelve trampa. Hay que rehacer el mapa de alianzas.", "Dentro y entre", listOf("traición")),
        c("successCost", "🪙", "El precio de conseguirlo", "Puede lograrlo, pero solo si entrega algo que también quiere.", "Dentro y entre", listOf("coste"), signals = listOf(NarrativeSignal.SACRIFICE, NarrativeSignal.MORAL_COST))
    )

    val stakes = listOf(
        c("life", "💀", "La vida", "Si falla, alguien muere —él, un ser querido o mucha gente.", "Irreversible", listOf("muerte"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("freedomStake", "🔓", "La libertad", "Cárcel, exilio, una deuda o un vínculo del que no se sale.", "Irreversible", listOf("jaula"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("homeStake", "🏠", "El hogar", "El lugar o la gente que lo sostiene puede romperse.", "Irreversible", listOf("casa"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.FAMILY)),
        c(
            "truthStake", "💡", "La verdad", "Si calla, una mentira sigue mandando. Si habla, algo se quiebra.",
            "Irreversible", listOf("saber"),
            signals = listOf(NarrativeSignal.TRUTH)
        ),
        c("bond", "💗", "Una relación", "Se puede perder a alguien que no se recupera igual.", "Íntimo", listOf("vínculo"), signals = listOf(NarrativeSignal.LOVE)),
        c("identityStake", "🪞", "Quién es", "Ganar de cierta manera lo deja irreconocible para sí mismo.", "Íntimo", listOf("yo"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("reputationStake", "📢", "El nombre", "La mirada del pueblo, del gremio o de la familia no perdona.", "Íntimo", listOf("fama")),
        c("dreamStake", "🌟", "El sueño", "Esta era la ocasión. Si se cierra, tal vez no hay otra.", "Íntimo", listOf("deseo"), signals = listOf(NarrativeSignal.AMBITION)),
        c("groupStake", "👥", "Un grupo", "Una comunidad, un equipo o una causa depende de lo que haga.", "Colectivo", listOf("otros"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.RESPONSIBILITY)),
        c("worldStake", "🌍", "El orden conocido", "Si falla, el sitio donde viven todos ya no será el mismo.", "Colectivo", listOf("mundo"))
    )

    val antagonistModels = listOf(
        c(
            "rival", "⚔️", "Rival", "Quiere lo mismo o el puesto del protagonista. El choque es personal y claro.",
            "Personas", listOf("competencia"),
            signals = listOf(NarrativeSignal.RIVALRY),
            seats = listOf(NarrativeSeat.RIVAL)
        ),
        c("oldFriend", "🫂", "Antiguo amigo", "Se conocieron cuando todo era más simple. Ahora están en orillas distintas.", "Personas", listOf("historia"), signals = listOf(NarrativeSignal.FRIENDSHIP)),
        c("authority", "🎖️", "Autoridad", "Tiene cargo, uniforme o legitimidad. Desobedecerlo ya es un acto.", "Personas", listOf("mando"), signals = listOf(NarrativeSignal.POWER), seats = listOf(NarrativeSeat.AUTHORITY)),
        c("tyrant", "👑", "Tirano", "Controla el espacio. El miedo de los demás es parte de su poder.", "Personas", listOf("opresión"), signals = listOf(NarrativeSignal.POWER, NarrativeSignal.CORRUPTION), seats = listOf(NarrativeSeat.AUTHORITY)),
        c("manipulator", "🕸️", "Manipulador", "Casi no se ve. Mueve a otros, siembra dudas, nunca se ensucia primero.", "Personas", listOf("engaño"), signals = listOf(NarrativeSignal.CORRUPTION, NarrativeSignal.SECRET)),
        c("ideologicalAnt", "📢", "Ideológico", "Cree otra verdad con la misma fuerza. No es fácil odiarlo del todo.", "Personas", listOf("idea")),
        c("meansDiffer", "🛤️", "Mismo objetivo, otro método", "Quieren lo mismo. El cómo los vuelve enemigos.", "Personas", listOf("método"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("mirror", "🪞", "Representa al protagonista", "Es una versión suya si elige mal —o si ya eligió. El choque es un espejo.", "Personas", listOf("doble"), signals = listOf(NarrativeSignal.IDENTITY)),
        c("goodIntent", "😇", "Cree hacer el bien", "No se ve como villano. Eso lo hace más difícil de parar —y de odiar.", "Personas", listOf("convicción"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("monster", "👹", "Monstruo", "Una amenaza que no negocia: bestia, plaga, hambre, algo que hay que sobrevivir.", "Fuerzas", listOf("amenaza"), signals = listOf(NarrativeSignal.FEAR, NarrativeSignal.SURVIVAL)),
        c("organization", "🕸️", "Organización", "No es una cara: es una red. Cortar una cabeza no acaba el cuerpo.", "Fuerzas", listOf("red"), signals = listOf(NarrativeSignal.POWER)),
        c("systemAnt", "🏛️", "El sistema", "Las reglas, no una persona. El antagonista es lo normal.", "Fuerzas", listOf("orden"), signals = listOf(NarrativeSignal.POWER)),
        c("absent", "👻", "Ausencia o legado", "Quien se opone ya no está, pero su ley, su deuda o su sombra sigue mandando.", "Fuerzas", listOf("hueco"), signals = listOf(NarrativeSignal.LOSS))
    )

    val charactersNeeded = listOf(
        c("bestFriend", "🤝", "Mejor amigo", "Alguien que lo conoce sin el disfraz. Puede sostenerlo o decirle lo que no quiere oír.", "Cerca", listOf("apoyo"), signals = listOf(NarrativeSignal.FRIENDSHIP), seats = listOf(NarrativeSeat.FRIEND)),
        c("companion", "🎒", "Compañero de camino", "Viaja o trabaja a su lado. El roce diario genera humor, roce y lealtad.", "Cerca", listOf("dúo"), signals = listOf(NarrativeSignal.FRIENDSHIP)),
        c("romantic", "💗", "Interés romántico", "El deseo o el cariño complica las decisiones. No tiene que ser el centro.", "Cerca", listOf("deseo"), signals = listOf(NarrativeSignal.LOVE), seats = listOf(NarrativeSeat.LOVE_INTEREST)),
        c("parental", "🫂", "Figura parental", "Cuida, exige, falla o ausenta. El protagonista se mide contra esa sombra.", "Cerca", listOf("familia"), signals = listOf(NarrativeSignal.FAMILY), seats = listOf(NarrativeSeat.FAMILY)),
        c("mentor", "🧭", "Mentor", "Sabe algo que el protagonista aún no. Enseñar también es una forma de control.", "Guía y roce", listOf("aprendizaje"), seats = listOf(NarrativeSeat.MENTOR)),
        c("comic", "😄", "Cómico", "Afloja la presión. A veces ve lo que los serios no, precisamente porque no aprieta.", "Guía y roce", listOf("humor")),
        c(
            "friendlyRival", "🥇", "Rival amistoso", "Compiten y se respetan. Puede volverse aliado o el corte puede doler más.",
            "Guía y roce", listOf("juego"),
            signals = listOf(NarrativeSignal.RIVALRY),
            seats = listOf(NarrativeSeat.RIVAL)
        ),
        c(
            "rivalNeed", "⚔️", "Rival", "Quiere el mismo premio o el mismo reconocimiento. Empuja al protagonista a mejorar o a romper.",
            "Oposición", listOf("choque"),
            signals = listOf(NarrativeSignal.RIVALRY),
            seats = listOf(NarrativeSeat.RIVAL)
        ),
        c("antagonistNeed", "🐺", "Antagonista", "La fuerza que se opone de verdad. Puede ser persona, grupo o sistema con cara.", "Oposición", listOf("frente"), seats = listOf(NarrativeSeat.ANTAGONIST)),
        c("secondaryEnemy", "🐍", "Enemigo secundario", "Estorba, delata o ataca en un frente menor. Recuerda que el mundo no tiene un solo villano.", "Oposición", listOf("ruido")),
        c("traitor", "🗡️", "Traidor", "Estaba dentro. Cuando cambia de lado, reescribe lo que el protagonista creía seguro.", "Oposición", listOf("ruptura")),
        c(
            "mysterious", "🌙", "Misterioso", "No se deja leer. Saber quién es —o qué quiere— puede ser un motor.",
            "Giro", listOf("enigma"),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.DISCOVERY)
        ),
        c("unexpectedAlly", "✨", "Aliado inesperado", "Venía del bando contrario, del margen o del chiste. Obligará a revisar prejuicios.", "Giro", listOf("sorpresa")),
        c(
            "secretKeeper", "🤫", "Conoce un secreto", "Sabe algo que el protagonista necesita. Decirlo tiene un precio para los dos.",
            "Giro", listOf("información"),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.TRUTH)
        ),
        c("forcesChange", "🔄", "Obliga al protagonista a cambiar", "No es el enemigo: es quien pone el espejo o cierra la puerta fácil.", "Giro", listOf("presión")),
        c("protagonistNeed", "⭐", "Protagonista", "El centro de la mirada. La historia cambia cuando esta persona actúa, duda o se niega.", "Centro", listOf("centro"), seats = listOf(NarrativeSeat.PROTAGONIST)),
        c("coProtagonist", "🌟", "Co-protagonista", "Comparte el peso de la historia. No es un apoyo: también tiene algo que perder y decidir.", "Centro", listOf("dúo")),
        c("allyNeed", "🌿", "Aliado", "Está de su lado. Puede pelear, sostener o contradecir sin volverse el rival.", "Cerca", listOf("apoyo")),
        c("confidant", "👂", "Confidente", "A esta persona se le dice lo que no se dice a nadie. Saberlo ya es una forma de poder.", "Cerca", listOf("secreto"), signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.FRIENDSHIP)),
        c("guideFn", "🕯️", "Guía", "Señala el camino o las reglas del sitio. No tiene que ser sabio: basta con que sepa más.", "Guía y roce", listOf("rumbo")),
        c("protectorNeed", "🛡️", "Protector", "Se pone delante. Cuidar puede salvar —y también impedir que el otro actúe.", "Cerca", listOf("cuidado"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("ward", "🐣", "Protegido", "Alguien a quien hay que cuidar. Su peligro mueve al protagonista más que el suyo propio.", "Cerca", listOf("cargo"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("sibling", "👫", "Hermano/a", "Sangre, crianza o el equivalente. El roce es antiguo y las deudas no se eligen.", "Cerca", listOf("familia"), signals = listOf(NarrativeSignal.FAMILY), seats = listOf(NarrativeSeat.FAMILY)),
        c("informant", "📡", "Informante", "Trae datos, rumores o un mapa. No tiene que ser leal: tiene que saber.", "Giro", listOf("dato")),
        c("victim", "🥀", "Víctima", "Alguien ya herido por lo que está en marcha. Recuerda el coste real, no el abstracto.", "Giro", listOf("daño"), signals = listOf(NarrativeSignal.LOSS)),
        c("target", "🎯", "Objetivo", "La persona o figura que hay que alcanzar, salvar, convencer o destruir.", "Giro", listOf("meta")),
        c("redemption", "🌅", "Personaje de redención", "Arrastra una falta y busca merecer otra vez. Puede no conseguirlo.", "Giro", listOf("enmienda")),
        c("mirrorFn", "🪞", "Espejo", "Una versión posible del protagonista. El choque enseña qué camino está tomando.", "Giro", listOf("doble")),
        c("foil", "⚖️", "Contraste", "Por oposición hace visible lo que el protagonista es —o se niega a ser.", "Giro", listOf("opuesto")),
        c("recurringSecondary", "🔁", "Secundario recurrente", "No lidera la historia, pero vuelve. El mundo se siente habitado porque esta persona sigue ahí.", "Giro", listOf("eco"))
    )

    val narrativeFunctions = listOf(
        c("protagonistFn", "⭐", "Protagonista", "El centro de la mirada. La historia cambia cuando esta persona actúa, duda o se niega.", "Centro", listOf("centro")),
        c("allyFn", "🌿", "Aliado", "Está de su lado. Puede pelear, sostener o contradecir sin volverse el rival.", "Cerca", listOf("apoyo"))
    ) + charactersNeeded.filter { it.id !in setOf("protagonistNeed", "allyNeed") }

    val personalityTraits = listOf(
        c("traitCheerful", "😄", "Alegre", "Levanta el ánimo con facilidad. A veces resta peso a lo que duele de verdad.", "Energía", listOf("luz")),
        c("traitReserved", "🌙", "Reservado", "Habla poco de sí. La distancia protege y, a la vez, retrasa que lo conozcan.", "Energía", listOf("silencio")),
        c("traitImpulsive", "⚡", "Impulsivo", "Actúa en cuanto siente. Gana tiempo y a veces pierde el terreno que importaba.", "Energía", listOf("prisa")),
        c("traitCalm", "🌿", "Sereno", "Sostiene el ritmo cuando otros se alteran. Puede parecer frío si no nombra lo que siente.", "Energía", listOf("calma")),
        c("traitEnergetic", "🔥", "Enérgico", "Mueve la escena. Cansa a quien no sigue su ritmo y se impacienta con la espera.", "Energía", listOf("empuje")),
        c("traitMelancholic", "🍂", "Melancólico", "Mira atrás con más detalle que adelante. Esa memoria da profundidad y también peso.", "Energía", listOf("sombra")),
        c("traitWarm", "🧡", "Cálido", "Acerca a la gente sin pedirlo. El riesgo es cargar con el estado de ánimo ajeno.", "Relación", listOf("cercanía")),
        c("traitDistant", "🪟", "Distante", "Mantiene un margen. Sirve para observar; cuesta cuando alguien necesita cercanía.", "Relación", listOf("distancia")),
        c("traitProtective", "🛡️", "Protector", "Se pone delante. Cuidar puede volverse una forma de no mirarse a sí mismo.", "Relación", listOf("cuidado")),
        c("traitIronic", "😏", "Irónico", "Dice la verdad de lado. El humor desarma y, si se pasa, hiere.", "Relación", listOf("humor")),
        c("traitLoyal", "🤝", "Leal", "No suelta a los suyos. Esa fidelidad puede cegarlo ante una traición o un error.", "Relación", listOf("deber")),
        c("traitDistrustful", "🔒", "Desconfiado", "Tarda en abrir la puerta. Protege, pero retrasa alianzas que le harían falta.", "Relación", listOf("muro")),
        c("traitDecisive", "🎯", "Decidido", "Elige y sigue. Avanza; a veces no revisa a tiempo que eligió mal.", "Decisión", listOf("corte")),
        c("traitHesitant", "🤷", "Indeciso", "Ve demasiados lados. Cuando elige, a veces el momento ya pasó.", "Decisión", listOf("duda")),
        c("traitStubborn", "🪨", "Obstinado", "No suelta una idea. Esa tesón sostiene y también estrella contra el muro.", "Decisión", listOf("tesón")),
        c("traitPractical", "🔧", "Práctico", "Pregunta qué se puede hacer ahora. Puede dejar fuera lo que no se mide.", "Decisión", listOf("oficio")),
        c("traitDreamer", "☁️", "Soñador", "Ve un más allá que otros no. El conflicto es aterrizar sin matar esa visión.", "Decisión", listOf("deseo")),
        c("traitCalculating", "♟️", "Calculador", "Mide costes antes de moverse. Útil; frío si olvida a las personas del tablero.", "Decisión", listOf("plan")),
        c("traitHumble", "🌱", "Humilde", "No se pone en el centro. Puede ocultar un talento —o no pedir lo que necesita.", "Carácter", listOf("medida")),
        c("traitProud", "🦁", "Orgulloso", "No admite quedar por debajo. El yo herido empuja más que el plan.", "Carácter", listOf("ego")),
        c("traitCurious", "🔭", "Curioso", "No deja una pregunta quieta. Saber lo mete en sitios de los que luego no sale fácil.", "Carácter", listOf("pregunta")),
        c("traitPatient", "⏳", "Paciente", "Aguanta el tiempo largo. El riesgo es esperar tanto que otro decida por él.", "Carácter", listOf("espera")),
        c("traitImpatient", "🏃", "Impaciente", "Quiere el resultado ya. Empuja la historia y tropieza con quien necesita más aire.", "Carácter", listOf("prisa")),
        c("traitGenerous", "🤲", "Generoso", "Da tiempo, ayuda o silencio. Puede vaciarse si nadie le devuelve el gesto.", "Carácter", listOf("entrega"))
    )

    val plotTriggers = listOf(
        c("stranger", "🧳", "Llega un extraño", "Alguien nuevo rompe la rutina del lugar. Trae un encargo, un secreto o una deuda.", "Llega algo", listOf("visita")),
        c("letter", "✉️", "Una carta o un mensaje", "Una noticia escrita obliga a decidir. No se puede fingir que no se leyó.", "Llega algo", listOf("aviso")),
        c("return", "🔙", "Alguien regresa", "Vuelve quien se fue. El pasado deja de ser rumor.", "Llega algo", listOf("regreso")),
        c(
            "discovery", "🔑", "Un hallazgo", "Un objeto, un cuerpo, un archivo. Lo encontrado no se puede devolver al olvido.",
            "Se rompe lo normal", listOf("prueba"),
            signals = listOf(NarrativeSignal.DISCOVERY)
        ),
        c(
            "death", "🕯️", "Una muerte", "Alguien muere —o se da por muerto. Las lealtades se reordenan.",
            "Se rompe lo normal", listOf("pérdida"),
            signals = listOf(NarrativeSignal.LOSS, NarrativeSignal.FEAR)
        ),
        c("crimeTrig", "🚨", "Un crimen", "Se cruza una línea pública. Hay víctima, hay pregunta, hay miedo.", "Se rompe lo normal", listOf("falta"), signals = listOf(NarrativeSignal.JUSTICE, NarrativeSignal.INVESTIGATION)),
        c("expulsion", "🚪", "Una expulsión", "Lo echan de casa, del trabajo, del grupo. El mapa cotidiano se acaba.", "Se rompe lo normal", listOf("fuera")),
        c("invitation", "🎫", "Una invitación", "Lo llaman a un sitio, un cargo o un juego. Aceptar ya es elegir bando.", "Se rompe lo normal", listOf("llamada")),
        c("deadlineTrig", "⏰", "Un plazo", "Aparece una fecha. A partir de ahí, esperar también es una decisión.", "Se rompe lo normal", listOf("reloj")),
        c("dreamBreaks", "⚡", "Se rompe el plan de vida", "El trabajo, el matrimonio, la fe o el cuerpo fallan. La vía recta ya no existe.", "Se rompe lo normal", listOf("quiebre")),
        c(
            "witness", "👁️", "Ve algo que no debía", "Presenciar obliga. Callar también es actuar.",
            "Se rompe lo normal", listOf("mirada"),
            signals = listOf(NarrativeSignal.DISCOVERY, NarrativeSignal.TRUTH)
        ),
        c("offer", "🤝", "Una oferta peligrosa", "Le proponen una salida. El precio no está en la primera frase.", "Se rompe lo normal", listOf("pacto"))
    )

    val incitingIncidents = listOf(
        c("cannotStay", "🚪", "Ya no puede quedarse", "La vida de antes cierra. Quedarse sería otra historia —esta empieza porque se va o lo echan.", "El corte", listOf("salida")),
        c("called", "📣", "Lo llaman por su nombre", "Alguien lo elige: un encargo, una acusación, una herencia. Deja de ser cualquiera.", "El corte", listOf("llamada")),
        c("firstLoss", "💔", "Pierde algo que lo sostenía", "Un vínculo, un empleo, una mentira útil. El suelo cede.", "El corte", listOf("pérdida"), signals = listOf(NarrativeSignal.LOSS)),
        c("crossesLine", "🚫", "Cruza una línea", "Hace algo irreversible —o lo presencia y no lo impide. Ya hay consecuencia.", "El corte", listOf("acto")),
        c(
            "secretOpens", "📬", "Se abre un secreto", "Se entera de algo que reordena el pasado. El presente ya no encaja.",
            "El corte", listOf("verdad"),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.TRUTH, NarrativeSignal.DISCOVERY)
        ),
        c("meetsOther", "👤", "Conoce a quien lo va a cambiar", "Una persona entra y el deseo, el miedo o la lealtad se recolocan.", "El corte", listOf("encuentro")),
        c("threatArrives", "⚡", "La amenaza deja de ser rumor", "Lo que se temía ocurre cerca. Ya no es noticia de otros.", "El corte", listOf("peligro"), signals = listOf(NarrativeSignal.FEAR)),
        c("acceptsDeal", "🖋️", "Acepta un trato", "Firma, jura o asiente. El resto de la historia cobra esa deuda.", "El corte", listOf("pacto")),
        c("failsPublic", "📢", "Falla en público", "La vergüenza o el error visible lo obliga a reparar o a huir.", "El corte", listOf("caída")),
        c("refusesThen", "↩️", "Primero dice que no", "Rechaza la llamada. El incidente de verdad es lo que ocurre por haberse negado.", "El corte", listOf("rechazo"))
    )

    val turningPoints = listOf(
        c(
            "revelation", "💡", "Revelación", "Se sabe algo que obliga a releer lo anterior. Las alianzas ya no significan lo mismo.",
            "Giro", listOf("verdad"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.DISCOVERY)
        ),
        c("betrayalTurn", "🗡️", "Traición", "Alguien de dentro cambia de lado. El mapa de confianza se rompe.", "Giro", listOf("ruptura"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("defeat", "⚡", "Derrota", "El plan falla de verdad. Ya no se puede fingir que el camino original sirve.", "Giro", listOf("caída")),
        c(
            "discoveryTurn", "🔑", "Descubrimiento", "Encuentra una prueba, un lugar o una persona que abre un segundo acto.",
            "Giro", listOf("hallazgo"),
            signals = listOf(NarrativeSignal.DISCOVERY)
        ),
        c("goalShift", "🔀", "Cambio de objetivo", "Lo que quería al principio ya no basta —o ya no es honesto quererlo.", "Giro", listOf("deseo")),
        c("lossTurn", "🍂", "Pérdida", "Se va alguien o algo que no se recupera. El tono de la historia baja un tono.", "Giro", listOf("ausencia"), signals = listOf(NarrativeSignal.LOSS)),
        c("unexpectedWin", "✨", "Victoria inesperada", "Gana demasiado pronto o de un modo que crea un problema mayor.", "Giro", listOf("éxito")),
        c("greaterThreat", "⚡", "Amenaza mayor", "El enemigo que veía era la puerta. Detrás hay algo más ancho.", "Giro", listOf("escalada"))
    )

    val crises = listOf(
        c("worstChoice", "⚖️", "La peor elección", "Las dos salidas duelen. Elegir define quién es, no solo qué obtiene.", "Al borde", listOf("dilema")),
        c("allLost", "⚡", "Todo parece perdido", "El plan, el aliado o la fe se caen. El clímax solo tiene sentido si se levanta de aquí.", "Al borde", listOf("fondo")),
        c("lieCollapses", "⚡", "La mentira se cae", "Lo que sostenía la vida visible se publica o se rompe. Ya no hay disfraz.", "Al borde", listOf("máscara")),
        c("allyFalls", "🫂", "Cae un aliado", "Quien lo sostenía no puede seguir. Se queda con menos manos y más verdad.", "Al borde", listOf("soledad")),
        c("planFails", "⚡", "El plan no sirve", "La estrategia inteligente se demuestra inútil. Hay que improvisar con lo que queda.", "Al borde", listOf("fracaso")),
        c(
            "unbearableTruth", "⚡", "La verdad es insoportable",
            "Saber ya no es una victoria. Actuar con eso encima es el resto del relato.",
            "Al borde", listOf("saber"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.MORAL_COST)
        ),
        c("mustConfess", "⚡", "Tiene que decirlo", "Callar ya mata. Hablar también. El silencio deja de ser opción.", "Al borde", listOf("confesión")),
        c("trapCloses", "⚡", "La trampa se cierra", "Llegó adonde el antagonista quería. Salir pide un precio que no había calculado.", "Al borde", listOf("jaula"))
    )

    val climaxMoments = listOf(
        c("clash", "⚔️", "Enfrentamiento directo", "El choque ya no se puede aplazar.", "Cuerpo y acción", listOf("pelea")),
        c("battle", "⚡", "Batalla", "Hay bandos, terreno y un resultado que se ve. No tiene que ser una guerra entera.", "Cuerpo y acción", listOf("combate")),
        c("chase", "🏃", "Huida o persecución", "Quedarse quieto ya no es una opción.", "Cuerpo y acción", listOf("huida")),
        c("rescue", "⚡", "Rescate", "Hay que sacar a alguien de un sitio o de un pacto. El tiempo aprieta.", "Cuerpo y acción", listOf("salvar"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("survivalCli", "⚡", "Supervivencia", "Aguantar el último tramo: el cuerpo, el clima o el encierro deciden.", "Cuerpo y acción", listOf("aguante"), signals = listOf(NarrativeSignal.SURVIVAL)),
        c("competitionCli", "🏆", "Competición", "El resultado se juega en público, con reglas —justas o no.", "Cuerpo y acción", listOf("prueba"), signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.AMBITION)),
        c("verbal", "🗣️", "Confrontación verbal", "La verdad o la ruptura se dicen en voz alta.", "Palabra y verdad", listOf("diálogo")),
        c("trial", "⚖️", "Juicio", "Hay que convencer a un tercero: un tribunal, un pueblo, una familia.", "Palabra y verdad", listOf("veredicto"), signals = listOf(NarrativeSignal.JUSTICE)),
        c(
            "reveal", "🧩", "Revelación decisiva", "Se sabe algo que obliga a elegir.",
            "Palabra y verdad", listOf("verdad"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.DISCOVERY)
        ),
        c(
            "mysteryCli", "🔍", "El misterio se cierra",
            "Se nombra al culpable, se entiende el patrón o se acepta que no hay respuesta limpia.",
            "Palabra y verdad", listOf("cierre"),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.INVESTIGATION, NarrativeSignal.DISCOVERY)
        ),
        c("dilemma", "⚖️", "Elección imposible", "Cualquier camino tiene un coste alto.", "Decisión", listOf("dilema"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("moral", "🕯️", "Decisión moral", "Elige quién quiere ser, no solo qué quiere ganar.", "Decisión", listOf("ética"), signals = listOf(NarrativeSignal.MORAL_COST)),
        c("emotional", "⚡", "Confrontación emocional", "El clímax es una conversación que llevaba años aplazada.", "Decisión", listOf("vínculo")),
        c("sacrificeCli", "⚡", "Sacrificio", "Entrega algo que no recupera para que otra cosa se salve.", "Decisión", listOf("entrega"), signals = listOf(NarrativeSignal.SACRIFICE))
    )

    val endingTypes = listOf(
        c("happy", "☀️", "Feliz", "Se obtiene lo que se buscaba, o algo igual de vivo. El coste no borra la ganancia.", "Cierre de tono", listOf("gozo")),
        c("hopeful", "🌅", "Esperanzador", "Queda un camino abierto, aunque no sea fácil.", "Cierre de tono", listOf("porvenir")),
        c("bittersweet", "💔", "Agridulce", "Se gana algo y se pierde otra cosa igual de importante.", "Cierre de tono", listOf("mezcla")),
        c("tragic", "🕯️", "Trágico", "La pérdida es el centro. No se disimula con una última sonrisa fácil.", "Cierre de tono", listOf("duelo"), signals = listOf(NarrativeSignal.LOSS)),
        c("dark", "🌑", "Oscuro o trágico", "El coste es alto y no se disimula.", "Cierre de tono", listOf("sombra"), signals = listOf(NarrativeSignal.LOSS)),
        c("defeatEnd", "⚡", "Derrota", "No se logra el objetivo. Queda ver qué persona sale de esa caída.", "Cierre de tono", listOf("fracaso")),
        c("winSacrifice", "🕯️", "Victoria con sacrificio", "Se consigue, pero algo irreemplazable se queda en el camino.", "Cierre de tono", listOf("precio"), signals = listOf(NarrativeSignal.SACRIFICE)),
        c("open", "🔄", "Abierto", "El conflicto se detiene, no se cierra del todo.", "Forma", listOf("pregunta")),
        c("cycle", "🔁", "Cíclico", "Algo del principio vuelve, cambiado o no.", "Forma", listOf("retorno")),
        c("closedCycle", "⚡", "Ciclo cerrado", "La figura se completa: el final responde al primer movimiento con precisión.", "Forma", listOf("círculo")),
        c("newBeginning", "⚡", "Nuevo comienzo", "Termina cuando otra vida —otra casa, otro yo— acaba de empezar.", "Forma", listOf("umbral")),
        c("finalReveal", "⚡", "Revelación final", "La última imagen cambia el sentido de lo leído. Usar con cuidado: tiene que estar sembrada.", "Forma", listOf("giro"))
    )

    val endingStates = listOf(
        c("changed", "🌱", "Cambiado y de pie", "No es quien era. Puede seguir, con cicatriz y con más verdad.", "Cómo queda", listOf("arco"), signals = listOf(NarrativeSignal.GROWTH)),
        c("free", "🕊️", "Libre", "Soltó el vínculo, el cargo o la mentira. El aire es nuevo y un poco vacío.", "Cómo queda", listOf("salida"), signals = listOf(NarrativeSignal.FREEDOM)),
        c("responsible", "🎒", "Con una responsabilidad nueva", "Ganó un deber, no solo un premio. El final abre un trabajo.", "Cómo queda", listOf("cargo"), signals = listOf(NarrativeSignal.RESPONSIBILITY)),
        c("broken", "⚡", "Roto", "Aguantó hasta el final y quedó marcado. Sobrevive, no se recompone del todo.", "Cómo queda", listOf("herida"), signals = listOf(NarrativeSignal.LOSS)),
        c("alone", "🌑", "Solo", "Los otros no están, o ya no del mismo modo. La soledad es el paisaje.", "Cómo queda", listOf("ausencia"), signals = listOf(NarrativeSignal.LOSS)),
        c("reunited", "🤗", "Reencontrado", "Vuelve a alguien —o alguien vuelve a él— después del coste.", "Cómo queda", listOf("regreso"), signals = listOf(NarrativeSignal.BELONGING, NarrativeSignal.FAMILY)),
        c("stillSeeking", "⚡", "Sigue buscando", "El objetivo grande no se cerró. Cambia el modo de buscar, no el hambre.", "Cómo queda", listOf("camino")),
        c("atPeace", "⚡", "En paz", "No tiene todas las respuestas. Sí puede quedarse quieto un rato sin huir.", "Cómo queda", listOf("calma")),
        c("beginningAgain", "⚡", "Empieza otra vez", "El final es un primer día. Trae herramientas que al inicio no tenía.", "Cómo queda", listOf("reinicio"))
    )

    private fun to(
        bankId: String,
        choiceId: String,
        fit: FitKind = FitKind.NATURAL
    ) = ChoiceLink(ChoiceRef(bankId, choiceId), fit)

    private fun c(
        id: String,
        icon: String,
        title: String,
        description: String,
        category: String,
        tags: List<String> = emptyList(),
        relatedIds: List<String> = emptyList(),
        relatedBanks: List<String> = emptyList(),
        signals: List<NarrativeSignal> = emptyList(),
        links: List<ChoiceLink> = emptyList(),
        seats: List<NarrativeSeat> = emptyList()
    ) = GuideChoice(
        id = id,
        icon = icon,
        title = title,
        description = description,
        category = category,
        tags = tags,
        relatedIds = relatedIds,
        relatedBanks = relatedBanks,
        signals = signals,
        links = links,
        seats = seats
    )
}
