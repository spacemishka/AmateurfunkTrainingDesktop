package com.spacemishka.app.amateurfunktraining.desktop

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.spacemishka.app.amateurfunktraining.DrawableRes
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO

/**
 * Desktop stand-in for Android `res/drawable`. Bitmap assets load from the copied resources; vector-only
 * assets fall back to a generated glyph so every `R.drawable.*` reference stays renderable.
 */
object DesktopDrawables {
    private val bitmaps = mutableMapOf<String, ImageBitmap>()
    private val glyphs = mutableMapOf<String, ImageVector>()

    private val RESOURCE_DIRS = listOf("question_images", "icons", "drawable")
    private val FILE_DIRS = listOf("icons", "drawable")

    private val TRANSPARENT_PNG: ByteArray =
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
            .let { Base64.getDecoder().decode(it) }

    fun image(res: DrawableRes): ImageBitmap = bitmaps.getOrPut(res.name) { loadBitmap(res.name) }

    fun icon(name: String): ImageVector = glyphs.getOrPut(name) { buildGlyph(name) }

    fun painter(res: DrawableRes): Painter = BitmapPainter(image(res))

    private fun loadBitmap(name: String): ImageBitmap {
        val bytes = RESOURCE_DIRS
            .mapNotNull { dir -> DesktopDrawables::class.java.classLoader.getResource("$dir/$name.png")?.readBytes() }
            .firstOrNull()
            ?: FILE_DIRS
                .mapNotNull { dir -> File(DesktopRuntime.appDataDir, "$dir/$name.png").takeIf(File::isFile)?.readBytes() }
                .firstOrNull()
        if (bytes == null) return blank()
        return ImageIO.read(java.io.ByteArrayInputStream(bytes))?.toComposeImageBitmap() ?: blank()
    }

    private fun blank(): ImageBitmap =
        ImageIO.read(java.io.ByteArrayInputStream(TRANSPARENT_PNG)).toComposeImageBitmap()

    private fun buildGlyph(name: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = Dp.Unspecified,
            defaultHeight = Dp.Unspecified,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = androidx.compose.ui.graphics.vector.PathData { moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 20f); lineTo(4f, 20f); close() },
            fill = SolidColor(Color.Black),
            name = "glyph",
        ).build()
}
