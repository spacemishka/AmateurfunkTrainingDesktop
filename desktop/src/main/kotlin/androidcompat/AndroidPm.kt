package android.content.pm

import com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime

/** JVM stand-in for the Android package metadata the shared source reads. */
class ApplicationInfo {
    var packageName: String = "com.spacemishka.app.amateurfunktraining"
    var label: CharSequence = "Amateurfunktraining"
    var icon: Int = 0
    var enabled: Boolean = true
    var dataDir: String = DesktopRuntime.filesDir.absolutePath
}

class PackageInfo {
    var packageName: String = "com.spacemishka.app.amateurfunktraining"
    var versionName: String? = "1.0"
    var versionCode: Int = 1
    var applicationInfo: ApplicationInfo = ApplicationInfo()
    var firstInstallTime: Long = 0L
    var lastUpdateTime: Long = 0L
}

class ActivityInfo {
    var packageName: String = "com.spacemishka.app.amateurfunktraining"
    var name: String = "MainActivity"
    var label: CharSequence = "Amateurfunktraining"
    var icon: Int = 0
    var theme: Int = 0
}

open class PackageManager {
    open val applicationLabel: CharSequence get() = "Amateurfunktraining"
    open val packageName: String get() = "com.spacemishka.app.amateurfunktraining"

    open fun getPackageInfo(packageName: String, flags: Int): PackageInfo = PackageInfo()
    open fun getPackageInfo(packageName: String): PackageInfo = PackageInfo()
    open fun getInstalledPackages(flags: Int): List<PackageInfo> = listOf(PackageInfo())
    open fun getApplicationInfo(packageName: String, flags: Int): ApplicationInfo = ApplicationInfo()
    open fun getActivityInfo(component: android.content.ComponentName): ActivityInfo = ActivityInfo()
    open fun resolveActivityInfo(component: android.content.ComponentName?, flags: Int): ActivityInfo? =
        component?.let { ActivityInfo() }

    companion object {
        const val GET_PERMISSIONS = 0x00001000
        const val APPLICATION_INFO_META_DATA = 0x00000800
        const val GET_ACTIVITIES = 0x00000001
        const val GET_SERVICES = 0x00000004
        const val GET_RECEIVERS = 0x00000002
        const val MATCH_UNINSTALLED_PACKAGES = 0x00002000
    }
}
