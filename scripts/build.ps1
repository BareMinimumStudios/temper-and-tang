param(
    [switch]$Clean,
    [string]$Version = "",
    [ValidateSet("1.20.1", "1.21.1", "26.3")][string]$Minecraft = "1.21.1"
)
$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$previousTarget = $env:TEMPER_MINECRAFT_TARGET
$previousVersion = $env:TEMPER_BUILD_VERSION
$env:TEMPER_MINECRAFT_TARGET = $Minecraft
$env:TEMPER_BUILD_VERSION = $Version
Push-Location $repoRoot
try {
    $buildArgs = @("check", "build", "--console=plain", "-PminecraftTarget=$Minecraft")
    if ($Clean) { $buildArgs = @("clean") + $buildArgs }
    if ($Version) {
        $buildArgs += "-Pmod_version=$Version"
    }
    & python scripts/prepare_release.py --check
    if ($LASTEXITCODE -ne 0) { throw "Release metadata check failed." }
    & .\gradlew.bat @buildArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed ($LASTEXITCODE)." }
    & python scripts/verify_resources.py
    if ($LASTEXITCODE -ne 0) { throw "Resource verification failed." }
    & python scripts/verify_models.py
    if ($LASTEXITCODE -ne 0) { throw "Model verification failed." }
    & python scripts/verify_artifacts.py
    if ($LASTEXITCODE -ne 0) { throw "Artifact verification failed." }
    & python scripts/prepare_release.py
    if ($LASTEXITCODE -ne 0) { throw "Release staging failed." }
} finally {
    Pop-Location
    $env:TEMPER_MINECRAFT_TARGET = $previousTarget
    $env:TEMPER_BUILD_VERSION = $previousVersion
}
