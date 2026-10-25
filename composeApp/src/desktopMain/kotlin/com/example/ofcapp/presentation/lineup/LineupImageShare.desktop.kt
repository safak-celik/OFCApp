package com.example.ofcapp.presentation.lineup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.io.IOException
import javax.swing.JFileChooser
import javax.swing.JOptionPane

@Composable
actual fun rememberLineupImageSharer(): suspend (ImageBitmap) -> Unit = remember {
    { image: ImageBitmap ->
        val chooser = JFileChooser().apply { selectedFile = File("aufstellung.png") }
        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            val chosen = chooser.selectedFile
            val file = if (chosen.extension.equals("png", ignoreCase = true)) chosen else File(chosen.parentFile, "${chosen.name}.png")
            val canWrite = if (file.exists()) {
                JOptionPane.showConfirmDialog(
                    null,
                    "Datei überschreiben?",
                    "Aufstellung speichern",
                    JOptionPane.YES_NO_OPTION,
                ) == JOptionPane.YES_OPTION
            } else {
                true
            }
            if (canWrite) {
                val data = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)
                    ?: throw IOException("Aufstellung konnte nicht als PNG gespeichert werden.")
                withContext(Dispatchers.IO) { file.writeBytes(data.bytes) }
            }
        }
    }
}
