package com.shadow.storyvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadow.storyvault.ui.theme.Dye
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType
import kotlin.math.abs
import kotlin.math.ceil

/** Ligamentos: la regla que decide, celda a celda, si pasa por encima la trama o la urdimbre. */
enum class WeavePattern {
    PLAIN, TWILL, HERRINGBONE, STRIPES, DIAMOND;

    fun over(x: Int, y: Int, seed: Int): Boolean = when (this) {
        PLAIN -> (x + y) % 2 == 0
        TWILL -> (x + y) % 4 < 2
        HERRINGBONE -> (if ((x / 8) % 2 == 0) x + y else y - x + 64) % 4 < 2
        STRIPES -> {
            val band = (x + abs(seed) % 7) % 14
            if (band < 5) (x + y) % 2 == 0 else band == 8 || band == 10
        }
        DIAMOND -> {
            val dx = abs(x % 14 - 7)
            val dy = abs(y % 14 - 7)
            (dx + dy) % 7 == 0 || (dx + dy) % 7 == 1
        }
    }

    companion object {
        fun of(id: String): WeavePattern = entries[(Dyes.stableHash("tejido$id") ushr 3).mod(entries.size)]
    }
}

/** Tela dibujada con código. Se calcula una vez por tamaño y se guarda en caché. */
fun Modifier.woven(dye: Dye, pattern: WeavePattern, seed: Int, cell: Dp = 4.dp): Modifier = drawWithCache {
    val c = cell.toPx()
    val columns = ceil(size.width / c).toInt()
    val rows = ceil(size.height / c).toInt()
    val gap = c * 0.16f
    val threads = Path()
    for (y in 0 until rows) for (x in 0 until columns) {
        if (pattern.over(x, y, seed)) {
            threads.addRect(Rect(Offset(x * c + gap / 2, y * c + gap / 2), Size(c - gap, c - gap)))
        }
    }
    val warp = lerp(dye.base, dye.thread, 0.42f)
    val shade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f)))
    onDrawBehind {
        drawRect(dye.base)
        drawPath(threads, warp)
        drawRect(shade)
    }
}

/**
 * Portada de una historia: un libro encuadernado en tela. Si el autor puso una imagen, manda la
 * imagen; si no, el tejido y el tinte salen del identificador, así que siempre son los mismos.
 */
@Composable
fun StoryCover(
    id: String,
    title: String,
    imagePath: String?,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val dye = remember(id) { Dyes.of(id) }
    val pattern = remember(id) { WeavePattern.of(id) }
    val dark = LocalDarkTheme.current
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp))
            .clearAndSetSemantics { }
    ) {
        val width = maxWidth
        if (imagePath != null) {
            StoredImage(imagePath, null, Modifier.fillMaxSize(), corner = 0.dp)
        } else {
            Box(Modifier.fillMaxSize().woven(dye, pattern, Dyes.stableHash(id)))
        }
        // Lomo
        Box(
            Modifier
                .fillMaxHeight()
                .width((width * 0.055f).coerceIn(3.dp, 9.dp))
                .background(Color.Black.copy(alpha = 0.22f))
        )
        if (showTitle && width > 72.dp) {
            val paper = if (dark) Color(0xFFE4E2D8) else Color(0xFFF7F6F0)
            val ink = lerp(dye.base, Color.Black, 0.35f)
            Box(
                Modifier
                    .align(if (imagePath == null) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(top = width * 0.16f, bottom = width * 0.08f, start = width * 0.14f, end = width * 0.10f)
                    .fillMaxWidth()
                    .background(paper, RoundedCornerShape(2.dp))
                    .padding(3.dp)
                    .border(1.dp, ink.copy(alpha = 0.45f), RoundedCornerShape(1.dp))
                    .padding(horizontal = 6.dp, vertical = if (width > 130.dp) 12.dp else 7.dp)
            ) {
                Text(
                    title,
                    style = when {
                        width > 180.dp -> StoryType.title.copy(fontSize = 19.sp, lineHeight = 24.sp)
                        width > 130.dp -> StoryType.small.copy(fontSize = 15.sp, lineHeight = 19.sp)
                        else -> StoryType.small.copy(fontSize = 12.sp, lineHeight = 15.sp)
                    },
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Emblema de los estados vacíos: una tela a medio tejer, con los hilos sueltos. */
@Composable
fun UnfinishedWeave(modifier: Modifier = Modifier) {
    val a = MaterialTheme.colorScheme.primary
    val b = MaterialTheme.colorScheme.tertiary
    val c = MaterialTheme.colorScheme.secondary
    val base = MaterialTheme.colorScheme.outlineVariant
    Spacer(
        modifier.drawWithCache {
            val n = 9
            val step = size.width / n
            val stroke = Stroke(step * 0.42f, cap = StrokeCap.Round)
            val weftRows = 5
            val rowStep = step * 0.9f
            onDrawBehind {
                for (i in 0 until n) {
                    val x = step * (i + 0.5f)
                    drawLine(base, Offset(x, step * 0.4f), Offset(x, size.height - step * 0.4f), stroke.width, StrokeCap.Round)
                }
                for (r in 0 until weftRows) {
                    val y = size.height - step * 0.9f - r * rowStep
                    val color = listOf(a, a, c, b, a)[r]
                    // La última pasada se queda a medias.
                    val last = if (r == weftRows - 1) n / 2 else n - 1
                    for (i in 0..last) {
                        if ((i + r) % 2 == 0) {
                            val x = step * (i + 0.5f)
                            drawLine(
                                color, Offset(x - step * 0.46f, y), Offset(x + step * 0.46f, y),
                                stroke.width, StrokeCap.Round
                            )
                        }
                    }
                    if (r == weftRows - 1) {
                        val x = step * (last + 0.5f)
                        val loose = Path().apply {
                            moveTo(x + step * 0.4f, y)
                            cubicTo(x + step * 1.8f, y, x + step * 1.6f, y - step * 1.8f, x + step * 3.2f, y - step * 1.6f)
                        }
                        drawPath(loose, color, style = Stroke(step * 0.2f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    )
}

/** Progreso como un hilo que va cubriendo la urdimbre. */
@Composable
fun ThreadProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val base = MaterialTheme.colorScheme.outlineVariant
    Spacer(
        modifier.drawWithCache {
            val h = size.height
            val f = fraction.coerceIn(0f, 1f)
            onDrawBehind {
                drawLine(base, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h * 0.45f, StrokeCap.Round)
                if (f > 0f) {
                    drawLine(
                        color, Offset(h / 2, h / 2),
                        Offset(h / 2 + (size.width - h) * f, h / 2), h, StrokeCap.Round
                    )
                }
            }
        }
    )
}
