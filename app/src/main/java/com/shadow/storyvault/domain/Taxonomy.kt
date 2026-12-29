package com.shadow.storyvault.domain

enum class EventCategory(val id: String, val label: String) {
    DRAMA("drama", "Drama"),
    ACTION("accion", "Acción"),
    CHARACTERS("personajes", "Personajes"),
    ROMANCE("romance", "Romance"),
    MYSTERY("misterio", "Misterio"),
    COMEDY("comedia", "Comedia"),
    WORLD("mundo", "Mundo/Lore"),
    NARRATIVE("narrativa", "Narrativa");

    companion object {
        fun fromId(id: String): EventCategory =
            entries.find { it.id == id } ?: NARRATIVE
    }
}

enum class EventTypeGroup(val id: String, val label: String) {
    ACTION("action", "Acción"),
    DRAMA("drama", "Drama"),
    CHARACTERS("characters", "Personajes"),
    INFORMATION("information", "Información"),
    WORLD("world", "Mundo"),
    NARRATIVE("narrative", "Narrativa"),
    CUSTOM("custom", "Personalizado")
}

enum class EventTypeKind(
    val id: String,
    val label: String,
    val group: EventTypeGroup,
    val suggestedCategory: EventCategory
) {
    FIGHT("fight", "Lucha", EventTypeGroup.ACTION, EventCategory.ACTION),
    BATTLE("battle", "Batalla", EventTypeGroup.ACTION, EventCategory.ACTION),
    CHASE("chase", "Persecución", EventTypeGroup.ACTION, EventCategory.ACTION),
    ATTACK("attack", "Ataque", EventTypeGroup.ACTION, EventCategory.ACTION),
    DEFENSE("defense", "Defensa", EventTypeGroup.ACTION, EventCategory.ACTION),
    ESCAPE("escape", "Escape", EventTypeGroup.ACTION, EventCategory.ACTION),
    VICTORY("victory", "Victoria", EventTypeGroup.ACTION, EventCategory.ACTION),
    DEFEAT("defeat", "Derrota", EventTypeGroup.ACTION, EventCategory.ACTION),

    DEATH("death", "Muerte", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    LOSS("loss", "Pérdida", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    FAREWELL("farewell", "Despedida", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    ARGUMENT("argument", "Discusión", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    CONFRONTATION("confrontation", "Confrontación", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    BREAKUP("breakup", "Ruptura", EventTypeGroup.DRAMA, EventCategory.DRAMA),
    SACRIFICE("sacrifice", "Sacrificio", EventTypeGroup.DRAMA, EventCategory.DRAMA),

    FIRST_MEETING("first_meeting", "Primer encuentro", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),
    FRIENDSHIP("friendship", "Amistad", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),
    ROMANCE("romance", "Romance", EventTypeGroup.CHARACTERS, EventCategory.ROMANCE),
    RIVALRY("rivalry", "Rivalidad", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),
    ALLIANCE("alliance", "Alianza", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),
    BETRAYAL("betrayal", "Traición", EventTypeGroup.CHARACTERS, EventCategory.DRAMA),
    DEVELOPMENT("development", "Desarrollo", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),
    CHANGE("change", "Cambio", EventTypeGroup.CHARACTERS, EventCategory.CHARACTERS),

    REVELATION("revelation", "Revelación", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),
    DISCOVERY("discovery", "Descubrimiento", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),
    MYSTERY("mystery", "Misterio", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),
    CLUE("clue", "Pista", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),
    OMEN("omen", "Presagio", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),
    TWIST("twist", "Giro", EventTypeGroup.INFORMATION, EventCategory.MYSTERY),

    WORLDBUILDING("worldbuilding", "Worldbuilding", EventTypeGroup.WORLD, EventCategory.WORLD),
    NEW_PLACE("new_place", "Nuevo lugar", EventTypeGroup.WORLD, EventCategory.WORLD),
    NEW_CHARACTER("new_character", "Nuevo personaje", EventTypeGroup.WORLD, EventCategory.WORLD),
    HISTORICAL("historical", "Evento histórico", EventTypeGroup.WORLD, EventCategory.WORLD),
    POLITICAL("political", "Cambio político", EventTypeGroup.WORLD, EventCategory.WORLD),

    INTRODUCTION("introduction", "Introducción", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    INCIDENT("incident", "Incidente", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    OBSTACLE("obstacle", "Obstáculo", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    ESCALATION("escalation", "Escalada", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    CLIMAX("climax", "Clímax", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    RESOLUTION("resolution", "Resolución", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    FLASHBACK("flashback", "Flashback", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),
    TIME_SKIP("time_skip", "Salto temporal", EventTypeGroup.NARRATIVE, EventCategory.NARRATIVE),

    CUSTOM("custom", "Personalizado", EventTypeGroup.CUSTOM, EventCategory.NARRATIVE);

    companion object {
        fun fromId(id: String): EventTypeKind? = entries.find { it.id == id }

        fun fromIds(ids: List<String>): List<EventTypeKind> =
            ids.mapNotNull { fromId(it) }
    }
}

enum class Importance(val level: Int, val label: String) {
    VERY_LOW(1, "Muy baja"),
    LOW(2, "Baja"),
    MEDIUM(3, "Media"),
    HIGH(4, "Alta"),
    CRITICAL(5, "Crítica");

    companion object {
        fun fromLevel(level: Int): Importance =
            entries.find { it.level == level } ?: MEDIUM
    }
}

enum class DurationKind(val id: String, val label: String) {
    INSTANT("instant", "Instantáneo"),
    SPAN("span", "Con duración");

    companion object {
        fun fromId(id: String): DurationKind =
            entries.find { it.id == id } ?: INSTANT
    }
}

enum class StoryLineKind(val id: String, val label: String) {
    MAIN("main", "Historia principal"),
    CHARACTER_ARC("character_arc", "Arco de personaje"),
    ROMANCE("romance", "Romance"),
    VILLAIN("villain", "Villano"),
    MYSTERY("mystery", "Misterio"),
    CUSTOM("custom", "Personalizado");

    companion object {
        fun fromId(id: String): StoryLineKind =
            entries.find { it.id == id } ?: CUSTOM
    }
}

enum class ConnectionKind(val id: String, val label: String) {
    GENERIC("generic", "Genérica"),
    CAUSAL("causal", "Causal");

    companion object {
        fun fromId(id: String): ConnectionKind =
            entries.find { it.id == id } ?: GENERIC
    }
}

enum class EventRelationType(val id: String, val label: String) {
    CAUSE("causa", "Causa"),
    CONSEQUENCE("consecuencia", "Consecuencia"),
    CONTINUATION("continuacion", "Continuación"),
    CONFLICT("conflicto", "Conflicto"),
    RESOLUTION("resolucion", "Resolución"),
    FLASHBACK("flashback", "Flashback"),
    PARALLEL("paralelismo", "Paralelismo"),
    REFERENCE("referencia", "Referencia");

    companion object {
        fun fromId(id: String): EventRelationType =
            entries.find { it.id == id } ?: REFERENCE
    }
}

enum class ProjectStatus(val id: String, val label: String) {
    ACTIVE("active", "En curso"),
    PAUSED("paused", "En pausa"),
    FINISHED("finished", "Terminada");

    companion object {
        fun fromId(id: String?): ProjectStatus = entries.find { it.id == id } ?: ACTIVE
    }
}

enum class SecretKind(val id: String, val label: String, val hint: String) {
    MYSTERY("mystery", "Misterio", "Una pregunta que el lector quiere resolver."),
    FORESHADOWING("foreshadowing", "Anticipación", "Un detalle que cobrará sentido más tarde."),
    PROMISE("promise", "Promesa", "Algo que la historia se compromete a cumplir.");

    companion object {
        fun fromId(id: String): SecretKind = entries.find { it.id == id } ?: MYSTERY
    }
}

enum class SecretRole(val id: String, val label: String) {
    CLUE("clue", "Pista"),
    REVEAL("reveal", "Revelación");

    companion object {
        fun fromId(id: String): SecretRole = entries.find { it.id == id } ?: CLUE
    }
}

object StoryLinePalette {
    val defaultArgb: List<Long> = listOf(
        0xFF3D5A80,
        0xFF2A9D8F,
        0xFFE76F51,
        0xFF7B2D8E,
        0xFFC9A227,
        0xFF4C6A54,
        0xFFB56576,
        0xFF577590
    )

    fun colorAt(index: Int): Long = defaultArgb[index.mod(defaultArgb.size)]
}
