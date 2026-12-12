<#
.SYNOPSIS
    Collect cold-start, frame-jank and memory baselines from a connected Android device.

.DESCRIPTION
    Writes a Markdown fragment with three columns (baseline / current / delta) is NOT
    produced here; this script only prints raw numbers so they can be pasted into
    docs/perf-baseline-561.md. Run it before and after a change with the same device,
    the same orientation and the same power mode.

.PARAMETER Package
    Application id. Default: com.mineways

.PARAMETER Activity
    Launcher activity. Default: .UpdateGateActivity

.PARAMETER Runs
    Cold-start repetitions (median is printed). Default: 5

.PARAMETER SkipFrames
    Skip the gfxinfo section (it needs a human to scroll the home screen).

.PARAMETER OutFile
    Optional path for the generated Markdown fragment.

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File neteasemc\tools\perf\collect_adb.ps1 -Runs 5
#>
param(
    [string]$Package = "com.mineways",
    [string]$Activity = ".UpdateGateActivity",
    [int]$Runs = 5,
    [switch]$SkipFrames,
    [string]$OutFile = ""
)

$ErrorActionPreference = "Stop"
$lines = New-Object System.Collections.Generic.List[string]

function Add-Line([string]$text) {
    $lines.Add($text) | Out-Null
    Write-Host $text
}

function Require-Adb {
    $adb = Get-Command adb -ErrorAction SilentlyContinue
    if (-not $adb) {
        Add-Line "> adb not found in PATH. Install platform-tools and retry."
        exit 2
    }
    $devices = & adb devices | Select-String -Pattern "\tdevice$"
    if (-not $devices) {
        Add-Line "> No device/emulator connected (adb devices is empty). Baseline NOT collected."
        exit 2
    }
    return $adb.Source
}

$adbPath = Require-Adb
$component = "$Package/$Activity"

Add-Line "## ADB baseline ($Package)"
Add-Line ""
Add-Line "- Device: $(& adb shell getprop ro.product.model)"
Add-Line "- Android: $(& adb shell getprop ro.build.version.release) (API $(& adb shell getprop ro.build.version.sdk))"
Add-Line "- Date: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
Add-Line ""

# ---- Cold start -------------------------------------------------------------
Add-Line "### Cold start (am start -W TotalTime, ms)"
Add-Line ""
$times = @()
for ($i = 1; $i -le $Runs; $i++) {
    & adb shell am force-stop $Package | Out-Null
    Start-Sleep -Milliseconds 800
    $out = & adb shell am start -W -n $component 2>&1
    $m = $out | Select-String -Pattern "TotalTime:\s*(\d+)"
    if ($m) {
        $ms = [int]$m.Matches[0].Groups[1].Value
        $times += $ms
        Add-Line "- run $i : $ms"
    } else {
        Add-Line "- run $i : FAILED ($out)"
    }
    Start-Sleep -Milliseconds 500
}
if ($times.Count -gt 0) {
    $sorted = $times | Sort-Object
    $median = $sorted[[int][Math]::Floor($sorted.Count / 2)]
    Add-Line ""
    Add-Line "**median = $median ms** (min $($sorted[0]) / max $($sorted[-1]))"
}
Add-Line ""

# ---- Frame stats ------------------------------------------------------------
if (-not $SkipFrames) {
    Add-Line "### Frame stats (dumpsys gfxinfo)"
    Add-Line ""
    Add-Line "> Scroll the home screen for ~10 seconds after the reset below."
    & adb shell am force-stop $Package | Out-Null
    & adb shell am start -n $component | Out-Null
    Start-Sleep -Seconds 3
    & adb shell dumpsys gfxinfo $Package reset | Out-Null
    Read-Host "Press Enter after scrolling the home screen for ~10 seconds"
    $gfx = & adb shell dumpsys gfxinfo $Package
    $gfx | Select-String -Pattern "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile" |
        ForEach-Object { Add-Line "- $($_.Line.Trim())" }
    Add-Line ""
}

# ---- Memory -----------------------------------------------------------------
Add-Line "### Memory (dumpsys meminfo)"
Add-Line ""
$mem = & adb shell dumpsys meminfo $Package
$total = $mem | Select-String -Pattern "TOTAL PSS:\s*(\d+)"
$pss = $mem | Select-String -Pattern "^\s*TOTAL\s+(\d+)"
if ($total) {
    Add-Line "- TOTAL PSS: $($total.Matches[0].Groups[1].Value) KB"
} elseif ($pss) {
    Add-Line "- TOTAL PSS: $($pss.Matches[0].Groups[1].Value) KB"
} else {
    Add-Line "- TOTAL PSS: parse failed"
}
Add-Line ""

# ---- PerfProbe bridge -------------------------------------------------------
Add-Line "### In-app PerfProbe"
Add-Line ""
Add-Line 'Enable it from the debug menu, then run:'
Add-Line ''
Add-Line '    adb logcat -s PerfProbe | Select-String "perf:"'
Add-Line ''

$text = $lines -join "`r`n"
if ($OutFile -ne "") {
    $dir = Split-Path -Parent $OutFile
    if ($dir -and -not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
    [System.IO.File]::WriteAllText($OutFile, $text, (New-Object System.Text.UTF8Encoding($false)))
    Write-Host "written: $OutFile"
}
