<#
.SYNOPSIS
  Shared by the server scripts (dot-sourced, does nothing on its own): the default server folder, the lock per folder
  and the recovery after a killed run. State lives in <server folder>/.lb-check/: "lock" and the backups of changed settings.
#>

# AI workers test here. server/ in the repo belongs to the user: only the manager fills it (sync-server.ps1 -ServerDir server).
$AiServerDir = 'C:/lastbastion-ai/server'

# Absolute paths stay as they are, relative ones start at the repo root. Returns $null if the folder does not exist.
function Resolve-ServerDir([string]$Dir) {
  if (-not $Dir) { $Dir = $AiServerDir }
  if (-not [System.IO.Path]::IsPathRooted($Dir)) { $Dir = Join-Path (Split-Path -Parent $PSScriptRoot) $Dir }
  if (-not (Test-Path -LiteralPath $Dir -PathType Container)) { Write-Host "No server folder at '$Dir'"; return $null }
  return (Get-Item -LiteralPath $Dir).FullName.TrimEnd('\')
}

# Files a check changes for one run: name of the backup -> place in the server folder.
$ServerBackups = [ordered]@{
  'server.properties'           = 'server.properties'
  'voicechat-server.properties' = 'config/voicechat/voicechat-server.properties'
}

function Backup-ServerFile([string]$Root, [string]$Name) {
  $backup = Join-Path $Root ".lb-check/$Name"
  # Copy and rename: a run killed halfway never leaves half a backup.
  Copy-Item -LiteralPath (Join-Path $Root $ServerBackups[$Name]) -Destination "$backup.tmp" -Force
  Move-Item -LiteralPath "$backup.tmp" -Destination $backup -Force
}

# Puts back every backup that is still there. Only call this when the server of the run is gone.
function Restore-ServerFiles([string]$Root) {
  foreach ($name in $ServerBackups.Keys) {
    $backup = Join-Path $Root ".lb-check/$name"
    if (-not (Test-Path -LiteralPath $backup)) { continue }
    Copy-Item -LiteralPath $backup -Destination (Join-Path $Root $ServerBackups[$name]) -Force
    Remove-Item -LiteralPath $backup -Force
    $name
  }
}

# Writes who holds the lock. $Java: the server process of this run, if it is started.
function Write-ServerLock($Lock, [string]$Root, $Java) {
  $me = Get-Process -Id $PID
  $info = [ordered]@{ folder = $Root; pid = $PID; started = $me.StartTime.ToFileTimeUtc(); javaPid = 0; javaStarted = 0 }
  if ($Java) { $info.javaPid = $Java.Id; $info.javaStarted = $Java.StartTime.ToFileTimeUtc() }
  $bytes = [System.Text.Encoding]::UTF8.GetBytes(($info | ConvertTo-Json -Compress))
  $Lock.SetLength(0); $Lock.Write($bytes, 0, $bytes.Length); $Lock.Flush($true)
}

# One run at a time per folder. The run keeps the lock file open, so Windows frees it when the run is killed; the text in it then
# tells the next run what was left behind. Returns the open lock, or $null (after one line of output) if this run can't start.
function Enter-ServerLock([string]$Root) {
  $file = Join-Path $Root '.lb-check/lock'
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $file) | Out-Null
  try { $lock = New-Object System.IO.FileStream($file, 'OpenOrCreate', 'ReadWrite', 'Read') }
  catch {
    $holder = 'unknown'
    try {
      $s = New-Object System.IO.FileStream($file, 'Open', 'Read', 'ReadWrite')
      try { $holder = ((New-Object System.IO.StreamReader($s)).ReadToEnd() | ConvertFrom-Json).pid } finally { $s.Dispose() }
    } catch { }
    Write-Host "Another run is busy with $Root (PID $holder). Wait until it is done."
    return $null
  }
  try {
    $old = $null
    if ($lock.Length -gt 0) { try { $old = (New-Object System.IO.StreamReader($lock)).ReadToEnd() | ConvertFrom-Json } catch { } }
    # Stop the server of a killed run, only if PID, start time and folder are the ones in the lock file.
    if ($old -and $old.javaPid -and $old.folder -eq $Root) {
      $p = Get-Process -Id $old.javaPid -ErrorAction SilentlyContinue
      if ($p -and $p.ProcessName -eq 'java' -and $p.StartTime.ToFileTimeUtc() -eq $old.javaStarted) {
        $line = [string](Get-CimInstance Win32_Process -Filter "ProcessId=$($p.Id)").CommandLine
        if (-not $line.Contains("`"-Dlb.check.folder=$Root`"")) {
          Write-Host "PID $($p.Id) is in the lock file, but it does not run in ${Root}: not stopped"
          $lock.Dispose(); return $null
        }
        $p.Kill()
        if (-not $p.WaitForExit(30000)) { Write-Host "Server of a killed run (PID $($p.Id)) does not stop"; $lock.Dispose(); return $null }
        Write-Host "Stopped the server of a killed run (PID $($p.Id))"
      }
    }
    $restored = @(Restore-ServerFiles $Root)
    if ($restored.Count -gt 0) { Write-Host "Restored after a killed run: $($restored -join ', ')" }
    Write-ServerLock $lock $Root $null
    return $lock
  } catch { $lock.Dispose(); throw }
}

function Exit-ServerLock($Lock) {
  if ($Lock) { $Lock.SetLength(0); $Lock.Dispose() }
}
