package androidx.lifecycle

import android.app.Application

/** Android's `AndroidViewModel` on the JVM desktop host. */
abstract class AndroidViewModel(application: Application) : ViewModel() {
    private val appRef: Application = application

    @get:JvmName("appRef")
    val application: Application
        get() = appRef

    @Suppress("UNCHECKED_CAST")
    fun <T : Application> getApplication(): T = appRef as T
}
