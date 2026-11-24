package androidx.activity.result

import android.content.Intent
import android.net.Uri

interface ActivityResultLauncher<I> {
    fun launch(input: I)
}

@JvmInline
value class ActivityResultToken(val key: String)

class ActivityResult internal constructor(
    val resultCode: Int,
    val data: Intent?,
) {
    companion object {
        const val RESULT_OK: Int = -1
        const val RESULT_CANCELED: Int = 0
    }
}

fun interface ActivityResultCallback<O> {
    fun onActivityResult(result: O)
}

abstract class ActivityResultContract<I, O> {
    abstract fun createIntent(context: android.content.Context, input: I): Intent

    abstract fun parseResult(resultCode: Int, intent: Intent?): O

    companion object {
        const val KEY_PATH: String = "androidx.activity.result.path"
        const val KEY_SUGGESTION: String = "androidx.activity.result.suggestion"
        const val KEY_MIME: String = "androidx.activity.result.mime"
        const val KEY_MODE: String = "androidx.activity.result.mode"
        const val MODE_OPEN: String = "open"
        const val MODE_SAVE: String = "save"
    }
}
