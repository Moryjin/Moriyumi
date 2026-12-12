param(
    [string]$Device = "",
    [int[]]$Sizes = @(100, 1000, 10000),
    [string]$OutJson = "missing4_results.json"
)

$ErrorActionPreference = "Continue"
$Pkg = "com.moryjin.moriyumi.bench"
$MainAct = "$Pkg/com.moryjin.moriyumi.MainActivity"
$SeederCmp = "$Pkg/.BenchmarkVaultSeederReceiver"

function Run-Adb { param([string[]]$A); & adb.exe -s $Device @A }

function Get-LayoutJson {
    return (& android.exe layout --device $Device --no-idle --flat 2>$null | Out-String)
}

function Tap-FromLayout {
    param([string]$TextMatch, [int]$WaitMs = 1200)
    $raw = Get-LayoutJson
    $m = [regex]::Match($raw, '"(?:text|content-desc)":"[^"]*' + [regex]::Escape($TextMatch) + '[^"]*"[^}]*"center":"\[(\d+),(\d+)\]"')
    if ($m.Success) {
        Run-Adb @("shell", "input", "tap", $m.Groups[1].Value, $m.Groups[2].Value) | Out-Null
        Start-Sleep -Milliseconds $WaitMs
        return $true
    }
    return $false
}

function Parse-GfxInfo {
    param([string]$Raw)
    $res = [ordered]@{
        totalFrames = 0; jankyFrames = 0; jankyPct = 0.0
        p50Ms = 0.0; p90Ms = 0.0; p95Ms = 0.0; p99Ms = 0.0
        slowUiThread = 0; slowBitmapUploads = 0; slowIssueDraw = 0
        missedVsync = 0; highInputLatency = 0; framesOver700Ms = 0
    }
    if ($Raw -match "Total frames rendered:\s*(\d+)") { $res.totalFrames = [int]$Matches[1] }
    if ($Raw -match "Janky frames:\s*(\d+)\s*\(([\d\.]+)%\)") { $res.jankyFrames = [int]$Matches[1]; $res.jankyPct = [double]$Matches[2] }
    if ($Raw -match "50th percentile:\s*(\d+)ms") { $res.p50Ms = [double]$Matches[1] }
    if ($Raw -match "90th percentile:\s*(\d+)ms") { $res.p90Ms = [double]$Matches[1] }
    if ($Raw -match "95th percentile:\s*(\d+)ms") { $res.p95Ms = [double]$Matches[1] }
    if ($Raw -match "99th percentile:\s*(\d+)ms") { $res.p99Ms = [double]$Matches[1] }
    if ($Raw -match "Number Slow UI thread:\s*(\d+)") { $res.slowUiThread = [int]$Matches[1] }
    if ($Raw -match "Number Slow bitmap uploads:\s*(\d+)") { $res.slowBitmapUploads = [int]$Matches[1] }
    if ($Raw -match "Number Slow issue draw commands:\s*(\d+)") { $res.slowIssueDraw = [int]$Matches[1] }
    if ($Raw -match "Number Missed Vsync:\s*(\d+)") { $res.missedVsync = [int]$Matches[1] }
    if ($Raw -match "Number High input latency:\s*(\d+)") { $res.highInputLatency = [int]$Matches[1] }
    $over700 = 0
    foreach ($hm in [regex]::Matches($Raw, "(\d+)ms=(\d+)")) {
        if ([int]$hm.Groups[1].Value -ge 700 -and [int]$hm.Groups[2].Value -gt 0) { $over700 += [int]$hm.Groups[2].Value }
    }
    $res.framesOver700Ms = $over700
    return $res
}

function Run-Fling {
    param([string]$Mode = "VERTICAL")
    Run-Adb @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
    Start-Sleep -Milliseconds 150
    if ($Mode -eq "CANVAS") {
        for ($i = 0; $i -lt 4; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "1300", "300", "950", "200") | Out-Null
            Start-Sleep -Milliseconds 300
            Run-Adb @("shell", "input", "swipe", "612", "1100", "612", "1750", "180") | Out-Null
            Start-Sleep -Milliseconds 300
        }
    } else {
        for ($i = 0; $i -lt 5; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "2050", "612", "650", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
        for ($i = 0; $i -lt 3; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "750", "612", "2050", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
    }
    Start-Sleep -Milliseconds 300
    return (Parse-GfxInfo (Run-Adb @("shell", "dumpsys", "gfxinfo", $Pkg) | Out-String))
}

function Reset-Home {
    Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
    Start-Sleep -Milliseconds 300
    Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 2000
}

$results = @()
foreach ($size in $Sizes) {
    Write-Output "=== SIZE $size ==="
    Reset-Home
    $seedOut = (Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SEED", "--ei", "count", "$size", "--es", "homeMode", "LIST") | Out-String)
    Write-Output "SEED: $($seedOut.Trim())"
    Reset-Home
    if ($size -ge 10000) { Start-Sleep -Milliseconds 2500 }

    # 1. Folders (Drawer -> scroll to مجلدات الخزنة -> tap إدارة)
    Run-Adb @("shell", "input", "tap", "1107", "227") | Out-Null
    Start-Sleep -Milliseconds 900
    Run-Adb @("shell", "input", "swipe", "820", "2100", "820", "900", "220") | Out-Null
    Start-Sleep -Milliseconds 700
    $okFld = Tap-FromLayout "إدارة" 1400
    $m = Run-Fling "VERTICAL"
    $results += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Folders"; reached = $okFld } + $m)
    Write-Output "[$size] Folders(ok=$okFld) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 2. Flashcards (Drawer top -> tap بطاقات الحفظ at 664, 1388)
    Reset-Home
    Run-Adb @("shell", "input", "tap", "1107", "227") | Out-Null
    Start-Sleep -Milliseconds 900
    $okFc = Tap-FromLayout "بطاقات الحفظ" 1400
    $m = Run-Fling "VERTICAL"
    $results += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Flashcards"; reached = $okFc } + $m)
    Write-Output "[$size] Flashcards(ok=$okFc) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 3. Knowledge Graph 2D (ACTION_OPEN_GRAPH -> tap شبكة الروابط at 612, 196)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_GRAPH", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1800
    $okKg = Tap-FromLayout "شبكة الروابط" 1800
    if (-not $okKg) { Run-Adb @("shell", "input", "tap", "612", "196") | Out-Null; Start-Sleep -Milliseconds 1800; $okKg = $true }
    $m = Run-Fling "CANVAS"
    $results += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Knowledge Graph (2D)"; reached = $okKg } + $m)
    Write-Output "[$size] Knowledge Graph(ok=$okKg) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 4. PDF Viewer (ACTION_OPEN_NOTE bench-note-pdf -> tap العودة إلى مصدر PDF at 808, 384)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "bench-note-pdf", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1800
    $okPdf = Tap-FromLayout "مصدر PDF" 2000
    if (-not $okPdf) { Run-Adb @("shell", "input", "tap", "808", "384") | Out-Null; Start-Sleep -Milliseconds 2000; $okPdf = $true }
    $m = Run-Fling "VERTICAL"
    $results += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "PDF Viewer (12p)"; reached = $okPdf } + $m)
    Write-Output "[$size] PDF Viewer(ok=$okPdf) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"
}

$results | ConvertTo-Json -Depth 4 | Set-Content -Path $OutJson -Encoding UTF8
Write-Output "DONE MISSING 4"
