package com.shadow.storyvault.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Un tinte de tela: [base] para el fondo tejido y [thread] para el hilo que lo cruza. */
data class Dye(val name: String, val base: Color, val thread: Color) {
    /** Color legible sobre la superficie del tema actual. */
    fun ink(dark: Boolean): Color = if (dark) lerp(base, Color.White, 0.52f) else base

    fun wash(dark: Boolean): Color =
        if (dark) lerp(base, DarkInk.surface, 0.45f) else lerp(base, Color.White, 0.80f)

    fun onWash(dark: Boolean): Color =
        if (dark) lerp(base, Color.White, 0.80f) else lerp(base, Color.Black, 0.35f)
}

object Dyes {
    val all = listOf(
        Dye("Añil", Color(0xFF35408F), Color(0xFF6E7ACB)),
        Dye("Grana", Color(0xFF99304A), Color(0xFFD0738A)),
        Dye("Verdín", Color(0xFF2F6655), Color(0xFF75A995)),
        Dye("Gualda", Color(0xFF8A6414), Color(0xFFCDA850)),
        Dye("Ciruela", Color(0xFF6B3A6E), Color(0xFFAB7CAE)),
        Dye("Teja", Color(0xFFA24A2C), Color(0xFFDB8D70)),
        Dye("Petróleo", Color(0xFF1F5F73), Color(0xFF6BA6B8)),
        Dye("Pizarra", Color(0xFF454E63), Color(0xFF8790A8)),
        Dye("Oliva", Color(0xFF596425), Color(0xFF9EAA63)),
        Dye("Tinta", Color(0xFF262B47), Color(0xFF6A7199))
    )

    /** Mismo identificador, mismo tinte: el color de un personaje o una historia no cambia. */
    fun of(id: String): Dye = all[stableHash(id).mod(all.size)]

    fun stableHash(value: String): Int {
        var h = 17
        value.forEach { h = h * 31 + it.code }
        // Mezcla final: los UUID se parecen mucho en sus bits bajos.
        h = h xor (h ushr 15)
        return h * -0x7a143595 xor (h ushr 13)
    }
}
