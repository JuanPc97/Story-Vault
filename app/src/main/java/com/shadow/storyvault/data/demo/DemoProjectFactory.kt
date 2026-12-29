package com.shadow.storyvault.data.demo

import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.SecretLink
import com.shadow.storyvault.domain.SecretKind
import com.shadow.storyvault.domain.SecretRole
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette

object DemoProjectFactory {

    suspend fun seed(repository: VaultRepository): String {
        val now = VaultRepository.now()
        val projectId = VaultRepository.newId()

        val act1 = Act(VaultRepository.newId(), projectId, "Acto I · Las campanas", 0)
        val act2 = Act(VaultRepository.newId(), projectId, "Acto II · El mercado", 1)
        val act3 = Act(VaultRepository.newId(), projectId, "Acto III · La última hora", 2)

        val main = StoryLine(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Historia principal",
            type = StoryLineKind.MAIN,
            order = 0,
            color = StoryLinePalette.colorAt(0),
            visible = true
        )
        val marinaArc = StoryLine(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Arco de Marina",
            type = StoryLineKind.CHARACTER_ARC,
            order = 1,
            color = StoryLinePalette.colorAt(1),
            visible = true
        )
        val mystery = StoryLine(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "El mercado de las horas",
            type = StoryLineKind.MYSTERY,
            order = 2,
            color = StoryLinePalette.colorAt(3),
            visible = true
        )

        val marina = Character(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Marina Soler",
            imagePath = null,
            age = "28",
            role = "Protagonista",
            description = "Relojera del barrio de las Tres Campanas. Oye un tañido que nadie más reconoce.",
            personality = "Precisa, obstinada, más valiente de lo que admite.",
            goal = "Recuperar las horas que el pueblo está perdiendo.",
            motivation = "Su hermano Leo desapareció el día en que los relojes se detuvieron.",
            fear = "Que el tiempo se la trague a ella también.",
            arc = "Pasa de medir la vida a habitarla.",
            notes = "Siempre lleva un destornillador de relojero en el bolsillo.",
            backstory = "Aprendió el oficio de un abuelo que nunca llegó tarde. Crió a Leo desde los diecinueve."
        )
        val nilo = Character(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Nilo Varga",
            imagePath = null,
            age = "45",
            role = "Aliado",
            description = "Farolero de la estación abandonada. Conoce atajos que no salen en ningún mapa.",
            personality = "Seco, leal a destiempo, humor negro.",
            goal = "Que nadie más venda su última hora.",
            motivation = "Él ya lo hizo una vez.",
            fear = "Volver a deberle algo a Sira.",
            arc = "De espectador a sacrificio consciente.",
            notes = "Nunca mira los relojes de frente.",
            backstory = "Vendió una hora a Sira para salvar a alguien. No recuerda a quién."
        )
        val sira = Character(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Sira",
            imagePath = null,
            age = "Desconocida",
            role = "Antagonista",
            description = "La que vende horas. Nadie recuerda haberla visto parpadear.",
            personality = "Cortés, inagotable, habla como si el trato ya estuviera cerrado.",
            goal = "Completar el reloj de tres campanas.",
            motivation = "El tiempo, para ella, es mercancía y religión.",
            fear = "Un silencio verdadero.",
            arc = "Se revela menos humana de lo que aparenta… o más.",
            notes = "Nunca usa verbos en pasado."
        )
        val leo = Character(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Leo Soler",
            imagePath = null,
            age = "11",
            role = "Catalizador",
            description = "Hermano pequeño de Marina. Desapareció entre la segunda y la tercera campana.",
            personality = "Curioso, rápido, colecciona sonidos.",
            goal = "Volver a casa antes de que anochezca.",
            motivation = "Quería oír la tercera campana de cerca.",
            fear = "Que Marina deje de buscarlo.",
            arc = "Su ausencia empuja toda la historia.",
            notes = "Lleva un silbato de tren pintado de azul."
        )

        val taller = Scenario(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Taller de Marina",
            description = "El taller de relojería en el barrio de las Tres Campanas. Huele a aceite y a metal caliente.",
            imagePath = null,
            createdAt = now,
            updatedAt = now
        )
        val estacion = Scenario(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Estación abandonada",
            description = "Andén vacío, faroles de Nilo, vías que ya no reciben trenes.",
            imagePath = null,
            createdAt = now,
            updatedAt = now
        )
        val mercado = Scenario(
            id = VaultRepository.newId(),
            projectId = projectId,
            name = "Mercado de las Horas",
            description = "Bajo las vías. Puestos de vidrio con horas embotelladas. Huele a cobre, lluvia y cera.",
            imagePath = null,
            createdAt = now,
            updatedAt = now
        )

        fun event(
            title: String,
            types: List<EventTypeKind>,
            category: EventCategory,
            importance: Importance,
            act: Act,
            lines: List<StoryLine>,
            chars: List<Character>,
            x: Float,
            y: Float,
            order: Int,
            summary: String,
            development: String,
            duration: DurationKind = DurationKind.INSTANT,
            start: Float? = null,
            end: Float? = null,
            scenario: Scenario? = null
        ) = Event(
            id = VaultRepository.newId(),
            projectId = projectId,
            title = title,
            summary = summary,
            developmentText = development,
            eventTypeIds = types.map { it.id },
            category = category,
            importance = importance,
            actId = act.id,
            storyLineIds = lines.map { it.id },
            characterIds = chars.map { it.id },
            canvasX = x * 2.3f,
            canvasY = y * 2.1f,
            temporalOrder = order,
            durationType = duration,
            durationStart = start,
            durationEnd = end,
            createdAt = now,
            updatedAt = now,
            scenarioId = scenario?.id
        )

        val e0 = event(
            title = "La tercera campana",
            types = listOf(EventTypeKind.INTRODUCTION, EventTypeKind.OMEN),
            category = EventCategory.NARRATIVE,
            importance = Importance.MEDIUM,
            act = act1,
            lines = listOf(main, marinaArc),
            chars = listOf(marina),
            x = 80f, y = 120f, order = 0,
            summary = "Marina repara un reloj de bolsillo y oye un tañido que no debería existir.",
            development = """
# Taller, anochecer
Marina sostiene el reloj abierto como si fuera un pájaro. El pueblo ya ha oído las dos campanas de siempre. Entonces llega la tercera.

*Nadie más levanta la cabeza.*

**Marina sí.**
            """.trimIndent(),
            scenario = taller
        )
        val e1 = event(
            title = "El farolero de la estación",
            types = listOf(EventTypeKind.FIRST_MEETING),
            category = EventCategory.CHARACTERS,
            importance = Importance.MEDIUM,
            act = act1,
            lines = listOf(main, marinaArc),
            chars = listOf(marina, nilo),
            x = 320f, y = 80f, order = 1,
            summary = "Marina encuentra a Nilo encendiendo faroles en una estación que ya no recibe trenes.",
            development = """
# Andén vacío
Nilo no pregunta qué busca. Le dice que si ha oído la tercera campana, ya es tarde para hacerse la sorda.

- Usted repara tiempo —dice—. Yo solo lo ilumino.
            """.trimIndent(),
            scenario = estacion
        )
        val e2 = event(
            title = "Faltan horas en el pueblo",
            types = listOf(EventTypeKind.MYSTERY, EventTypeKind.DISCOVERY),
            category = EventCategory.MYSTERY,
            importance = Importance.HIGH,
            act = act1,
            lines = listOf(main, mystery),
            chars = listOf(marina, nilo),
            x = 560f, y = 140f, order = 2,
            summary = "Los relojes públicos saltan minutos. La gente llega tarde a citas que no recuerda haber concertado.",
            development = """
Marina anota las anomalías en un cuaderno de engranajes. Siempre ocurre alrededor de las tres.

Nilo señala el silbato azul olvidado junto a la vía: **Leo estuvo aquí**.
            """.trimIndent()
        )
        val e3 = event(
            title = "Los relojes se detienen a las tres",
            types = listOf(EventTypeKind.REVELATION, EventTypeKind.CLUE),
            category = EventCategory.MYSTERY,
            importance = Importance.HIGH,
            act = act1,
            lines = listOf(mystery, main),
            chars = listOf(marina),
            x = 800f, y = 60f, order = 3,
            summary = "Durante un segundo entero, todos los relojes del barrio se paran a las 3:00.",
            development = """
# El segundo robado
Marina cuenta en voz alta. El mundo traga un segundo y lo esconde.

En el cristal de su taller aparece, empañada, una dirección: *Mercado de las Horas*.
            """.trimIndent()
        )
        val e4 = event(
            title = "Nilo se niega",
            types = listOf(EventTypeKind.ARGUMENT),
            category = EventCategory.DRAMA,
            importance = Importance.MEDIUM,
            act = act1,
            lines = listOf(marinaArc, main),
            chars = listOf(marina, nilo),
            x = 320f, y = 320f, order = 4,
            summary = "Marina pide que la lleve al mercado. Nilo cierra los faroles y le da la espalda.",
            development = """
- Yo ya pagué —dice Nilo—. Usted todavía tiene horas de sobra para perder.

Marina no se va. Se sienta en el andén hasta que el último farol se apaga.
            """.trimIndent()
        )
        val e5 = event(
            title = "Bajo la estación",
            types = listOf(EventTypeKind.NEW_PLACE, EventTypeKind.WORLDBUILDING),
            category = EventCategory.WORLD,
            importance = Importance.HIGH,
            act = act2,
            lines = listOf(main, mystery),
            chars = listOf(marina, nilo),
            x = 80f, y = 520f, order = 5,
            summary = "Nilo cede y los guía por un pasillo de cobre bajo las vías, hasta un mercado que huele a lluvia.",
            development = """
# El mercado
Puestos de vidrio con horas embotelladas. Gente que habla en susurros para no gastar el aliento.

Marina entiende que el tiempo aquí **se pesa**.
            """.trimIndent(),
            duration = DurationKind.SPAN,
            start = 5f,
            end = 7f,
            scenario = mercado
        )
        val e6 = event(
            title = "El pacto del farol",
            types = listOf(EventTypeKind.ALLIANCE),
            category = EventCategory.CHARACTERS,
            importance = Importance.MEDIUM,
            act = act2,
            lines = listOf(main, marinaArc),
            chars = listOf(marina, nilo),
            x = 400f, y = 500f, order = 6,
            summary = "Marina y Nilo acuerdan no vender ni una hora. Solo preguntar por Leo.",
            development = """
Se estrechan las manos sobre un mostrador de zinc.

- Si Sira ofrece un milagro —advierte Nilo— es que el precio ya está decidido.
            """.trimIndent()
        )
        val e7 = event(
            title = "Sira ofrece a Leo",
            types = listOf(EventTypeKind.BETRAYAL, EventTypeKind.CONFRONTATION),
            category = EventCategory.DRAMA,
            importance = Importance.CRITICAL,
            act = act2,
            lines = listOf(main, mystery, marinaArc),
            chars = listOf(marina, sira, leo),
            x = 680f, y = 540f, order = 7,
            summary = "Sira muestra a Leo detrás de un cristal de reloj. Lo devolverá a cambio de las horas restantes de Marina.",
            development = """
# El trato
Sira sonríe sin pasado.

*Te lo devuelvo entero*, dice. *Tú entrarás en el reloj en su lugar.*

Leo golpea el cristal con el silbato azul. Marina no responde todavía.
            """.trimIndent(),
            scenario = mercado
        )
        val e8 = event(
            title = "Huir por los pasillos",
            types = listOf(EventTypeKind.CHASE, EventTypeKind.ESCAPE),
            category = EventCategory.ACTION,
            importance = Importance.HIGH,
            act = act2,
            lines = listOf(main),
            chars = listOf(marina, nilo),
            x = 920f, y = 480f, order = 8,
            summary = "Rechazan el trato. Los vigilantes del mercado persiguen el sonido de los engranajes de Marina.",
            development = """
Corren entre puestos que se cierran como párpados. Nilo apaga faroles a su paso para borrar el camino.

Marina no suelta el destornillador.
            """.trimIndent(),
            duration = DurationKind.SPAN,
            start = 8f,
            end = 9.5f
        )
        val e9 = event(
            title = "La última hora de Nilo",
            types = listOf(EventTypeKind.SACRIFICE),
            category = EventCategory.DRAMA,
            importance = Importance.CRITICAL,
            act = act3,
            lines = listOf(main, marinaArc),
            chars = listOf(marina, nilo),
            x = 200f, y = 780f, order = 9,
            summary = "Nilo entrega la hora que le quedaba para abrir la sala del reloj de tres campanas.",
            development = """
# El pago
Nilo envejece un invierno en un suspiro. Le deja a Marina la llave del farol.

- Ahora sí mire el tiempo de frente —dice—. Y no lo venda.
            """.trimIndent()
        )
        val e10 = event(
            title = "Marina enfrenta a Sira",
            types = listOf(EventTypeKind.CLIMAX, EventTypeKind.CONFRONTATION),
            category = EventCategory.NARRATIVE,
            importance = Importance.CRITICAL,
            act = act3,
            lines = listOf(main, mystery),
            chars = listOf(marina, sira, leo),
            x = 520f, y = 800f, order = 10,
            summary = "Marina no paga con su vida: desarma el reloj de Sira y libera las horas embotelladas.",
            development = """
Usa el destornillador como si el mundo fuera un mecanismo que alguien montó mal.

**Las campanas suenan las tres juntas.** El cristal se abre. Leo respira.
            """.trimIndent()
        )
        val e11 = event(
            title = "Las campanas para todos",
            types = listOf(EventTypeKind.RESOLUTION),
            category = EventCategory.NARRATIVE,
            importance = Importance.HIGH,
            act = act3,
            lines = listOf(main),
            chars = listOf(marina, leo),
            x = 800f, y = 760f, order = 11,
            summary = "El pueblo oye por fin la tercera campana. Los relojes vuelven a caminar, un poco más despacio.",
            development = """
Marina y Leo cruzan el andén de la mano. Nadie vende horas esa tarde.

El farol de Nilo sigue encendido.
            """.trimIndent()
        )
        val e12 = event(
            title = "Dejar de contar",
            types = listOf(EventTypeKind.DEVELOPMENT, EventTypeKind.CHANGE),
            category = EventCategory.CHARACTERS,
            importance = Importance.LOW,
            act = act3,
            lines = listOf(marinaArc),
            chars = listOf(marina),
            x = 1040f, y = 820f, order = 12,
            summary = "Marina cierra el taller un día entero y no mira ningún reloj.",
            development = """
Camina sin destino. Por primera vez, el tiempo le parece un paisaje y no una deuda.
            """.trimIndent()
        )

        val events = listOf(e0, e1, e2, e3, e4, e5, e6, e7, e8, e9, e10, e11, e12)

        val notes = listOf(
            Note(
                id = VaultRepository.newId(),
                projectId = projectId,
                title = "¿Un idioma?",
                text = "Las campanas podrían ser un idioma, no una alarma. Cada tañido = una palabra que Sira no quiere que el pueblo aprenda.",
                canvasX = 184f,
                canvasY = 680f,
                createdAt = now,
                updatedAt = now
            ),
            Note(
                id = VaultRepository.newId(),
                projectId = projectId,
                title = "Olor del mercado",
                text = "Cobre, lluvia y cera. Evitar describirlo como 'mágico'. Es un mercado sucio que trafica con algo invisible.",
                canvasX = 1500f,
                canvasY = 690f,
                createdAt = now,
                updatedAt = now
            ),
            Note(
                id = VaultRepository.newId(),
                projectId = projectId,
                title = "Sira no parpadea",
                text = "Detalle para el clímax: Marina se da cuenta de que Sira no parpadea cuando miente. O nunca parpadea.",
                canvasX = null,
                canvasY = null,
                createdAt = now,
                updatedAt = now
            )
        )

        val connections = listOf(
            Connection(VaultRepository.newId(), projectId, e0.id, e2.id, ConnectionKind.CAUSAL),
            Connection(VaultRepository.newId(), projectId, e2.id, e3.id, ConnectionKind.CAUSAL),
            Connection(VaultRepository.newId(), projectId, e1.id, e4.id, ConnectionKind.GENERIC),
            Connection(VaultRepository.newId(), projectId, e4.id, e6.id, ConnectionKind.CAUSAL),
            Connection(VaultRepository.newId(), projectId, e5.id, e7.id, ConnectionKind.GENERIC),
            Connection(VaultRepository.newId(), projectId, e7.id, e8.id, ConnectionKind.CAUSAL),
            Connection(VaultRepository.newId(), projectId, e8.id, e9.id, ConnectionKind.CAUSAL),
            Connection(VaultRepository.newId(), projectId, e9.id, e10.id, ConnectionKind.CAUSAL)
        )

        val eventRelations = listOf(
            EventRelation(
                id = VaultRepository.newId(),
                projectId = projectId,
                sourceEventId = e0.id,
                targetEventId = e2.id,
                type = EventRelationType.CAUSE,
                label = null,
                createdAt = now
            ),
            EventRelation(
                id = VaultRepository.newId(),
                projectId = projectId,
                sourceEventId = e7.id,
                targetEventId = e8.id,
                type = EventRelationType.CONSEQUENCE,
                label = null,
                createdAt = now
            ),
            EventRelation(
                id = VaultRepository.newId(),
                projectId = projectId,
                sourceEventId = e5.id,
                targetEventId = e7.id,
                type = EventRelationType.CONTINUATION,
                label = null,
                createdAt = now
            ),
            EventRelation(
                id = VaultRepository.newId(),
                projectId = projectId,
                sourceEventId = e10.id,
                targetEventId = e11.id,
                type = EventRelationType.RESOLUTION,
                label = null,
                createdAt = now
            )
        )

        val relationships = listOf(
            CharacterRelationship(
                id = VaultRepository.newId(),
                projectId = projectId,
                characterAId = marina.id,
                characterBId = leo.id,
                type = "Hermanos",
                description = "Marina cuida de Leo desde que se fueron los padres."
            ),
            CharacterRelationship(
                id = VaultRepository.newId(),
                projectId = projectId,
                characterAId = marina.id,
                characterBId = nilo.id,
                type = "Aliados",
                description = "Confianza difícil, ganada a destiempo."
            ),
            CharacterRelationship(
                id = VaultRepository.newId(),
                projectId = projectId,
                characterAId = marina.id,
                characterBId = sira.id,
                type = "Enemigas",
                description = "Sira quiere las horas de Marina; Marina quiere a su hermano."
            )
        )
        val (_, withNilo, withSira) = relationships
        val stages = listOf(
            RelationshipStage(VaultRepository.newId(), withNilo.id, e1.id, "Desconocidos", "Él sabe más de lo que dice.", 0),
            RelationshipStage(VaultRepository.newId(), withNilo.id, e4.id, "Enfrentados", "Marina pide ayuda; él se niega.", 1),
            RelationshipStage(VaultRepository.newId(), withNilo.id, e6.id, "Cómplices", "Se estrechan la mano.", 2),
            RelationshipStage(VaultRepository.newId(), withNilo.id, e9.id, "En deuda", "Nilo paga con su última hora.", 3),
            RelationshipStage(VaultRepository.newId(), withSira.id, e7.id, "Trato sobre la mesa", "Sira pone precio a Leo.", 0)
        )
        val secrets = listOf(
            Secret(
                VaultRepository.newId(), projectId, "¿Dónde está Leo?",
                "Encerrado tras el cristal del reloj de Sira.", SecretKind.MYSTERY, now, now,
                listOf(
                    SecretLink(e2.id, SecretRole.CLUE, "El silbato azul junto a la vía"),
                    SecretLink(e3.id, SecretRole.CLUE, "La dirección en el cristal"),
                    SecretLink(e7.id, SecretRole.REVEAL)
                )
            ),
            Secret(
                VaultRepository.newId(), projectId, "El destornillador de Marina",
                "No es una manía: es lo que desmonta el reloj de Sira.", SecretKind.FORESHADOWING, now, now,
                listOf(SecretLink(e8.id, SecretRole.CLUE), SecretLink(e10.id, SecretRole.REVEAL))
            ),
            Secret(
                VaultRepository.newId(), projectId, "¿A quién salvó Nilo?",
                "", SecretKind.PROMISE, now, now, listOf(SecretLink(e4.id, SecretRole.CLUE, "«Yo ya pagué»"))
            )
        )

        val project = Project(
            id = projectId,
            name = "La estación de las tres campanas",
            imagePath = null,
            createdAt = now,
            updatedAt = now,
            synopsis = "En un pueblo que pierde minutos, una relojera oye una campana que nadie más reconoce y baja a buscar a su hermano al mercado donde se venden las horas."
        )

        repository.insertDemoBundle(
            project = project,
            actList = listOf(act1, act2, act3),
            lineList = listOf(main, marinaArc, mystery),
            characterList = listOf(marina, nilo, sira, leo),
            eventList = events,
            noteList = notes,
            connectionList = connections,
            relationshipList = relationships,
            scenarioList = listOf(taller, estacion, mercado),
            relationList = eventRelations,
            stageList = stages,
            secretList = secrets
        )
        return projectId
    }
}
