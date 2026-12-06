param(
    [string]$RiderVersion = "2026.3.0.2",
    [string[]]$GradleArgs = @()
)

$ErrorActionPreference = "Stop"
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $projectRoot

$gradlew = if (Test-Path (Join-Path $projectRoot "gradlew.bat")) { ".\gradlew.bat" } else { "./gradlew" }
& $gradlew runIde "-PplatformType=RD" "-PplatformVersion=$RiderVersion" -x instrumentCode --console=plain @GradleArgs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
