package com.shadow.storyvault.domain

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * Markup ligero almacenado en [developmentText]:
 * - **negrita**
 * - *cursiva*
 * - líneas que empiezan por "# " = encabezado
 * - líneas que empiezan por "- " = lista
 */
object Markup {
    fun toAnnotatedString(source: String): AnnotatedString = buildAnnotatedString {
        if (source.isEmpty()) return@buildAnnotatedString
        val lines = source.split('\n')
        lines.forEachIndexed { index, line ->
            when {
                line.startsWith("# ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp)) {
                        appendInlineMarkup(line.removePrefix("# "))
                    }
                }
                line.startsWith("- ") -> {
                    append("• ")
                    appendInlineMarkup(line.removePrefix("- "))
                }
                else -> appendInlineMarkup(line)
            }
            if (index != lines.lastIndex) append("\n")
        }
    }

    fun toPlainText(source: String): String {
        return source
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)"""), "$1")
            .lines()
            .joinToString("\n") { line ->
                when {
                    line.startsWith("# ") -> line.removePrefix("# ")
                    line.startsWith("- ") -> "• " + line.removePrefix("- ")
                    else -> line
                }
            }
    }

    data class Edit(val text: String, val selection: TextRange)

    fun wrapSelection(text: String, start: Int, end: Int, prefix: String, suffix: String = prefix): Edit {
        val safeStart = start.coerceIn(0, text.length)
        val safeEnd = end.coerceIn(safeStart, text.length)
        if (safeStart == safeEnd) {
            val next = text.substring(0, safeStart) + prefix + suffix + text.substring(safeEnd)
            val cursor = safeStart + prefix.length
            return Edit(next, TextRange(cursor))
        }
        val selected = text.substring(safeStart, safeEnd)
        val next = text.substring(0, safeStart) + prefix + selected + suffix + text.substring(safeEnd)
        val innerStart = safeStart + prefix.length
        return Edit(next, TextRange(innerStart, innerStart + selected.length))
    }

    fun toggleLinePrefix(text: String, cursor: Int, prefix: String): Edit {
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let {
            if (it == -1) 0 else it + 1
        }
        val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val removing = line.startsWith(prefix)
        val newLine = if (removing) line.removePrefix(prefix) else prefix + line
        val next = text.substring(0, lineStart) + newLine + text.substring(lineEnd)
        val newCursor = if (removing) {
            (cursor - prefix.length).coerceAtLeast(lineStart)
        } else {
            (cursor + prefix.length).coerceAtMost(lineStart + newLine.length)
        }
        return Edit(next, TextRange(newCursor))
    }

    private fun AnnotatedString.Builder.appendInlineMarkup(line: String) {
        val regex = Regex("""\*\*(.+?)\*\*|(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)""")
        var last = 0
        regex.findAll(line).forEach { match ->
            append(line.substring(last, match.range.first))
            val bold = match.groups[1]?.value
            val italic = match.groups[2]?.value
            when {
                bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
            }
            last = match.range.last + 1
        }
        append(line.substring(last))
    }
}
