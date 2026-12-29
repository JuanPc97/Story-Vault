package com.shadow.storyvault.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Texto normal: 4,5 a 1 como mínimo (WCAG AA), en claro y en oscuro. */
class ContrasteTest {
    private fun ratio(a: Color, b: Color): Float {
        val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f
        return if (x > y) x / y else y / x
    }

    @Test fun losTextosSeLeen() {
        val low = ArrayList<String>()
        fun check(what: String, ink: Color, ground: Color) { ratio(ink, ground).let { if (it < 4.5f) low += "$what: %.2f".format(it) } }
        with(LightInk) {
            listOf(background, surface, high).forEach { g -> check("claro texto", text, g); check("claro suave", soft, g); check("claro añil", indigo, g) }
            check("claro botón", Color.White, indigo); check("claro añil suave", onIndigoContainer, indigoContainer)
            check("claro verdín", onVerdigrisContainer, verdigrisContainer); check("claro grana", onMadderContainer, madderContainer)
        }
        with(DarkInk) {
            listOf(background, surface, high).forEach { g -> check("oscuro texto", text, g); check("oscuro suave", soft, g); check("oscuro añil", indigo, g) }
            check("oscuro botón", onIndigo, indigo); check("oscuro añil suave", onIndigoContainer, indigoContainer)
            check("oscuro verdín", onVerdigrisContainer, verdigrisContainer); check("oscuro grana", onMadderContainer, madderContainer)
        }
        Dyes.all.forEach {
            check("${it.name} claro", it.ink(false), LightInk.background); check("${it.name} oscuro", it.ink(true), DarkInk.surface)
            check("${it.name} fondo claro", it.onWash(false), it.wash(false)); check("${it.name} fondo oscuro", it.onWash(true), it.wash(true))
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }
}
