$ErrorActionPreference = "Stop"

param(
    [string]$ServerUrl = ""
)

function Find-Jdk17 {
    $candidates = @(
        "C:\Program Files\Eclipse Adoptium\jdk-17.0.15.6-hotspot",
        "C:\Program Files\Eclipse Adoptium\jdk-17.0.14.7-hotspot",
        "C:\Program Files\Eclipse Adoptium\jdk-17.0.13.11-hotspot"
    )

    foreach ($path in $candidates) {
        if (Test-Path "$path\bin\java.exe") {
            return $path
        }
    }

    $adoptiumRoot = "C:\Program Files\Eclipse Adoptium"
    if (Test-Path $adoptiumRoot) {
        $jdk = Get-ChildItem -Path $adoptiumRoot -Directory -Filter "jdk-17*" |
            Sort-Object Name -Descending |
            Select-Object -First 1
        if ($jdk -and (Test-Path "$($jdk.FullName)\bin\java.exe")) {
            return $jdk.FullName
        }
    }

    return $null
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptDir

$jdk17 = Find-Jdk17
if (-not $jdk17) {
    Write-Host "No encontre JDK 17 en el equipo." -ForegroundColor Yellow
    Write-Host "Instala con: winget install EclipseAdoptium.Temurin.17.JDK" -ForegroundColor Yellow
    exit 1
}

$env:JAVA_HOME = $jdk17
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

Write-Host "Usando JAVA_HOME=$env:JAVA_HOME" -ForegroundColor Cyan
java -version

$gradleCmd = $null
if (Test-Path ".\gradlew.bat") {
    $gradleCmd = ".\gradlew.bat"
} elseif (Test-Path ".\.tools\gradle\bin\gradle.bat") {
    $gradleCmd = ".\.tools\gradle\bin\gradle.bat"
} elseif (Get-Command gradle -ErrorAction SilentlyContinue) {
    $gradleCmd = "gradle"
} else {
    Write-Host "No encontre Gradle ni gradlew.bat." -ForegroundColor Yellow
    Write-Host "Instala con: winget install Gradle.Gradle" -ForegroundColor Yellow
    exit 1
}

if ([string]::IsNullOrWhiteSpace($ServerUrl)) {
    & $gradleCmd clean :app:assembleDebug
} else {
    & $gradleCmd clean :app:assembleDebug "-PSERVER_URL=$ServerUrl"
}
if ($LASTEXITCODE -ne 0) {
    Write-Host "Fallo la compilacion." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host "APK lista en app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor Green
