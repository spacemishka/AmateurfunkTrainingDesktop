package com.spacemishka.app.amateurfunktraining

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.spacemishka.app.amateurfunktraining.core.backup.BackupManager
import com.spacemishka.app.amateurfunktraining.core.data.AssetQuestionRepository
import com.spacemishka.app.amateurfunktraining.core.data.AssetReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.data.AssetTopicRepository
import com.spacemishka.app.amateurfunktraining.core.data.ExamRepository
import com.spacemishka.app.amateurfunktraining.core.data.ProgressRepository
import com.spacemishka.app.amateurfunktraining.core.data.ReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.data.SettingsRepository
import com.spacemishka.app.amateurfunktraining.core.data.SharedPrefSettingsRepository
import com.spacemishka.app.amateurfunktraining.core.data.SqliteExamRepository
import com.spacemishka.app.amateurfunktraining.core.data.SqliteProgressRepository
import com.spacemishka.app.amateurfunktraining.core.data.TopicRepository
import com.spacemishka.app.amateurfunktraining.desktop.ActivityRoot
import com.spacemishka.app.amateurfunktraining.desktop.ActivityRootHost
import com.spacemishka.app.amateurfunktraining.desktop.DesktopContext
import com.spacemishka.app.amateurfunktraining.desktop.DesktopPlatformProvider
import com.spacemishka.app.amateurfunktraining.desktop.SyncWindowMetrics
import com.spacemishka.app.amateurfunktraining.ui.theme.AmateurfunkTrainingTheme

/** Desktop assets ship as classpath resources; names mirror the Android asset file names. */
private fun assetText(name: String): String =
    checkNotNull(Thread.currentThread().contextClassLoader?.getResourceAsStream(name)) { "missing desktop asset: $name" }
        .use { stream: java.io.InputStream -> stream.readBytes().toString(Charsets.UTF_8) }

object DesktopComposition {
    val context: android.content.Context by lazy { DesktopContext(assetBasePath = "") }

    val questionRepository: AssetQuestionRepository by lazy {
        AssetQuestionRepository(context, jsonContentProvider = { assetText("questions_klasse_e.json") })
    }

    val topicRepository: AssetTopicRepository by lazy {
        AssetTopicRepository(context, jsonContentProvider = { assetText("topics_klasse_e.json") })
    }

    val referenceRepository: AssetReferenceRepository by lazy {
        AssetReferenceRepository(
            context,
            formulasJsonProvider = { assetText("formulas_klasse_e.json") },
            referenceJsonProvider = { assetText("reference_data.json") },
        )
    }

    val examRepository: ExamRepository by lazy { SqliteExamRepository(context) }

    val progressRepository: ProgressRepository by lazy { SqliteProgressRepository(context) }

    val settingsRepository: SettingsRepository by lazy { SharedPrefSettingsRepository(context) }

    val backupManager: BackupManager by lazy {
        BackupManager(progressRepository, examRepository, topicRepository, settingsRepository)
    }
}

fun main() {
    // Force the java.sql module into the boot layer / make the dependency visible to jdeps
    // (see desktop/JdbcModuleAnchor.kt).
    com.spacemishka.app.amateurfunktraining.desktop.JdbcModuleAnchor.ensure()
    application {
        // The training screens want the whole display, so the window opens full screen.
        // F11, View ▸ Full Screen, or the hint in the corner switches between full screen and a
        // decorated, maximized window.  A decorated AWT window never covers the taskbar, so full
        // screen runs without window decorations - which means the window has to be recreated
        // when the mode changes.
        var fullScreen by remember { mutableStateOf(true) }
        // Both the AWT frame listener and the Compose preview can see the same physical key press,
        // so debounce to keep one F11 press to exactly one mode change.
        var lastToggle by remember { mutableStateOf(0L) }
        val toggleFullScreen = {
            val now = System.nanoTime()
            if (now - lastToggle > 400_000_000L) {
                lastToggle = now
                fullScreen = !fullScreen
            }
        }
        val windowState = remember { WindowState(size = DpSize(1280.dp, 900.dp)) }
        val root = ActivityRoot()
        key(fullScreen) {
            Window(
                onCloseRequest = { exitApplication() },
                state = windowState,
                title = "Amateurfunk Training",
                undecorated = fullScreen,
                alwaysOnTop = fullScreen,
            ) {
                // Compose Desktop has no fullscreen API, so full screen is an undecorated maximized
                // frame; decorations cannot be toggled on a live frame, hence the window is recreated
                // when the mode changes (key(fullScreen) above).
                LaunchedEffect(fullScreen, window) {
                    window.isAlwaysOnTop = fullScreen
                    window.extendedState = java.awt.Frame.MAXIMIZED_BOTH
                }
                // Window-level fallback: an undecorated frame does not always route keys through the
                // Compose focus chain, so the AWT frame listens for F11 itself.
                DisposableEffect(window) {
                    // Global dispatcher: a heavyweight Compose canvas consumes key events, so neither
                    // the frame listener nor the Compose preview reliably sees F11.
                    val kfm = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    val dispatcher = java.awt.KeyEventDispatcher { e ->
                        if (e.id == java.awt.event.KeyEvent.KEY_PRESSED && e.keyCode == java.awt.event.KeyEvent.VK_F11) {
                            e.consume()
                            toggleFullScreen()
                        }
                        false
                    }
                    kfm.addKeyEventDispatcher(dispatcher)
                    onDispose { kfm.removeKeyEventDispatcher(dispatcher) }
                    val listener = object : java.awt.event.KeyAdapter() {
                        override fun keyPressed(e: java.awt.event.KeyEvent) {
                            if (e.keyCode == java.awt.event.KeyEvent.VK_F11) {
                                e.consume()
                                toggleFullScreen()
                            }
                        }
                    }
                    window.addKeyListener(listener)
                    onDispose { window.removeKeyListener(listener) }
                }
                if (!fullScreen) {
                    MenuBar {
                        Menu("View") {
                            CheckboxItem(
                                "Full Screen",
                                checked = fullScreen,
                                enabled = true,
                                onCheckedChange = { fullScreen = it },
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.F11) {
                                toggleFullScreen()
                                true
                            } else {
                                false
                            }
                        },
                ) {
                    SyncWindowMetrics(windowState.size) {
                        DesktopPlatformProvider(context = DesktopComposition.context) {
                            ActivityRootHost(root) { ThemedApp() }
                        }
                    }
                    if (fullScreen) {
                        Text(
                            "F11 ▸ Fenstermodus",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .background(
                                    Color(0xCC0F172A),
                                    RoundedCornerShape(6.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            color = Color(0xFFF59E0B),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemedApp() {
    val settings by DesktopComposition.settingsRepository.settingsFlow.collectAsState()
    AmateurfunkTrainingTheme(
        themeMode = settings.themeMode,
        fontScale = settings.fontScale.scale,
    ) {
        AmateurfunkApp(
            questionRepository = DesktopComposition.questionRepository,
            progressRepository = DesktopComposition.progressRepository,
            examRepository = DesktopComposition.examRepository,
            topicRepository = DesktopComposition.topicRepository,
            referenceRepository = DesktopComposition.referenceRepository,
            settingsRepository = DesktopComposition.settingsRepository,
            backupManager = DesktopComposition.backupManager,
        )
    }
}
