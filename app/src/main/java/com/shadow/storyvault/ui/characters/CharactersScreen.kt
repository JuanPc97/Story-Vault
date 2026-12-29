package com.shadow.storyvault.ui.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.domain.TextMatch
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SearchField
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.StoredImage
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.initialsOf
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.scenarios.ScenariosScreen
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType

enum class CastSection(val label: String) { Characters("Personajes"), Relations("Vínculos"), Scenarios("Lugares") }

@Composable
fun CastScreen(
    projectId: String,
    section: CastSection,
    onSectionChange: (CastSection) -> Unit,
    characters: List<Character>,
    scenarios: List<Scenario>,
    relationships: List<CharacterRelationship>,
    stages: List<RelationshipStage>,
    events: List<Event>,
    onOpenCharacter: (String) -> Unit,
    onCreateCharacter: () -> Unit,
    onOpenScenario: (String) -> Unit,
    onCreateScenario: () -> Unit,
    onSaveRelationship: (CharacterRelationship, List<RelationshipStage>) -> Unit,
    onDeleteRelationship: (String) -> Unit,
    charactersGridState: LazyGridState = rememberLazyGridState(),
    scenariosGridState: LazyGridState = rememberLazyGridState()
) {
    Column(Modifier.fillMaxSize()) {
        Segmented(
            CastSection.entries.map { it to it.label }, section, onSectionChange,
            Modifier.padding(horizontal = AppDimens.spaceMd, vertical = 4.dp)
        )
        when (section) {
            CastSection.Characters -> CharactersScreen(characters, events, onOpenCharacter, onCreateCharacter, charactersGridState)
            CastSection.Relations -> RelationsScreen(
                characters, relationships, stages, events, projectId, onOpenCharacter,
                onSaveRelationship, onDeleteRelationship, onCreateCharacter
            )
            CastSection.Scenarios -> ScenariosScreen(scenarios, characters, events, onOpenScenario, onCreateScenario, scenariosGridState)
        }
    }
}

@Composable
fun CharactersScreen(
    characters: List<Character>,
    events: List<Event>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState()
) {
    if (characters.isEmpty()) {
        EmptyState(
            title = "Nadie en escena todavía",
            body = "Empieza por un nombre. Lo que quiere, lo que teme y a quién conoce puede venir después.",
            actionLabel = "Crear personaje", onAction = onCreate, modifier = Modifier.fillMaxSize()
        )
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val seen = remember(events) { events.flatMap { it.characterIds.distinct() }.groupingBy { it }.eachCount() }
    // Primero quienes más aparecen: son los que más se consultan.
    val shown = remember(characters, seen, query) {
        characters.filter { query.isBlank() || TextMatch.contains(it.name, query.trim()) || TextMatch.contains(it.role.orEmpty(), query.trim()) }
            .sortedWith(compareByDescending<Character> { seen[it.id] ?: 0 }.thenBy { TextMatch.fold(it.name) })
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp), state = gridState,
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            if (characters.size > 8) item(key = "buscar", span = { GridItemSpan(maxLineSpan) }) {
                SearchField(query, { query = it }, "Buscar por nombre o papel")
            }
            items(shown, key = { it.id }) { person ->
                VaultCard(Modifier.fillMaxWidth().animateItem(), onClick = { onOpen(person.id) }) {
                    Portrait(person, Modifier.fillMaxWidth().aspectRatio(1.15f))
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            person.name.ifBlank { "Sin nombre" }, style = StoryType.subtitle, maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val count = seen[person.id] ?: 0
                        Text(
                            listOfNotNull(
                                person.role?.ifBlank { null },
                                if (count == 0) "sin apariciones" else plural(count, "aparición", "apariciones")
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        CreateButton("Personaje", onCreate, Modifier.align(Alignment.BottomEnd).padding(AppDimens.spaceMd))
    }
}

/** Retrato grande: la imagen o, si no hay, las iniciales sobre su tinte. */
@Composable
fun Portrait(person: Character, modifier: Modifier = Modifier) {
    if (person.imagePath != null) {
        StoredImage(person.imagePath, "Retrato de ${person.name}", modifier, corner = 0.dp)
        return
    }
    val dark = LocalDarkTheme.current
    val dye = remember(person.id) { Dyes.of(person.id) }
    Box(modifier.background(dye.wash(dark)), contentAlignment = Alignment.Center) {
        Text(
            initialsOf(person.name), color = dye.onWash(dark),
            style = StoryType.display.copy(fontSize = 38.sp, lineHeight = 44.sp)
        )
    }
}
