<#
.SYNOPSIS
  Boots the AI test server headless, stops it as soon as it is up, then prints only the errors.
  First runs tools/script-check.js (the scripts without a server) and stops on its errors.
  Exit code 0 = the server reached "Done". 1 = it crashed or timed out, or script-check found errors. 2 = it was not started (one line says why).
  With -Commands or -CommandFile it sends console commands after "Done" and prints the log lines they caused.
  -World and -Seed start another world folder with that seed; server.properties is put back afterwards.
  -ServerDir: absolute, or relative to the repo. Default: the AI server in server-common.ps1. One run at a time per folder;
  the next run cleans up after a killed one.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -TimeoutSec 900 -Max 40
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -World world-42 -Seed 42 -Commands "seed; locate biome minecraft:desert"
#>
param(
  [string]$ServerDir = '',
  [int]$TimeoutSec = 600,
  [int]$Max = 60,
  # Console commands, separated by ";". -CommandFile: one command per line, lines with # are skipped.
  [string]$Commands = '',
  [string]$CommandFile = '',
  [int]$CommandTimeoutSec = 1800,
  # Regex for a log line to wait for before stopping, for commands that work in the background (Chunky: 'Task finished').
  [string]$WaitFor = '',
  [string]$World = '',
  [string]$Seed = ''
)
$ErrorActionPreference = 'Stop'
$MinFreeGb = 7

. (Join-Path $PSScriptRoot 'server-common.ps1')
$root = Resolve-ServerDir $ServerDir
if (-not $root) { exit 2 }
$nfDir = Join-Path $root 'libraries/net/neoforged/neoforge'
if (-not (Test-Path -LiteralPath $nfDir)) { Write-Output 'NeoForge server is not installed in the server folder'; exit 2 }
$argsFile = Get-ChildItem -LiteralPath $nfDir -Recurse -Filter 'win_args.txt' | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $argsFile) { Write-Output 'win_args.txt not found: reinstall the NeoForge server'; exit 2 }
if (-not (Test-Path -LiteralPath (Join-Path $root 'user_jvm_args.txt'))) { Write-Output 'user_jvm_args.txt missing'; exit 2 }

$eula = Join-Path $root 'eula.txt'
if (-not (Test-Path -LiteralPath $eula) -or -not (Select-String -LiteralPath $eula -Pattern '^eula=true' -Quiet)) {
  Write-Output 'EULA not accepted: the user must set eula=true in eula.txt in the server folder'
  exit 2
}

# Java lookup: JAVA_HOME, then PATH, then the default Temurin/JDK install folders (PATH can be stale in old shells).
$java = $null
if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/java.exe'))) { $java = Join-Path $env:JAVA_HOME 'bin/java.exe' }
if (-not $java) { $cmd = Get-Command java.exe -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
if (-not $java) {
  $found = @(Get-ChildItem -Path 'C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe', 'C:\Program Files\Java\jdk-21*\bin\java.exe' -ErrorAction SilentlyContinue |
    Sort-Object FullName -Descending)
  if ($found.Count -gt 0) { $java = $found[0].FullName }
}
if (-not $java) { Write-Output 'Java 21 not found (JAVA_HOME, PATH and C:\Program Files\Eclipse Adoptium)'; exit 2 }

# The scripts without a server first (one second): a broken script would cost a whole boot.
$node = Get-Command node.exe -ErrorAction SilentlyContinue
$rhino = Get-ChildItem -LiteralPath (Join-Path $root 'mods') -Filter 'rhino-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $node) { Write-Output 'script-check skipped: node.exe not found' }
else {
  $checkArgs = @((Join-Path $PSScriptRoot 'script-check.js'), '--java', $java)
  if ($rhino) { $checkArgs += @('--rhino', $rhino.FullName) }
  $ErrorActionPreference = 'Continue' # a line on stderr must not end this script
  $checkOut = @(& $node.Source @checkArgs 2>&1 | ForEach-Object { "$_" })
  $checkCode = $LASTEXITCODE
  $ErrorActionPreference = 'Stop'
  $checkOut | Where-Object { $_ -match '^(ERROR|script-check)' } | ForEach-Object { Write-Output $_ }
  if ($checkCode -eq 1) { Write-Output 'Not started: fix the script-check errors first (node tools/script-check.js shows the warnings too)'; exit 1 }
}

$cmdList = @()
if ($CommandFile) { $cmdList += @(Get-Content -LiteralPath $CommandFile) }
if ($Commands) { $cmdList += @($Commands -split ';') }
$cmdList = @($cmdList | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') })

$propsFile = Join-Path $root 'server.properties'
if (-not (Test-Path -LiteralPath $propsFile)) { Write-Output "server.properties missing in $root"; exit 2 }

# From here on this run owns the folder. The lock also stops the server of a killed run and restores its settings.
$lock = Enter-ServerLock $root
if (-not $lock) { exit 2 }
$proc = $null
try {

# The server would fail on a used port anyway; a running server belongs to someone else.
$port = 25565
if ((Get-Content -LiteralPath $propsFile -Raw) -match '(?m)^server-port=(\d+)') { $port = [int]$Matches[1] }
$used = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
if ($used.Count -gt 0) { Write-Output "Port $port is in use by PID $($used[0].OwningProcess): a server is already running, not stopped"; exit 2 }
# Simple Voice Chat stops the whole server when its UDP port is taken. Every folder has its own server port, so this one is unique too (25565 -> 24454, the default).
$voicePort = $port - 1111
$used = @(Get-NetUDPEndpoint -LocalPort $voicePort -ErrorAction SilentlyContinue)
if ($used.Count -gt 0) { Write-Output "Voice port $voicePort (UDP) is in use by PID $($used[0].OwningProcess), not stopped"; exit 2 }

$freeGb = (Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory / 1MB
if ($freeGb -lt $MinFreeGb) { Write-Output ('Not enough free RAM: {0:N1} GB free, {1} GB needed. Close something and run again.' -f $freeGb, $MinFreeGb); exit 2 }

# A server that is still starting has no port yet, but it keeps its log open.
$log = Join-Path $root 'logs/latest.log'
if (Test-Path -LiteralPath $log) {
  try { Remove-Item -LiteralPath $log -Force } catch { Write-Output "logs/latest.log is in use: a server is already running in $root"; exit 2 }
}

# Temporary values for this run. Long /locate searches would trip the watchdog (max-tick-time).
$override = [ordered]@{}
if ($World) { $override['level-name'] = $World }
if ($World -or $Seed) { $override['level-seed'] = $Seed }
if ($cmdList.Count -gt 0) { $override['max-tick-time'] = '-1' }
if ($override.Count -gt 0) {
  Backup-ServerFile $root 'server.properties'
  $props = @([System.IO.File]::ReadAllLines($propsFile))
  foreach ($key in $override.Keys) {
    $props = @($props | Where-Object { $_ -notmatch ('^' + [regex]::Escape($key) + '=') }) + "$key=$($override[$key])"
  }
  [System.IO.File]::WriteAllLines($propsFile, [string[]]$props)
}

$voiceFile = Join-Path $root 'config/voicechat/voicechat-server.properties'
if (Test-Path -LiteralPath $voiceFile) {
  Backup-ServerFile $root 'voicechat-server.properties'
  $voiceText = [System.IO.File]::ReadAllText($voiceFile)
  [System.IO.File]::WriteAllText($voiceFile, ($voiceText -replace '(?m)^port=\d+', "port=$voicePort"))
} else {
  # First boot: the mod adds the other keys itself.
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $voiceFile) | Out-Null
  [System.IO.File]::WriteAllText($voiceFile, "port=$voicePort`n")
}

$rel = $argsFile.FullName.Substring($root.Length).TrimStart('\', '/')
$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $java
# The server ignores lb.check.folder: it lets the next run recognise this process.
$psi.Arguments = '@user_jvm_args.txt "-Dlb.check.folder=' + $root + '" "@' + $rel + '" nogui'
$psi.WorkingDirectory = $root
$psi.UseShellExecute = $false
$psi.CreateNoWindow = $true
$psi.RedirectStandardInput = $true
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$proc = [System.Diagnostics.Process]::Start($psi)
Write-ServerLock $lock $root $proc
# Drain both output pipes so the server never blocks on a full buffer.
$null = $proc.StandardOutput.ReadToEndAsync()
$null = $proc.StandardError.ReadToEndAsync()

$start = Get-Date
$state = 'timeout'
while (((Get-Date) - $start).TotalSeconds -lt $TimeoutSec) {
  Start-Sleep -Seconds 3
  if ($proc.HasExited) { $state = 'exited early'; break }
  if (Test-Path -LiteralPath $log) {
    # Search the whole log: big packs can write more than a few dozen lines between two polls after "Done".
    if (Select-String -LiteralPath $log -Pattern 'Done \(' -Quiet -ErrorAction SilentlyContinue) { $state = 'started'; break }
  }
}
$secs = [int]((Get-Date) - $start).TotalSeconds

$cmdOut = @()
if ($state -eq 'started' -and $cmdList.Count -gt 0) {
  $mark = 'LBCHECK-' + [guid]::NewGuid().ToString('N').Substring(0, 8)
  $proc.StandardInput.WriteLine("say $mark-BEGIN")
  foreach ($c in $cmdList) { $proc.StandardInput.WriteLine("say > $c"); $proc.StandardInput.WriteLine($c) }
  $proc.StandardInput.Flush()
  $cmdStart = Get-Date
  while ($WaitFor -and ((Get-Date) - $cmdStart).TotalSeconds -lt $CommandTimeoutSec -and -not $proc.HasExited -and
    -not (Select-String -LiteralPath $log -Pattern $WaitFor -Quiet -ErrorAction SilentlyContinue)) { Start-Sleep -Seconds 1 }
  $proc.StandardInput.WriteLine("say $mark-END")
  $proc.StandardInput.Flush()
  $finished = $false
  while (((Get-Date) - $cmdStart).TotalSeconds -lt $CommandTimeoutSec -and -not $proc.HasExited) {
    Start-Sleep -Seconds 2
    if (Select-String -LiteralPath $log -Pattern "$mark-END" -SimpleMatch -Quiet -ErrorAction SilentlyContinue) { $finished = $true; break }
  }
  $lines = @(Get-Content -LiteralPath $log -Encoding UTF8)
  $from = 0; $to = $lines.Count
  for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i].Contains("$mark-BEGIN")) { $from = $i + 1 }
    if ($lines[$i].Contains("$mark-END")) { $to = $i; break }
  }
  $cmdOut = @($lines | Select-Object -Skip $from -First ($to - $from) | ForEach-Object { $_ -replace '^\[[^\]]*\] \[[^\]]*\] \[[^\]]*\]: ', '' -replace '^\[(Not Secure)\] ', '' })
  if (-not $finished) { $cmdOut = @($cmdOut | Select-Object -Last 20) + "Commands did not finish (limit $CommandTimeoutSec s, server running: $(-not $proc.HasExited))" }
}

if (-not $proc.HasExited) {
  try { $proc.StandardInput.WriteLine('stop'); $proc.StandardInput.Flush() } catch { }
  if (-not $proc.WaitForExit(120000)) { $proc.Kill(); Write-Output 'Server did not stop within 120 s and was killed' }
}

if ($cmdOut.Count -gt 0) { Write-Output '[commands]'; $cmdOut | ForEach-Object { Write-Output $_ } }
Write-Output "Result: $state after $secs s (exit code $($proc.ExitCode))"
& (Join-Path $PSScriptRoot 'logscan.ps1') `
  -Path @((Join-Path $root 'logs/latest.log'), (Join-Path $root 'logs/kubejs/server.log'), (Join-Path $root 'logs/kubejs/startup.log')) `
  -Max $Max -CrashDir (Join-Path $root 'crash-reports')
if ($state -ne 'started') { exit 1 }
exit 0

} finally {
  # An error or Ctrl+C can end the run while its own server is still up.
  if ($proc -and -not $proc.HasExited) { $proc.Kill(); $null = $proc.WaitForExit(30000) }
  $null = Restore-ServerFiles $root
  Exit-ServerLock $lock
}
