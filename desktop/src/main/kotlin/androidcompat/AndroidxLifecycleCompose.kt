@file:Suppress("MatchingFunctionName", "FunctionNaming")

package androidx.lifecycle.compose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

val LocalViewModelStoreOwner = compositionLocalOf<ViewModelStoreOwner?> { null }

private object EmptyViewModelStoreOwner : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
}

@Composable
fun LocalViewModelStoreOwnerProvider(owner: ViewModelStoreOwner?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalViewModelStoreOwner provides (owner ?: EmptyViewModelStoreOwner), content)
}
