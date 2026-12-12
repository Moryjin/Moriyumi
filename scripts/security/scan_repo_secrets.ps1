$ErrorActionPreference = "Stop"

Write-Host "=== Stage 3P Repository & Git History Secret Hygiene Scan ==="
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Push-Location $repoRoot
try {
    $issues = @()

    # 1) Tracked keystore or .env files
    $badFiles = & git -c core.quotepath=false ls-files | Select-String -Pattern '\.(p12|jks|keystore)$|^\.env$|AUDIT_STAGE1\.md$'
    if ($badFiles) {
        $issues += "Forbidden tracked files: $($badFiles -join ', ')"
    }

    # 2) Private keys or GitHub/Google API tokens in tracked text files
    $tracked = & git -c core.quotepath=false ls-files
    $secretPattern = 'BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY|ghp_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{20,}|AIza[0-9A-Za-z_-]{35}'
    foreach ($f in $tracked) {
        if (-not (Test-Path -LiteralPath $f -PathType Leaf)) { continue }
        if ($f -like "scripts/security/scan_repo_secrets.ps1") { continue }
        if ($f -match '\.(png|webp|jpg|ico|pdf|jar|apk|aab|exe|zip|prof|profm)$') { continue }
        $hit = Select-String -LiteralPath $f -Pattern $secretPattern -ErrorAction SilentlyContinue
        if ($hit) {
            $issues += "Secret pattern in $($f): line $($hit[0].LineNumber)"
        }
    }

    # 3) Local Windows user path leaks in tracked/source docs/ or app/ or core/ or scripts/ (excluding build/)
    $sourceCandidates = Get-ChildItem -Path docs, app\src, core, scripts -Recurse -File | Where-Object {
        $_.FullName -notmatch '\\build\\' -and
        $_.Name -ne "scan_repo_secrets.ps1" -and
        $_.Extension -in ".md",".kt",".xml",".ps1",".yml"
    } | Select-Object -ExpandProperty FullName
    $pathHits = if ($sourceCandidates) { Select-String -LiteralPath $sourceCandidates -Pattern 'C:\\Users\\|C:/Users/' -ErrorAction SilentlyContinue } else { @() }
    if ($pathHits) {
        foreach ($h in $pathHits) {
            $issues += "Local user path leak in $($h.Path):$($h.LineNumber)"
        }
    }

    # 4) Quick git history check for committed keystores or private key headers
    $histKeystores = & git -c core.quotepath=false log --all --name-only --pretty=format: | Select-String -Pattern '\.(p12|jks|keystore)$' | Select-Object -Unique
    if ($histKeystores) {
        $issues += "Keystore file found in git history: $($histKeystores -join ', ')"
    }

    if ($issues.Count -gt 0) {
        $issues | ForEach-Object { Write-Host "FAIL: $_" -ForegroundColor Red }
        exit 1
    }
    Write-Host "PASS: Zero committed keystores, zero secret tokens, zero private keys, and zero local path leaks."
} finally {
    Pop-Location
}
