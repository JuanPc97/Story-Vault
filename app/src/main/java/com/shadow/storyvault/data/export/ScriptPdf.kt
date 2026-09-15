package com.shadow.storyvault.data.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * PDF textual simple con APIs de Android. Reproduce el mismo texto que el TXT,
 * sin maquetación de guion profesional.
 */
object ScriptPdf {
    fun write(text: String, output: OutputStream) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val lineHeight = paint.fontSpacing + 3f
        val maxWidth = pageWidth - margin * 2
        val wrapped = text.replace("\r\n", "\n").split('\n').flatMap { line ->
            wrapLine(line, paint, maxWidth)
        }

        val document = PdfDocument()
        var pageNumber = 1
        var y = margin
        var page = startPage(document, pageNumber, pageWidth, pageHeight)
        wrapped.forEach { line ->
            if (y + lineHeight > pageHeight - margin) {
                document.finishPage(page)
                pageNumber += 1
                page = startPage(document, pageNumber, pageWidth, pageHeight)
                y = margin
            }
            page.canvas.drawText(line, margin, y + paint.textSize, paint)
            y += lineHeight
        }
        document.finishPage(page)
        document.writeTo(output)
        document.close()
    }

    private fun startPage(
        document: PdfDocument,
        number: Int,
        width: Int,
        height: Int
    ): PdfDocument.Page {
        val info = PdfDocument.PageInfo.Builder(width, height, number).create()
        return document.startPage(info)
    }

    private fun wrapLine(line: String, paint: Paint, maxWidth: Float): List<String> {
        if (line.isEmpty()) return listOf("")
        val out = mutableListOf<String>()
        var remaining = line
        while (remaining.isNotEmpty()) {
            val counted = paint.breakText(remaining, true, maxWidth, null)
            if (counted <= 0) {
                out += remaining.take(1)
                remaining = remaining.drop(1)
            } else {
                out += remaining.take(counted)
                remaining = remaining.drop(counted)
            }
        }
        return out
    }
}
