package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.data.model.IdeaSection

enum class IdeaCategory(
    val id: String,
    val emoji: String,
    val label: String,
    val description: String,
    val templateTitles: List<String>
) {
    SCENE(
        "scene",
        "🎬",
        "Escena",
        "Una situación concreta que podría formar parte de una historia.",
        listOf(
            "Lugar", "Momento", "Personajes", "Objetivo", "Conflicto",
            "Emoción / tono", "Qué ocurre", "Qué cambia", "Consecuencia",
            "Detalles visuales", "Diálogo"
        )
    ),
    CHARACTER(
        "character",
        "👤",
        "Personaje",
        "Una idea relacionada con un personaje concreto.",
        listOf(
            "Personalidad", "Objetivos", "Motivaciones", "Fortalezas", "Debilidades",
            "Miedos", "Conflictos", "Relaciones", "Arco potencial", "Detalles"
        )
    ),
    ARCHETYPE(
        "archetype",
        "🎭",
        "Arquetipo",
        "Un concepto de personaje reutilizable que puede servir como punto de partida.",
        listOf(
            "Rol narrativo", "Personalidad", "Características", "Motivaciones",
            "Fortalezas", "Debilidades", "Función narrativa", "Variaciones", "Inspiraciones"
        )
    ),
    PLOT(
        "plot",
        "📖",
        "Trama",
        "Una idea sobre acontecimientos, conflictos o desarrollo de una historia.",
        listOf(
            "Premisa", "Protagonista", "Objetivo", "Conflicto", "Obstáculos",
            "Desarrollo", "Punto de giro", "Clímax", "Resolución"
        )
    ),
    CONFLICT(
        "conflict",
        "⚔️",
        "Conflicto",
        "Una situación de oposición entre personajes, fuerzas o intereses.",
        listOf(
            "Participantes", "Causa", "Objetivos enfrentados", "Intereses",
            "Escalada", "Punto de ruptura", "Posibles consecuencias"
        )
    ),
    THEME(
        "theme",
        "🧠",
        "Tema",
        "Una idea, pregunta o concepto que podría explorarse en una historia.",
        listOf(
            "Concepto", "Pregunta central", "Ideas relacionadas", "Posturas posibles",
            "Contradicciones", "Cómo podría aparecer en una historia"
        )
    ),
    WORLD(
        "world",
        "🌎",
        "Mundo",
        "Ideas relacionadas con ambientación, reglas, sociedades, lugares, culturas, magia, tecnología, etc.",
        listOf(
            "Concepto", "Reglas", "Sociedad", "Historia", "Lugares",
            "Cultura", "Tecnología / magia", "Conflictos", "Detalles"
        )
    ),
    TWIST(
        "twist",
        "🔀",
        "Giro",
        "Una revelación, cambio de dirección o acontecimiento que modifica la interpretación de la historia.",
        listOf(
            "Situación inicial", "Revelación", "Preparación", "Momento de revelación",
            "Consecuencias", "Posibles pistas"
        )
    ),
    RELATION(
        "relation",
        "❤️",
        "Relación",
        "Una dinámica o vínculo interesante entre personajes.",
        listOf(
            "Personajes", "Tipo de relación", "Cómo comienza", "Dinámica",
            "Conflicto", "Evolución", "Punto de ruptura", "Resolución"
        )
    ),
    DIALOGUE(
        "dialogue",
        "💬",
        "Diálogo",
        "Una frase, intercambio o concepto relacionado con diálogo.",
        listOf(
            "Contexto", "Personajes", "Intención", "Tema", "Frase / diálogo", "Subtexto"
        )
    ),
    VISUAL(
        "visual",
        "🎨",
        "Visual",
        "Una idea visual, estética, imagen, composición o concepto que pueda inspirar una historia.",
        listOf(
            "Concepto", "Descripción", "Estética", "Elementos",
            "Composición", "Inspiraciones", "Uso narrativo"
        )
    ),
    FREE(
        "free",
        "💡",
        "Libre",
        "Una idea que no encaja en ninguna categoría concreta.",
        emptyList()
    );

    companion object {
        fun fromId(id: String): IdeaCategory =
            entries.find { it.id == id } ?: FREE
    }
}

enum class IdeaStatus(val id: String, val label: String) {
    IDEA("idea", "Idea"),
    DEVELOPING("developing", "En desarrollo"),
    USED("used", "Utilizada"),
    ARCHIVED("archived", "Archivada");

    companion object {
        fun fromId(id: String): IdeaStatus =
            entries.find { it.id == id } ?: IDEA
    }
}

enum class IdeaQuickFilter(val label: String) {
    ALL("Todas"),
    FAVORITES("Favoritas"),
    RECENT("Recientes"),
    DEVELOPING("En desarrollo"),
    ARCHIVED("Archivadas")
}

object IdeaTemplates {
    fun sectionsFor(
        category: IdeaCategory,
        ideaId: String,
        newId: () -> String
    ): List<IdeaSection> =
        category.templateTitles.mapIndexed { index, title ->
            IdeaSection(
                id = newId(),
                ideaId = ideaId,
                name = title,
                content = "",
                order = index,
                custom = false
            )
        }
}

object IdeaSections {
    fun addCustom(
        sections: List<IdeaSection>,
        ideaId: String,
        name: String,
        content: String,
        newId: () -> String
    ): List<IdeaSection> {
        val next = sections.toMutableList()
        next.add(
            IdeaSection(
                id = newId(),
                ideaId = ideaId,
                name = name.trim(),
                content = content,
                order = next.size,
                custom = true
            )
        )
        return reindex(next)
    }

    fun remove(sections: List<IdeaSection>, sectionId: String): List<IdeaSection> =
        reindex(sections.filter { it.id != sectionId })

    fun rename(sections: List<IdeaSection>, sectionId: String, name: String): List<IdeaSection> =
        sections.map { if (it.id == sectionId) it.copy(name = name) else it }

    fun updateContent(sections: List<IdeaSection>, sectionId: String, content: String): List<IdeaSection> =
        sections.map { if (it.id == sectionId) it.copy(content = content) else it }

    fun move(sections: List<IdeaSection>, sectionId: String, toIndex: Int): List<IdeaSection> {
        val ids = sections.map { it.id }
        val ordered = TemporalOrder.move(ids, sectionId, toIndex)
        val byId = sections.associateBy { it.id }
        return reindex(ordered.mapNotNull { byId[it] })
    }

    fun changeCategory(
        idea: Idea,
        category: IdeaCategory,
        newId: () -> String
    ): Idea {
        if (idea.category == category) return idea
        val existingNames = idea.sections.map { TextMatch.fold(it.name.trim()) }.toSet()
        val extras = category.templateTitles
            .filter { TextMatch.fold(it) !in existingNames }
            .mapIndexed { index, title ->
                IdeaSection(
                    id = newId(),
                    ideaId = idea.id,
                    name = title,
                    content = "",
                    order = idea.sections.size + index,
                    custom = false
                )
            }
        return idea.copy(category = category, sections = reindex(idea.sections + extras))
    }

    fun reindex(sections: List<IdeaSection>): List<IdeaSection> =
        sections.mapIndexed { index, section -> section.copy(order = index) }
}

object IdeaTags {
    fun normalize(raw: String): String? {
        val tag = raw.trim().removePrefix("#").trim()
        if (tag.isEmpty()) return null
        return tag
    }

    fun add(tags: List<String>, raw: String): List<String> {
        val tag = normalize(raw) ?: return tags
        val folded = TextMatch.fold(tag)
        if (tags.any { TextMatch.fold(it) == folded }) return tags
        return tags + tag
    }

    fun remove(tags: List<String>, raw: String): List<String> {
        val folded = TextMatch.fold(normalize(raw) ?: raw)
        return tags.filterNot { TextMatch.fold(it) == folded }
    }

    fun display(tag: String): String {
        val clean = tag.trim().removePrefix("#")
        return if (clean.isEmpty()) "" else "#$clean"
    }
}

data class IdeaFilters(
    val categories: Set<String> = emptySet(),
    val statuses: Set<String> = emptySet(),
    val favoriteOnly: Boolean = false,
    val tags: Set<String> = emptySet()
) {
    val isActive: Boolean get() = activeCount > 0

    val activeCount: Int
        get() = categories.size + statuses.size + (if (favoriteOnly) 1 else 0) + tags.size

    val chipLabel: String
        get() = if (!isActive) "Filtros" else "Filtros · $activeCount"

    fun matches(idea: Idea): Boolean {
        if (categories.isNotEmpty() && idea.category.id !in categories) return false
        if (statuses.isNotEmpty() && idea.status.id !in statuses) return false
        if (favoriteOnly && !idea.favorite) return false
        if (tags.isNotEmpty()) {
            val ideaTags = idea.tags.map { TextMatch.fold(it) }.toSet()
            if (tags.none { TextMatch.fold(it) in ideaTags }) return false
        }
        return true
    }

    fun apply(ideas: List<Idea>): List<Idea> =
        if (!isActive) ideas else ideas.filter { matches(it) }

    companion object {
        val NONE = IdeaFilters()
    }
}

object IdeaSearch {
    fun query(raw: String, ideas: List<Idea>): List<Idea> {
        val needle = raw.trim()
        if (needle.isEmpty()) return ideas
        return ideas.filter { matches(it, needle) }
    }

    fun matches(idea: Idea, needle: String): Boolean {
        if (TextMatch.contains(idea.title, needle)) return true
        if (TextMatch.contains(idea.description, needle)) return true
        if (TextMatch.contains(idea.category.label, needle)) return true
        if (TextMatch.contains(idea.category.id, needle)) return true
        if (idea.tags.any { TextMatch.contains(it, needle) || TextMatch.contains(IdeaTags.display(it), needle) }) {
            return true
        }
        return idea.sections.any { section ->
            TextMatch.contains(section.name, needle) || TextMatch.contains(section.content, needle)
        }
    }
}

object IdeaLibraryQuery {
    fun visible(
        ideas: List<Idea>,
        query: String,
        filters: IdeaFilters,
        quick: IdeaQuickFilter,
        now: Long = System.currentTimeMillis()
    ): List<Idea> {
        val searched = IdeaSearch.query(query, ideas)
        val filtered = filters.apply(searched)
        return when (quick) {
            IdeaQuickFilter.ALL -> filtered.sortedByDescending { it.updatedAt }
            IdeaQuickFilter.FAVORITES -> filtered.filter { it.favorite }.sortedByDescending { it.updatedAt }
            IdeaQuickFilter.RECENT -> filtered.sortedByDescending { it.updatedAt }
            IdeaQuickFilter.DEVELOPING ->
                filtered.filter { it.status == IdeaStatus.DEVELOPING }.sortedByDescending { it.updatedAt }
            IdeaQuickFilter.ARCHIVED ->
                filtered.filter { it.status == IdeaStatus.ARCHIVED }.sortedByDescending { it.updatedAt }
        }.also { now }
    }
}

object IdeaToNote {
    fun titleOf(idea: Idea): String =
        idea.title.trim().ifBlank { "Idea" }

    fun bodyOf(idea: Idea): String = buildString {
        val desc = idea.description.trim()
        if (desc.isNotEmpty()) {
            append(desc)
        }
        idea.sections.forEach { section ->
            val content = section.content.trim()
            val name = section.name.trim()
            if (name.isEmpty() && content.isEmpty()) return@forEach
            if (isNotEmpty()) append("\n\n")
            if (name.isNotEmpty()) append(name)
            if (content.isNotEmpty()) {
                if (name.isNotEmpty()) append('\n')
                append(content)
            }
        }
        if (idea.tags.isNotEmpty()) {
            if (isNotEmpty()) append("\n\n")
            append(idea.tags.joinToString(" ") { IdeaTags.display(it) })
        }
    }
}

data class IdeaSeed(
    val title: String,
    val description: String,
    val category: IdeaCategory,
    val tags: List<String> = emptyList()
)

object NoteCopyGuard {
    const val WINDOW_MS = 1_500L

    fun allow(
        lastNoteId: String?,
        lastProjectId: String?,
        lastAt: Long,
        noteId: String,
        projectId: String,
        now: Long
    ): Boolean {
        if (lastNoteId != noteId || lastProjectId != projectId) return true
        return now - lastAt >= WINDOW_MS
    }
}
