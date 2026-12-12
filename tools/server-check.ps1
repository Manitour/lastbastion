<#
.SYNOPSIS
  Boots the local test server headless, stops it as soon as it is up, then prints only the errors.
  Exit code 0 = the server reached "Done". 1 = it crashed or timed out. 2 = no server installed.
  With -Commands or -CommandFile it sends console commands after "Done" and prints the log lines they caused.
  -World and -Seed start another world folder with that seed; server.properties is put back afterwards.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -TimeoutSec 900 -Max 40
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -World world-42 -Seed 42 -Commands "seed; locate biome minecraft:desert"
#>
param(
  [string]$ServerDir = 'server',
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

if (-not (Test-Path -LiteralPath $ServerDir)) { Write-Output "No server folder at '$ServerDir'"; exit 2 }
$root = (Resolve-Path -LiteralPath $ServerDir).Path
$nfDir = Join-Path $root 'libraries/net/neoforged/neoforge'
if (-not (Test-Path -LiteralPath $nfDir)) { Write-Output 'NeoForge server is not installed in the server folder'; exit 2 }
$argsFile = Get-ChildItem -LiteralPath $nfDir -Recurse -Filter 'win_args.txt' | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $argsFile) { Write-Output 'win_args.txt not found: reinstall the NeoForge server'; exit 2 }
if (-not (Test-Path -LiteralPath (Join-Path $root 'user_jvm_args.txt'))) { Write-Output 'user_jvm_args.txt missing'; exit 2 }

$eula = Join-Path $root 'eula.txt'
if (-not (Test-Path -LiteralPath $eula) -or -not (Select-String -LiteralPath $eula -Pattern '^eula=true' -Quiet)) {
  Write-Output 'EULA not accepted: the user must set eula=true in server/eula.txt'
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

$cmdList = @()
if ($CommandFile) { $cmdList += @(Get-Content -LiteralPath $CommandFile) }
if ($Commands) { $cmdList += @($Commands -split ';') }
$cmdList = @($cmdList | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') })

# The server would fail on a used port anyway; a running server belongs to the user.
$propsFile = Join-Path $root 'server.properties'
$port = 25565
if ((Test-Path -LiteralPath $propsFile) -and ((Get-Content -LiteralPath $propsFile -Raw) -match '(?m)^server-port=(\d+)')) { $port = [int]$Matches[1] }
if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) { Write-Output "Port $port is in use: a server is already running"; exit 2 }

# Temporary values for this run. Long /locate searches would trip the watchdog (max-tick-time).
$override = [ordered]@{}
if ($World) { $override['level-name'] = $World }
if ($World -or $Seed) { $override['level-seed'] = $Seed }
if ($cmdList.Count -gt 0) { $override['max-tick-time'] = '-1' }
$propsBackup = $null
if ($override.Count -gt 0) {
  $propsBackup = [System.IO.File]::ReadAllBytes($propsFile)
  $props = @([System.IO.File]::ReadAllLines($propsFile))
  foreach ($key in $override.Keys) {
    $props = @($props | Where-Object { $_ -notmatch ('^' + [regex]::Escape($key) + '=') }) + "$key=$($override[$key])"
  }
  [System.IO.File]::WriteAllLines($propsFile, [string[]]$props)
}

# Simple Voice Chat stops the whole server when its UDP port is taken, for example by another test server. This run uses its own port.
$voiceFile = Join-Path $root 'config/voicechat/voicechat-server.properties'
$voiceBackup = $null
if (Test-Path -LiteralPath $voiceFile) {
  $voiceText = [System.IO.File]::ReadAllText($voiceFile)
  $voiceBackup = [System.IO.File]::ReadAllBytes($voiceFile)
  [System.IO.File]::WriteAllText($voiceFile, ($voiceText -replace '(?m)^port=\d+', 'port=24499'))
}

$log = Join-Path $root 'logs/latest.log'
if (Test-Path -LiteralPath $log) { Remove-Item -LiteralPath $log -Force }

$rel = $argsFile.FullName.Substring($root.Length).TrimStart('\', '/')
$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $java
$psi.Arguments = '@user_jvm_args.txt "@' + $rel + '" nogui'
$psi.WorkingDirectory = $root
$psi.UseShellExecute = $false
$psi.CreateNoWindow = $true
$psi.RedirectStandardInput = $true
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$proc = [System.Diagnostics.Process]::Start($psi)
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

if ($propsBackup) { [System.IO.File]::WriteAllBytes($propsFile, $propsBackup) }
if ($voiceBackup) { [System.IO.File]::WriteAllBytes($voiceFile, $voiceBackup) }
if ($cmdOut.Count -gt 0) { Write-Output '[commands]'; $cmdOut | ForEach-Object { Write-Output $_ } }
Write-Output "Result: $state after $secs s (exit code $($proc.ExitCode))"
& (Join-Path $PSScriptRoot 'logscan.ps1') `
  -Path @((Join-Path $root 'logs/latest.log'), (Join-Path $root 'logs/kubejs/server.log'), (Join-Path $root 'logs/kubejs/startup.log')) `
  -Max $Max -CrashDir (Join-Path $root 'crash-reports')
if ($state -ne 'started') { exit 1 }
exit 0
