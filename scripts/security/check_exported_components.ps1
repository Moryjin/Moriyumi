param(
    [string]$ApkPath = "",
    [string]$Aapt2Path = "",
    [switch]$AllowBenchmarkSeeder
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

Write-Host "=== Stage 3P Exported Components Audit ==="
$lines = & $Aapt2Path dump xmltree $ApkPath --file AndroidManifest.xml
$components = @()
$curType = $null
$curName = $null
$curExported = $null
$curIndent = -1

function Flush-Component {
    if ($curType -and $curName) {
        $script:components += [PSCustomObject]@{
            Type     = $curType
            Name     = $curName
            Exported = $curExported
        }
    }
}

foreach ($line in $lines) {
    if ($line -match '^(\s*)E:\s+(activity|activity-alias|service|receiver|provider)\s+') {
        Flush-Component
        $curIndent = $matches[1].Length
        $curType = $matches[2]
        $curName = $null
        $curExported = "unspecified"
        continue
    }
    if ($curType) {
        if ($line -match '^(\s*)E:\s+' -and $matches[1].Length -le $curIndent) {
            Flush-Component
            $curType = $null
            $curName = $null
            $curExported = $null
            continue
        }
        # Only inspect direct child attributes of the component (indent = curIndent + 2)
        if ($line -match '^(\s*)A:\s+http://schemas\.android\.com/apk/res/android:name\([^)]*\)="([^"]+)"') {
            if ($matches[1].Length -eq ($curIndent + 2) -and -not $curName) {
                $curName = $matches[2]
            }
        } elseif ($line -match '^(\s*)A:\s+http://schemas\.android\.com/apk/res/android:exported\([^)]*\)=(\w+)') {
            if ($matches[1].Length -eq ($curIndent + 2)) {
                $curExported = $matches[2]
            }
        }
    }
}
Flush-Component

$components | Format-Table Type, Exported, Name -AutoSize

$allowlistFile = Join-Path $PSScriptRoot "approved_exported_components.txt"
$allowlist = @(Get-Content $allowlistFile | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith("#") })
if ($AllowBenchmarkSeeder -or ($ApkPath -like "*benchmark*")) {
    $allowlist += "com.moryjin.moriyumi.bench.BenchmarkVaultSeederReceiver"
}

$unexpected = @()
foreach ($c in $components) {
    if ($c.Exported -eq "true" -or $c.Exported -eq "0xffffffff") {
        if ($allowlist -notcontains $c.Name) {
            $unexpected += "$($c.Type): $($c.Name)"
        }
    }
}

if ($unexpected.Count -gt 0) {
    throw "FAIL: Unexpected exported components not in allowlist: $($unexpected -join ', ')"
}

Write-Host "PASS: All exported components match the approved allowlist ($($allowlist -join ', '))."
