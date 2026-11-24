package android.widget

import com.spacemishka.app.amateurfunktraining.desktop.DesktopRuntime

/** JVM stand-in for `android.widget.Toast`; forwards to the in-window toast host. */
class Toast private constructor(
    private val text: CharSequence,
    private val duration: Int,
) {
    fun show() {
        DesktopRuntime.pushToast(text.toString(), duration == LENGTH_LONG)
    }

    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1

        fun makeText(context: android.content.Context?, text: CharSequence, duration: Int): Toast =
            Toast(text, duration)
    }
}
