#requires -Version 5
<#
Portable Windows packaging for Amateurfunk Training (desktop/JVM port).

Why this script exists: the Compose Gradle plugin builds its distribution runtime with jlink and
derives the module set from static analysis. sqlite-jdbc loads java.sql.DriverManager reflectively,
so java.sql is missing from that image and the installed app dies at startup with
NoClassDefFoundError: java/sql/DriverManager. jpackage gives full control over --add-modules, so
this script stages the jar + runtime jars with :desktop:stageForJpackage and builds the image.

Usage:
  powershell -ExecutionPolicy Bypass -File tools/package-windows.ps1
  powershell -ExecutionPolicy Bypass -File tools/package-windows.ps1 -Type msi
  powershell -ExecutionPolicy Bypass -File tools/package-windows.ps1 -JdkHome C:\Runtimes\jdk21
#>
[CmdletBinding()]
param(
    [string]$JdkHome = '',
    [ValidateSet('app-image', 'msi')] [string]$Type = 'app-image',
    [string]$Version = '1.0.0',
    [string]$Dest = 'dist'
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot

if (-not $JdkHome) {
    $eap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $props = (& java -XshowSettings:properties -version 2>&1 | Out-String)
    $ErrorActionPreference = $eap
    $line = ($props -split "`n" | Where-Object { $_ -match 'java\.home' } | Select-Object -First 1)
    if (-not $line) { throw 'Could not resolve java.home; pass -JdkHome.' }
    $JdkHome = ($line -split '=', 2)[1].Trim()
}
$jpackage = Join-Path $JdkHome 'bin\jpackage.exe'
if (-not (Test-Path $jpackage)) { throw "jpackage not found at $jpackage (need JDK 16+)." }

Push-Location $repo
try {
    & (Join-Path $repo 'gradlew.bat') ':desktop:stageForJpackage' '--console=plain'
    if ($LASTEXITCODE -ne 0) { throw 'gradle :desktop:stageForJpackage failed' }

    $inputDir = Join-Path $repo 'desktop\build\staging\jpackage'
    $outDir = Join-Path $repo $Dest
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null

    $appDir = Join-Path $outDir 'Amateurfunk Training'
    if (Test-Path $appDir) { Remove-Item -Recurse -Force $appDir }

    # jdk.unsupported: skiko uses sun.misc.Unsafe. java.sql: sqlite-jdbc. java.prefs: preferences.
    $modules = @(
        'java.base', 'java.datatransfer', 'java.desktop', 'java.logging', 'java.naming',
        'java.prefs', 'java.sql', 'java.sql.rowset', 'java.xml', 'jdk.crypto.ec', 'jdk.unsupported'
    ) -join ','

    $wixDir = Join-Path $repo 'tools\wix311'
    if ($Type -eq 'msi') {
        if (-not (Test-Path (Join-Path $wixDir 'candle.exe'))) {
            $zip = Join-Path $env:USERPROFILE '.gradle\compose-jb\wix311.zip'
            if (-not (Test-Path $zip)) { throw 'WiX 3.11 not found. Run :desktop:packageMsi once (the plugin downloads it to .gradle\compose-jb\wix311.zip), extract it to tools\wix311, or install WiX on PATH.' }
            Expand-Archive -Path $zip -DestinationPath $wixDir -Force
        }
        $env:PATH = "$wixDir;$env:PATH"
    }

    $license = Join-Path $repo 'LICENSE.md'
    $commonArgs = @(
        '--name', 'Amateurfunk Training',
        '--app-version', $Version,
        '--input', $inputDir,
        '--main-jar', 'desktop-1.0.jar',
        '--main-class', 'com.spacemishka.app.amateurfunktraining.MainKt',
        '--add-modules', $modules,
        '--java-options', '-Dfile.encoding=UTF-8',
        '--dest', $outDir
    )
    # Windows installer UX. The jpackage default is per-machine (ALLUSERS=2 -> Program Files,
    # UAC elevation required). --win-per-user-install lets the installer offer the per-user
    # scope (%LOCALAPPDATA%\Programs) with no elevation, and --win-shortcut-prompt/--win-dir-chooser
    # surface the pages that let users pick scope, folder and shortcuts.
    if ($Type -eq 'msi') {
        $commonArgs += @('--win-menu', '--win-menu-group', 'Amateurfunk Training',
            '--win-shortcut', '--win-shortcut-prompt', '--win-dir-chooser',
            '--win-per-user-install')
        # --license-file is installer-only: jpackage rejects it for --type app-image
        # ("Fehler: Option [--license-file] ist nicht gültig mit Typ [app-image]").
        if (Test-Path $license) { $commonArgs += @('--license-file', $license) }
    }

    $eapSave = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $jpOut = & $jpackage --type $Type @commonArgs 2>&1 | Out-String
    $code = $LASTEXITCODE
    $ErrorActionPreference = $eapSave
    Write-Host "jpackage output:`n$jpOut"
    if ($code -ne 0) { throw "jpackage --type $Type failed (exit $code)" }

    if ($Type -eq 'app-image') {
        $zip = Join-Path $outDir "AmateurfunkTraining-$Version-win-x64-portable.zip"
        if (Test-Path $zip) { Remove-Item -Force $zip }
        Compress-Archive -Path $appDir -DestinationPath $zip
        Write-Host "app image : $appDir"
        Write-Host "portable  : $zip"
    } else {
        Get-ChildItem -Path $outDir -Filter '*.msi' | ForEach-Object { Write-Host "msi : $($_.FullName)" }
    }
}
finally {
    Pop-Location
}
