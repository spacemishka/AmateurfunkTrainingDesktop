// JVM replacements for the Android framework APIs the shared app source imports.
// Declared in the original Android package names so the copied feature code stays byte-identical.
package android.content
import android.net.Uri

import com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

open class Context {
    open val applicationContext: Context get() = this
    val packageName: String = "com.spacemishka.app.amateurfunktraining"
    open val assets: android.content.res.AssetManager = android.content.res.AssetManager()
    open val contentResolver: ContentResolver = ContentResolver(this)
    val filesDir: File get() = DesktopRuntime.filesDir
    val cacheDir: File get() = DesktopRuntime.cacheDir

    fun getDatabasePath(name: String): File = File(filesDir, name)

    open fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        DesktopRuntime.preferences(name)

    open fun getSystemService(name: String): Any? = when (name) {
        CLIPBOARD_SERVICE -> clipboardManager
        else -> null
    }

    val clipboardManager: ClipboardManager = ClipboardManager()

    companion object {
        const val MODE_PRIVATE = 0
        const val MODE_WORLD_READABLE = 1
        const val MODE_WORLD_WRITEABLE = 2
        const val MODE_MULTI_PROCESS = 4
        const val CLIPBOARD_SERVICE = "clipboard"
        const val AUDIO_SERVICE = "audio"
        const val MEDIA_AUDIO_SERVICE = "media_audio"
        const val CONNECTIVITY_SERVICE = "connectivity"
    }
}

class ContentResolver(private val context: Context) {
    fun openInputStream(uri: Uri): InputStream? = uri.toFile()?.let { FileInputStream(it) }

    fun openOutputStream(uri: Uri, mode: String = "wt"): OutputStream? =
        uri.toFile()?.let { FileOutputStream(it, mode.contains("a")) }
}


class ContentValues {
    private val map = LinkedHashMap<String, Any?>()

    fun put(key: String, value: Any?) {
        map[key] = value
    }

    operator fun get(key: String): Any? = map[key]

    val size: Int get() = map.size

    fun valueSet(): Set<Map.Entry<String, Any?>> = map.entries

    fun remove(key: String) {
        map.remove(key)
    }

    fun clear() = map.clear()
}

class ClipData private constructor(private val items: List<Item>) {
    class Item(val text: CharSequence)

    val itemCount: Int get() = items.size

    fun getItemAt(index: Int): Item = items[index]

    companion object {
        fun newPlainText(label: CharSequence?, text: CharSequence?): ClipData =
            ClipData(listOf(Item(text ?: "")))
    }
}

class Intent(
    var action: String? = null,
    var data: android.net.Uri? = null,
    var type: String? = null,
    var flags: Int = 0,
    var component: ComponentName? = null,
    var selector: Intent? = null,
) {
    private val extras = mutableMapOf<String, Any?>()

    fun putExtra(name: String, value: String?): Intent = apply { extras[name] = value }
    fun putExtra(name: String, value: Int): Intent = apply { extras[name] = value }
    fun putExtra(name: String, value: Long): Intent = apply { extras[name] = value }
    fun putExtra(name: String, value: Boolean): Intent = apply { extras[name] = value }

    fun hasExtra(name: String): Boolean = extras.containsKey(name)
    fun getStringExtra(name: String): String? = extras[name] as? String
    fun getIntExtra(name: String, defaultValue: Int): Int = (extras[name] as? Int) ?: defaultValue
    fun getLongExtra(name: String, defaultValue: Long): Long = (extras[name] as? Long) ?: defaultValue
    fun getBooleanExtra(name: String, defaultValue: Boolean): Boolean = (extras[name] as? Boolean) ?: defaultValue

    fun setClassName(packageName: String, className: String): Intent =
        apply { component = ComponentName(packageName, className) }
}

class ComponentName(val packageName: String, val className: String) {
    override fun toString(): String = "$packageName/$className"
}

class ClipboardManager {
    private val toolkit: Toolkit? = try {
        Toolkit.getDefaultToolkit()
    } catch (_: Throwable) {
        null
    }

    var primaryClip: ClipData? = run {
        val text = runCatching {
            toolkit?.getSystemClipboard()?.getData(DataFlavor.stringFlavor) as? String
        }.getOrNull()
        text?.let { ClipData.newPlainText("clipboard", it) }
    }

    @JvmName("pushPrimaryClip")
    fun setPrimaryClip(clip: ClipData) {
        val text = clip.getItemAt(0).text.toString()
        runCatching { toolkit?.getSystemClipboard()?.setContents(StringSelection(text), null) }
        primaryClip = clip
    }

    fun clearPrimaryClip() {
        runCatching { toolkit?.getSystemClipboard()?.setContents(null, null) }
        primaryClip = null
    }
}

/** JVM preferences contract mirroring the Android SharedPreferences surface. */
interface SharedPreferences {
    fun getString(key: String, defValue: String?): String?
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?

    fun putStringSet(key: String, values: Set<String>?)
    fun contains(key: String): Boolean
    fun getAll(): Map<String, *>
    fun edit(): Editor
    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener?)
    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener?)

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }

    interface OnSharedPreferenceChangeListener {
        fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?)
    }
}
