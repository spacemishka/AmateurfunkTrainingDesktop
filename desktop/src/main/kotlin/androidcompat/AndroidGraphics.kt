package android.graphics

import java.awt.image.BufferedImage
import javax.imageio.ImageIO

class Bitmap(val width: Int, val height: Int, val image: BufferedImage) {
    fun get_width(): Int = width
    fun get_height(): Int = height
}

object BitmapFactory {
    @JvmStatic
    fun decodeStream(input: java.io.InputStream): Bitmap? =
        runCatching {
            val img = ImageIO.read(input) ?: return null
            Bitmap(img.width, img.height, img)
        }.getOrNull()

    @JvmStatic
    fun decodeByteArray(data: ByteArray, offset: Int, length: Int): Bitmap? =
        decodeStream(java.io.ByteArrayInputStream(data, offset, length))
}
