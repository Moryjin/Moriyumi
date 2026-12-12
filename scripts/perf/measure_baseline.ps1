param(
    [string]$Device = "",
    [int[]]$Sizes = @(100, 1000, 10000),
    [string]$OutJson = "baseline_results.json"
)

$ErrorActionPreference = "Continue"
$Pkg = "com.moryjin.moriyumi.bench"
$MainAct = "$Pkg/com.moryjin.moriyumi.MainActivity"
$SeederCmp = "$Pkg/.BenchmarkVaultSeederReceiver"

function Run-Adb {
    param([string[]]$A)
    & adb.exe -s $Device @A
}

function Dump-UiXml {
    Run-Adb @("shell", "uiautomator", "dump", "/sdcard/bench_ui.xml") | Out-Null
    return (Run-Adb @("shell", "cat", "/sdcard/bench_ui.xml") | Out-String)
}

function Tap-ByPattern {
    param([string]$Pattern, [int]$WaitMs = 900)
    $xml = Dump-UiXml
    $m = [regex]::Match($xml, '(?:text|content-desc)="([^"]*' + $Pattern + '[^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if ($m.Success) {
        $cx = [int](([int]$m.Groups[2].Value + [int]$m.Groups[4].Value) / 2)
        $cy = [int](([int]$m.Groups[3].Value + [int]$m.Groups[5].Value) / 2)
        Run-Adb @("shell", "input", "tap", "$cx", "$cy") | Out-Null
        Start-Sleep -Milliseconds $WaitMs
        return $true
    }
    return $false
}

function Open-DrawerAndTap {
    param([string]$TargetPattern, [bool]$ScrollDrawerDown = $false)
    # Return to Notes tab cleanly first
    Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
    Start-Sleep -Milliseconds 350
    Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1600
    # Tap Drawer icon (top-right in RTL)
    if (-not (Tap-ByPattern "القائمة الجانبية" 800)) {
        Run-Adb @("shell", "input", "tap", "1107", "227") | Out-Null
        Start-Sleep -Milliseconds 800
    }
    if ($ScrollDrawerDown) {
        Run-Adb @("shell", "input", "swipe", "820", "2100", "820", "600", "220") | Out-Null
        Start-Sleep -Milliseconds 600
    }
    if (-not (Tap-ByPattern $TargetPattern 1200)) {
        # Scroll further down in drawer and retry
        Run-Adb @("shell", "input", "swipe", "820", "2100", "820", "450", "220") | Out-Null
        Start-Sleep -Milliseconds 600
        return (Tap-ByPattern $TargetPattern 1200)
    }
    return $true
}

function Parse-GfxInfo {
    param([string]$Raw)
    $res = [ordered]@{
        totalFrames = 0
        jankyFrames = 0
        jankyPct = 0.0
        p50Ms = 0.0
        p90Ms = 0.0
        p95Ms = 0.0
        p99Ms = 0.0
        slowUiThread = 0
        slowBitmapUploads = 0
        slowIssueDraw = 0
        missedVsync = 0
        highInputLatency = 0
        framesOver700Ms = 0
    }
    if ($Raw -match "Total frames rendered:\s*(\d+)") { $res.totalFrames = [int]$Matches[1] }
    if ($Raw -match "Janky frames:\s*(\d+)\s*\(([\d\.]+)%\)") {
        $res.jankyFrames = [int]$Matches[1]
        $res.jankyPct = [double]$Matches[2]
    }
    if ($Raw -match "50th percentile:\s*(\d+)ms") { $res.p50Ms = [double]$Matches[1] }
    if ($Raw -match "90th percentile:\s*(\d+)ms") { $res.p90Ms = [double]$Matches[1] }
    if ($Raw -match "95th percentile:\s*(\d+)ms") { $res.p95Ms = [double]$Matches[1] }
    if ($Raw -match "99th percentile:\s*(\d+)ms") { $res.p99Ms = [double]$Matches[1] }
    if ($Raw -match "Number Slow UI thread:\s*(\d+)") { $res.slowUiThread = [int]$Matches[1] }
    if ($Raw -match "Number Slow bitmap uploads:\s*(\d+)") { $res.slowBitmapUploads = [int]$Matches[1] }
    if ($Raw -match "Number Slow issue draw commands:\s*(\d+)") { $res.slowIssueDraw = [int]$Matches[1] }
    if ($Raw -match "Number Missed Vsync:\s*(\d+)") { $res.missedVsync = [int]$Matches[1] }
    if ($Raw -match "Number High input latency:\s*(\d+)") { $res.highInputLatency = [int]$Matches[1] }
    # Count frames > 700ms from HISTOGRAM: 750ms=N 800ms=N ...
    $over700 = 0
    foreach ($hm in [regex]::Matches($Raw, "(\d+)ms=(\d+)")) {
        $ms = [int]$hm.Groups[1].Value
        $cnt = [int]$hm.Groups[2].Value
        if ($ms -ge 700 -and $cnt -gt 0) { $over700 += $cnt }
    }
    $res.framesOver700Ms = $over700
    return $res
}

function Run-FlingLoop {
    param([string]$Mode = "VERTICAL")
    Run-Adb @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
    Start-Sleep -Milliseconds 150
    if ($Mode -eq "VERTICAL") {
        for ($i = 0; $i -lt 5; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "2050", "612", "650", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
        for ($i = 0; $i -lt 3; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "750", "612", "2050", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
    } elseif ($Mode -eq "KANBAN") {
        # Horizontal + vertical flings inside Kanban
        for ($i = 0; $i -lt 3; $i++) {
            Run-Adb @("shell", "input", "swipe", "250", "1400", "980", "1400", "180") | Out-Null
            Start-Sleep -Milliseconds 300
            Run-Adb @("shell", "input", "swipe", "612", "1950", "612", "800", "150") | Out-Null
            Start-Sleep -Milliseconds 300
        }
        for ($i = 0; $i -lt 2; $i++) {
            Run-Adb @("shell", "input", "swipe", "980", "1400", "250", "1400", "180") | Out-Null
            Start-Sleep -Milliseconds 300
        }
    } elseif ($Mode -eq "CANVAS") {
        # Drag/pan across canvas center + vertical swipe starting ON canvas (H8 check)
        for ($i = 0; $i -lt 4; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "1300", "300", "950", "200") | Out-Null
            Start-Sleep -Milliseconds 300
            Run-Adb @("shell", "input", "swipe", "612", "1100", "612", "1750", "180") | Out-Null
            Start-Sleep -Milliseconds 300
        }
    } elseif ($Mode -eq "EDITOR_200K") {
        # Vertical scroll flings + tap body + type characters
        for ($i = 0; $i -lt 4; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "2000", "612", "650", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
        for ($i = 0; $i -lt 2; $i++) {
            Run-Adb @("shell", "input", "swipe", "612", "750", "612", "2000", "140") | Out-Null
            Start-Sleep -Milliseconds 350
        }
        Run-Adb @("shell", "input", "tap", "612", "1100") | Out-Null
        Start-Sleep -Milliseconds 500
        Run-Adb @("shell", "input", "text", "BenchmarkTypingTest1234567890") | Out-Null
        Start-Sleep -Milliseconds 700
        Run-Adb @("shell", "input", "keyevent", "4") | Out-Null
    }
    Start-Sleep -Milliseconds 300
    $raw = (Run-Adb @("shell", "dumpsys", "gfxinfo", $Pkg) | Out-String)
    return (Parse-GfxInfo $raw)
}

function Seed-Vault {
    param([int]$Count, [string]$HomeMode = "LIST")
    Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
    Start-Sleep -Milliseconds 300
    Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1200
    $out = (Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SEED", "--ei", "count", "$Count", "--es", "homeMode", $HomeMode) | Out-String)
    Write-Output "SEED($Count): $($out.Trim())"
    # Restart app cleanly so it loads fresh seeded vault from DB
    Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
    Start-Sleep -Milliseconds 400
    Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
    $waitMs = if ($Count -ge 10000) { 4500 } elseif ($Count -ge 1000) { 2500 } else { 1800 }
    Start-Sleep -Milliseconds $waitMs
}

Run-Adb @("shell", "svc", "power", "stayon", "usb") | Out-Null
$allResults = @()

foreach ($size in $Sizes) {
    Write-Output "========================================"
    Write-Output "MEASURING VAULT SIZE: $size NOTES"
    Write-Output "========================================"
    Seed-Vault -Count $size -HomeMode "LIST"

    # 1. Notes List
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Notes List"; reached = $true } + $m)
    Write-Output "[$size] Notes List => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 2. Kanban (switch via benchmark broadcast SET_VIEW -> KANBAN)
    Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SET_VIEW", "--es", "homeMode", "KANBAN") | Out-Null
    Start-Sleep -Milliseconds 1200
    $m = Run-FlingLoop "KANBAN"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Kanban"; reached = $true } + $m)
    Write-Output "[$size] Kanban => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"
    # Restore LIST mode
    Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SET_VIEW", "--es", "homeMode", "LIST") | Out-Null
    Start-Sleep -Milliseconds 800

    # 3. Folder View (via Drawer -> المجلدات)
    $ok = Open-DrawerAndTap -TargetPattern "المجلدات" -ScrollDrawerDown $true
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Folders"; reached = $ok } + $m)
    Write-Output "[$size] Folders(ok=$ok) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 4. Calendar (direct intent)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_CALENDAR", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1800
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Calendar"; reached = $true } + $m)
    Write-Output "[$size] Calendar => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 5. Idea Forest (direct intent + H8 canvas-start vertical swipe test)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_FOREST", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 2000
    $beforeForestXml = Dump-UiXml
    $m = Run-FlingLoop "CANVAS"
    $afterForestXml = Dump-UiXml
    $forestCanvasStuck = ($beforeForestXml -eq $afterForestXml)
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Idea Forest"; reached = $true; canvasSwipeStuck = $forestCanvasStuck } + $m)
    Write-Output "[$size] Idea Forest (canvasStuck=$forestCanvasStuck) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 6. Solar System (direct intent to GRAPH opens SOLAR_SYSTEM by default)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_GRAPH", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 2000
    $m = Run-FlingLoop "CANVAS"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Solar System"; reached = $true } + $m)
    Write-Output "[$size] Solar System => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 7. Knowledge Graph (tap شبكة الروابط chip inside Graph screen)
    $okGraph = Tap-ByPattern "شبكة الروابط" 1500
    $m = Run-FlingLoop "CANVAS"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Knowledge Graph"; reached = $okGraph } + $m)
    Write-Output "[$size] Knowledge Graph(ok=$okGraph) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 8. Settings (via Drawer)
    $okSet = Open-DrawerAndTap -TargetPattern "الإعدادات" -ScrollDrawerDown $true
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Settings"; reached = $okSet } + $m)
    Write-Output "[$size] Settings(ok=$okSet) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 9. Flashcards (via Drawer)
    $okFc = Open-DrawerAndTap -TargetPattern "البطاقات" -ScrollDrawerDown $false
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Flashcards"; reached = $okFc } + $m)
    Write-Output "[$size] Flashcards(ok=$okFc) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 10. Editor with 200k-character note (scroll + typing)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "bench-note-200k", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 2500
    $m = Run-FlingLoop "EDITOR_200K"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "Editor (200k)"; reached = $true } + $m)
    Write-Output "[$size] Editor (200k) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"

    # 11. PDF Viewer (open bench-note-pdf and tap العودة إلى مصدر PDF)
    Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "bench-note-pdf", "-n", $MainAct) | Out-Null
    Start-Sleep -Milliseconds 1800
    $okPdf = Tap-ByPattern "مصدر PDF" 2000
    $m = Run-FlingLoop "VERTICAL"
    $allResults += [pscustomobject]([ordered]@{ vaultSize = $size; screen = "PDF Viewer (12p)"; reached = $okPdf } + $m)
    Write-Output "[$size] PDF Viewer(ok=$okPdf) => frames=$($m.totalFrames) jank=$($m.jankyPct)% P50=$($m.p50Ms) P90=$($m.p90Ms) P95=$($m.p95Ms) P99=$($m.p99Ms) slowUI=$($m.slowUiThread) slowDraw=$($m.slowIssueDraw) >700ms=$($m.framesOver700Ms)"
}

$allResults | ConvertTo-Json -Depth 4 | Set-Content -Path $OutJson -Encoding UTF8
Write-Output "SAVED RESULTS TO $OutJson"
