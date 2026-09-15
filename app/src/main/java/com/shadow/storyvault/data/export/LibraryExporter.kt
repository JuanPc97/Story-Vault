package com.shadow.storyvault.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.shadow.storyvault.domain.LibraryBackupFile
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LibraryExporter(private val context: Context) {

    fun shareBackup(json: String) {
        val name = fileName()
        val file = File(exportsDir(), name)
        file.outputStream().use { it.write(json.toByteArray(StandardCharsets.UTF_8)) }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Exportar biblioteca").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun fileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "StoryVault-biblioteca-$stamp.${LibraryBackupFile.EXTENSION}"
    }

    private fun exportsDir(): File =
        File(context.cacheDir, "exports").apply { mkdirs() }
}
