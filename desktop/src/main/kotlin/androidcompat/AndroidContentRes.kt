package android.content.res

import java.io.InputStream

/** Reads Android-style asset paths from JVM classpath resources. */
class AssetManager(private val basePath: String = "assets") {
    fun open(path: String): InputStream {
        val clean = path.trimStart('/')
        return javaClass.classLoader.getResourceAsStream("$basePath/$clean")
            ?: javaClass.classLoader.getResourceAsStream(clean)
            ?: javaClass.getResourceAsStream("/$basePath/$clean")
            ?: javaClass.getResourceAsStream("/$clean")
            ?: throw java.io.FileNotFoundException("Desktop asset not found: $path")
    }

    fun list(path: String): Array<String> = emptyArray()

    fun close() = Unit
}
