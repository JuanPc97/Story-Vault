package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.StoryLine

enum class ReviewArea(val label: String) {
    TIME("Tiempo y causas"),
    SECRETS("Pistas y revelaciones"),
    THREADS("Tramas"),
    CAST("Personajes y lugares"),
    WRITING("Por desarrollar")
}

sealed class ReviewTarget {
    data class OfEvent(val id: String) : ReviewTarget()
    data class OfCharacter(val id: String) : ReviewTarget()
    data class OfScenario(val id: String) : ReviewTarget()
    data class OfSecret(val id: String) : ReviewTarget()
    data object Timeline : ReviewTarget()
    data object Threads : ReviewTarget()
}

data class ReviewFinding(
    /** Estable entre sesiones: permite recordar lo que el autor ya dio por bueno. */
    val key: String,
    val area: ReviewArea,
    val title: String,
    val detail: String,
    val target: ReviewTarget,
    /** Contradicción objetiva en los datos, no una sugerencia de oficio. */
    val contradiction: Boolean = false
)

data class ReviewInput(
    val acts: List<Act>,
    val events: List<Event>,
    val storyLines: List<StoryLine>,
    val characters: List<Character>,
    val scenarios: List<Scenario>,
    val relations: List<EventRelation>,
    val connections: List<Connection>,
    val secrets: List<Secret>
)

/**
 * Lectura de continuidad: solo mira lo que el autor ya escribió y señala lo que no encaja o quedó
 * suelto. No propone trama ni puntúa la historia.
 */
object StoryReview {
    /** Con menos acontecimientos, casi todo «hueco» es simplemente una historia que empieza. */
    const val MIN_EVENTS_FOR_ABSENCE = 6

    fun analyze(input: ReviewInput): List<ReviewFinding> {
        val events = input.events.sortedWith(Event.NarrativeOrder)
        if (events.isEmpty()) return emptyList()
        val position = events.withIndex().associate { it.value.id to it.index }
        val byId = events.associateBy { it.id }
        return buildList {
            addAll(causes(input, position, byId))
            actOrder(input.acts, events)?.let(::add)
            addAll(secrets(input.secrets, position, byId))
            addAll(threads(input, events))
            addAll(cast(input, events))
            addAll(writing(events))
        }
    }

    private fun name(event: Event?) = "«${event?.title?.ifBlank { "Sin título" } ?: "Sin título"}»"

    private fun causes(
        input: ReviewInput,
        position: Map<String, Int>,
        byId: Map<String, Event>
    ): List<ReviewFinding> {
        val links = input.relations
            .filter { it.type == EventRelationType.CAUSE || it.type == EventRelationType.CONTINUATION }
            .map { Triple(it.sourceEventId, it.targetEventId, it.type == EventRelationType.CAUSE) } +
            input.connections
                .filter { it.type == ConnectionKind.CAUSAL }
                .map { Triple(it.sourceEventId, it.targetEventId, true) }
        return links.distinct().mapNotNull { (source, target, causal) ->
            val from = position[source] ?: return@mapNotNull null
            val to = position[target] ?: return@mapNotNull null
            if (from < to) return@mapNotNull null
            // Un salto atrás declarado explica el desorden: no es una contradicción.
            if (isFlashback(byId[source]) || isFlashback(byId[target])) return@mapNotNull null
            ReviewFinding(
                key = "cause:$source:$target",
                area = ReviewArea.TIME,
                title = if (causal) "La causa llega después del efecto" else "La continuación llega antes",
                detail = "${name(byId[source])} ${if (causal) "causa" else "continúa en"} ${name(byId[target])}, " +
                    "pero en la cronología ocurre después.",
                target = ReviewTarget.OfEvent(source),
                contradiction = true
            )
        }
    }

    private fun isFlashback(event: Event?) = event != null && EventTypeKind.FLASHBACK.id in event.eventTypeIds

    private fun actOrder(acts: List<Act>, events: List<Event>): ReviewFinding? {
        val rank = acts.sortedBy { it.order }.withIndex().associate { it.value.id to it.index }
        val ranks = events.map { rank[it.actId] }
        for (i in 1 until events.size) {
            val current = ranks[i] ?: continue
            val previous = ranks[i - 1] ?: continue
            if (current >= previous || isFlashback(events[i])) continue
            val actName = acts.firstOrNull { it.id == events[i].actId }?.name.orEmpty()
            return ReviewFinding(
                key = "act-order",
                area = ReviewArea.TIME,
                title = "Los actos se mezclan en la cronología",
                detail = "${name(events[i])} pertenece a $actName, pero va detrás de ${name(events[i - 1])}, " +
                    "que es de un acto posterior.",
                target = ReviewTarget.Timeline,
                contradiction = true
            )
        }
        return null
    }

    private fun secrets(
        secrets: List<Secret>,
        position: Map<String, Int>,
        byId: Map<String, Event>
    ): List<ReviewFinding> = secrets.mapNotNull { secret ->
        val title = "«${secret.title.ifBlank { "Sin título" }}»"
        val clues = secret.clueEventIds.mapNotNull { id -> position[id]?.let { id to it } }
        val reveal = secret.revealEventId?.let { id -> position[id] }
        val late = if (reveal != null) clues.filter { it.second > reveal } else emptyList()
        val (kind, headline, detail) = when {
            clues.isEmpty() && reveal == null ->
                Triple("empty", "$title no aparece en la historia", "No tiene ninguna pista ni revelación colocada.")
            reveal == null ->
                Triple("open", "$title sigue sin resolverse", "Hay ${count(clues.size, "pista", "pistas")} y ninguna revelación.")
            clues.isEmpty() ->
                Triple("unplanted", "$title se revela sin preparación", "Ninguna pista lo anticipa antes de ${name(byId[secret.revealEventId])}.")
            late.isNotEmpty() ->
                Triple("late", "$title tiene pistas tardías", "${name(byId[late.first().first])} da una pista cuando ya se ha revelado.")
            else -> return@mapNotNull null
        }
        ReviewFinding(
            key = "secret:$kind:${secret.id}",
            area = ReviewArea.SECRETS,
            title = headline,
            detail = detail,
            target = ReviewTarget.OfSecret(secret.id),
            contradiction = kind == "late"
        )
    }

    private fun threads(input: ReviewInput, events: List<Event>): List<ReviewFinding> {
        val lastAct = input.acts.maxByOrNull { it.order }?.id
        val reachedEnd = events.any { it.actId == lastAct } && input.acts.size > 1
        return input.storyLines.mapNotNull { line ->
            val own = events.filter { line.id in it.storyLineIds }
            when {
                own.isEmpty() && line.type != StoryLineKind.MAIN -> ReviewFinding(
                    key = "thread:empty:${line.id}",
                    area = ReviewArea.THREADS,
                    title = "«${line.name}» no tiene acontecimientos",
                    detail = "La trama existe, pero nada ocurre en ella.",
                    target = ReviewTarget.Threads
                )
                own.isNotEmpty() && reachedEnd && own.none { it.actId == lastAct } -> ReviewFinding(
                    key = "thread:open:${line.id}",
                    area = ReviewArea.THREADS,
                    title = "«${line.name}» no llega al último acto",
                    detail = "Su último acontecimiento es ${name(own.last())}.",
                    target = ReviewTarget.OfEvent(own.last().id)
                )
                else -> null
            }
        }
    }

    private fun cast(input: ReviewInput, events: List<Event>): List<ReviewFinding> = buildList {
        input.characters.forEach { character ->
            val who = character.name.ifBlank { "Personaje sin nombre" }
            val seen = events.indices.filter { character.id in events[it].characterIds }
            if (seen.isEmpty()) {
                add(
                    ReviewFinding(
                        key = "cast:unused:${character.id}",
                        area = ReviewArea.CAST,
                        title = "$who no aparece todavía",
                        detail = "Tiene ficha, pero no participa en ningún acontecimiento.",
                        target = ReviewTarget.OfCharacter(character.id)
                    )
                )
            } else {
                longestGap(seen, events.size)?.let { (after, length) ->
                    add(
                        ReviewFinding(
                            key = "cast:gap:${character.id}",
                            area = ReviewArea.CAST,
                            title = "$who desaparece un tiempo",
                            detail = "No está en ${count(length, "acontecimiento", "acontecimientos")} " +
                                "desde ${name(events[after])}.",
                            target = ReviewTarget.OfCharacter(character.id)
                        )
                    )
                }
            }
        }
        val used = events.mapNotNull { it.scenarioId }.toSet()
        input.scenarios.filter { it.id !in used }.forEach { place ->
            add(
                ReviewFinding(
                    key = "place:unused:${place.id}",
                    area = ReviewArea.CAST,
                    title = "${place.name.ifBlank { "Lugar sin nombre" }} no se usa",
                    detail = "Ningún acontecimiento ocurre en este lugar.",
                    target = ReviewTarget.OfScenario(place.id)
                )
            )
        }
    }

    /**
     * Hueco más largo tras la primera aparición (también hasta el final). Solo cuenta si el
     * personaje tiene peso (dos apariciones o más) y falta en más de un tercio de la historia.
     */
    private fun longestGap(seen: List<Int>, total: Int): Pair<Int, Int>? {
        if (total < MIN_EVENTS_FOR_ABSENCE || seen.size < 2) return null
        val best = (seen + total).zipWithNext { a, b -> a to (b - a - 1) }.maxBy { it.second }
        return best.takeIf { it.second >= 4 && it.second * 3 > total }
    }

    private fun writing(events: List<Event>): List<ReviewFinding> =
        events.filter { it.summary.isBlank() && it.developmentText.isBlank() }.map { event ->
            ReviewFinding(
                key = "blank:${event.id}",
                area = ReviewArea.WRITING,
                title = "${name(event)} está en blanco",
                detail = "Tiene título, pero no resumen ni desarrollo.",
                target = ReviewTarget.OfEvent(event.id)
            )
        }

    private fun count(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"
}
