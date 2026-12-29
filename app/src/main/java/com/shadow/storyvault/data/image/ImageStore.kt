package com.shadow.storyvault.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID

class ImageStore(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    fun resolve(relativePath: String?): File? {
        if (relativePath.isNullOrBlank()) return null
        val file = File(context.filesDir, relativePath)
        return if (file.exists()) file else null
    }

    fun copyFromUri(uri: Uri): String? {
        return runCatching {
            val bitmap = decodeBitmap(uri) ?: return null
            val name = "${UUID.randomUUID()}.jpg"
            val file = File(imagesDir, name)
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            "images/$name"
        }.getOrNull()
    }

    /** Hace suya una imagen ya comprobada y devuelve su nueva ruta. */
    fun adopt(file: File): String {
        val name = "${UUID.randomUUID()}.jpg"
        file.copyTo(File(imagesDir, name))
        return "images/$name"
    }

    fun delete(relativePath: String?) {
        resolve(relativePath)?.delete()
    }

    private fun decodeBitmap(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1280)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.setTargetSampleSize(sample)
            }
        } else {
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSize: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w / sample > maxSize || h / sample > maxSize) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}
