package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Idea
import kotlin.random.Random

enum class MixerMode { MANUAL, RANDOM }

data class MixerCombo(
    val ideas: List<Idea>
) {
    val ids: Set<String> get() = signature(ideas)

    companion object {
        fun signature(ideas: Iterable<Idea>): Set<String> =
            ideas.map { it.id }.toSet()
    }
}

object IdeaMixer {
    const val MIN_COUNT = 2
    const val DEFAULT_COUNT = 3
    val COUNT_OPTIONS = listOf(2, 3, 4, 5)

    fun pickManual(ideas: List<Idea>, selectedIds: Set<String>): List<Idea> {
        if (selectedIds.isEmpty()) return emptyList()
        return ideas.filter { it.id in selectedIds }
    }

    fun canMixManual(selectedIds: Set<String>): Boolean =
        selectedIds.size >= MIN_COUNT

    fun canMixRandom(ideas: List<Idea>, preferredCategories: Set<IdeaCategory>): Boolean =
        poolFor(ideas, preferredCategories, MIN_COUNT).size >= MIN_COUNT

    fun pickRandom(
        ideas: List<Idea>,
        count: Int,
        preferredCategories: Set<IdeaCategory> = emptySet(),
        previousIds: Set<String>? = null,
        random: Random = Random.Default
    ): List<Idea> {
        val target = count.coerceAtLeast(MIN_COUNT)
        val pool = poolFor(ideas, preferredCategories, target)
        if (pool.size < MIN_COUNT) return emptyList()
        val take = target.coerceAtMost(pool.size)
        if (pool.size == take) return pool
        repeat(32) {
            val pick = pool.shuffled(random).take(take)
            if (previousIds == null || MixerCombo.signature(pick) != previousIds) {
                return pick
            }
        }
        return pool.shuffled(random).take(take)
    }

    fun displayTitle(idea: Idea): String =
        idea.title.trim().ifBlank { "Sin título" }

    fun relevantBody(idea: Idea): String = buildString {
        val desc = idea.description.trim()
        if (desc.isNotEmpty()) append(desc)
        idea.sections.forEach { section ->
            val content = section.content.trim()
            if (content.isEmpty()) return@forEach
            if (isNotEmpty()) append("\n")
            val name = section.name.trim()
            if (name.isNotEmpty()) {
                append(name)
                append('\n')
            }
            append(content)
        }
    }

    fun combinationLines(ideas: List<Idea>): List<String> =
        ideas.map { displayTitle(it) }

    fun toSeed(ideas: List<Idea>): IdeaSeed {
        val titles = combinationLines(ideas)
        val title = titles.joinToString(" + ").let { joined ->
            if (joined.length <= 80) joined else titles.first() + " + …"
        }
        val description = buildString {
            ideas.forEachIndexed { index, idea ->
                if (index > 0) append("\n\n")
                append(displayTitle(idea))
                append('\n')
                append("${idea.category.emoji} ${idea.category.label}")
                val body = relevantBody(idea)
                if (body.isNotEmpty()) {
                    append('\n')
                    append(body)
                }
            }
            if (isNotEmpty()) append("\n\n")
            append("Combinación")
            titles.forEach { line ->
                append('\n')
                append(line)
            }
        }
        val categories = ideas.map { it.category }.distinct()
        var tags = emptyList<String>()
        ideas.forEach { idea ->
            idea.tags.forEach { tag -> tags = IdeaTags.add(tags, tag) }
        }
        return IdeaSeed(
            title = title,
            description = description,
            category = if (categories.size == 1) categories.single() else IdeaCategory.FREE,
            tags = tags
        )
    }

    private fun poolFor(
        ideas: List<Idea>,
        preferredCategories: Set<IdeaCategory>,
        count: Int
    ): List<Idea> {
        if (ideas.isEmpty()) return emptyList()
        if (preferredCategories.isEmpty()) return ideas
        val preferred = ideas.filter { it.category in preferredCategories }
        if (preferred.isEmpty()) return ideas
        if (preferred.size >= count) return preferred
        val extra = ideas.filter { it.category !in preferredCategories }
        return preferred + extra
    }
}
