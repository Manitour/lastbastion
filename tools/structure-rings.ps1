<#
.SYNOPSIS
  Builds pack/config/structurify.json from tools/structure-rings.txt (the ring where each structure starts).
  -Check changes nothing: it lists structures from the installed jars that have no line in the table,
  and lines in the table that no jar knows. Exit code 1 = the table is not complete.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/structure-rings.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/structure-rings.ps1 -Check
#>
param([switch]$Check)
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot

$places = @{}
$entries = [ordered]@{}
$n = 0
foreach ($raw in [System.IO.File]::ReadAllLines((Join-Path $PSScriptRoot 'structure-rings.txt'))) {
  $n++
  $line = ($raw -replace '#.*$', '').Trim()
  if (-not $line) { continue }
  $w = $line -split '\s+'
  if ($w[0] -ceq 'place') { $places[$w[1]] = $w[2]; continue }
  if ($w.Count -ne 2 -or -not $places.ContainsKey($w[0]) -or $w[1] -notmatch '^[a-z0-9_.-]+:([a-z0-9_./-]+|\*)$') { Write-Output "Line ${n} is not valid: $raw"; exit 1 }
  if ($entries.Contains($w[1])) { Write-Output "Line ${n}: $($w[1]) is in the table twice"; exit 1 }
  $entries[$w[1]] = $w[0]
}

if ($Check) {
  Add-Type -AssemblyName System.IO.Compression.FileSystem
  $jars = @(Get-ChildItem -LiteralPath (Join-Path $repo 'server/mods') -Filter '*.jar')
  $jars += @(Get-ChildItem -Path (Join-Path $repo 'server/libraries/net/minecraft/server/*/server-*-extra.jar'))
  $known = @{}
  foreach ($jar in $jars) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName)
    try { foreach ($e in $zip.Entries) { if ($e.FullName -match '^data/([^/]+)/worldgen/structure/(.+)\.json$') { $known["$($Matches[1]):$($Matches[2])"] = $jar.Name } } }
    finally { $zip.Dispose() }
  }
  $missing = @($known.Keys | Where-Object { -not $entries.Contains($_) -and -not $entries.Contains(($_ -split ':')[0] + ':*') } | Sort-Object)
  $unknown = @($entries.Keys | Where-Object { -not $_.EndsWith(':*') -and -not $known.ContainsKey($_) })
  $missing | ForEach-Object { Write-Output "Not in the table: $_ ($($known[$_]))" }
  $unknown | ForEach-Object { Write-Output "Unknown structure: $_" }
  Write-Output "$($known.Count) structures in the jars, $($missing.Count) not in the table, $($unknown.Count) unknown lines"
  if ($missing.Count + $unknown.Count -gt 0) { exit 1 }
  exit 0
}

function Rule([string]$name, [string]$place) {
  $head = '    { "name": "' + $name + '", '
  $value = $places[$place]
  if ($value -eq 'off') { return $head + '"is_disabled": true }' }
  if ($value -eq '0') { return $head + '"override_global_distance_from_world_center": true }' }
  return $head + '"override_global_distance_from_world_center": true, "distance_from_world_center_mode": "SQUARE", "enable_min_distance_from_world_center": true, "min_distance_from_world_center": ' + $value + ' }'
}
$namespaces = @(Rule 'global' 'R1')
$structures = @()
foreach ($id in $entries.Keys) {
  if ($id.EndsWith(':*')) { $namespaces += Rule ($id -replace ':\*$', '') $entries[$id] } else { $structures += Rule $id $entries[$id] }
}
$json = "{`n  `"config_version`": `"2.0.43`",`n  `"general`": {},`n  `"structure_namespaces`": [`n" + ($namespaces -join ",`n") +
  "`n  ],`n  `"structures`": [`n" + ($structures -join ",`n") + "`n  ],`n  `"structure_sets`": [],`n  `"structure_template_pools`": []`n}`n"
[System.IO.File]::WriteAllText((Join-Path $repo 'pack/config/structurify.json'), $json)
Write-Output "pack/config/structurify.json: $($structures.Count) structures, $($namespaces.Count) defaults"
