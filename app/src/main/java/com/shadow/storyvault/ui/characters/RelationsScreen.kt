package com.shadow.storyvault.ui.characters

import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.RelationMap
import com.shadow.storyvault.domain.RelationTone
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType

@Composable
fun RelationTone.color(): Color {
    val dark = LocalDarkTheme.current
    return when (this) {
        RelationTone.AFFINITY -> Dyes.all[2].ink(dark)
        RelationTone.FAMILY -> Dyes.all[3].ink(dark)
        RelationTone.ROMANCE -> Dyes.all[4].ink(dark)
        RelationTone.CONFLICT -> Dyes.all[1].ink(dark)
        RelationTone.OTHER -> Dyes.all[7].ink(dark)
    }
}

/** Quién conoce a quién. El mapa orienta; la lista de debajo dice lo mismo con palabras. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationsScreen(
    characters: List<Character>,
    relationships: List<CharacterRelationship>,
    stages: List<RelationshipStage>,
    events: List<Event>,
    projectId: String,
    onOpenCharacter: (String) -> Unit,
    onSave: (CharacterRelationship, List<RelationshipStage>) -> Unit,
    onDelete: (String) -> Unit,
    onCreateCharacter: () -> Unit
) {
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<CharacterRelationship?>(null) }
    var searching by remember { mutableStateOf(false) }
    val byId = remember(characters) { characters.associateBy { it.id } }
    val shared = remember(events) { RelationMap.sharedScenes(events) }
    val stagesBy = remember(stages) { stages.groupBy { it.relationshipId } }

    if (characters.size < 2) {
        EmptyState(
            title = "Hacen falta dos",
            body = "Cuando haya al menos dos personajes, aquí verás quién conoce a quién y qué los une.",
            actionLabel = "Crear personaje", onAction = onCreateCharacter, modifier = Modifier.fillMaxSize()
        )
        return
    }
    val visible = relationships.filter { focus == null || it.characterAId == focus || it.characterBId == focus }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "mapa") {
                RelationsMap(characters, relationships, shared, focus) { focus = if (focus == it) null else it }
            }
            if (characters.size > RelationMap.MAP_LIMIT) item(key = "quienes") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (focus == null) "Las ${RelationMap.MAP_LIMIT} personas con más vínculos, de ${characters.size}."
                        else "Solo quienes están más cerca de ${byId[focus]?.name.orEmpty()}.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { if (focus == null) searching = true else focus = null }) {
                        Text(if (focus == null) "Señalar a alguien" else "Ver el conjunto")
                    }
                }
            }
            item(key = "leyenda") {
                FlowRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    relationships.map { RelationTone.of(it.type) }.distinct().sorted().forEach { tone ->
                        LegendItem(tone.label, tone.color(), tone == RelationTone.CONFLICT)
                    }
                    if (shared.isNotEmpty()) LegendItem("Coinciden, sin vínculo", MaterialTheme.colorScheme.outline, true)
                }
            }
            item(key = "cabecera") {
                val name = byId[focus]?.name
                SectionHeader(
                    if (name == null) "Vínculos" else "Vínculos de $name", Modifier.padding(top = 8.dp), count = visible.size,
                    actionLabel = if (focus != null) "Abrir ficha" else null, onAction = { focus?.let(onOpenCharacter) }
                )
            }
            if (visible.isEmpty()) item(key = "nada") {
                Text(
                    if (focus == null) "Todavía no hay ninguno. Añade el primero con el botón." else "Aún no tiene vínculos.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(visible, key = { it.id }) { rel ->
                RelationshipCard(
                    rel, byId[rel.characterAId], byId[rel.characterBId], stagesBy[rel.id].orEmpty(),
                    shared[RelationMap.pair(rel.characterAId, rel.characterBId)] ?: 0, { editing = rel }, Modifier.animateItem()
                )
            }
        }
        CreateButton("Vínculo", {
            val from = focus ?: characters.first().id
            editing = CharacterRelationship(VaultRepository.newId(), projectId, from, "", "", null)
        }, Modifier.align(Alignment.BottomEnd).padding(AppDimens.spaceMd))
    }
    if (searching) PickFirst(characters, "¿A quién?", { focus = it; searching = false }) { searching = false }
    editing?.let { rel ->
        val isNew = relationships.none { it.id == rel.id }
        // Sin nadie señalado en el mapa, hay que elegir también el primero.
        if (isNew && focus == null && rel.characterBId.isEmpty()) PickFirst(
            characters, "¿De quién?", { editing = rel.copy(characterAId = it); focus = it }, { editing = null }
        ) else RelationshipSheet(
            rel, stagesBy[rel.id].orEmpty(), isNew, characters, events,
            onSave = { r, s -> onSave(r, s); editing = null },
            onDelete = { onDelete(rel.id); editing = null },
            onDismiss = { editing = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickFirst(characters: List<Character>, title: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    VaultSheet(title, onDismiss) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            characters.forEach { PersonChip(it, false) { onPick(it.id) } }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color, dashed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(22.dp).height(6.dp)) {
            drawLine(
                color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.5.dp.toPx(), StrokeCap.Round,
                if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null
            )
        }
        Text(label, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RelationsMap(
    all: List<Character>,
    relationships: List<CharacterRelationship>,
    shared: Map<Pair<String, String>, Int>,
    focus: String?,
    onFocus: (String) -> Unit
) {
    val explicit = remember(relationships) { relationships.map { RelationMap.pair(it.characterAId, it.characterBId) }.toSet() }
    val whole = all.size <= RelationMap.MAP_LIMIT
    val ids = remember(all, explicit, shared, if (whole) null else focus) { RelationMap.onMap(all.map { it.id }, explicit, shared, focus) }
    val characters = remember(all, ids) { ids.toSet().let { shown -> all.filter { it.id in shown } } }
    val points = remember(ids, explicit) { RelationMap.layout(ids, explicit.toList()) }
    val near = remember(focus, relationships, shared) {
        if (focus == null) null else buildSet<String> {
            add(focus)
            relationships.forEach { if (it.characterAId == focus) add(it.characterBId) else if (it.characterBId == focus) add(it.characterAId) }
            shared.keys.forEach { (a, b) -> if (a == focus) add(b) else if (b == focus) add(a) }
        }
    }
    val lines = relationships.map { Triple(it, RelationTone.of(it.type), RelationTone.of(it.type).color()) }
    val faint = MaterialTheme.colorScheme.outline
    val node = if (characters.size > 9) 44.dp else 52.dp
    VaultCard(Modifier.fillMaxWidth().widthIn(max = 760.dp).padding(top = 4.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(if (characters.size > 9) 420.dp else 340.dp)) {
            val slot = 84.dp
            val w = maxWidth - slot
            val h = maxHeight - node - 34.dp
            fun x(id: String) = slot / 2 + w * (points[id]?.x ?: 0.5f)
            fun y(id: String) = 8.dp + node / 2 + h * (points[id]?.y ?: 0.5f)
            Canvas(Modifier.fillMaxSize()) {
                fun at(id: String) = Offset(x(id).toPx(), y(id).toPx())
                val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                shared.forEach { (pair, _) ->
                    val (a, b) = pair
                    if (pair in explicit || a !in points || b !in points) return@forEach
                    val on = focus == null || a == focus || b == focus
                    drawLine(faint.copy(alpha = if (on) 0.6f else 0.12f), at(a), at(b), 1.dp.toPx(), pathEffect = dash)
                }
                lines.forEach { (rel, tone, color) ->
                    if (rel.characterAId !in points || rel.characterBId !in points) return@forEach
                    val on = focus == null || rel.characterAId == focus || rel.characterBId == focus
                    val scenes = shared[RelationMap.pair(rel.characterAId, rel.characterBId)] ?: 0
                    drawLine(
                        color.copy(alpha = if (on) 1f else 0.15f), at(rel.characterAId), at(rel.characterBId),
                        (2f + scenes.coerceAtMost(8) * 0.45f).dp.toPx(), StrokeCap.Round,
                        if (tone == RelationTone.CONFLICT) dash else null
                    )
                }
            }
            // Con alguien señalado, cada hilo dice qué es.
            if (focus != null) lines.filter { (rel) -> (rel.characterAId == focus || rel.characterBId == focus) && rel.characterAId in points && rel.characterBId in points }.forEach { (rel, _, color) ->
                val mx = (x(rel.characterAId) + x(rel.characterBId)) / 2
                val my = (y(rel.characterAId) + y(rel.characterBId)) / 2
                Surface(
                    Modifier.offset(mx - 50.dp, my - 10.dp).width(100.dp), color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            rel.type, maxLines = 1, overflow = TextOverflow.Ellipsis, color = color,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            characters.forEach { person ->
                val on = near == null || person.id in near
                val name = person.name.ifBlank { "Sin nombre" }
                Column(
                    Modifier.offset(x(person.id) - slot / 2, y(person.id) - node / 2).width(slot)
                        .alpha(if (on) 1f else 0.35f)
                        .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Señalar") { onFocus(person.id) }
                        .semantics(mergeDescendants = true) { contentDescription = name; selected = focus == person.id },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(
                            if (focus == person.id) 3.dp else 2.dp,
                            if (focus == person.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        )
                    ) { PersonAvatar(person.id, person.name, person.imagePath, size = node) }
                    Text(
                        name.substringBefore(' '), style = StoryType.small, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RelationshipCard(
    rel: CharacterRelationship,
    a: Character?,
    b: Character?,
    stages: List<RelationshipStage>,
    scenes: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** En la ficha de alguien basta con enseñar al otro. */
    from: String? = null
) {
    val tone = RelationTone.of(rel.type).color()
    val other = if (from == rel.characterAId) b else if (from == rel.characterBId) a else null
    val title = other?.name?.ifBlank { "Sin nombre" } ?: listOf(a, b).joinToString(" y ") { it?.name?.ifBlank { "Sin nombre" } ?: "—" }
    VaultCard(modifier.fillMaxWidth(), onClick = onOpen) {
        VaultRow(
            title = title, authored = true,
            subtitle = rel.description?.ifBlank { null },
            leading = {
                if (other != null) PersonAvatar(other.id, other.name, other.imagePath, size = 44.dp)
                else Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                    listOfNotNull(a, b).forEach { PersonAvatar(it.id, it.name, it.imagePath, size = 36.dp) }
                }
            },
            trailing = {
                Column(Modifier.padding(start = 8.dp).widthIn(max = 116.dp), horizontalAlignment = Alignment.End) {
                    Text(rel.type, style = MaterialTheme.typography.labelLarge, color = tone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (scenes > 0) Text(
                        "$scenes en común", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
        val path = stages.sortedBy { it.order }.map { it.label }.filter { it.isNotBlank() }
        if (path.isNotEmpty()) Text(
            path.joinToString("  →  "),
            style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        )
    }
}

@Composable
fun PersonChip(person: Character, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surface,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = Modifier.semantics { this.selected = selected }
    ) {
        Row(Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PersonAvatar(person.id, person.name, person.imagePath, size = 34.dp)
            Text(
                person.name.ifBlank { "Sin nombre" }, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
