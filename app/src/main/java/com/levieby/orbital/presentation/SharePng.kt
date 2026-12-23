package com.levieby.orbital.presentation

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.levieby.orbital.domain.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Only the generated image directory is exposed. Each chooser gets a fresh read-only URI. */
internal suspend fun sharePng(context: Context, bitmap: Bitmap, link: String?) {
    val uri =
        withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "shared_cards")
            check(folder.isDirectory || folder.mkdirs())
            val cutoff = System.currentTimeMillis() - 86_400_000L
            folder
                .listFiles()
                ?.filter { it.isFile && it.extension == "png" && it.lastModified() < cutoff }
                ?.forEach { it.delete() }
            val png = File.createTempFile("orbital-", ".png", folder)
            try {
                png.outputStream().buffered().use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                FileProvider.getUriForFile(context, context.packageName + ".cards", png)
            } catch (e: Exception) {
                png.delete()
                throw e
            }
        }
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Orbital card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (link != null) putExtra(Intent.EXTRA_TEXT, link)
        }
    context.startActivity(Intent.createChooser(send, "Share card"))
}
