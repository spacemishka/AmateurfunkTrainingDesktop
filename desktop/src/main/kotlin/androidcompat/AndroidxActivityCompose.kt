package androidx.activity.compose

import androidx.lifecycle.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner as ViewModelComposeLocalOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultContract
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModelStoreOwner
import com.spacemishka.app.amateurfunktraining.desktop.ActivityRoot
import com.spacemishka.app.amateurfunktraining.desktop.AppToastHost
import com.spacemishka.app.amateurfunktraining.desktop.BackRegistry
import com.spacemishka.app.amateurfunktraining.desktop.LocalBackRegistry
import com.spacemishka.app.amateurfunktraining.desktop.LocalContext

/** `setContent` for the desktop host: publishes the activity-scoped locals. */
@Composable fun ComponentActivity.setContent(content: @Composable () -> Unit) {
    val root = this.root
    val storeOwner = root.viewModelStoreOwner
    val registry = root.backRegistry
    DisposableEffect(root) {
        root.content = content
        onDispose { root.content = null }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides storeOwner,
        ViewModelComposeLocalOwner provides storeOwner,
        LocalContext provides applicationContext,
        LocalBackRegistry provides registry,
        content = { AppToastHost { content() } },
    )
}

/** Compose `BackHandler` over the window-level back registry. */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val registry = LocalBackRegistry.current
    val handler = remember(onBack) { { if (enabled) { onBack(); true } else false } }
    DisposableEffect(registry, handler) {
        registry.push(handler)
        onDispose { registry.pop(handler) }
    }
}

/** Routes window close/Escape into the app back stack. */
@Composable
fun DesktopBackHandlerHost(root: ActivityRoot, content: @Composable () -> Unit) {
    DisposableEffect(root) {
        root.backRequested = { root.backRegistry.dispatch() }
        onDispose { root.backRequested = { false } }
    }
    content()
}

/** `rememberLauncherForActivityResult` for the desktop host: AWT/Swing file chooser. */
@Composable
fun <I, O> rememberLauncherForActivityResult(
    contract: ActivityResultContract<I, O>,
    onResult: (O) -> Unit,
): ActivityResultLauncher<I> {
    val callback = androidx.compose.runtime.rememberUpdatedState(onResult)
    return remember(contract) { FileChooserLauncher(contract) { value -> callback.value(value) } }
}

private class FileChooserLauncher<I, O>(
    private val contract: ActivityResultContract<I, O>,
    private val emit: (O) -> Unit,
) : ActivityResultLauncher<I> {
    override fun launch(input: I) {
        Thread {
            val intent = contract.createIntent(com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.context, input)
            val save = intent.getStringExtra(ActivityResultContract.KEY_MODE) == ActivityResultContract.MODE_SAVE
            val chooser = javax.swing.JFileChooser()
            val suggestion = intent.getStringExtra(ActivityResultContract.KEY_SUGGESTION)
            if (save) {
                chooser.dialogTitle = "Speichern"
                chooser.selectedFile = java.io.File(suggestion ?: "amateurfunk.json")
            } else {
                chooser.dialogTitle = "Öffnen"
            }
            val approved = if (save) chooser.showSaveDialog(null) else chooser.showOpenDialog(null)
            val path = chooser.selectedFile?.absolutePath
            val result = if (approved == javax.swing.JFileChooser.APPROVE_OPTION && path != null) {
                ActivityResult.RESULT_OK
            } else {
                ActivityResult.RESULT_CANCELED
            }
            val data = android.content.Intent().apply {
                putExtra(ActivityResultContract.KEY_PATH, path)
            }
            emit(contract.parseResult(result, data))
        }.start()
    }
}
