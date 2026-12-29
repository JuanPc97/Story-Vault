package com.shadow.storyvault.ui

import android.graphics.Canvas
import android.view.inspector.WindowInspector
import androidx.core.graphics.withTranslation
import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.core.view.drawToBitmap
import java.io.File

/** Guarda lo que la actividad está dibujando, para revisar cada pantalla sin emulador. */
object Capturas {
    private val dir: File by lazy {
        File(System.getProperty("storyvault.capturas") ?: "build/capturas").apply { mkdirs() }
    }

    fun <A : ComponentActivity> AndroidComposeTestRule<*, A>.capturar(nombre: String) {
        waitForIdle()
        val root: View = activity.window.decorView
        runOnUiThread {
            val bitmap = root.drawToBitmap()
            // Encima, las hojas, menús y diálogos abiertos, cada uno en su ventana.
            val canvas = Canvas(bitmap)
            WindowInspector.getGlobalWindowViews().filter { it !== root && it.isLaidOut && it.width > 0 }.forEach { window ->
                val at = IntArray(2).also(window::getLocationOnScreen)
                canvas.drawColor(0x52000000)
                canvas.withTranslation(at[0].toFloat(), at[1].toFloat()) { window.draw(this) }
            }
            File(dir, "$nombre.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }
}
