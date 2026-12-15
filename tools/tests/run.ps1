<#
.SYNOPSIS
  Runs mock-player tests on the AI test server: copies the mock mod and the test scripts in, boots the server with
  tools/server-check.ps1, runs "/lbtest <names>", waits for LBTEST-ALL-DONE and takes everything out again.
  Output: the log lines of the run (lines of the tests start with "LBT"), then the error scan of server-check.ps1.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/tests/run.ps1 -World world-r1 -Tests "info ledger"
#>
param(
  [Parameter(Mandatory = $true)][string]$Tests,
  [string]$World = '',
  [string]$Before = '',   # console commands before the tests, separated by ';' (e.g. forceload: fake players don't keep far chunks loaded)
  [string]$ServerDir = '',
  [int]$TimeoutSec = 1800
)
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
. (Join-Path (Split-Path -Parent $here) 'server-common.ps1')
$root = Resolve-ServerDir $ServerDir
if (-not $root) { exit 2 }
$jar = Join-Path $root 'mods/lbmock-1.jar'
$scripts = Join-Path $root 'kubejs/server_scripts/lbtest'
try {
  Copy-Item -LiteralPath (Join-Path $here 'mock/lbmock-1.jar') -Destination $jar -Force
  New-Item -ItemType Directory -Force -Path $scripts | Out-Null
  Copy-Item -Path (Join-Path $here 'scripts/*.js') -Destination $scripts -Force
  $check = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path (Split-Path -Parent $here) 'server-check.ps1'),
    '-ServerDir', $root, '-Commands', (($(if ($Before) { "$Before; " } else { '' })) + "lbtest $Tests"), '-WaitFor', 'LBTEST-ALL-DONE', '-CommandTimeoutSec', $TimeoutSec, '-Max', '40')
  if ($World) { $check += @('-World', $World) }
  & powershell @check
  $code = $LASTEXITCODE
} finally {
  Remove-Item -LiteralPath $scripts -Recurse -Force -ErrorAction SilentlyContinue
  Remove-Item -LiteralPath $jar -Force -ErrorAction SilentlyContinue
}
exit $code
