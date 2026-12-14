<#
.SYNOPSIS
  Prints only the important lines of Minecraft, NeoForge and KubeJS logs (errors and exceptions), deduplicated,
  plus the key lines of a recent crash report. Use this instead of reading logs.
  Without -Path it reads the logs of -ServerDir (absolute, or relative to the repo; default: the AI server in server-common.ps1).
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/logscan.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/logscan.ps1 -ServerDir server -Max 40 -Warnings
#>
param(
  [string[]]$Path = @(),
  [int]$Max = 60,
  [switch]$Warnings,
  [string]$CrashDir = '',
  [string]$ServerDir = ''
)
if ($Path.Count -eq 0) {
  . (Join-Path $PSScriptRoot 'server-common.ps1')
  $root = Resolve-ServerDir $ServerDir
  if (-not $root) { exit 2 }
  $Path = @('logs/latest.log', 'logs/kubejs/server.log', 'logs/kubejs/startup.log') | ForEach-Object { Join-Path $root $_ }
  if (-not $CrashDir) { $CrashDir = Join-Path $root 'crash-reports' }
}

$patterns = @('ERROR', 'FATAL', 'Exception', 'Caused by', 'Error:', 'Failed to', 'Mod Loading has failed', 'Crash report saved')
if ($Warnings) { $patterns += 'WARN' }
$regex = ($patterns | ForEach-Object { [regex]::Escape($_) }) -join '|'

foreach ($p in $Path) {
  if (-not (Test-Path -LiteralPath $p)) { Write-Output "[$p] not found"; continue }
  $lines = @(Get-Content -LiteralPath $p -ErrorAction SilentlyContinue)
  $seen = @{}
  $hits = New-Object System.Collections.Generic.List[string]
  $total = 0
  for ($i = 0; $i -lt $lines.Count; $i++) {
    $line = [string]$lines[$i]
    if ($line -notmatch $regex) { continue }
    $total++
    # Drop the leading timestamp so repeated messages collapse into one entry.
    $key = ($line -replace '^\[[^\]]*\]\s*', '').Trim()
    if ($key.Length -gt 300) { $key = $key.Substring(0, 300) + ' ...' }
    if ($seen.ContainsKey($key)) { $seen[$key] = $seen[$key] + 1; continue }
    $seen[$key] = 1
    if ($hits.Count -lt $Max) { $hits.Add(('{0,6}: {1}' -f ($i + 1), $key)) }
  }
  Write-Output ('[{0}] {1} matching lines, {2} unique, showing {3}' -f $p, $total, $seen.Count, $hits.Count)
  foreach ($h in $hits) { Write-Output $h }
}

# Key lines of a crash report written in the last two hours, if any.
if ($CrashDir -and (Test-Path -LiteralPath $CrashDir)) {
  $newest = Get-ChildItem -LiteralPath $CrashDir -Filter '*.txt' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
  if ($newest -and $newest.LastWriteTime -gt (Get-Date).AddHours(-2)) {
    Write-Output "[crash] $($newest.Name)"
    Get-Content -LiteralPath $newest.FullName |
      Select-String -Pattern '^Description:', 'Caused by', 'Suspected Mod', '^\s+at ' |
      Select-Object -First 15 |
      ForEach-Object { Write-Output ('  ' + $_.Line.Trim()) }
  }
}
