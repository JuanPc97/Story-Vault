package com.shadow.storyvault.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.Importance

/**
 * Color de categoría = matiz. Importancia = intensidad del mismo matiz.
 * No se usan 5 tonos distintos para la importancia.
 */
object NarrativePalette {

    fun categoryColor(category: EventCategory, dark: Boolean): Color = when (category) {
        EventCategory.DRAMA -> if (dark) Color(0xFFE07A7A) else Color(0xFFB42318)
        EventCategory.ACTION -> if (dark) Color(0xFFF0A36B) else Color(0xFFC2410C)
        EventCategory.CHARACTERS -> if (dark) Color(0xFF6EC8C0) else Color(0xFF0F766E)
        EventCategory.ROMANCE -> if (dark) Color(0xFFE8A0C2) else Color(0xFFBE185D)
        EventCategory.MYSTERY -> if (dark) Color(0xFFC4A6E8) else Color(0xFF6D28D9)
        EventCategory.COMEDY -> if (dark) Color(0xFFE8D36A) else Color(0xFFA16207)
        EventCategory.WORLD -> if (dark) Color(0xFF8FCB8A) else Color(0xFF3F6212)
        EventCategory.NARRATIVE -> if (dark) Color(0xFFAFB9FF) else Color(0xFF35408F)
    }

    fun importanceColor(category: EventCategory, importance: Importance, dark: Boolean): Color {
        val base = categoryColor(category, dark)
        val t = (importance.level - 1) / 4f
        val muted = if (dark) {
            lerp(base.copy(alpha = 0.45f), Color(0xFF262A3A), 0.35f)
        } else {
            lerp(base, Color.White, 0.55f)
        }
        val intense = if (dark) {
            lerp(base, Color.White, 0.12f)
        } else {
            lerp(base, Color.Black, 0.18f)
        }
        return lerp(muted, intense, t)
    }

    fun onImportance(importanceColor: Color): Color {
        val luminance = 0.299f * importanceColor.red +
            0.587f * importanceColor.green +
            0.114f * importanceColor.blue
        return if (luminance > 0.62f) Color(0xFF1A1D2B) else Color.White
    }

    fun connectionColor(dark: Boolean, causal: Boolean): Color {
        val base = if (dark) Color(0xFFC3C8DA) else Color(0xFF4A5068)
        return if (causal) base else base.copy(alpha = 0.55f)
    }

    fun relationColor(dark: Boolean): Color =
        if (dark) Color(0xFFAFB9FF) else Color(0xFF35408F)
}
