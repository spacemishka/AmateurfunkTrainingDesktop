# Amateurfunk Training — Desktop

Desktop port of the Android app [AmateurfunkTraining](file:///F:/Android/AmateurfunkTraining) (Kotlin + Jetpack Compose).
Runs on **Windows** and **Linux**. Full feature parity: Fragenkatalog practice (Leitner), exam simulation, results,
question search, topic lexicon, reference hub (formulas + reference tables), phonetic-alphabet quiz, calculator,
settings/backup, and the Morse/CW module.

License: NC-OSL v1.1 — non-commercial, share-alike, © 2024–present spacemishka. See `LICENSE.md`.
The Android app in `F:/Android/AmateurfunkTraining` is **not** modified by this repo; shared Kotlin sources are copied here.

## Requirements

- JDK 21 (build + run) — `jpackage` from JDK 21 is used for the installers.
- Gradle 9.6.0 (wrapper included: `./gradlew`, `gradlew.bat`).
- For `.msi` packaging: Windows with WiX 3.11 available (extract `~/.gradle/compose-jb/wix311.zip` to
  `tools/wix311/`, the script does it for you, or put `candle.exe` on `PATH`).
- For `.deb`: Linux with `dpkg`. For `.rpm`: Linux with `rpmbuild`. The portable app-image needs neither.

## Run

```bash
./gradlew :desktop:run            # dev run from the JDK (verified: opens the window, no exceptions)
./gradlew :desktop:hotDev         # hot reload dev run
```

`:desktop:runDistributable` (the Compose plugin's jlink image) currently fails at startup with
`NoClassDefFoundError: java/sql/DriverManager` — see *Packaged runtime* below. Use the jpackage
distributions instead.

## Package

Windows (run on Windows; `powershell -ExecutionPolicy Bypass -File tools/package-windows.ps1` also works):

```powershell
tools\package-windows.ps1                      # portable app-image + dist\*.zip
tools\package-windows.ps1 -Type msi            # dist\Amateurfunk Training-1.0.0.msi
tools\package-windows.ps1 -JdkHome C:\Runtimes\jdk21
```

Linux:

```bash
tools/package-linux.sh                 # jpackage .deb + .rpm into dist/
tools/package-appimage-linux.sh        # dist/Amateurfunk Training/ + portable .tar.gz
tools/package-linux.sh compose         # Gradle :desktop:packageDeb :desktop:packageRpm
```

Artifacts: `dist/*.msi`, `dist/*.zip`, `dist/*.deb`, `dist/*.rpm`, `dist/*.tar.gz`, plus the runnable
app image in `dist/Amateurfunk Training/` (launcher `Amateurfunk Training.exe` / `Amateurfunk Training`
with a bundled runtime). Gradle stages the jars for jpackage with `:desktop:stageForJpackage`
(`desktop/build/staging/jpackage/`).

GitHub Actions: `.github/workflows/desktop.yml` compiles on `windows-latest` and `ubuntu-latest`, then
produces the MSI + zip and the deb/rpm + tar.gz as upload artifacts.

## Installing on Windows

`dist/Amateurfunk Training-1.0.0.msi` offers two install scopes (the scope is fixed per installation, so
uninstall first — Settings → Apps → "Amateurfunk Training" — before switching scopes or installing a new build):

- **Just me** (default) → `%LOCALAPPDATA%\Programs\Amateurfunk Training`. No elevation prompt.
- **All users** → `C:\Program Files\Amateurfunk Training`. Program Files is protected, so UAC elevation is
  required and the installer relaunches itself elevated to write there.

Shortcuts: Start Menu → **Amateurfunk Training → Amateurfunk Training**, plus a desktop shortcut; the shortcut
page lets you uncheck either. If neither box appears, the MSI predates the shortcut flags in
`tools/package-windows.ps1` (`--win-per-user-install --win-menu --win-menu-group "Amateurfunk Training"
--win-shortcut --win-shortcut-prompt --win-dir-chooser`) — rebuild with `-Type msi`. Older installs that landed
in `C:\Program Files\Amateurfunk Training` were per-machine and carried no shortcut at all (the old MSI had no
shortcut component, which is why no Start Menu entry appeared).

Customise the dialogs by dropping `ShortcutPromptDlg.wxs`, `main.wxs` or `overrides.wxi` next to the packaging
script — jpackage picks them up automatically. A declined UAC prompt fails the install with exit code 1619
(`ERROR_CANCELLED`); verbose logs come from `msiexec /i "…msi" /qn /l*v install.log` run from an elevated shell.

End users need no Java: the installer ships its own trimmed runtime (`runtime\bin\jvm.dll`, modules
`java.base java.datatransfer java.xml java.prefs java.desktop java.logging java.naming java.sql
java.sql.rowset jdk.crypto.ec jdk.unsupported`), and `Amateurfunk Training.exe` loads `jvm.dll` in-process. The
portable zip is the same app image unzipped anywhere — it creates no shortcuts and needs no admin.

## Architecture notes

- Single Gradle module `:desktop`, JVM Compose (Compose plugin 1.10.3, Kotlin 2.2.10, `jvmToolchain(21)`).
- `android.*` and `androidx.*` APIs the shared code expects are provided by shims in
  `desktop/src/main/kotlin/androidcompat/`; `R.string/R.drawable/R.raw/R.attr` resolve through
  `desktop/src/main/kotlin/.../desktop/AppStrings.kt` and `.../R.kt`.
- Persistence: own SQLite file via `org.xerial:sqlite-jdbc`; schema in
  `.../core/data/AmateurfunkDbHelper.kt` (version 3, 6 tables, `PRAGMA foreign_keys=ON`).
- App data directory: `%APPDATA%/AmateurfunkTraining` (Windows) — `data/` (SQLite), `cache/`,
  `prefs/*.properties`, `icons/`, `drawables/`. Settings are properties-file backed
  (`DesktopPreferences` in `desktop/DesktopPlatform.kt`); the `java.util.prefs` backend was removed
  because it emitted Windows registry warnings.
- Composition root: `desktop/src/main/kotlin/Main.kt` (`mainClass = com.spacemishka.app.amateurfunktraining.MainKt`)
  → `application { Window { SyncWindowMetrics { DesktopPlatformProvider { ActivityRootHost { ThemedApp } } } } }`,
  `AppRoot.kt` = `AmateurfunkApp(...)` with the `sealed interface Screen` navigation model.
- Morse audio uses `javax.sound.sampled.SourceDataLine` through the `AudioTrack` shim
  (`androidcompat/AndroidMedia.kt`): 44100 Hz, 16-bit, envelope ramp 5 ms, default 600 Hz, profiles SINE/NOISY/FADING.
- Packaged runtime: sqlite-jdbc reaches `java.sql.DriverManager` reflectively, so the Compose plugin's
  jdeps-based module detection misses `java.sql`; its jlink image then crashes with
  `NoClassDefFoundError: java/sql/DriverManager`. Config-time module injection into the plugin's
  `createRuntimeImage` task reports `applied=true` but the plugin reassigns `modules` at execution time,
  so it has no effect. The shipped distributions therefore come from `jpackage` with an explicit
  `--add-modules java.base,java.datatransfer,java.desktop,java.logging,java.naming,java.prefs,java.sql,
  java.sql.rowset,java.xml,jdk.crypto.ec,jdk.unsupported` (`jdk.unsupported` = `sun.misc.Unsafe` for skiko).
  Note: jpackage's app version flag is `--app-version`; plain `--version` only prints the tool version.

## Platform status

| Platform | Build | Installer | Notes |
| --- | --- | --- | --- |
| Windows | ✅ verified | `.msi` + portable zip ✅ verified (jpackage) | `dist/Amateurfunk Training-1.0.0.msi`, `dist/AmateurfunkTraining-1.0.0-win-x64-portable.zip`; app image launches with 2 processes and empty stderr |
| Linux | code is portable JVM/Compose | `.deb`/`.rpm` + `.tar.gz` scripts ready, built by CI on `ubuntu-latest` | not yet run on a Linux host from this machine; icon `src/main/resources/icons/app_icon.png` present |
| iOS | not started | — | requires macOS + Xcode; deferred target |

The memory bank in [`memory-bank/`](memory-bank/README.md) is the working notebook: decisions with
rationale, exact commands, the gotcha list, and the open TODO list. `MEMORY-BANK.md` at the repo root is a
pointer into it. Keep `memory-bank/activeContext.md` and `memory-bank/progress.md` current.
