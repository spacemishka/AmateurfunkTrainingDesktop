import java.io.File
import java.util.zip.ZipFile
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.10"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.10"
    id("org.jetbrains.compose") version "1.10.3"
}

group = "com.spacemishka.app.amateurfunktraining"
version = (project.findProperty("versionName") as String?) ?: "1.0"

kotlin {
    jvmToolchain(21)

    sourceSets {
        all {
            languageSettings {
                optIn("kotlin.RequiresOptIn")
                optIn("androidx.compose.material3.Material3ExpressiveApi")
                optIn("androidx.compose.material3.ExperimentalMaterial3Api")
                optIn("androidx.compose.foundation.ExperimentalFoundationApi")
                optIn("androidx.compose.material3.adaptive.layout.ExperimentalAdaptiveLayoutApi")
            }
        }
    }
}

// The JetBrains publication `org.jetbrains.androidx.lifecycle:lifecycle-common-jvm` is a
// zero-class jar (klib metadata only). Its file name collides with the class-bearing
// `androidx.lifecycle:lifecycle-common-jvm` artifact inside the jpackage app directory, so the
// packaged app aborts at startup with
//   java.lang.ClassNotFoundException: androidx.lifecycle.LifecycleOwner
// and the launcher surfaces that as "Failed to launch JVM". Drop the empty publication and take
// the classes from the AndroidX one.
configurations.all {
    exclude(group = "org.jetbrains.androidx.lifecycle", module = "lifecycle-common-jvm")
}

dependencies {
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.ui)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.ui:ui-graphics:1.10.3")
    implementation(compose.components.resources)
    // Material icons for Compose Multiplatform were frozen at 1.7.3 upstream.
    implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")

    implementation(compose.desktop.currentOs)

    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    // Provides androidx.lifecycle.LifecycleOwner et al. on the JVM (see the exclude above).
    implementation("androidx.lifecycle:lifecycle-common-jvm:2.11.0")
    implementation("org.jetbrains.androidx.navigation:navigation-compose:2.9.2")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation(kotlin("test"))

    implementation("org.xerial:sqlite-jdbc:3.50.2.0")
}

// The jlink runtime image used by packageMsi/runDistributable is derived from static
// dependency analysis; sqlite-jdbc reaches java.sql.DriverManager reflectively, so the
// JDBC module is invisible to jdeps and the installed app dies with
// NoClassDefFoundError: java/sql/DriverManager (dev run works, packaged run does not).
// Gradle 9 removed org.gradle.jvm.tasks.Jlink, so the plugin task
// (org.jetbrains.compose.desktop.application.tasks.AbstractJLinkTask) is configured reflectively:
// getModules() is a ListProperty<String> and getIncludeAllModules() a Property<Boolean>.
// jlink spells the root module "base"; listing "java.base" produces a base-only image.
val desktopRuntimeModules = listOf(
    "base",
    "java.desktop",
    "java.logging",
    "java.naming",
    "java.prefs",
    "java.sql",
    "java.xml",
    "jdk.unsupported",
)

// Stages the app jar plus every runtime dependency into build/staging/jpackage so that
// tools/package-windows.ps1 can hand the folder to jpackage. The Compose plugin's jlink image
// pipeline keeps dropping java.sql (its jdeps detection does not see sqlite-jdbc), so the portable
// jpackage image is the reliable Windows artifact.
// JetBrains multiplatform publications of the AndroidX libraries ship klib-metadata jars that
// contain no .class entries (lifecycle-common-jvm, lifecycle-viewmodel-compose-desktop,
// runtime-desktop 1.11.0, ...), and several of them share a filename with the class-bearing
// jar they replace. jpackage copies the whole staging folder, so a stub can win the name
// collision and the app then dies at startup with ClassNotFoundException / NoClassDefFoundError
// ("androidx.lifecycle.LifecycleOwner", "...compose.LocalViewModelStoreOwner"). Stage only
// jars that actually carry classes or natives.
fun isStorableJar(jar: File): Boolean =
    ZipFile(jar).use { zip ->
        zip.entries().asSequence().any {
            it.name.endsWith(".class") || it.name.endsWith(".dll") ||
                it.name.endsWith(".so") || it.name.endsWith(".dylib")
        }
    }

val stageForJpackage by tasks.registering(Sync::class) {    group = "distribution"
    description = "Collect desktop-1.0.jar and all runtime jars for jpackage"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(tasks.named("jar"))
    from(configurations.runtimeClasspath)
    into(layout.buildDirectory.dir("staging/jpackage"))
    filesMatching("**/*.jar") {
        if (!isStorableJar(file)) exclude()
    }
}

tasks.matching { it.name == "createRuntimeImage" }.configureEach {
    val includeAll = javaClass.methods
        .firstOrNull { it.name == "getIncludeAllModules" && it.parameterCount == 0 }
        ?.invoke(this) as? org.gradle.api.provider.Property<*>
    val includeApplied = includeAll?.let { prop ->
        prop.javaClass.methods
            .firstOrNull { it.name == "set" && it.parameterCount == 1 }
            ?.let { runCatching { it.invoke(prop, true) }.isSuccess }
    }

    val getter = javaClass.methods.firstOrNull { it.name == "getModules" && it.parameterCount == 0 }
    val merged: List<String>? = getter?.let { g ->
        runCatching {
            val current = (g.invoke(this) as? org.gradle.api.provider.Provider<*>)?.orNull as? Collection<*>
            val list: MutableList<String> = current?.map { it.toString() }?.toMutableList() ?: mutableListOf()
            list.addAll(desktopRuntimeModules)
            list
        }.getOrNull()
    }
    val modulesApplied = merged?.let { m ->
        javaClass.methods
            .firstOrNull { it.name == "setModules" && it.parameterCount == 1 }
            ?.let { runCatching { it.invoke(this, m) }.isSuccess }
    }
    logger.lifecycle(
        "desktop runtime: includeAllModules=$includeApplied modules=${merged?.sorted()} " +
            "modulesApplied=$modulesApplied task=${javaClass.simpleName}"
    )
}

compose.desktop {
    application {
        mainClass = "com.spacemishka.app.amateurfunktraining.MainKt"

        // sqlite-jdbc reaches java.sql.DriverManager reflectively, so the packaged boot layer
        // has to add it explicitly: without this the installed app dies with
        // NoClassDefFoundError: java/sql/DriverManager while :desktop:run works fine.
        jvmArgs.add("--add-modules")
        jvmArgs.add("java.sql,java.prefs,java.logging,java.naming,java.xml,jdk.unsupported")

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)

            packageName = "Amateurfunk Training"
            packageVersion = "1.0.0"
            description = "Amateurfunk Training - desktop edition"
            vendor = "spacemishka"
            appResourcesRootDir = project.layout.projectDirectory.dir("resources")

            windows {
                menu = true
                perUserInstall = true
                iconFile.set(project.file("src/main/resources/icons/app_icon.ico"))
            }

            linux {
                iconFile.set(project.file("src/main/resources/icons/app_icon.png"))
            }
        }
    }
}
