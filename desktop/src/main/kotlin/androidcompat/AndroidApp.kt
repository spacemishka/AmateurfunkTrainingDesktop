package android.app

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager

/** Android-shaped application context; desktop forwards to `DesktopRuntime`. */
open class Application : Context() {
    override val applicationContext: Context
        get() = com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.context
}

/** Android-shaped activity base for the desktop host. */
open class Activity : Context() {
    open val application: Application
        get() = com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.application

    open val packageManager: android.content.pm.PackageManager
        get() = com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.packageManager

    open var intent: Intent? = null

    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.preferences(name)


    open fun getLocalClassName(): String = javaClass.name

    open fun startActivity(intent: Intent) = Unit

    open fun setResult(resultCode: Int, data: Intent?) = Unit

    open fun finish() = Unit

}

/** Desktop stand-in for the Android Application the copied ViewModels expect. */
fun desktopApplication(): Application =
    com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime.application
