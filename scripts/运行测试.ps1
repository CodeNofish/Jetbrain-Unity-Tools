param([string[]]$GradleArgs = @())

$ErrorActionPreference = "Stop"
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $projectRoot

$gradlew = if (Test-Path (Join-Path $projectRoot "gradlew.bat")) { ".\gradlew.bat" } else { "./gradlew" }
& $gradlew clean test -x instrumentCode -x instrumentTestCode --console=plain @GradleArgs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
