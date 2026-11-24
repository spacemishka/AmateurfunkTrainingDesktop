package android.net
import java.io.File

/** JVM stand-in for `android.net.Uri` (content/file/URI strings). */
class Uri private constructor(
    val scheme: String?,
    val authority: String?,
    val path: String?,
    val query: String?,
    val fragment: String?,
    val opaque: String?,
) {
    val isOpaque: Boolean get() = opaque != null

fun toFile(): File? {
        if (scheme != null && scheme != "file" && scheme != "content") return null
        return path?.let { File(it) }
    }

    fun getHost(): String? = authority?.substringBefore(':')

    fun getQueryParameter(name: String): String? {
        query ?: return null
        return query.split('&').firstNotNullOfOrNull { pair ->
            val key = pair.substringBefore('=')
            if (key == name) pair.substringAfter('=', "").decodeUtf8() else null
        }
    }

    override fun toString(): String = opaque ?: buildString {
        scheme?.let { append(it).append(':') }
        authority?.let { append("//").append(it) }
        path?.let { append(it) }
        query?.let { append('?').append(it) }
        fragment?.let { append('#').append(it) }
    }

    override fun equals(other: Any?): Boolean = other is Uri && other.toString() == toString()

    override fun hashCode(): Int = toString().hashCode()

    companion object {
        fun parse(value: String): Uri {
            val fragment = value.substringAfter('#', "").ifEmpty { null }
            val head = value.substringBefore('#')
            val query = head.substringAfter('?', "").ifEmpty { null }
            val withoutQuery = head.substringBefore('?')
            if (withoutQuery.startsWith("content://") || withoutQuery.startsWith("file://")) {
                val rest = withoutQuery.substringAfter("://")
                return Uri(
                    scheme = withoutQuery.substringBefore("://"),
                    authority = rest.substringBefore('/').ifEmpty { null },
                    path = "/" + rest.substringAfter('/', ""),
                    query = query,
                    fragment = fragment,
                    opaque = null,
                )
            }
            val scheme = withoutQuery.substringBefore("://").takeIf { withoutQuery.contains("://") }
            return Uri(
                scheme = scheme,
                authority = null,
                path = if (scheme == null) withoutQuery else withoutQuery.substringAfter("://"),
                query = query,
                fragment = fragment,
                opaque = if (scheme == null) null else withoutQuery,
            )
        }

        fun fromFile(file: java.io.File): Uri =
            Uri("file", null, file.absolutePath, null, null, null)
    }
}

private fun String.decodeUtf8(): String = runCatching {
    java.net.URLDecoder.decode(this, "UTF-8")
}.getOrDefault(this)
