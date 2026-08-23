# Generate migration/generated/worldgen-audit.json (T127G Task 2 worldgen recce).
#
# Deterministic and idempotent: the script is a pure function of the pinned
# legacy Loader_Worldgen.java (commit 3703e40308c8c030763fd6297dea8b210d2a77b1).
# It extracts every GT6-owned world-generation registration site (constructor
# call per source line), splits the top-level arguments, and classifies each
# entry's dimension ownership from the raw GEN_*/ORE_* list tokens. Aggregate
# counters (StoneLayer LAYERS.add / bothsides / topbottom / StoneLayerOres) are
# counted from the same file. Dimension-list pseudo tokens (GEN_FLOOR, GEN_ALL,
# GEN_GEMS, ORE_FLOOR, ORE_ALL) are expanded using the memberships declared in
# legacy gregapi/data/CS.java L931-L999.
#
# Method: every count and line number in the emitted JSON is machine-measured
# from the legacy source; nothing is hand-transcribed. Category totals in the
# JSON header equal the array lengths by construction.
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-worldgen-audit.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$loaderRel = 'src/main/java/gregtech/loaders/b/Loader_Worldgen.java'
$lines = Get-Content (Join-Path $root (Join-Path 'legacy-reference' $loaderRel))

# ----------------------------------------------------------------------------
# Dimension token ownership (legacy gregapi/data/CS.java L931-L999).
# ----------------------------------------------------------------------------
$dimOwner = @{
  'OVERWORLD'='overworld'; 'GT'='gt-stone-overworld'; 'PFAA'='mod:pfaa'; 'TFC'='mod:tfc'
  'NETHER'='nether'; 'AETHER'='mod:aether'; 'END'='end'; 'MOON'='mod:moon'; 'MARS'='mod:mars'
  'PLANETS'='mod:planets'; 'ASTEROIDS'='mod:asteroids'; 'TWILIGHT'='mod:twilightforest'
  'EREBUS'='mod:erebus'; 'BETWEENLANDS'='mod:betweenlands'; 'ATUM'='mod:atum'
  'DEEPDARK'='mod:deepdark'; 'ENVM'='mod:envm'; 'ENVM_GT'='mod:envm'; 'A97'='mod:a97'
  'A97_GT'='mod:a97'; 'ALFHEIM'='mod:alfheim'; 'TROPICS'='mod:tropics'; 'CANDY'='mod:candy'
  'CW2_AquaCavern'='mod:caveworld2'; 'CW2_AquaCavern_GT'='mod:caveworld2'
  'CW2_Caveland'='mod:caveworld2'; 'CW2_Caveland_GT'='mod:caveworld2'
  'CW2_Cavenia'='mod:caveworld2'; 'CW2_Cavenia_GT'='mod:caveworld2'
  'CW2_Cavern'='mod:caveworld2'; 'CW2_Cavern_GT'='mod:caveworld2'
  'CW2_Caveworld'='mod:caveworld2'; 'CW2_Caveworld_GT'='mod:caveworld2'
}
# Pseudo-token expansions, verbatim memberships from CS.java L965-L967 and L998-L999.
$dimExpansion = @{
  'GEN_GEMS'   = @('OVERWORLD','PFAA','ENVM','A97','EREBUS','BETWEENLANDS','ATUM','MARS','AETHER')
  'GEN_FLOOR'  = @('OVERWORLD','GT','PFAA','ENVM','ENVM_GT','A97','A97_GT','EREBUS','BETWEENLANDS','ATUM','MARS','DEEPDARK','TFC','NETHER','MOON','TWILIGHT','ALFHEIM','TROPICS','CANDY','CW2_AquaCavern','CW2_AquaCavern_GT','CW2_Caveland','CW2_Caveland_GT','CW2_Cavenia','CW2_Cavenia_GT','CW2_Cavern','CW2_Cavern_GT','CW2_Caveworld','CW2_Caveworld_GT')
  'GEN_ALL'    = @('OVERWORLD','GT','PFAA','ENVM','ENVM_GT','A97','A97_GT','EREBUS','BETWEENLANDS','ATUM','MARS','DEEPDARK','TFC','NETHER','MOON','TWILIGHT','ALFHEIM','TROPICS','CANDY','CW2_AquaCavern','CW2_AquaCavern_GT','CW2_Caveland','CW2_Caveland_GT','CW2_Cavenia','CW2_Cavenia_GT','CW2_Cavern','CW2_Cavern_GT','CW2_Caveworld','CW2_Caveworld_GT','AETHER','END','PLANETS','ASTEROIDS')
  'ORE_FLOOR'  = @('OVERWORLD','PFAA','ENVM','A97','TFC','NETHER','MOON','MARS','TWILIGHT','EREBUS','BETWEENLANDS','ATUM','ALFHEIM','DEEPDARK','TROPICS','CANDY','CW2_AquaCavern','CW2_Caveland','CW2_Cavenia','CW2_Cavern','CW2_Caveworld')
  'ORE_ALL'    = @('OVERWORLD','PFAA','ENVM','A97','TFC','NETHER','MOON','MARS','TWILIGHT','EREBUS','BETWEENLANDS','ATUM','ALFHEIM','DEEPDARK','TROPICS','CANDY','CW2_AquaCavern','CW2_Caveland','CW2_Cavenia','CW2_Cavern','CW2_Caveworld','AETHER','END','PLANETS','ASTEROIDS')
}

function Split-TopArgs([string]$s) {
  $out = New-Object System.Collections.Generic.List[string]
  $depth = 0; $cur = New-Object System.Text.StringBuilder
  foreach ($c in $s.ToCharArray()) {
    if ($c -eq '(' -or $c -eq '[') { $depth++ }
    elseif ($c -eq ')' -or $c -eq ']') { $depth-- }
    if ($c -eq ',' -and $depth -eq 0) { $out.Add($cur.ToString().Trim()); $cur.Clear() | Out-Null }
    else { [void]$cur.Append($c) }
  }
  if ($cur.Length -gt 0) { $out.Add($cur.ToString().Trim()) }
  return $out
}

function Convert-ToBaseNames([string[]]$dimTokens) {
  $bases = New-Object System.Collections.Generic.List[string]
  foreach ($t in $dimTokens) {
    $kind = if ($t.StartsWith('GEN_')) { 'GEN' } else { 'ORE' }
    $name = $t.Substring(4)
    if ($dimExpansion.ContainsKey($t)) { foreach ($m in $dimExpansion[$t]) { $bases.Add($m) } }
    else { $bases.Add($name) }
  }
  return $bases
}

function Get-DimClasses([string[]]$dimTokens) {
  $set = [System.Collections.Generic.SortedSet[string]]::new()
  foreach ($b in (Convert-ToBaseNames $dimTokens)) {
    if ($dimOwner.ContainsKey($b)) { [void]$set.Add($dimOwner[$b]) }
  }
  return @($set)
}

# Category assignment: which audit array a registered class belongs to.
$categoryOf = @{
  'WorldgenOresLarge'='largeVeins'; 'WorldgenOresSmall'='smallOres'; 'WorldgenOresBedrock'='bedrockOres'
  'WorldgenOresVanilla'='vanillaStyleOres'; 'WorldgenFluidSpring'='fluidSprings'
  'WorldgenRocks'='surfaceRocks'; 'WorldgenRacks'='surfaceRocks'; 'WorldgenErebusRocks'='surfaceRocks'
  'WorldgenAlfheimRocks'='surfaceRocks'; 'WorldgenAetherRocks'='surfaceRocks'; 'WorldgenMoonRocks'='surfaceRocks'
  'WorldgenMarsRocks'='surfaceRocks'; 'WorldgenPlanetRocks'='surfaceRocks'
  'WorldgenPit'='clayPits'; 'WorldgenHives'='bumbleHives'
  'WorldgenTreeRubber'='trees'; 'WorldgenTreeMaple'='trees'; 'WorldgenTreeWillow'='trees'
  'WorldgenTreeBlueMahoe'='trees'; 'WorldgenTreeHazel'='trees'; 'WorldgenTreeCinnamon'='trees'
  'WorldgenTreeCoconut'='trees'; 'WorldgenTreeRainbowood'='trees'; 'WorldgenTreeBlueSpruce'='trees'
  'WorldgenLogDry'='groundLogs'; 'WorldgenLogRotten'='groundLogs'; 'WorldgenLogMossy'='groundLogs'
  'WorldgenLogFrozen'='groundLogs'
  'WorldgenFlowers'='plants'; 'WorldgenGlowtus'='plants'; 'WorldgenBushes'='plants'; 'WorldgenSticks'='plants'
  'WorldgenOcean'='waterDecor'; 'WorldgenRiver'='waterDecor'; 'WorldgenSwamp'='waterDecor'
  'WorldgenDeepOcean'='waterDecor'; 'WorldgenBlackSand'='waterDecor'; 'WorldgenTurf'='waterDecor'
  'WorldgenNetherClay'='netherDecor'; 'WorldgenNetherQuartz'='netherDecor'; 'WorldgenNetherCrystals'='netherDecor'
  'WorldgenStone'='stoneBlobs'
  'WorldgenStoneLayers'='specialStructures'; 'WorldgenColtan'='specialStructures'
  'WorldgenDungeonGT'='specialStructures'; 'WorldgenCenterBiomes'='specialStructures'
  'WorldgenStreets'='specialStructures'; 'WorldgenNexus'='specialStructures'
  'WorldgenBeacon'='specialStructures'; 'WorldgenTesting'='specialStructures'
}

$entries = @{}
foreach ($c in ($categoryOf.Values | Select-Object -Unique)) { $entries[$c] = New-Object System.Collections.Generic.List[object]] }

for ($i = 0; $i -lt $lines.Count; $i++) {
  $line = $lines[$i]
  if ($line -notmatch 'new (Worldgen\w+)\s*\(') { continue }
  $class = $Matches[1]
  if (-not $categoryOf.ContainsKey($class)) { continue }
  # capture the full argument span of this single-line constructor call
  $callMatch = [regex]::Match($line, 'new ' + [regex]::Escape($class) + '\s*\(')
  $open = $callMatch.Index + $callMatch.Length - 1
  $depth = 0; $end = -1
  for ($p = $open; $p -lt $line.Length; $p++) {
    $c = $line[$p]
    if ($c -eq '(') { $depth++ }
    elseif ($c -eq ')') { $depth--; if ($depth -eq 0) { $end = $p; break } }
  }
  if ($end -lt 0) { throw "unbalanced constructor at line $($i+1): $class" }
  $args = Split-TopArgs $line.Substring($open + 1, $end - $open - 1)
  $dimTokens = @([regex]::Matches($line, '\b(?:GEN|ORE)_[A-Za-z0-9_]+') | ForEach-Object { $_.Value } | Select-Object -Unique)
  $nameArg = $args[0]
  $nameRaw = if ($nameArg.StartsWith('"')) { $nameArg.Trim('"') } else { $nameArg }
  $entry = [ordered]@{
    symbol   = $nameRaw
    class    = $class
    line     = $i + 1
    template = -not ($nameArg -match '^"[^"\+]*"$')
    enabledRaw = $args[1]
    numbers  = @($args | Where-Object { $_ -match '^-?\d+$' })
    materials= @($args | Where-Object { $_ -match '^(MT|ANY)\.' })
    dims     = $dimTokens
    dimClasses = @(Get-DimClasses $dimTokens)
  }
  $entries[$categoryOf[$class]].Add([pscustomobject]$entry)
}

# Per-category batch suggestions.
$migratedLarge = @('ore.large.copper','ore.large.gold','ore.large.iron','ore.large.cassiterite')
$overworldLike = @('overworld','gt-stone-overworld','mod:pfaa','mod:tfc','mod:envm','mod:a97','mod:caveworld2','mod:deepdark')
foreach ($e in $entries['largeVeins']) {
  if ($migratedLarge -contains $e.symbol) { $e | Add-Member batch 'DONE-T103' }
  elseif (-not (@($e.dimClasses) | Where-Object { $overworldLike -contains $_ })) { $e | Add-Member batch 'W-A-DEFER-DIM' }
  elseif ($e.symbol -in @('ore.large.lignite','ore.large.coal')) { $e | Add-Member batch 'W-A1' }
  elseif (@($e.materials | Where-Object { $_ -match 'OREMATS' }).Count -gt 0) { $e | Add-Member batch 'W-A3' }
  else { $e | Add-Member batch 'W-A2' }
}
$catBatch = @{
  smallOres='W-B'; bedrockOres='W-C'; fluidSprings='W-E'; clayPits='W-F2'; bumbleHives='W-F3'
  trees='W-G'; groundLogs='W-G'; waterDecor='W-H'; stoneBlobs='W-D'
}
foreach ($pair in $catBatch.GetEnumerator()) {
  foreach ($e in $entries[$pair.Key]) { $e | Add-Member batch $pair.Value }
}
foreach ($e in $entries['bedrockOres']) {
  if (-not (@($e.dimClasses) | Where-Object { $_ -in $overworldLike })) { $e | Add-Member batch 'W-C-DEFER-DIM' -Force }
}
foreach ($e in $entries['fluidSprings']) {
  if (-not (@($e.dimClasses) | Where-Object { $_ -in $overworldLike })) { $e | Add-Member batch 'PHASE_13_COMPAT' -Force }
}
foreach ($e in $entries['surfaceRocks']) {
  if (-not (@($e.dimClasses) | Where-Object { $_ -in $overworldLike })) { $e | Add-Member batch 'PHASE_13_COMPAT' -Force } else { $e | Add-Member batch 'W-F1' }
}
foreach ($e in $entries['bumbleHives']) {
  if (-not (@($e.dimClasses) | Where-Object { $_ -in $overworldLike })) { $e | Add-Member batch 'PHASE_13_COMPAT' -Force }
}
foreach ($e in $entries['plants']) {
  if ($e.class -eq 'WorldgenFlowers') { $e | Add-Member batch 'PHASE_13_COMPAT' } else { $e | Add-Member batch 'W-G' }
}
foreach ($e in $entries['vanillaStyleOres']) { $e | Add-Member batch 'PHASE_13_COMPAT' }
foreach ($e in $entries['specialStructures']) {
  $b = switch ($e.class) {
    'WorldgenStoneLayers' { 'W-D' }
    'WorldgenColtan'      { 'W-C' }
    'WorldgenDungeonGT'   { 'W-J' }
    default               { 'W-K-CENTER-DISABLED' }
  }
  $e | Add-Member batch $b
}

# Aggregate counters for the stone-layer subsystem (multi-line constructions).
$count = { param($pat) @($lines | Where-Object { $_ -match $pat }).Count }
$aggLines = { param($pat) @($lines | Where-Object { $_ -match $pat } | ForEach-Object { $lines.IndexOf($_) + 1 }) }

$out = [ordered]@{
  schemaVersion = 1
  legacyCommit  = '3703e40308c8c030763fd6297dea8b210d2a77b1'
  source        = "legacy-reference/$loaderRel"
  generatedBy   = 'tools/migration/scripts/generate-worldgen-audit.ps1'
  method        = 'machine-measured: every entry is a constructor-call site extracted from the pinned legacy loader; counts equal array lengths by construction; dimension pseudo tokens expanded per CS.java L965-L999'
  dimensionTokenOwners = $dimOwner
  categoryTotals = [ordered]@{
    largeVeinsTotal      = $entries['largeVeins'].Count
    largeVeinsFixed      = @($entries['largeVeins'] | Where-Object { -not $_.template }).Count
    smallOresTotal       = $entries['smallOres'].Count
    smallOresFixed       = @($entries['smallOres'] | Where-Object { -not $_.template }).Count
    bedrockOresTotal     = $entries['bedrockOres'].Count
    bedrockOresFixed     = @($entries['bedrockOres'] | Where-Object { -not $_.template }).Count
    vanillaStyleOres     = $entries['vanillaStyleOres'].Count
    fluidSprings         = $entries['fluidSprings'].Count
    stoneLayerAdds       = (& $count 'StoneLayer\.LAYERS\.add\(')
    stoneLayerBothsides  = @($lines | Where-Object { $_ -match '^\s*StoneLayer\.bothsides\(' }).Count
    stoneLayerTopbottom  = @($lines | Where-Object { $_ -match '^\s*StoneLayer\.topbottom\(' }).Count
    stoneLayerOresSites  = (& $count 'new StoneLayerOres\(')
  }
  largeVeins        = $entries['largeVeins']
  smallOres         = $entries['smallOres']
  bedrockOres       = $entries['bedrockOres']
  vanillaStyleOres  = $entries['vanillaStyleOres']
  fluidSprings      = $entries['fluidSprings']
  surfaceRocks      = $entries['surfaceRocks']
  clayPits          = $entries['clayPits']
  bumbleHives       = $entries['bumbleHives']
  trees             = $entries['trees']
  groundLogs        = $entries['groundLogs']
  plants            = $entries['plants']
  waterDecor        = $entries['waterDecor']
  netherDecor       = $entries['netherDecor']
  stoneBlobs        = $entries['stoneBlobs']
  specialStructures = $entries['specialStructures']
}

$json = ($out | ConvertTo-Json -Depth 8)
$json = $json -replace "`r`n", "`n"
$dest = Join-Path $root 'migration\generated\worldgen-audit.json'
# UTF-8 without BOM, LF endings; [IO.File] works identically on PowerShell 5.1 and 7+.
[System.IO.File]::WriteAllText($dest, $json + "`n", [System.Text.UTF8Encoding]::new($false))
Write-Host "wrote $dest"
Write-Host ("largeVeins fixed={0} total={1}  smallOres fixed={2} total={3}  bedrock fixed={4} total={5}  vanilla={6}  springs={7}" -f
  $out.categoryTotals.largeVeinsFixed, $out.categoryTotals.largeVeinsTotal,
  $out.categoryTotals.smallOresFixed, $out.categoryTotals.smallOresTotal,
  $out.categoryTotals.bedrockOresFixed, $out.categoryTotals.bedrockOresTotal,
  $out.categoryTotals.vanillaStyleOres, $out.categoryTotals.fluidSprings)
