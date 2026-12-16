package com.example.clubsrating.presentation.lineup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Composable
actual fun rememberLineupImageSharer(): suspend (ImageBitmap) -> Unit = remember {
    { image: ImageBitmap ->
        val encoded = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)
            ?: error("Aufstellung konnte nicht als PNG gespeichert werden.")
        val bytes = encoded.bytes
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        val uiImage = UIImage.imageWithData(data) ?: error("Aufstellung konnte nicht als Bild geladen werden.")
        var presenter = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .filter { it.activationState == UISceneActivationStateForegroundActive }
            .firstNotNullOfOrNull { scene ->
                scene.windows.filterIsInstance<UIWindow>().firstOrNull { it.isKeyWindow() }?.rootViewController
            }
            ?: error("Kein Fenster zum Teilen der Aufstellung verfügbar.")
        while (presenter.presentedViewController != null) {
            presenter = presenter.presentedViewController!!
        }
        val sheet = UIActivityViewController(activityItems = listOf(uiImage), applicationActivities = null)
        sheet.popoverPresentationController?.sourceView = presenter.view
        sheet.popoverPresentationController?.sourceRect = presenter.view.bounds
        presenter.presentViewController(sheet, animated = true, completion = null)
    }
}
