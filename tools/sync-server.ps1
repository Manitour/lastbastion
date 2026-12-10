<#
.SYNOPSIS
  Installs the server-side mods and configs from pack/ into server/ with packwiz-installer,
  then removes any mod jar in server/mods that is not a server-side mod of the pack.
  Uses a file URI to pack/pack.toml, so no packwiz serve process is needed (none is started).
  Exit code 0 = synced. 1 = installer failed. 2 = missing tool or folder.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-server.ps1
#>
param(
  [string]$ServerDir = 'server',
  [string]$PackDir = 'pack'
)
$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent $PSScriptRoot
Push-Location $repo
try {
  if (-not (Test-Path -LiteralPath $ServerDir)) { Write-Output "No server folder at '$ServerDir'"; exit 2 }
  if (-not (Test-Path -LiteralPath (Join-Path $PackDir 'pack.toml'))) { Write-Output "No pack.toml in '$PackDir'"; exit 2 }
  $server = (Resolve-Path -LiteralPath $ServerDir).Path
  $pack = (Resolve-Path -LiteralPath $PackDir).Path
  $bin = Join-Path $PSScriptRoot 'bin'
  $packwiz = Join-Path $bin 'packwiz.exe'
  $bootstrap = Join-Path $bin 'packwiz-installer-bootstrap.jar'
  $installer = Join-Path $bin 'packwiz-installer.jar'
  if (-not (Test-Path -LiteralPath $packwiz)) { Write-Output 'tools/bin/packwiz.exe missing'; exit 2 }
  if (-not (Test-Path -LiteralPath $bootstrap)) { Write-Output 'tools/bin/packwiz-installer-bootstrap.jar missing'; exit 2 }

  # Java lookup: same order as server-check.ps1.
  $java = $null
  if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/java.exe'))) { $java = Join-Path $env:JAVA_HOME 'bin/java.exe' }
  if (-not $java) { $cmd = Get-Command java.exe -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
  if (-not $java) {
    $found = @(Get-ChildItem -Path 'C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe', 'C:\Program Files\Java\jdk-21*\bin\java.exe' -ErrorAction SilentlyContinue |
      Sort-Object FullName -Descending)
    if ($found.Count -gt 0) { $java = $found[0].FullName }
  }
  if (-not $java) { Write-Output 'Java 21 not found'; exit 2 }

  # Keep the index in step with the files in pack/.
  Push-Location $pack
  try { & $packwiz refresh | Out-Null; if ($LASTEXITCODE -ne 0) { Write-Output 'packwiz refresh failed'; exit 1 } }
  finally { Pop-Location }

  $uri = ([System.Uri](Join-Path $pack 'pack.toml')).AbsoluteUri
  Write-Output "Installing server side of $uri into $server"
  Push-Location $server
  # Java writes progress to stderr; PowerShell 5.1 would turn that into terminating errors under 'Stop'.
  $ErrorActionPreference = 'Continue'
  try {
    $out = & $java -jar $bootstrap --bootstrap-main-jar $installer -g -s server $uri 2>&1
    $code = $LASTEXITCODE
  } finally { Pop-Location; $ErrorActionPreference = 'Stop' }
  $lines = @($out | ForEach-Object { "$_" })
  $lines | Where-Object { $_ -notmatch '^\(\d+/\d+\) (Downloaded|Skipped|Validated)' } | Select-Object -Last 25 | ForEach-Object { Write-Output $_ }
  if ($code -ne 0 -or -not ($lines -match 'Finished successfully')) { Write-Output "Installer failed (exit code $code)"; exit 1 }

  # Remove jars the pack does not ship to the server (packwiz-installer only removes files it installed itself).
  $keep = @{}
  Get-ChildItem -LiteralPath (Join-Path $pack 'mods') -Filter '*.pw.toml' | ForEach-Object {
    $text = Get-Content -LiteralPath $_.FullName -Raw
    $side = if ($text -match '(?m)^side\s*=\s*"([^"]+)"') { $Matches[1] } else { 'both' }
    if ($side -ne 'client' -and $text -match '(?m)^filename\s*=\s*"([^"]+)"') { $keep[$Matches[1]] = $true }
  }
  $removed = 0
  $modsDir = Join-Path $server 'mods'
  if (Test-Path -LiteralPath $modsDir) {
    Get-ChildItem -LiteralPath $modsDir -Filter '*.jar' -File | Where-Object { -not $keep.ContainsKey($_.Name) } | ForEach-Object {
      Remove-Item -LiteralPath $_.FullName -Force
      Write-Output "Removed $($_.Name)"
      $removed++
    }
    $count = @(Get-ChildItem -LiteralPath $modsDir -Filter '*.jar' -File).Count
  } else { $count = 0 }
  Write-Output "Synced: $count mod jars in server/mods ($($keep.Count) server-side in pack, $removed removed)"
  if ($count -ne $keep.Count) { Write-Output 'Warning: server/mods count differs from the pack'; exit 1 }
  exit 0
} finally { Pop-Location }
