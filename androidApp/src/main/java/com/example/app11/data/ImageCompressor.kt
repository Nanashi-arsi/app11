package com.example.app11.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.File

/**
 * Уменьшаем картинку до maxSide пикселей и сохраняем в WebP.
 * ВНИМАНИЕ: пока нигде не вызывается (картинок в приложении нет).
 * Понадобится, когда добавишь аватар из галереи или картинки в карточки альбома.
 */
object ImageCompressor {
    fun compressToWebp(context: Context, uri: Uri, maxSide: Int = 512, quality: Int = 80): File {
        val original = context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }
        val ratio = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
        val scaled = if (ratio < 1f)
            Bitmap.createScaledBitmap(original, (original.width * ratio).toInt(), (original.height * ratio).toInt(), true)
        else original

        val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY
        else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP

        val file = File(context.filesDir, "img_${System.currentTimeMillis()}.webp")
        file.outputStream().use { scaled.compress(format, quality, it) }
        return file
    }
}
