param(
    [Parameter(Mandatory = $true)]
    [string]$Serial,
    [string]$PackageName = "com.moryjin.moriyumi.bench",
    [int]$MonkeyEvents = 250
)

$ErrorActionPreference = "Stop"

# HARD SAFETY GATE: NEVER run destructive fuzzing or monkey on a real phone!
$isEmulatorSerial = $Serial -like "emulator-*"
$qemuProp = (& adb -s $Serial shell getprop ro.kernel.qemu 2>$null).Trim()
$hardwareProp = (& adb -s $Serial shell getprop ro.hardware 2>$null).Trim()
if (-not ($isEmulatorSerial -or $qemuProp -eq "1" -or $hardwareProp -match "ranchu|goldfish")) {
    throw "SAFETY ABORT: fuzz_intents_emulator.ps1 is restricted to Android EMULATORS ONLY. Refusing to run on device '$Serial' (ro.kernel.qemu='$qemuProp', ro.hardware='$hardwareProp')."
}
if ($PackageName -eq "com.moryjin.moriyumi") {
    throw "SAFETY ABORT: Never fuzz the real production package ID. Use .bench or .debug."
}

$activity = "$PackageName/com.moryjin.moriyumi.MainActivity"
Write-Host "=== Stage 3P Intent Fuzzing & Monkey (EMULATOR ONLY: $Serial / $PackageName) ==="

# Clear crash logcat buffer first
& adb -s $Serial logcat -c

$cases = @(
    @{ Name = "ACTION_OPEN_NOTE traversal"; Args = @("-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "../../databases/moriyumi_db") },
    @{ Name = "ACTION_OPEN_NOTE SQLi"; Args = @("-a", "com.moryjin.moriyumi.ACTION_OPEN_NOTE", "--es", "extra_open_note_id", "1' OR '1'='1") },
    @{ Name = "ACTION_SEND blank text"; Args = @("-a", "android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", "   ") },
    @{ Name = "ACTION_SEND oversized subject"; Args = @("-a", "android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", "valid", "--es", "android.intent.extra.SUBJECT", ("S" * 2048)) },
    @{ Name = "ACTION_SEND file:// image URI"; Args = @("-a", "android.intent.action.SEND", "-t", "image/png", "--eu", "android.intent.extra.STREAM", "file:///data/data/$PackageName/databases/moriyumi_db") },
    @{ Name = "ACTION_SEND self FileProvider URI"; Args = @("-a", "android.intent.action.SEND", "-t", "image/png", "--eu", "android.intent.extra.STREAM", "content://$PackageName.fileprovider/exports/fake.png") },
    @{ Name = "ACTION_SEND wrong MIME"; Args = @("-a", "android.intent.action.SEND", "-t", "application/octet-stream", "--es", "android.intent.extra.TEXT", "evil") },
    @{ Name = "Unknown action"; Args = @("-a", "com.evil.UNKNOWN_ACTION") }
)

foreach ($c in $cases) {
    Write-Host " -> Fuzzing: $($c.Name)"
    $cmd = @("-s", $Serial, "shell", "am", "start", "-W", "-n", $activity) + $c.Args
    & adb @cmd | Out-Null
    Start-Sleep -Milliseconds 350
}

foreach ($seed in @(101, 202, 303)) {
    Write-Host " -> Monkey seed=$seed events=$MonkeyEvents"
    & adb -s $Serial shell monkey -p $PackageName -s $seed --pct-syskeys 0 --throttle 30 $MonkeyEvents | Select-Object -Last 6
}

$crashes = & adb -s $Serial logcat -d -s AndroidRuntime:E | Select-String -Pattern "FATAL EXCEPTION"
if ($crashes) {
    Write-Error "FATAL EXCEPTION detected during fuzzing:`n$($crashes -join "`n")"
    exit 1
}

Write-Host "PASS: Zero FATAL EXCEPTION crashes during emulator intent fuzzing & monkey runs."
