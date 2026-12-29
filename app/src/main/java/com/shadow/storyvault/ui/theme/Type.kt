package com.shadow.storyvault.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/*
 * Una regla: lo que escribe el autor va en serif; lo que dice la aplicación, en sans.
 * Así la historia se distingue siempre de los controles que la rodean.
 */
private fun sans(size: Int, line: Int, weight: FontWeight, spacing: TextUnit = 0.sp) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing
)

private fun serif(size: Int, line: Int, weight: FontWeight, spacing: TextUnit = 0.sp) = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing
)

val Typography = Typography(
    displaySmall = sans(32, 38, FontWeight.SemiBold, (-0.6).sp),
    headlineMedium = sans(26, 32, FontWeight.SemiBold, (-0.4).sp),
    headlineSmall = sans(22, 28, FontWeight.SemiBold, (-0.2).sp),
    titleLarge = sans(20, 26, FontWeight.SemiBold, (-0.1).sp),
    titleMedium = sans(16, 22, FontWeight.SemiBold),
    titleSmall = sans(14, 20, FontWeight.SemiBold),
    bodyLarge = sans(16, 24, FontWeight.Normal),
    bodyMedium = sans(14, 21, FontWeight.Normal),
    bodySmall = sans(12, 17, FontWeight.Normal),
    labelLarge = sans(14, 20, FontWeight.Medium),
    labelMedium = sans(12, 16, FontWeight.Medium),
    labelSmall = sans(11, 15, FontWeight.Medium, 0.1.sp)
)

/** Voz del autor: títulos, nombres y texto de la historia. */
object StoryType {
    val display = serif(30, 36, FontWeight.Medium, (-0.3).sp)
    val headline = serif(24, 30, FontWeight.Medium, (-0.2).sp)
    val title = serif(18, 24, FontWeight.Medium)
    val subtitle = serif(16, 22, FontWeight.Medium)
    val small = serif(14, 19, FontWeight.Medium)
    val body = serif(17, 27, FontWeight.Normal)
    val excerpt = serif(14, 21, FontWeight.Normal)
}
