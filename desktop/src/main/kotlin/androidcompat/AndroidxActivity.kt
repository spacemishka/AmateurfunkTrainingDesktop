package androidx.activity

import android.app.Activity
import android.os.Bundle
import com.spacemishka.app.amateurfunktraining.desktop.ActivityRoot

/** Desktop host for the copied `MainActivity` lifecycle surface. */
abstract class ComponentActivity : Activity() {
    val root: ActivityRoot = ActivityRoot()

    open fun onCreate(savedInstanceState: Bundle?) {
        root.onCreate()
    }

    open fun onStart() {
        root.onStart()
    }

    open fun onResume() {
        root.onResume()
    }

    open fun onPause() {
        root.onPause()
    }

    open fun onStop() {
        root.onStop()
    }

    open fun onDestroy() {
        root.onDestroy()
    }

    fun getViewModelStoreOwner() = root.viewModelStoreOwner
}

fun enableEdgeToEdge() = Unit
