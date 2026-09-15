package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.data.model.IdeaSection

data class LibraryBackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val ideas: List<Idea>
) {
    companion object {
        const val FORMAT = "storyvault-library"
        const val VERSION = 1
        const val EXTENSION = "storyvault"
    }
}

data class LibraryImportResult(
    val imported: List<Idea>,
    val skippedDuplicates: Int,
    val remappedIds: Int
)

object LibraryBackup {
    fun encode(file: LibraryBackupFile): String = buildString {
        append('{')
        appendJsonField("format", file.format)
        append(',')
        append("\"version\":").append(file.version)
        append(',')
        append("\"exportedAt\":").append(file.exportedAt)
        append(',')
        append("\"ideas\":[")
        file.ideas.forEachIndexed { index, idea ->
            if (index > 0) append(',')
            appendIdea(idea)
        }
        append(']')
        append('}')
    }

    fun decode(raw: String): LibraryBackupFile? {
        val root = JsonLite.parseObject(raw.trim()) ?: return null
        val format = root.string("format") ?: return null
        if (format != LibraryBackupFile.FORMAT) return null
        val version = root.int("version") ?: return null
        if (version < 1) return null
        val exportedAt = root.long("exportedAt") ?: 0L
        val ideas = root.array("ideas").orEmpty().mapNotNull { parseIdea(it) }
        return LibraryBackupFile(format, version, exportedAt, ideas)
    }

    fun merge(
        existing: List<Idea>,
        incoming: List<Idea>,
        newId: () -> String,
        now: Long
    ): LibraryImportResult {
        val existingIds = existing.map { it.id }.toMutableSet()
        val fingerprints = existing.map { fingerprint(it) }.toMutableSet()
        val imported = mutableListOf<Idea>()
        var skipped = 0
        var remapped = 0
        incoming.forEach { idea ->
            val print = fingerprint(idea)
            if (print in fingerprints) {
                skipped++
                return@forEach
            }
            var id = idea.id.ifBlank { newId() }
            if (id in existingIds) {
                id = newId()
                remapped++
            }
            existingIds.add(id)
            fingerprints.add(print)
            val sections = idea.sections.map { section ->
                section.copy(id = newId(), ideaId = id)
            }
            imported.add(
                idea.copy(
                    id = id,
                    sections = IdeaSections.reindex(sections),
                    createdAt = if (idea.createdAt > 0) idea.createdAt else now,
                    updatedAt = if (idea.updatedAt > 0) idea.updatedAt else now
                )
            )
        }
        return LibraryImportResult(imported, skipped, remapped)
    }

    fun fingerprint(idea: Idea): String {
        val body = buildString {
            append(TextMatch.fold(idea.title.trim()))
            append('|')
            append(idea.category.id)
            append('|')
            append(TextMatch.fold(idea.description.trim()))
            idea.sections.sortedBy { it.order }.forEach { section ->
                append('|')
                append(TextMatch.fold(section.name.trim()))
                append('=')
                append(TextMatch.fold(section.content.trim()))
            }
        }
        return body
    }

    private fun StringBuilder.appendIdea(idea: Idea) {
        append('{')
        appendJsonField("id", idea.id)
        append(',')
        appendJsonField("title", idea.title)
        append(',')
        appendJsonField("description", idea.description)
        append(',')
        appendJsonField("category", idea.category.id)
        append(',')
        appendJsonField("status", idea.status.id)
        append(',')
        append("\"favorite\":").append(idea.favorite)
        append(',')
        append("\"tags\":[")
        idea.tags.forEachIndexed { index, tag ->
            if (index > 0) append(',')
            append('"').append(JsonLite.escape(tag)).append('"')
        }
        append(']')
        append(',')
        append("\"createdAt\":").append(idea.createdAt)
        append(',')
        append("\"updatedAt\":").append(idea.updatedAt)
        append(',')
        append("\"sections\":[")
        idea.sections.forEachIndexed { index, section ->
            if (index > 0) append(',')
            append('{')
            appendJsonField("id", section.id)
            append(',')
            appendJsonField("name", section.name)
            append(',')
            appendJsonField("content", section.content)
            append(',')
            append("\"order\":").append(section.order)
            append(',')
            append("\"custom\":").append(section.custom)
            append('}')
        }
        append(']')
        append('}')
    }

    private fun StringBuilder.appendJsonField(key: String, value: String) {
        append('"').append(key).append("\":\"").append(JsonLite.escape(value)).append('"')
    }

    private fun parseIdea(obj: JsonLite.Obj): Idea? {
        val id = obj.string("id") ?: return null
        val sections = obj.array("sections").orEmpty().mapIndexed { index, section ->
            IdeaSection(
                id = section.string("id").orEmpty(),
                ideaId = id,
                name = section.string("name").orEmpty(),
                content = section.string("content").orEmpty(),
                order = section.int("order") ?: index,
                custom = section.bool("custom") ?: true
            )
        }
        return Idea(
            id = id,
            title = obj.string("title").orEmpty(),
            description = obj.string("description").orEmpty(),
            category = IdeaCategory.fromId(obj.string("category").orEmpty()),
            status = IdeaStatus.fromId(obj.string("status").orEmpty()),
            favorite = obj.bool("favorite") ?: false,
            tags = obj.stringList("tags"),
            createdAt = obj.long("createdAt") ?: 0L,
            updatedAt = obj.long("updatedAt") ?: 0L,
            sections = IdeaSections.reindex(sections)
        )
    }
}

/**
 * Parser JSON mínimo para copias de la biblioteca. Evita una librería extra
 * y permite tests unitarios en JVM.
 */
object JsonLite {
    fun escape(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    fun parseObject(raw: String): Obj? {
        val parser = Parser(raw)
        return parser.parseValue() as? Obj
    }

    data class Obj(val values: Map<String, Any?>) {
        fun string(key: String): String? = values[key] as? String
        fun int(key: String): Int? = number(key)?.toInt()
        fun long(key: String): Long? = number(key)?.toLong()
        fun bool(key: String): Boolean? = values[key] as? Boolean
        fun array(key: String): List<Obj>? {
            val raw = values[key] as? List<*> ?: return null
            return raw.mapNotNull { it as? Obj }
        }

        fun stringList(key: String): List<String> {
            val raw = values[key] as? List<*> ?: return emptyList()
            return raw.mapNotNull { it as? String }
        }

        private fun number(key: String): Double? = when (val value = values[key]) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            else -> null
        }
    }

    private class Parser(private val text: String) {
        private var i = 0

        fun parseValue(): Any? {
            skipWs()
            if (i >= text.length) return null
            return when (text[i]) {
                '{' -> parseObj()
                '[' -> parseArr()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> parseNumber()
            }
        }

        private fun parseObj(): Obj {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (peek() == '}') {
                i++
                return Obj(map)
            }
            while (i < text.length) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                map[key] = parseValue()
                skipWs()
                when (peek()) {
                    ',' -> i++
                    '}' -> {
                        i++
                        return Obj(map)
                    }
                    else -> return Obj(map)
                }
            }
            return Obj(map)
        }

        private fun parseArr(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWs()
            if (peek() == ']') {
                i++
                return list
            }
            while (i < text.length) {
                list.add(parseValue())
                skipWs()
                when (peek()) {
                    ',' -> i++
                    ']' -> {
                        i++
                        return list
                    }
                    else -> return list
                }
            }
            return list
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (i < text.length) {
                val ch = text[i++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (i >= text.length) return out.toString()
                        when (val next = text[i++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                val hex = text.substring(i, (i + 4).coerceAtMost(text.length))
                                i += hex.length
                                hex.toIntOrNull(16)?.toChar()?.let { out.append(it) }
                            }
                            else -> out.append(next)
                        }
                    }
                    else -> out.append(ch)
                }
            }
            return out.toString()
        }

        private fun parseNumber(): Double? {
            val start = i
            if (peek() == '-') i++
            while (i < text.length && (text[i].isDigit() || text[i] == '.')) i++
            return text.substring(start, i).toDoubleOrNull()
        }

        private fun parseLiteral(token: String, value: Any?): Any? {
            if (text.startsWith(token, i)) {
                i += token.length
                return value
            }
            return null
        }

        private fun skipWs() {
            while (i < text.length && text[i].isWhitespace()) i++
        }

        private fun peek(): Char? = text.getOrNull(i)

        private fun expect(ch: Char) {
            skipWs()
            if (peek() == ch) i++
        }
    }
}
