<#
.SYNOPSIS
  Boots the local test server headless, stops it as soon as it is up, then prints only the errors.
  Exit code 0 = the server reached "Done". 1 = it crashed or timed out. 2 = no server installed.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1 -TimeoutSec 900 -Max 40
#>
param(
  [string]$ServerDir = 'server',
  [int]$TimeoutSec = 600,
  [int]$Max = 60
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

if (-not $proc.HasExited) {
  try { $proc.StandardInput.WriteLine('stop'); $proc.StandardInput.Flush() } catch { }
  if (-not $proc.WaitForExit(120000)) { $proc.Kill(); Write-Output 'Server did not stop within 120 s and was killed' }
}

Write-Output "Result: $state after $secs s (exit code $($proc.ExitCode))"
& (Join-Path $PSScriptRoot 'logscan.ps1') `
  -Path @((Join-Path $root 'logs/latest.log'), (Join-Path $root 'logs/kubejs/server.log'), (Join-Path $root 'logs/kubejs/startup.log')) `
  -Max $Max -CrashDir (Join-Path $root 'crash-reports')
if ($state -ne 'started') { exit 1 }
exit 0
