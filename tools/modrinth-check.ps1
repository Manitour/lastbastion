<#
.SYNOPSIS
  Checks each mod on Modrinth for a NeoForge 1.21.1 version and prints one line per mod.
.PARAMETER List
  Text file with one Modrinth slug (or search words) per line. Lines starting with # are skipped.
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/modrinth-check.ps1 -List pack/candidates.txt
#>
param(
  [Parameter(Mandatory = $true)][string]$List,
  [string]$Loader = 'neoforge',
  [string]$Game = '1.21.1'
)
$ErrorActionPreference = 'Stop'
$headers = @{ 'User-Agent' = 'lastbastion-modpack-tools/1.0 (private modpack project)' }
$api = 'https://api.modrinth.com/v2'
$loaders = [uri]::EscapeDataString('["' + $Loader + '"]')
$games = [uri]::EscapeDataString('["' + $Game + '"]')
$facets = [uri]::EscapeDataString('[["categories:' + $Loader + '"],["versions:' + $Game + '"],["project_type:mod"]]')

Write-Output 'query | slug | status | version (id, type) | published | client/server | license'
foreach ($raw in (Get-Content -LiteralPath $List)) {
  $q = $raw.Trim()
  if ($q -eq '' -or $q.StartsWith('#')) { continue }

  $project = $null
  try {
    $project = Invoke-RestMethod -Uri ($api + '/project/' + [uri]::EscapeDataString($q)) -Headers $headers
  } catch {
    # Not a slug (or not on Modrinth): show the best search matches instead.
    try {
      $s = Invoke-RestMethod -Uri ($api + '/search?query=' + [uri]::EscapeDataString($q) + '&facets=' + $facets + '&limit=3') -Headers $headers
      $cands = (@($s.hits) | ForEach-Object { $_.slug }) -join ', '
      if ($cands) { Write-Output "$q | ? | NOT A SLUG, candidates: $cands | | | |" }
      else { Write-Output "$q | ? | NOT FOUND for $Loader $Game | | | |" }
    } catch {
      Write-Output "$q | ? | ERROR $($_.Exception.Message) | | | |"
    }
    Start-Sleep -Milliseconds 300
    continue
  }

  $slug = $project.slug
  $sides = "$($project.client_side)/$($project.server_side)"
  $license = $project.license.id
  $versions = @()
  try {
    $versions = @(Invoke-RestMethod -Uri ($api + '/project/' + $slug + '/version?loaders=' + $loaders + '&game_versions=' + $games) -Headers $headers | ForEach-Object { $_ })
  } catch { $versions = @() }

  if ($versions.Count -eq 0) {
    Write-Output "$q | $slug | NO $Loader $Game VERSION | | | $sides | $license"
  } else {
    $v = $versions | Sort-Object { [datetime]$_.date_published } -Descending | Select-Object -First 1
    $date = ([datetime]$v.date_published).ToString('yyyy-MM-dd')
    Write-Output "$q | $slug | OK | $($v.version_number) ($($v.id), $($v.version_type)) | $date | $sides | $license"
  }
  Start-Sleep -Milliseconds 300
}
