<#
.SYNOPSIS
  Optional: asks the local Ollama model and prints only its answer. Saves Claude tokens on bulk text work
  (quest text, lore, names) and on summarising long text. Never use it for code.
  Needs Ollama running and the model pulled (ollama pull qwen3.6:27b).
.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/ask-local.ps1 -Prompt "Write 10 one-line rumors about an orc war camp"
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/ask-local.ps1 -Prompt "List the distinct problems in 10 lines" -File C:/lastbastion-ai/server/logs/latest.log -TailLines 400
#>
param(
  [Parameter(Mandatory = $true)][string]$Prompt,
  [string]$File,
  [int]$TailLines = 0,
  [string]$Model = 'qwen3.6:27b',
  [int]$NumCtx = 16384
)
$ErrorActionPreference = 'Stop'

$text = $Prompt
if ($File) {
  if ($TailLines -gt 0) { $content = @(Get-Content -LiteralPath $File -Tail $TailLines) }
  else { $content = @(Get-Content -LiteralPath $File) }
  $text = $Prompt + "`n`n---`n" + ($content -join "`n")
}

$body = @{ model = $Model; prompt = $text; stream = $false; options = @{ num_ctx = $NumCtx } } | ConvertTo-Json -Depth 4
$bytes = [System.Text.Encoding]::UTF8.GetBytes($body)
try {
  $r = Invoke-RestMethod -Uri 'http://localhost:11434/api/generate' -Method Post -Body $bytes -ContentType 'application/json; charset=utf-8'
  Write-Output $r.response
} catch {
  Write-Output "Local model not reachable ($($_.Exception.Message)). Is Ollama running and '$Model' pulled?"
  exit 1
}
