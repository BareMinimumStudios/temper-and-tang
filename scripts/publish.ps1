[CmdletBinding(SupportsShouldProcess)]
param(
    [ValidateSet("prepare", "github", "modrinth", "curseforge", "all")]
    [string]$Target = "prepare",

    [ValidateSet("all", "fabric", "forge", "neoforge")]
    [string]$Loader = "all",

    [ValidateSet("alpha", "beta", "release")]
    [string]$Channel = "release",

    [ValidateSet("1.20.1", "1.21.1", "26.3")]
    [string]$Minecraft = "1.21.1",

    [switch]$Upload
)

$ErrorActionPreference = "Stop"
$secondLoader = if ($Minecraft -eq "1.20.1") { "forge" } else { "neoforge" }
if ($Loader -notin @("all", "fabric", $secondLoader)) {
    throw "Minecraft $Minecraft requires fabric or $secondLoader."
}
if ($Target -ne "prepare" -and -not $Upload) {
    throw "Pass -Upload to dispatch a publishing run, or use -Target prepare."
}
if ($Target -eq "prepare" -and $Upload) {
    throw "Choose github, modrinth, curseforge, or all with -Upload."
}
if (-not $PSCmdlet.ShouldProcess("Minecraft $Minecraft, $Loader, $Target ($Channel)", "Dispatch publish.yml on remote main")) {
    return
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw "Install GitHub CLI and sign in, or dispatch Prepare or publish from GitHub Actions."
}

$repository = "BareMinimumStudios/temper-and-tang"
& gh workflow run publish.yml --repo $repository --ref main -f "minecraft=$Minecraft" -f "target=$Target" -f "loader=$Loader" -f "channel=$Channel"
if ($LASTEXITCODE -ne 0) {
    throw "GitHub did not accept the workflow dispatch."
}
Write-Host "Dispatched $Target. See https://github.com/$repository/actions/workflows/publish.yml"
