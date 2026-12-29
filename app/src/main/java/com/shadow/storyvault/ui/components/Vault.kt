package com.shadow.storyvault.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType

/** Barra superior común: título en una sola línea y, si hace falta, un subtítulo que sitúa. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    authored: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                Text(
                    title,
                    style = if (authored) StoryType.title else MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

/** Superficie base: borde fino en vez de sombra. */
@Composable
fun VaultCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    if (onClick != null) {
        Surface(onClick, modifier, shape = shape, color = color, border = BorderStroke(1.dp, border)) {
            Column(content = content)
        }
    } else {
        Surface(modifier, shape = shape, color = color, border = BorderStroke(1.dp, border)) {
            Column(content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        if (count != null) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(actionLabel) }
        }
    }
}

/** Dato pequeño que no se pulsa. */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null
) {
    Row(
        modifier
            .background(color, RoundedCornerShape(5.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(13.dp), tint = contentColor)
        Text(text, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Selector de vista dentro de una misma herramienta. */
@Composable
fun <T> Segmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val container by animateColorAsState(
                if (on) MaterialTheme.colorScheme.surface else Color.Transparent, label = "segmento"
            )
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(container)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(value) })
                    .heightIn(min = 42.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    // Con la letra grande del sistema encoge antes que cortar la palabra.
                    autoSize = TextAutoSize.StepBased(7.sp, MaterialTheme.typography.labelLarge.capped(1.2f).fontSize, 0.5.sp),
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Campo de escritura: la etiqueta queda fija arriba y el texto del autor va en serif. Sin caja
 * pesada: solo un fondo suave que se marca al enfocar.
 */
@Composable
fun VaultField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    singleLine: Boolean = false,
    style: TextStyle = StoryType.body.copy(fontSize = 16.sp, lineHeight = 24.sp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val line by animateColorAsState(if (focused) colors.primary else colors.outlineVariant, label = "borde")
    Column(modifier) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (focused) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (label != null) contentDescription = label },
            textStyle = style.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            singleLine = singleLine,
            minLines = minLines,
            maxLines = if (singleLine) 1 else maxLines,
            interactionSource = interaction,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.surface, RoundedCornerShape(10.dp))
                        .border(if (focused) 1.5.dp else 1.dp, line, RoundedCornerShape(10.dp))
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                    inner()
                }
            }
        )
    }
}

/** Texto que se escribe directamente sobre la página, sin caja: títulos y prosa larga. */
@Composable
fun PageField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: TextStyle = StoryType.headline,
    singleLine: Boolean = false,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = placeholder },
        textStyle = style.copy(color = colors.onBackground),
        cursorBrush = SolidColor(colors.primary),
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp), contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.55f))
                }
                inner()
            }
        }
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { inner ->
            Row(
                Modifier
                    .background(colors.surfaceContainerHigh, RoundedCornerShape(12.dp))
                    .heightIn(min = 48.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder, style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Outlined.Close, "Borrar búsqueda", Modifier.size(20.dp))
                    }
                }
            }
        }
    )
}

/** Retrato o iniciales. El tinte sale del identificador y no cambia al renombrar. */
@Composable
fun PersonAvatar(
    id: String,
    name: String,
    imagePath: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: androidx.compose.ui.graphics.Shape = CircleShape
) {
    if (imagePath != null) {
        StoredImage(imagePath, null, modifier.size(size).clip(shape), corner = 0.dp)
        return
    }
    val dark = LocalDarkTheme.current
    val dye = remember(id) { Dyes.of(id) }
    Box(
        modifier.size(size).clip(shape).background(dye.wash(dark)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            remember(name) { initialsOf(name) },
            style = StoryType.title.copy(fontSize = (size.value * 0.38f).sp, lineHeight = (size.value * 0.5f).sp),
            color = dye.onWash(dark),
            maxLines = 1
        )
    }
}

fun initialsOf(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.let { parts ->
        when (parts.size) {
            0 -> "?"
            1 -> parts[0].take(1)
            else -> parts.first().take(1) + parts.last().take(1)
        }
    }.uppercase()

/** Fila tocable con icono o miniatura, dos líneas y un destino claro. */
@Composable
fun VaultRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    authored: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = if (authored) StoryType.subtitle else MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing?.invoke()
            if (chevron) Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (onClick != null) {
        Surface(onClick, modifier, color = Color.Transparent, contentColor = LocalContentColor.current) { content() }
    } else {
        Box(modifier) { content() }
    }
}

/** Panel inferior común: cabecera fija, contenido con desplazamiento y pie opcional. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        sheetMaxWidth = AppDimens.readableWidth
    ) {
        SheetBody(title, subtitle, actions, footer, content)
    }
}

/** Contenido del panel sin la ventana, para poder componerlo también en pantallas y pruebas. */
@Composable
fun SheetBody(
    title: String,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = AppDimens.spaceMd)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 44.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            actions?.invoke(this)
        }
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(top = AppDimens.spaceSm, bottom = if (footer == null) AppDimens.spaceLg else AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd),
            content = content
        )
        if (footer != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = AppDimens.spaceXs, bottom = AppDimens.spaceMd),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = footer
            )
        }
    }
}

/** Botón de crear. Con texto, para que se sepa qué se va a crear. */
@Composable
fun CreateButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.Add) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(2.dp, 1.dp, 2.dp, 3.dp),
        // Material no lee el texto de este botón: el nombre accesible va en el icono.
        icon = { Icon(icon, label) },
        text = { Text(label, style = MaterialTheme.typography.labelLarge) }
    )
}

/** Fila de opciones que se desplaza en horizontal cuando no cabe. */
@Composable
fun ScrollRow(modifier: Modifier = Modifier, spacing: Dp = 8.dp, padding: Dp = 0.dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).padding(horizontal = padding),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

fun Modifier.readable(): Modifier = widthIn(max = AppDimens.readableWidth)

fun plural(n: Int, one: String, many: String): String = if (n == 1) "1 $one" else "$n $many"

/** Para barras de ancho fijo: la letra crece con el ajuste del sistema, pero solo hasta donde cabe. */
@Composable
fun TextStyle.capped(max: Float = 1.3f): TextStyle {
    val scale = LocalDensity.current.fontScale
    return if (scale <= max) this else copy(fontSize = fontSize * (max / scale), lineHeight = lineHeight * (max / scale))
}

/** Rótulo de la barra inferior o lateral: siempre en una línea. */
@Composable
fun BarLabel(text: String) {
    Text(text, style = LocalTextStyle.current.capped(), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
}
