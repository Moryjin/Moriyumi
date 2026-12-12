param(
    [string]$ApkPath = "",
    [string]$Aapt2Path = ""
)

$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path

if (-not $ApkPath) {
    $candidates = @(
        (Join-Path $repoRoot "app\build\outputs\apk\release\app-release.apk"),
        (Join-Path $repoRoot "app\build\outputs\apk\release\app-release-unsigned.apk"),
        (Join-Path $repoRoot "app\build\outputs\apk\benchmark\app-benchmark.apk")
    )
    $ApkPath = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $ApkPath) {
        throw "No release or benchmark APK found. Run .\gradlew.bat :app:assembleBenchmark first."
    }
}

if (-not $Aapt2Path) {
    $sdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
    $Aapt2Path = Get-ChildItem -Path (Join-Path $sdkRoot "build-tools") -Recurse -Filter "aapt2.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
    if (-not $Aapt2Path) {
        throw "Could not find aapt2.exe under '$sdkRoot\build-tools'."
    }
}

Write-Host "=== Stage 3P Merged Manifest Dump & Baseline Diff ==="
Write-Host "APK  : $ApkPath"
Write-Host "AAPT2: $Aapt2Path"

$permLines = & $Aapt2Path dump permissions $ApkPath
$pkgLine = ($permLines | Where-Object { $_ -like "package:*" } | Select-Object -First 1)
$pkgName = ($pkgLine -replace "^package:\s*", "").Trim()
Write-Host "Package: $pkgName"

$actualPerms = @()
foreach ($line in $permLines) {
    if ($line -match "^uses-permission:\s*name='([^']+)'") {
        $p = $matches[1]
        if ($p -eq "android.permission.INTERNET") {
            throw "FAIL: Forbidden android.permission.INTERNET detected in merged manifest!"
        }
        $normalized = $p -replace ("^" + [regex]::Escape($pkgName) + "\."), "<PACKAGE>."
        $actualPerms += $normalized
    }
}
$actualPerms = $actualPerms | Sort-Object -Unique

$baselineFile = Join-Path $PSScriptRoot "approved_permissions_baseline.txt"
$expectedPerms = Get-Content $baselineFile | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith("#") } | Sort-Object -Unique

$diff = Compare-Object -ReferenceObject $expectedPerms -DifferenceObject $actualPerms
if ($diff) {
    Write-Host "Permission baseline mismatch:" -ForegroundColor Red
    $diff | Format-Table InputObject, SideIndicator -AutoSize
    exit 1
}

$xmltree = (& $Aapt2Path dump xmltree $ApkPath --file AndroidManifest.xml) -join "`n"
if ($xmltree -match "android:debuggable\([^)]*\)=true|android:debuggable\([^)]*\)=0xffffffff") {
    throw "FAIL: APK has android:debuggable=true!"
}
if ($xmltree -notmatch "android:allowBackup\([^)]*\)=false") {
    throw "FAIL: APK missing android:allowBackup=false!"
}
if ($xmltree -notmatch "android:usesCleartextTraffic\([^)]*\)=false") {
    throw "FAIL: APK missing android:usesCleartextTraffic=false!"
}
if ($xmltree -notmatch "android:dataExtractionRules\(") {
    throw "FAIL: APK missing android:dataExtractionRules!"
}

Write-Host "PASS: Permissions match approved baseline ($($actualPerms.Count) permissions, ZERO INTERNET), allowBackup=false, usesCleartextTraffic=false, dataExtractionRules present, debuggable=false."
