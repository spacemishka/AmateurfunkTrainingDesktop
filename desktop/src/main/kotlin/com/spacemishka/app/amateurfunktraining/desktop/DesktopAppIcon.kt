package com.spacemishka.app.amateurfunktraining.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

/**
 * Application icon. The shipped PNG wins; otherwise a 512x512 mark is rendered once with AWT
 * and cached, so Linux `.desktop` packaging always finds `icons/app_icon.png`.
 */
object DesktopAppIcon {
    val iconFile: File get() = DesktopRuntime.appIconFile

    fun iconBytes(): ByteArray = shippedIcon() ?: renderIcon()

    /** Ensures the packaged icon exists on disk and returns it. */
    fun ensureIconFile(): File {
        val file = iconFile
        if (!file.isFile) {
            file.parentFile?.mkdirs()
            file.writeBytes(iconBytes())
        }
        return file
    }

    fun image(): ImageBitmap = cached
    fun painter(): Painter = BitmapPainter(image())

    private val cached: ImageBitmap by lazy {
        ImageIO.read(java.io.ByteArrayInputStream(iconBytes())).toComposeImageBitmap()
    }

    private fun shippedIcon(): ByteArray? =
        DesktopAppIcon::class.java.classLoader.getResource("icons/app_icon.png")?.readBytes()

    private fun renderIcon(): ByteArray {
        val size = 512
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color(0x0B, 0x14, 0x26)
        g.fillRoundRect(0, 0, size, size, 96, 96)
        g.color = Color(0x21, 0x96, 0xF3)
        g.fillOval(size / 8, size / 8, size * 3 / 4, size * 3 / 4)
        g.color = Color.WHITE
        g.fillOval(size * 7 / 16, size * 7 / 16, size / 8, size / 8)
        g.stroke = java.awt.BasicStroke(size / 24f)
        g.drawArc(size / 4, size / 4, size / 2, size / 2, -60, 240)
        g.dispose()
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        return out.toByteArray()
    }
}

/** Icon image for window chrome. */
@Composable
fun desktopAppIconPainter(): Painter = remember { DesktopAppIcon.painter() }
