# SPDX-License-Identifier: AGPL-3.0-or-later
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath))
. (Join-Path $root 'tools/migration/scripts/lib/canonical-json.ps1')

$fixture = [ordered]@{
  # Construct by code unit so Windows PowerShell 5.1 does not depend on its
  # legacy source-file decoding when the repository file has no BOM.
  nonAscii = ([string][char]0x4e2d) + [char]0x6587
  nested = [ordered]@{ beta = @(1, 2); alpha = 'A' }
  escaped = 'quote:" slash:\ cr:' + "`r" + ' lf:' + "`n" + ' tab:' + "`t" + ' control:' + [char]1
  array = @(
    $null,
    $true,
    $false,
    [long]::MinValue,
    [uint64]::MaxValue,
    [ordered]@{ z = [int]::MaxValue; a = 0 }
  )
}

$expectedPath = Join-Path $root 'qa/fixtures/canonical-json-expected.json'
$expected = [System.IO.File]::ReadAllText($expectedPath)
$actual = (ConvertTo-Gt6CanonicalJson $fixture) + "`n"
if ($actual -cne $expected) {
  $limit = [Math]::Min($actual.Length, $expected.Length)
  $difference = 0
  while ($difference -lt $limit -and $actual[$difference] -ceq $expected[$difference]) {
    $difference++
  }
  $actualCode = if ($difference -lt $actual.Length) { [int]$actual[$difference] } else { -1 }
  $expectedCode = if ($difference -lt $expected.Length) { [int]$expected[$difference] } else { -1 }
  throw ("canonical JSON fixture bytes differ at {0}: actual U+{1:X4}, expected U+{2:X4}; lengths {3}/{4}" -f $difference, $actualCode, $expectedCode, $actual.Length, $expected.Length)
}

$temp = Join-Path ([System.IO.Path]::GetTempPath()) ('gt6-canonical-' + [guid]::NewGuid().ToString('N') + '.json')
try {
  Write-Gt6CanonicalJsonFile $fixture $temp
  $bytes = [System.IO.File]::ReadAllBytes($temp)
  if ($bytes.Length -lt 2 -or $bytes[0] -eq 0xef -and $bytes[1] -eq 0xbb) {
    throw 'canonical JSON must be UTF-8 without BOM'
  }
  if ($bytes[$bytes.Length - 1] -ne 10 -or $bytes[$bytes.Length - 2] -eq 10) {
    throw 'canonical JSON must end in exactly one LF'
  }
} finally {
  if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp -Force }
}

foreach ($unsupported in @([single]1.5, [double]2.5, [decimal]3.5)) {
  $failedClosed = $false
  try { [void](ConvertTo-Gt6CanonicalJson $unsupported) } catch { $failedClosed = $true }
  if (-not $failedClosed) { throw ('floating value was accepted: ' + $unsupported.GetType().FullName) }
}

$unsupportedDate = $false
try { [void](ConvertTo-Gt6CanonicalJson ([datetime]'2026-08-26')) } catch { $unsupportedDate = $true }
if (-not $unsupportedDate) { throw 'unsupported DateTime value was accepted' }

Write-Host ('canonical JSON fixture passed on PowerShell ' + $PSVersionTable.PSVersion)
