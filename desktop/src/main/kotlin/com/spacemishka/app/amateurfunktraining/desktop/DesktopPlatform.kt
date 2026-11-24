package com.spacemishka.app.amateurfunktraining.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.spacemishka.app.amateurfunktraining.DrawableRes
import com.spacemishka.app.amateurfunktraining.StringRes
import com.spacemishka.app.amateurfunktraining.desktop.AppStrings
import java.io.File
import java.util.Locale
import java.util.prefs.AbstractPreferences
import java.util.prefs.Preferences

/** Process-wide desktop services shared by the Android-shaped shims and repositories. */
object DesktopRuntime {
    val appDataDir: File by lazy { defaultAppDataDir() }
    val filesDir: File by lazy { File(appDataDir, "data").apply { mkdirs() } }
    val cacheDir: File by lazy { File(appDataDir, "cache").apply { mkdirs() } }
    val iconsDir: File by lazy { File(appDataDir, "icons").apply { mkdirs() } }
    val appIconFile: File by lazy { File(iconsDir, "app_icon.png") }
    val drawableDir: File by lazy { File(appDataDir, "drawables").also { it.mkdirs() } }
    val context: android.content.Context by lazy { DesktopContext() }
    val packageManager: android.content.pm.PackageManager by lazy { android.content.pm.PackageManager() }
    val packageName: String = "com.spacemishka.app.amateurfunktraining"
    val isWindows: Boolean get() = System.getProperty("os.name").lowercase(Locale.ROOT).contains("win")
    val toasts: MutableList<ToastMessage> = mutableStateListOf<ToastMessage>()

    /** Reads a bundled resource (assets/, icons/, question_images/) from the classpath. */
    fun assetBytes(path: String): ByteArray {
        val clean = path.replace('\\', '/').trimStart('/')
        val loader = DesktopRuntime::class.java.classLoader
        return loader.getResource(clean)?.readBytes()
            ?: loader.getResource("assets/$clean")?.readBytes()
            ?: throw java.io.FileNotFoundException("Resource not found: $path")
    }

    @Volatile
    var windowWidthDp: Int = 1024

    @Volatile
    var windowDensity: Float = 1f

    @Volatile
    var localeTag: String = defaultLocaleTag()

    @Volatile
    private var applicationOverride: android.app.Application? = null

    /** Application context handed to copied Android-style view models and activities. */
    val application: android.app.Application
        get() = applicationOverride ?: DesktopApplication().also { applicationOverride = it }

    fun publishApplication(application: android.app.Application) {
        applicationOverride = application
    }

    fun preferences(name: String): android.content.SharedPreferences =
        DesktopPreferences(name)

    fun pushToast(message: String, long: Boolean = false) {
        toasts.add(ToastMessage(message, long))
    }

    private fun defaultAppDataDir(): File {
        val os = System.getProperty("os.name").lowercase(Locale.ROOT)
        val base = when {
            os.contains("win") ->
                File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "AmateurfunkTraining")
            os.contains("mac") ->
                File(System.getProperty("user.home"), "Library/Application Support/AmateurfunkTraining")
            else -> {
                val xdg = System.getenv("XDG_DATA_HOME")
                if (!xdg.isNullOrBlank()) File(xdg, "amateurfunktraining")
                else File(System.getProperty("user.home"), ".local/share/amateurfunktraining")
            }
        }
        base.mkdirs()
        return base
    }

    private fun defaultLocaleTag(): String =
        Locale.getDefault().language.lowercase(Locale.ROOT).let {
            if (it == "de" || it == "es" || it == "fr") it else "en"
        }

    private fun File.listFiles(): List<File> = listFiles()?.filter { it.isFile }.orEmpty()
}

data class ToastMessage(val text: String, val isLong: Boolean)

/** Toast host: renders [DesktopRuntime.pushToast] messages over the app content. */
@Composable
fun AppToastHost(content: @Composable () -> Unit) {
    val toasts = DesktopRuntime.toasts
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (toasts.isNotEmpty()) {
            val latest = toasts.last()
            LaunchedEffect(latest) {
                delay(if (latest.isLong) 3500L else 2000L)
                toasts.remove(latest)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp, start = 24.dp, end = 24.dp)
                    .background(Color(0xF0444444), RoundedCornerShape(10.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(text = latest.text, color = Color.White)
            }
        }
    }
}

/** Android-shaped context used by the copied repositories. */
open class DesktopContext(
    private val assetBasePath: String = "assets",
) : android.content.Context() {
    override val assets: android.content.res.AssetManager =
        android.content.res.AssetManager(assetBasePath)
}

/** Application context handed to Android-shaped view models. */
class DesktopApplication : android.app.Application()

val LocalPlatformContext: ProvidableCompositionLocal<android.content.Context> =
    staticCompositionLocalOf { DesktopContext() }

/** LocalContext replacement: same accessor name, JVM-provided value. */
val LocalContext: ProvidableCompositionLocal<android.content.Context> = LocalPlatformContext

val LocalAppLocale: ProvidableCompositionLocal<String> =
    compositionLocalOf { DesktopRuntime.localeTag }

class Configuration(val screenWidthDp: Int, val screenHeightDp: Int)

val LocalConfiguration: ProvidableCompositionLocal<Configuration> =
    compositionLocalOf { Configuration(DesktopRuntime.windowWidthDp, 768) }

@Composable
fun stringResource(id: StringRes): String = formatString(id, emptyArray())

@Composable
fun stringResource(id: StringRes, vararg formatArgs: Any): String = formatString(id, formatArgs)

@Composable
private fun formatString(id: StringRes, formatArgs: Array<out Any?>): String {
    val locale = LocalAppLocale.current
    return AppStrings.format(id, locale, formatArgs)
}

@Composable
fun painterResource(id: DrawableRes): Painter =
    remember(id) { DesktopDrawables.painter(id) }

@Composable
fun imageResource(id: DrawableRes): ImageBitmap = DesktopDrawables.image(id)

/** Provides the desktop platform services to the copied Android-style UI tree. */
@Composable
fun DesktopPlatformProvider(
    context: android.content.Context = DesktopContext(),
    application: DesktopApplication = remember { DesktopApplication() },
    content: @Composable () -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose { DesktopRuntime.toasts.clear() }
    }
    CompositionLocalProvider(
        LocalPlatformContext provides context,
        LocalAppLocale provides DesktopRuntime.localeTag,
    ) {
        content()
    }
}

/** Java Preferences backed store matching the Android SharedPreferences surface. */
private val SANITIZE_CHARS: Set<Char> = setOf('/', '\\', '.', '<', '>', '[', ']', '^', ' ')
private const val SEPARATOR = "|"

private fun sanitizeNodeName(value: String): String {
    val cleaned = value.map { if (it in SANITIZE_CHARS) '_' else it }.joinToString("").trim('.')
    return cleaned.ifEmpty { "amateurfunk" }
}

/** SharedPreferences backed by a properties file under the app data dir. */
class DesktopPreferences(private val name: String) : android.content.SharedPreferences {
    private val file = java.io.File(prefsDir(), sanitizeNodeName(name) + ".properties")
    private val props = java.util.Properties().also { p ->
        if (file.isFile) file.inputStream().use { stream -> p.load(stream) }
    }

    private fun prefsDir(): java.io.File = java.io.File(DesktopRuntime.appDataDir, "prefs").apply { mkdirs() }

    private fun persist() {
        prefsDir()
        file.outputStream().use { stream -> props.store(stream, "amateurfunk training desktop") }
    }

    override fun getString(key: String, defValue: String?): String? = props.getProperty(key, defValue)
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? =
        props.getProperty(key)?.split(SEPARATOR)?.filter { part -> part.isNotEmpty() }?.toSet() ?: defValues
    override fun getInt(key: String, defValue: Int): Int = props.getProperty(key)?.toIntOrNull() ?: defValue
    override fun getLong(key: String, defValue: Long): Long = props.getProperty(key)?.toLongOrNull() ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = props.getProperty(key)?.toFloatOrNull() ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        props.getProperty(key)?.toBooleanStrictOrNull() ?: defValue
    override fun contains(key: String): Boolean = props.containsKey(key)
    override fun getAll(): Map<String, *> =
        props.keys.associate { key -> key.toString() to props.getProperty(key.toString()) }

    override fun putStringSet(key: String, values: Set<String>?) {
        if (values == null) props.remove(key) else props.setProperty(key, values.joinToString(SEPARATOR))
        persist()
    }

    override fun edit(): android.content.SharedPreferences.Editor = EditorImpl()

    override fun registerOnSharedPreferenceChangeListener(
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    private inner class EditorImpl : android.content.SharedPreferences.Editor {
        private var cleared = false

        private fun write(key: String, value: String) {
            if (cleared) {
                props.clear()
                cleared = false
            }
            props.setProperty(key, value)
        }

        override fun putString(key: String, value: String?) = apply { if (value == null) props.remove(key) else write(key, value) }
        override fun putInt(key: String, value: Int) = apply { write(key, value.toString()) }
        override fun putLong(key: String, value: Long) = apply { write(key, value.toString()) }
        override fun putFloat(key: String, value: Float) = apply { write(key, value.toString()) }
        override fun putBoolean(key: String, value: Boolean) = apply { write(key, value.toString()) }
        override fun remove(key: String) = apply { props.remove(key) }
        override fun clear() = apply { cleared = true }
        override fun commit(): Boolean {
            if (cleared) {
                props.clear()
                cleared = false
            }
            persist()
            return true
        }

        override fun apply() { commit() }
    }
}