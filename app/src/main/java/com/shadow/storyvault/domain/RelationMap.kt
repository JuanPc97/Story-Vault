package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Matiz de una relación, deducido de la etiqueta libre que escribió el autor. */
enum class RelationTone(val label: String) {
    AFFINITY("Afinidad"),
    FAMILY("Familia"),
    ROMANCE("Romance"),
    CONFLICT("Conflicto"),
    OTHER("Otro vínculo");

    companion object {
        private val words = listOf(
            CONFLICT to listOf("enemi", "rival", "conflict", "odio", "odia", "antagon", "trai", "vengan", "host", "amenaz", "mied"),
            ROMANCE to listOf("pareja", "romance", "romant", "amante", "amor", "espos", "novi", "matrimon", "ex "),
            FAMILY to listOf("herman", "padre", "madre", "hij", "famil", "abuel", "prim", "tio", "tia", "sobrin", "gemel"),
            AFFINITY to listOf("alia", "amig", "amist", "mentor", "maestr", "aprendi", "compa", "leal", "protec", "confian", "socio")
        )

        fun of(type: String): RelationTone {
            val folded = TextMatch.fold(type.trim()) + " "
            return words.firstOrNull { (_, stems) ->
                stems.any { stem -> folded.split(' ', '/', '-', ',').any { (it + " ").startsWith(stem) } }
            }?.first ?: OTHER
        }
    }
}

object RelationMap {
    /** Etiquetas frecuentes para no obligar a escribir. El campo sigue siendo libre. */
    val suggestions = listOf(
        "Aliados", "Amistad", "Familia", "Pareja", "Mentor", "Rivales", "Enemigos", "Deuda", "Secreto compartido"
    )

    data class Point(val x: Float, val y: Float)

    /** Cuántos acontecimientos comparte cada pareja de personajes. Clave ordenada por id. */
    fun sharedScenes(events: List<Event>): Map<Pair<String, String>, Int> {
        val counts = HashMap<Pair<String, String>, Int>()
        events.forEach { event ->
            val cast = event.characterIds.distinct().sorted()
            for (i in cast.indices) for (j in i + 1 until cast.size) {
                counts.merge(cast[i] to cast[j], 1, Int::plus)
            }
        }
        return counts
    }

    /** Más allá de esta cantidad las caras se tapan y el mapa deja de decir nada. */
    const val MAP_LIMIT = 14

    /**
     * A quién dibujar cuando el elenco no cabe: con alguien señalado, esa persona y las más unidas a
     * ella; si no, las que tienen más vínculos. Pesa más lo que el autor declaró que coincidir en escena.
     */
    fun onMap(
        ids: List<String>,
        links: Set<Pair<String, String>>,
        shared: Map<Pair<String, String>, Int>,
        focus: String?,
        limit: Int = MAP_LIMIT
    ): List<String> {
        if (ids.size <= limit) return ids
        val declared = HashMap<String, Int>()
        val together = HashMap<String, Int>()
        fun count(into: HashMap<String, Int>, pair: Pair<String, String>, weight: Int) {
            val (a, b) = pair
            if (focus == null) { into.merge(a, weight, Int::plus); into.merge(b, weight, Int::plus) }
            else if (a == focus) into.merge(b, weight, Int::plus)
            else if (b == focus) into.merge(a, weight, Int::plus)
        }
        links.forEach { count(declared, it, 1) }
        shared.forEach { (pair, scenes) -> count(together, pair, scenes) }
        val ranked = ids.filter { it != focus && (focus == null || it in declared || it in together) }
            .sortedWith(compareByDescending<String> { declared[it] ?: 0 }.thenByDescending { together[it] ?: 0 }.thenBy { it })
        val chosen = (listOfNotNull(focus) + ranked).take(limit).toSet()
        return ids.filter { it in chosen }
    }

    fun pair(a: String, b: String): Pair<String, String> = if (a <= b) a to b else b to a

    /**
     * Coloca los personajes en un cuadrado 0..1. Parte de un círculo y deja que los vínculos
     * acerquen y los demás se aparten. Es determinista: el mismo elenco siempre se dibuja igual.
     */
    fun layout(ids: List<String>, links: List<Pair<String, String>>, iterations: Int = 160): Map<String, Point> {
        val n = ids.size
        if (n == 0) return emptyMap()
        if (n == 1) return mapOf(ids[0] to Point(0.5f, 0.5f))
        val index = ids.withIndex().associate { it.value to it.index }
        val degree = IntArray(n)
        val edges = links.mapNotNull { (a, b) ->
            val i = index[a] ?: return@mapNotNull null
            val j = index[b] ?: return@mapNotNull null
            if (i == j) null else { degree[i]++; degree[j]++; i to j }
        }.distinct()
        val x = DoubleArray(n)
        val y = DoubleArray(n)
        // Los más conectados empiezan más cerca del centro.
        val order = ids.indices.sortedWith(compareByDescending<Int> { degree[it] }.thenBy { ids[it] })
        order.forEachIndexed { rank, i ->
            val angle = 2 * PI * rank / n - PI / 2
            val radius = 0.28 + 0.18 * rank / n
            x[i] = 0.5 + radius * cos(angle)
            y[i] = 0.5 + radius * sin(angle)
        }
        val k = 0.9 / sqrt(n.toDouble())
        var heat = 0.09
        repeat(iterations) {
            val dx = DoubleArray(n)
            val dy = DoubleArray(n)
            for (i in 0 until n) for (j in i + 1 until n) {
                val vx = x[i] - x[j]
                val vy = y[i] - y[j]
                val d = max(0.01, sqrt(vx * vx + vy * vy))
                val f = k * k / d
                dx[i] += vx / d * f; dy[i] += vy / d * f
                dx[j] -= vx / d * f; dy[j] -= vy / d * f
            }
            edges.forEach { (i, j) ->
                val vx = x[i] - x[j]
                val vy = y[i] - y[j]
                val d = max(0.01, sqrt(vx * vx + vy * vy))
                val f = d * d / k
                dx[i] -= vx / d * f; dy[i] -= vy / d * f
                dx[j] += vx / d * f; dy[j] += vy / d * f
            }
            for (i in 0 until n) {
                val d = max(0.0001, sqrt(dx[i] * dx[i] + dy[i] * dy[i]))
                val step = minOf(d, heat)
                x[i] += dx[i] / d * step
                y[i] += dy[i] / d * step
            }
            heat = max(0.004, heat * 0.975)
        }
        fun normalize(v: DoubleArray) {
            val lo = v.min(); val span = v.max() - lo
            for (i in v.indices) v[i] = if (span < 0.001) 0.5 else (v[i] - lo) / span
        }
        normalize(x); normalize(y)
        separate(x, y, gap = 0.8 / sqrt(n.toDouble()))
        return ids.indices.associate { ids[it] to Point(x[it].toFloat(), y[it].toFloat()) }
    }

    /** Aparta, sin salir del cuadrado, a quienes hayan quedado tan juntos que se taparían. */
    private fun separate(x: DoubleArray, y: DoubleArray, gap: Double) {
        repeat(200) {
            var moved = false
            for (i in x.indices) for (j in i + 1 until x.size) {
                var vx = x[i] - x[j]
                var vy = y[i] - y[j]
                val d = sqrt(vx * vx + vy * vy)
                if (d >= gap) continue
                if (d < 0.0001) { vx = cos(i.toDouble()); vy = sin(i.toDouble()) } else { vx /= d; vy /= d }
                val push = (gap - d) / 2 + 0.001
                x[i] = (x[i] + vx * push).coerceIn(0.0, 1.0); y[i] = (y[i] + vy * push).coerceIn(0.0, 1.0)
                x[j] = (x[j] - vx * push).coerceIn(0.0, 1.0); y[j] = (y[j] - vy * push).coerceIn(0.0, 1.0)
                moved = true
            }
            if (!moved) return
        }
    }

    fun forCharacter(all: List<CharacterRelationship>, id: String): List<CharacterRelationship> =
        all.filter { it.characterAId == id || it.characterBId == id }

    fun other(rel: CharacterRelationship, id: String): String =
        if (rel.characterAId == id) rel.characterBId else rel.characterAId
}
