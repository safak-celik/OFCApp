package com.example.clubsrating.presentation.lineup

import android.content.ClipData
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

@Composable
actual fun rememberLineupImageSharer(): suspend (ImageBitmap) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { image: ImageBitmap ->
            val file = withContext(Dispatchers.IO) {
                val directory = File(context.cacheDir, "shared_lineups")
                if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Bildverzeichnis konnte nicht erstellt werden.")
                val staleBefore = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                directory.listFiles()
                    ?.filter { it.name.startsWith("lineup_") && it.extension == "png" && it.lastModified() < staleBefore }
                    ?.forEach {
                        if (!it.delete()) Log.w("LineupImageShare", "Could not remove a stale shared lineup image")
                    }
                File.createTempFile("lineup_", ".png", directory).also { output ->
                    try {
                        output.outputStream().use { stream ->
                            if (!image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)) {
                                throw IOException("Aufstellung konnte nicht als PNG gespeichert werden.")
                            }
                        }
                    } catch (error: Exception) {
                        output.delete()
                        throw error
                    }
                }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "Aufstellung", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, null))
        }
    }
}
