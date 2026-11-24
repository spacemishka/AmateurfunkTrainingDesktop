@file:Suppress("ktlint:standard:package-name", "MatchingFunctionName")

package androidx.activity.result.contract

import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultContract

object ActivityResultContracts {
    class CreateDocument(private val mimeType: String? = null) : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: android.content.Context, input: String): Intent =
            Intent().apply {
                putExtra(ActivityResultContract.KEY_MODE, ActivityResultContract.MODE_SAVE)
                putExtra(ActivityResultContract.KEY_SUGGESTION, input)
                putExtra(ActivityResultContract.KEY_MIME, mimeType)
            }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode != ActivityResult.RESULT_OK) null else intent?.desktopPath()
    }

    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun createIntent(context: android.content.Context, input: Array<String>): Intent =
            Intent().apply {
                putExtra(ActivityResultContract.KEY_MODE, ActivityResultContract.MODE_OPEN)
                putExtra(ActivityResultContract.KEY_MIME, input.joinToString(","))
            }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode != ActivityResult.RESULT_OK) null else intent?.desktopPath()
    }

    class GetContent : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: android.content.Context, input: String): Intent =
            Intent().apply { putExtra(ActivityResultContract.KEY_MIME, input) }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode != ActivityResult.RESULT_OK) null else intent?.desktopPath()
    }
}

private fun Intent.desktopPath(): Uri? =
    getStringExtra(ActivityResultContract.KEY_PATH)?.let { Uri.parse("file://$it") }
