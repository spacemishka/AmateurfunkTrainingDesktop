package com.spacemishka.app.amateurfunktraining.desktop

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner as ViewModelComposeLocalOwner
import androidx.lifecycle.ViewModelStoreOwner
import kotlin.math.roundToInt

/** Back stack of `onBackPressed` handlers, mirroring Android's `BackHandler`. */
class BackRegistry {
    private val entries = mutableListOf<() -> Boolean>()

    fun push(handler: () -> Boolean) {
        entries.add(handler)
    }

    fun pop(handler: () -> Boolean) {
        entries.remove(handler)
    }

    fun dispatch(): Boolean = entries.lastOrNull()?.invoke() == true
}

/** Activity-shaped root: lifecycle, view-model store, back stack, pending result. */
class ActivityRoot {
    val backRegistry: BackRegistry = BackRegistry()
    val viewModelStoreOwner: ViewModelStoreOwner = ActivityViewModelStoreOwner

    var content: (@Composable () -> Unit)? = null
    var intent: Intent? = null
    var resultCode: Int = 0
    var resultData: Intent? = null
    var closeRequested: () -> Unit = {}
    var backRequested: () -> Boolean = { false }


    fun onDestroy() {
        viewModelStoreOwner.viewModelStore.clear()
        content = null
    }

    fun closeWindow() {
        closeRequested()
    }

    fun dispatchBack(): Boolean = backRequested()

    fun onCreate(savedInstanceState: Bundle? = null) = Unit
    fun onStart() = Unit
    fun onResume() = Unit
    fun onPause() = Unit
    fun onStop() = Unit
}

private object ActivityViewModelStoreOwner : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
}

val LocalBackRegistry: ProvidableCompositionLocal<BackRegistry> =
    staticCompositionLocalOf { BackRegistry() }

@Composable
fun ActivityRootHost(root: ActivityRoot, content: @Composable () -> Unit = { root.content?.invoke() }) {
    val owner = remember(root) { root.viewModelStoreOwner }
    DisposableEffect(root) {
        onDispose { root.onDestroy() }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner,
        ViewModelComposeLocalOwner provides owner,
        LocalBackRegistry provides root.backRegistry,
        content = content,
    )
}

/** Window back dispatch: window close/Escape routes to the app back stack. */
@Composable
fun DesktopBackHandlerHost(root: ActivityRoot, content: @Composable () -> Unit) {
    DisposableEffect(root) {
        val previous = root.backRequested
        root.backRequested = { root.backRegistry.dispatch() }
        onDispose { root.backRequested = previous }
    }
    content()
}

/** Publishes window metrics for the Android-shaped `LocalConfiguration` shim. */
@Composable
fun SyncWindowMetrics(size: DpSize, content: @Composable () -> Unit) {
    DisposableEffect(size) {
        DesktopRuntime.windowWidthDp = size.width.value.roundToInt()
        onDispose { }
    }
    CompositionLocalProvider(
        LocalConfiguration provides Configuration(size.width.value.roundToInt(), 800),
        content = content,
    )
}
