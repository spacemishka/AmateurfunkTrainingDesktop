package com.spacemishka.app.amateurfunktraining.desktop

import com.spacemishka.app.amateurfunktraining.R

/** Android `PackageManager` surface for the desktop shell; the app only asks for its own label. */
class DesktopPackageManager : android.content.pm.PackageManager() {
    override val applicationLabel: CharSequence get() = "Amateurfunktraining"
    override fun getPackageInfo(packageName: String, flags: Int): android.content.pm.PackageInfo =
        android.content.pm.PackageInfo().apply {
            this.packageName = DesktopRuntime.packageName
        }

    override fun getInstalledPackages(flags: Int): List<android.content.pm.PackageInfo> =
        listOf(getPackageInfo(DesktopRuntime.packageName, flags))
}
