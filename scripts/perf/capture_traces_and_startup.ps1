param(
    [string]$Device = "",
    [string]$OutDir = "traces"
)

$ErrorActionPreference = "Continue"
$Pkg = "com.moryjin.moriyumi.bench"
$MainAct = "$Pkg/com.moryjin.moriyumi.MainActivity"
$SeederCmp = "$Pkg/.BenchmarkVaultSeederReceiver"
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

function Run-Adb { param([string[]]$A); & adb.exe -s $Device @A }

function Measure-ColdStarts {
    param([int]$VaultSize, [int]$Runs = 5)
    $times = @()
    for ($i = 1; $i -le $Runs; $i++) {
        Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
        Start-Sleep -Milliseconds 500
        $out = (Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-String)
        if ($out -match "TotalTime:\s*(\d+)") {
            $times += [int]$Matches[1]
        }
        Start-Sleep -Milliseconds 1200
    }
    $sorted = $times | Sort-Object
    $med = $sorted[[int]($sorted.Count / 2)]
    Write-Output "COLD_START($VaultSize): runs=[$($times -join ',')] min=$($sorted[0])ms median=${med}ms max=$($sorted[-1])ms"
}

function Capture-Perfetto {
    param([string]$Name, [scriptblock]$Workload)
    $remote = "/data/misc/perfetto-traces/$Name.perfetto-trace"
    Run-Adb @("shell", "rm", "-f", $remote) | Out-Null
    Write-Output "Capturing Perfetto trace: $Name ..."
    $job = Start-Job -ScriptBlock {
        param($d, $r, $p)
        & adb.exe -s $d shell "perfetto -o $r -t 6s -b 32mb sched freq idle am wm gfx view binder_driver hal dalvik camera input res memory -a $p" 2>&1
    } -ArgumentList $Device, $remote, $Pkg
    Start-Sleep -Milliseconds 800
    & $Workload
    Wait-Job $job -Timeout 25 | Out-Null
    $jobOut = Receive-Job $job
    Remove-Job $job -Force
    Write-Output "Perfetto($Name): $($jobOut | Select-Object -Last 3)"
    $local = Join-Path $OutDir "$Name.perfetto-trace"
    Run-Adb @("pull", $remote, $local) | Out-Null
    if (Test-Path $local) {
        Write-Output "PULLED: $local ($((Get-Item $local).Length) bytes)"
    } else {
        Write-Output "WARN: trace $local not pulled"
    }
}

Run-Adb @("shell", "svc", "power", "stayon", "usb") | Out-Null

# 1. Cold start measurements on 10,000 notes (already seeded)
Measure-ColdStarts -VaultSize 10000 -Runs 5

# 2. Trace #1: Notes List (10,000 notes) during flings
Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
Start-Sleep -Milliseconds 300
Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
Start-Sleep -Milliseconds 3000
Capture-Perfetto -Name "notes_list_10k" -Workload {
    for ($i = 0; $i -lt 5; $i++) {
        Run-Adb @("shell", "input", "swipe", "612", "2050", "612", "650", "140") | Out-Null
        Start-Sleep -Milliseconds 350
    }
    for ($i = 0; $i -lt 3; $i++) {
        Run-Adb @("shell", "input", "swipe", "612", "750", "612", "2050", "140") | Out-Null
        Start-Sleep -Milliseconds 350
    }
}

# 3. Trace #2: Editor (200k chars) scroll + typing
Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "bench-note-200k", "-n", $MainAct) | Out-Null
Start-Sleep -Milliseconds 2200
Capture-Perfetto -Name "editor_200k" -Workload {
    for ($i = 0; $i -lt 3; $i++) {
        Run-Adb @("shell", "input", "swipe", "612", "2000", "612", "650", "140") | Out-Null
        Start-Sleep -Milliseconds 350
    }
    Run-Adb @("shell", "input", "tap", "612", "1100") | Out-Null
    Start-Sleep -Milliseconds 400
    Run-Adb @("shell", "input", "text", "PerfettoTypingCheck12345") | Out-Null
    Start-Sleep -Milliseconds 800
}
Run-Adb @("shell", "input", "keyevent", "4") | Out-Null

# 4. Seed 1,000 notes -> Cold starts + Trace #3: Knowledge Graph 2D (1,000 notes)
Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
Start-Sleep -Milliseconds 300
Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
Start-Sleep -Milliseconds 1200
Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SEED", "--ei", "count", "1000", "--es", "homeMode", "LIST") | Out-Null
Measure-ColdStarts -VaultSize 1000 -Runs 5

Run-Adb @("shell", "am", "start", "-W", "-a", "com.moryjin.moriyumi.ACTION_OPEN_GRAPH", "-n", $MainAct) | Out-Null
Start-Sleep -Milliseconds 1800
Run-Adb @("shell", "input", "tap", "612", "196") | Out-Null
Start-Sleep -Milliseconds 600
Capture-Perfetto -Name "knowledge_graph_1k" -Workload {
    for ($i = 0; $i -lt 4; $i++) {
        Run-Adb @("shell", "input", "swipe", "612", "1300", "300", "950", "200") | Out-Null
        Start-Sleep -Milliseconds 400
    }
}

# 5. Seed 100 notes -> Cold starts
Run-Adb @("shell", "am", "force-stop", $Pkg) | Out-Null
Start-Sleep -Milliseconds 300
Run-Adb @("shell", "am", "start", "-W", "-n", $MainAct) | Out-Null
Start-Sleep -Milliseconds 1200
Run-Adb @("shell", "am", "broadcast", "-n", $SeederCmp, "-a", "$Pkg.SEED", "--ei", "count", "100", "--es", "homeMode", "LIST") | Out-Null
Measure-ColdStarts -VaultSize 100 -Runs 5

# Restore stayon
Run-Adb @("shell", "svc", "power", "stayon", "false") | Out-Null
Write-Output "ALL TRACES & COLD STARTS COMPLETE"
