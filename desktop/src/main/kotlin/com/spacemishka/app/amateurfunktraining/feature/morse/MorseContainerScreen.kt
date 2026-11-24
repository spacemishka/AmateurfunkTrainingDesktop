package com.spacemishka.app.amateurfunktraining.feature.morse

import android.app.desktopApplication
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.HangmanViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.MemoryViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.MorseViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.NavGraph
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.QsoSimulatorViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.TreasureHuntViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.TypingChallengeViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.theme.MorseTrainerTheme

/**
 * Enclosed entry point for the MorseTrainer feature within AmateurfunkTraining.
 * Retains the distinctive dark slate / amber color palette for visual differentiation.
 */
@Composable
fun MorseContainerScreen(
    onNavigateBackToApp: () -> Unit
) {
    val navController = rememberNavController()

    // Android built this ViewModel through Hilt, which injected the Application; the desktop has no
    // Hilt, so the default no-arg factory cannot construct it. Supply the desktop Application shim.
    val morseViewModel: MorseViewModel = viewModel { MorseViewModel(desktopApplication()) }
    val hangmanViewModel: HangmanViewModel = viewModel()
    val treasureHuntViewModel: TreasureHuntViewModel = viewModel()
    val typingChallengeViewModel: TypingChallengeViewModel = viewModel()
    val memoryViewModel: MemoryViewModel = viewModel()
    val qsoSimulatorViewModel: QsoSimulatorViewModel = viewModel()

    val backStackEntry = navController.currentBackStackEntryAsState().value
    val currentRoute = backStackEntry?.destination?.route

    // Handle back button: if at start destination ("profiles" or "dashboard"), return to main app
    BackHandler {
        if (currentRoute == "profiles" || currentRoute == "dashboard" || currentRoute == null) {
            morseViewModel.releaseAudio()
            onNavigateBackToApp()
        } else {
            navController.popBackStack()
        }
    }

    MorseTrainerTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0F172A) // Retain MorseTrainer dark slate background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // The module used to be exitable through the system back gesture alone, which a
                // desktop window does not have, so the way back to the main menu is a bar.
                MorseBackBar(
                    currentRoute = currentRoute,
                    onBack = {
                        if (navController.previousBackStackEntry != null) {
                            navController.popBackStack()
                        } else {
                            morseViewModel.releaseAudio()
                            onNavigateBackToApp()
                        }
                    },
                )
                Box(modifier = Modifier.weight(1f)) {
                    NavGraph(
                        navController = navController,
                        viewModel = morseViewModel,
                        hangmanViewModel = hangmanViewModel,
                        treasureHuntViewModel = treasureHuntViewModel,
                        typingChallengeViewModel = typingChallengeViewModel,
                        memoryViewModel = memoryViewModel,
                        qsoSimulatorViewModel = qsoSimulatorViewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun MorseBackBar(currentRoute: String?, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Color(0xFF1E293B)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Zurück zum Hauptmenü",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hauptmenü", color = Color(0xFFF59E0B))
        }
        Text(
            text = currentRoute?.replace('_', ' ')?.replaceFirstChar { it.uppercase() }.orEmpty(),
            modifier = Modifier.padding(start = 8.dp),
            color = Color(0xFFE2E8F0),
        )
    }
}
