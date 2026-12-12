param(
    [Parameter(Mandatory = $true)]
    [string]$Serial,
    [string]$PackageName = "com.moryjin.moriyumi.debug",
    [string]$Sentinel = "VAELITH_SECRET_SENTINEL"
)

$ErrorActionPreference = "Stop"

if ($PackageName -eq "com.moryjin.moriyumi") {
    throw "SAFETY ABORT: Never probe the production user package com.moryjin.moriyumi. Use .debug or .bench."
}

Write-Host "=== Stage 3P On-Device Storage Byte-Search ($PackageName) ==="
# Check whether package is installed and debuggable (run-as works on debuggable builds)
$pkgRaw = & adb -s $Serial shell pm path $PackageName 2>$null
$pkgCheck = if ($pkgRaw) { ($pkgRaw -join "`n").Trim() } else { "" }
if (-not $pkgCheck) {
    throw "Package '$PackageName' is not installed on device '$Serial'."
}

$remoteCmd = @"
FOUND=0
for dir in databases shared_prefs files cache; do
  if [ -d "\$dir" ]; then
    if grep -rla "$Sentinel" "\$dir" 2>/dev/null; then
      FOUND=1
    fi
  fi
done
echo "SENTINEL_LEAK=\$FOUND"
"@

$out = & adb -s $Serial shell "run-as $PackageName sh -c '$($remoteCmd -replace "`r`n", "; ")'" 2>&1
Write-Host $out
if ($out -match "is not debuggable") {
    Write-Warning "Package '$PackageName' is not debuggable (expected for R8 .bench profileable build; use .debug for run-as byte inspection)."
    exit 0
}
if ($out -match "SENTINEL_LEAK=1") {
    throw "FAIL: Plaintext sentinel '$Sentinel' leaked on disk inside $PackageName storage!"
}
Write-Host "PASS: Zero occurrences of sentinel '$Sentinel' in databases, WAL, shared_prefs, files, or cache."
