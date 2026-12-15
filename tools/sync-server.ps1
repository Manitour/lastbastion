<#
.SYNOPSIS
  Installs the server-side mods and configs from pack/ into a server folder with packwiz-installer,
  then removes any mod jar in its mods folder that is not a server-side mod of the pack.
  Dev-only mods ($devMods below: WorldEdit) are installed as well; they never go into pack/.
  Sets the server.properties values the pack needs ($serverProps below); the live server needs the same values.
  Uses a file URI to pack/pack.toml, so no packwiz serve process is needed (none is started).
  -ServerDir: absolute, or relative to the repo. Default: the AI server in server-common.ps1. Waits for no one: if a check
  or another sync is busy with the same folder, it stops.
  Exit code 0 = synced. 1 = installer failed. 2 = missing tool or folder, or the folder is busy.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-server.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-server.ps1 -ServerDir server   (the user's server, manager only)
#>
param(
  [string]$ServerDir = '',
  [string]$PackDir = 'pack'
)
$ErrorActionPreference = 'Stop'

# Dev only: local test server, never in the player pack or on the live server.
$devMods = @(
  @{
    File   = 'worldedit-mod-7.3.8.jar'
    Url    = 'https://cdn.modrinth.com/data/1u6JkXh5/versions/WTAFvuRx/worldedit-mod-7.3.8.jar'
    Sha512 = 'e039492df0b486e7ce76d0eaf8cb11eadad2e78220600b8498ab8eef4642a29e310a6bcb4378257553b3639c6d0bc1ebf0f73df3a7a677c6af6baf86716b0bc7'
  }
)

# The world seed and performance defaults for 10+ players. Vanilla default is 10 for both; far land comes from Distant Horizons on the client.
$serverProps = [ordered]@{
  'view-distance'       = '8'
  'simulation-distance' = '6'
  'spawn-protection'    = '0'        # vanilla stops every click near the world spawn, and that is the conscription hall (S08)
  'level-seed'          = '3931107'  # the world of the pack (S05), only used when a new world is created
}

. (Join-Path $PSScriptRoot 'server-common.ps1')
$server = Resolve-ServerDir $ServerDir
if (-not $server) { exit 2 }
$lock = $null
$repo = Split-Path -Parent $PSScriptRoot
Push-Location $repo
try {
  if (-not (Test-Path -LiteralPath (Join-Path $PackDir 'pack.toml'))) { Write-Output "No pack.toml in '$PackDir'"; exit 2 }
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

  $lock = Enter-ServerLock $server
  if (-not $lock) { exit 2 }

  # A running server keeps its jars open, and its scripts must not change under it.
  $port = 25565
  $propsFile = Join-Path $server 'server.properties'
  if ((Test-Path -LiteralPath $propsFile) -and (Get-Content -LiteralPath $propsFile -Raw) -match '(?m)^server-port=(\d+)') { $port = [int]$Matches[1] }
  $used = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
  if ($used.Count -gt 0) { Write-Output "Port $port is in use by PID $($used[0].OwningProcess): the server is running, nothing was changed"; exit 2 }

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
  # Our own jars (Last Bastion Core) sit in pack/mods/ as plain files, for both sides.
  Get-ChildItem -LiteralPath (Join-Path $pack 'mods') -Filter '*.jar' -File | ForEach-Object { $keep[$_.Name] = $true }
  $packCount = $keep.Count
  $modsDir = Join-Path $server 'mods'

  # Install or repair the dev-only mods and keep them out of the clean-up below.
  if (-not (Test-Path -LiteralPath $modsDir)) { New-Item -ItemType Directory -Path $modsDir | Out-Null }
  foreach ($dev in $devMods) {
    $target = Join-Path $modsDir $dev.File
    if (-not (Test-Path -LiteralPath $target) -or (Get-FileHash -LiteralPath $target -Algorithm SHA512).Hash -ne $dev.Sha512) {
      $tmp = "$target.download"
      [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
      $oldProgress = $ProgressPreference; $ProgressPreference = 'SilentlyContinue'
      try { Invoke-WebRequest -Uri $dev.Url -OutFile $tmp -UseBasicParsing } finally { $ProgressPreference = $oldProgress }
      if ((Get-FileHash -LiteralPath $tmp -Algorithm SHA512).Hash -ne $dev.Sha512) {
        Remove-Item -LiteralPath $tmp -Force
        Write-Output "Hash mismatch for $($dev.File)"; exit 1
      }
      Move-Item -LiteralPath $tmp -Destination $target -Force
      Write-Output "Dev only: installed $($dev.File)"
    }
    $keep[$dev.File] = $true
  }

  # Only these keys are changed; everything else in server.properties stays as it is.
  $propsFile = Join-Path $server 'server.properties'
  if (Test-Path -LiteralPath $propsFile) {
    $props = @([System.IO.File]::ReadAllLines($propsFile))
    $changed = $false
    foreach ($key in $serverProps.Keys) {
      $wanted = "$key=$($serverProps[$key])"
      if ($props -contains $wanted) { continue }
      $pattern = '^' + [regex]::Escape($key) + '='
      if ($props -match $pattern) { $props = @($props | ForEach-Object { if ($_ -match $pattern) { $wanted } else { $_ } }) }
      else { $props += $wanted }
      $changed = $true
      Write-Output "server.properties: $wanted"
    }
    if ($changed) { [System.IO.File]::WriteAllLines($propsFile, [string[]]$props) }
  }

  $removed = 0
  if (Test-Path -LiteralPath $modsDir) {
    Get-ChildItem -LiteralPath $modsDir -Filter '*.jar' -File | Where-Object { -not $keep.ContainsKey($_.Name) } | ForEach-Object {
      Remove-Item -LiteralPath $_.FullName -Force
      Write-Output "Removed $($_.Name)"
      $removed++
    }
    $count = @(Get-ChildItem -LiteralPath $modsDir -Filter '*.jar' -File).Count
  } else { $count = 0 }
  Write-Output "Synced: $count mod jars in $modsDir ($packCount server-side in pack, $($devMods.Count) dev only, $removed removed)"
  if ($count -ne $keep.Count) { Write-Output "Warning: the number of jars in $modsDir differs from the pack"; exit 1 }
  exit 0
} finally { Pop-Location; Exit-ServerLock $lock }
