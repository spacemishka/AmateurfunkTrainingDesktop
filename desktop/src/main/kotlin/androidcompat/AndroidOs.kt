package android.os

/** Mirrors the Android Build metadata the copied sources query at runtime. */
object Build {
    object VERSION {
        @JvmField val SDK_INT: Int = 34
        @JvmField val RELEASE: String = "desktop"
    }

    const val MODEL: String = "Compose Desktop"
    const val MANUFACTURER: String = "AmateurfunkTraining"
}

/** Empty bundle mirror; desktop launches never carry activity state. */
class Bundle
