<#
.SYNOPSIS
  Copies pack/kubejs/ (only the files listed in pack/index.toml) into the Prism instance, so new items and texts can be tested
  before they are on main. For the user: close the instance first, then start it again afterwards.
  Copies only new and changed files and deletes nothing. A running instance is refused.
  -InstanceDir: the folder of the instance. Default: "Last Bastion" in Prism's own folder.
  Exit code 0 = done. 1 = the index does not match the files. 2 = not started (one line says why).
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-client.ps1
#>
param([string]$InstanceDir = (Join-Path $env:APPDATA 'PrismLauncher/instances/Last Bastion'))
$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath $InstanceDir -PathType Container)) { Write-Output "No instance folder at '$InstanceDir'"; exit 2 }
$instance = (Get-Item -LiteralPath $InstanceDir).FullName.TrimEnd('\')
$game = @('minecraft', '.minecraft') | ForEach-Object { Join-Path $instance $_ } | Where-Object { Test-Path -LiteralPath $_ -PathType Container } | Select-Object -First 1
if (-not $game) { Write-Output "No minecraft folder in '$instance': not a Prism instance"; exit 2 }

# Prism starts the game with the folder of the instance in its command line. An open log is the second sign.
$needle = $instance.Replace('\', '/') + '/'
$running = @(Get-CimInstance Win32_Process -Filter "Name='javaw.exe' OR Name='java.exe'" |
  Where-Object { $_.CommandLine -and $_.CommandLine.Replace('\', '/').IndexOf($needle, [StringComparison]::OrdinalIgnoreCase) -ge 0 })
if ($running.Count -gt 0) { Write-Output "The instance is running (PID $($running[0].ProcessId)): close the game and run this again"; exit 2 }
$log = Join-Path $game 'logs/latest.log'
if (Test-Path -LiteralPath $log) {
  try { [System.IO.File]::Open($log, 'Open', 'Read', 'None').Dispose() }
  catch { Write-Output 'The game still has its log open: close the game and run this again'; exit 2 }
}

$pack = Join-Path (Split-Path -Parent $PSScriptRoot) 'pack'
$index = [System.IO.File]::ReadAllText((Join-Path $pack 'index.toml'))
$files = @([regex]::Matches($index, '(?m)^file = "(kubejs/[^"]+)"') | ForEach-Object { $_.Groups[1].Value })
if ($files.Count -eq 0) { Write-Output 'No kubejs files in pack/index.toml'; exit 1 }
$bad = @($files | Where-Object { $_ -match '(^|/)\.\.(/|$)' -or -not (Test-Path -LiteralPath (Join-Path $pack $_) -PathType Leaf) })
if ($bad.Count -gt 0) { Write-Output "pack/index.toml lists files that are not there, nothing copied: $($bad -join ', ')"; exit 1 }

$copied = 0
foreach ($file in $files) {
  $from = Join-Path $pack $file
  $to = Join-Path $game $file
  if ((Test-Path -LiteralPath $to) -and (Get-FileHash -LiteralPath $from).Hash -eq (Get-FileHash -LiteralPath $to).Hash) { continue }
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $to) | Out-Null
  Copy-Item -LiteralPath $from -Destination $to -Force
  Write-Output "  $file"
  $copied++
}
Write-Output "Copied $copied of $($files.Count) KubeJS files to $game"
exit 0
