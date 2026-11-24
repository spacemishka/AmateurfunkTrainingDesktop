package com.spacemishka.app.amateurfunktraining

import android.app.desktopApplication
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.MorseViewModel
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * The Android build let Hilt inject the Application into `MorseViewModel`; on desktop the only
 * provider is the `android.app` Application shim, and the default `viewModel()` factory builds
 * ViewModels with a no-arg constructor. This pins the shim path the UI relies on.
 */
class MorseViewModelSmokeTest {
    @Test
    fun `desktop application shim builds the morse view model`() {
        val viewModel = MorseViewModel(desktopApplication())
        assertNotNull(viewModel.allProfiles.value)
        viewModel.releaseAudio()
    }
}
