package com.shadow.storyvault.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.Markup
import com.shadow.storyvault.domain.ProjectSearchResults
import com.shadow.storyvault.domain.TextMatch
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SearchField
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.overview.RowIcon
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun SearchScreen(
    query: String,
    results: ProjectSearchResults,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenScenario: (String) -> Unit,
    onOpenNote: (String) -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val needle = query.trim()
    Scaffold(topBar = { VaultTopBar("Buscar", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            SearchField(
                query, onQueryChange, "Palabra, nombre o frase",
                Modifier.padding(horizontal = AppDimens.spaceMd).focusRequester(focus)
            )
            when {
                needle.isEmpty() -> EmptyState(
                    "Busca en toda la historia",
                    "En los textos de los acontecimientos, las fichas, los lugares y las notas.", modifier = Modifier.weight(1f)
                )
                results.isEmpty && results.query != needle -> Unit
                results.isEmpty -> EmptyState(
                    "Sin rastro de «$needle»", "Prueba con menos letras; no importan los acentos.", modifier = Modifier.weight(1f)
                )
                else -> LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 32.dp)) {
                    section("Acontecimientos", results.events, { it.id }) { e ->
                        VaultRow(
                            e.title.ifBlank { "Sin título" }, authored = true,
                            subtitle = excerpt(needle, e.summary, Markup.toAnnotatedString(e.developmentText).text),
                            leading = { EventBadge(e, size = 34.dp) }, onClick = { onOpenEvent(e.id) }
                        )
                    }
                    section("Personajes", results.characters, { it.id }) { c ->
                        VaultRow(
                            c.name.ifBlank { "Sin nombre" }, authored = true,
                            subtitle = excerpt(needle, c.role.orEmpty(), c.description, c.backstory, c.notes),
                            leading = { PersonAvatar(c.id, c.name, c.imagePath, size = 34.dp) }, onClick = { onOpenCharacter(c.id) }
                        )
                    }
                    section("Lugares", results.scenarios, { it.id }) { p ->
                        VaultRow(
                            p.name.ifBlank { "Sin nombre" }, authored = true, subtitle = excerpt(needle, p.description),
                            leading = { RowIcon(Icons.Outlined.Place) }, onClick = { onOpenScenario(p.id) }
                        )
                    }
                    section("Notas", results.notes, { it.id }) { n ->
                        VaultRow(
                            n.title?.ifBlank { null } ?: n.text.lineSequence().first().ifBlank { "Nota" }, authored = true,
                            subtitle = excerpt(needle, n.text), leading = { RowIcon(Icons.AutoMirrored.Outlined.Notes) },
                            onClick = { onOpenNote(n.id) }
                        )
                    }
                }
            }
        }
    }
}

private fun <T> LazyListScope.section(title: String, list: List<T>, id: (T) -> String, row: @Composable (T) -> Unit) {
    if (list.isEmpty()) return
    item(key = title) { SectionHeader(title, Modifier.padding(start = AppDimens.spaceMd, end = AppDimens.spaceMd, top = 12.dp), count = list.size) }
    items(list, key = { title + id(it) }) { row(it) }
}

/** El trozo donde está lo buscado; si no está en el cuerpo, el principio. */
internal fun excerpt(needle: String, vararg texts: String): String {
    val target = TextMatch.fold(needle)
    texts.forEach { raw ->
        val text = raw.replace('\n', ' ').trim()
        val folded = TextMatch.fold(text)
        // Quitar acentos podría cambiar la longitud; en ese caso la posición no sirve.
        val at = if (folded.length == text.length) folded.indexOf(target) else -1
        if (at >= 0) {
            val from = if (at < 36) 0 else text.indexOf(' ', at - 30).let { if (it < 0 || it > at) at else it + 1 }
            return (if (from > 0) "…" else "") + text.substring(from)
        }
    }
    return texts.firstOrNull { it.isNotBlank() }?.replace('\n', ' ')?.trim().orEmpty()
}
