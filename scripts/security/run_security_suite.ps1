param(
    [string]$ApkPath = "",
    [switch]$SkipGradle
)

$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Push-Location $repoRoot
try {
    if (-not $SkipGradle) {
        Write-Host ">>> [1/5] Running all module unit tests (including Stage 3P security & hostile fixtures)..."
        & .\gradlew.bat :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:test :app:testDebugUnitTest :desktop:test
        if ($LASTEXITCODE -ne 0) { throw "Unit tests failed" }

        Write-Host ">>> [2/5] Running Android Lint (:app:lintDebug)..."
        & .\gradlew.bat :app:lintDebug
        if ($LASTEXITCODE -ne 0) { throw "Android Lint failed" }
    }

    Write-Host ">>> [3/5] Auditing merged APK manifest & permissions baseline..."
    & (Join-Path $PSScriptRoot "dump_and_diff_manifest.ps1") -ApkPath $ApkPath
    if ($LASTEXITCODE -ne 0) { throw "Manifest diff failed" }

    Write-Host ">>> [4/5] Auditing exported components against allowlist..."
    & (Join-Path $PSScriptRoot "check_exported_components.ps1") -ApkPath $ApkPath
    if ($LASTEXITCODE -ne 0) { throw "Exported component audit failed" }

    Write-Host ">>> [5/5] Scanning repository & git history for secrets and local path leaks..."
    & (Join-Path $PSScriptRoot "scan_repo_secrets.ps1")
    if ($LASTEXITCODE -ne 0) { throw "Secret scan failed" }

    Write-Host ""
    Write-Host "ALL STAGE 3P SECURITY VERIFICATION CHECKS PASSED." -ForegroundColor Green
} finally {
    Pop-Location
}
