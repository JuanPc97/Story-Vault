package com.shadow.storyvault.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.shadow.storyvault.domain.ScriptFileNames
import java.io.File
import java.nio.charset.StandardCharsets

class ScriptExporter(private val context: Context) {

    fun shareTxt(projectName: String, content: String) {
        val name = ScriptFileNames.txt(projectName)
        val file = writeBytes(name, content.toByteArray(StandardCharsets.UTF_8))
        share(file, "text/plain", name)
    }

    fun sharePdf(projectName: String, content: String) {
        val name = ScriptFileNames.pdf(projectName)
        val file = File(exportsDir(), name)
        file.outputStream().use { ScriptPdf.write(content, it) }
        share(file, "application/pdf", name)
    }

    private fun writeBytes(name: String, bytes: ByteArray): File {
        val file = File(exportsDir(), name)
        file.outputStream().use { it.write(bytes) }
        return file
    }

    private fun exportsDir(): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun share(file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Exportar guion").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
