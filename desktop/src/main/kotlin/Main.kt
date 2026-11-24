package com.spacemishka.app.amateurfunktraining

import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
        val windowState = WindowState(width = 1024.dp, height = 768.dp)
        val root = ActivityRoot()
        Window(
            onCloseRequest = { exitApplication() },
            state = windowState,
            title = "Amateurfunk Training",
        ) {
            SyncWindowMetrics(windowState.size) {
                DesktopPlatformProvider(context = DesktopComposition.context) {
                    ActivityRootHost(root) { ThemedApp() }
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
