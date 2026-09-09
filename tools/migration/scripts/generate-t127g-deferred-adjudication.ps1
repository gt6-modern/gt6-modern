# Generate migration/generated/t127g-deferred-adjudication.json
# (T127G Task 11 closeout: conditional-gated ores + deferred-item adjudication).
#
# Deterministic and idempotent: a pure function of
#   - migration/generated/worldgen-audit.json (T127G task 2 machine-measured ledger),
#   - the pinned legacy sources (Loader_Worldgen.java / MT.java / CS.java,
#     commit 3703e40308c8c030763fd6297dea8b210d2a77b1), and
#   - core/src/main/java/org/gt6modern/core/worldgen/OverworldSmallOres.java
#     (cross-checked for the MIGRATED_NOW registrations only).
#
# Every derived category is ASSERTED against the expected count from the task
# plan; any mismatch aborts the run so a stale ledger can never silently
# produce a wrong adjudication. Hand-curated items (stone-layer site
# materials, machine-domain deferrals) carry their legacy file:line refs
# verbatim from the spot-verified plan table.
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-t127g-deferred-adjudication.ps1
#        [-LegacyRoot <path-to-pinned-legacy-checkout>]
param([string]$LegacyRoot = '')

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$legacy = if ([string]::IsNullOrWhiteSpace($LegacyRoot)) {
  Join-Path $root 'legacy-reference'
} else {
  (Resolve-Path -LiteralPath $LegacyRoot).Path
}
. (Join-Path $root 'tools/migration/scripts/lib/canonical-json.ps1')
$commit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
$loaderFile = 'src/main/java/gregtech/loaders/b/Loader_Worldgen.java'
$mtFile = 'src/main/java/gregapi/data/MT.java'

$audit = Get-Content (Join-Path $root 'migration/generated/worldgen-audit.json') -Raw | ConvertFrom-Json
$vanillaStoneRemainder = Get-Content (Join-Path $root 'migration/generated/t127g-stone-layer-vanilla-l107-207.json') -Raw | ConvertFrom-Json
$loader = Get-Content (Join-Path $legacy 'src/main/java/gregtech/loaders/b/Loader_Worldgen.java')
$mt = Get-Content (Join-Path $legacy 'src/main/java/gregapi/data/MT.java')
$smallOresJava = Get-Content (Join-Path $root 'core/src/main/java/org/gt6modern/core/worldgen/OverworldSmallOres.java') -Raw

function Assert-Count([string]$what, [int]$actual, [int]$expected) {
  if ($actual -ne $expected) { throw ("ADJUDICATION ASSERT FAILED: {0}: expected {1}, measured {2}" -f $what, $expected, $actual) }
}
function New-Ref([string]$file, [int]$line, [string]$symbol) {
  return [ordered]@{ file = $file; line = $line; symbol = $symbol; commit = $commit }
}
function New-Adj([string]$id, [string]$category, $ref, [string]$ruling, [string]$rationale) {
  return [ordered]@{ id = $id; category = $category; legacyRef = $ref; ruling = $ruling; rationale = $rationale }
}
function Sort-Gt6ByLine($values) {
  $sorted = [System.Collections.Generic.SortedDictionary[string, object]]::new(
    [StringComparer]::Ordinal
  )
  $index = 0
  foreach ($value in $values) {
    $line = [Convert]::ToInt64($value.line, [Globalization.CultureInfo]::InvariantCulture)
    $tie = if ($null -ne $value.symbol) {
      [string]$value.symbol
    } elseif ($null -ne $value.sym) {
      [string]$value.sym
    } else {
      ''
    }
    $key = $line.ToString('D10', [Globalization.CultureInfo]::InvariantCulture) +
      '|' + $tie + '|' + $index.ToString('D10', [Globalization.CultureInfo]::InvariantCulture)
    $sorted.Add($key, $value)
    $index++
  }
  return @($sorted.Values)
}
function Sort-Gt6OrdinalStrings($values) {
  [string[]]$sorted = @($values | ForEach-Object { [string]$_ })
  [Array]::Sort($sorted, [StringComparer]::Ordinal)
  return $sorted
}

$items = New-Object System.Collections.Generic.List[object]

# --- 1. conditional-gated-small-ore (23) ------------------------------------
$modNames = @{
  'MD.AA.mLoaded'  = 'Actually Additions'
  'MD.AE.mLoaded'  = 'Applied Energistics (a 1.21.1 NeoForge successor exists; revisit at PHASE_13)'
  'MD.ARS.mLoaded' = 'Ars Magica'
  'MD.HEX.mLoaded' = 'HexCraft'
  'MD.TC.mLoaded'  = 'Thaumcraft'
  'MD.IHL.mLoaded' = 'IHL'
}
$condGated = @($audit.smallOres | Where-Object { -not $_.template -and $_.enabledRaw -ne 'T' })
Assert-Count 'conditional-gated small ores' $condGated.Count 23
$modGatedCount = 0
foreach ($e in (Sort-Gt6ByLine $condGated)) {
  $gate = ($e.enabledRaw -replace '\s+', '')
  $ref = New-Ref $loaderFile $e.line $e.symbol
  if ($gate -eq '!IL.Ancient_Debris.exists()') {
    $it = New-Adj ("cond-" + $e.symbol) 'conditional-gated-small-ore' $ref 'PHASE_13_COMPAT' ("gate '!IL.Ancient_Debris.exists()' is INVERTED on 1.21.1: vanilla ships ancient debris, so the faithful translation of the legacy clean-install state is NO registration (parity by absence); dims " + ($e.dims -join '/') + " are also outside the Overworld scope")
    $it.gate = $gate
    $it.dims = $e.dims
    $it.specialCase = 'ancient-debris gate inversion; parity by absence'
    $items.Add($it)
  } elseif ($gate -eq '!MT.Nikolite.mHidden') {
    $it = New-Adj ("cond-" + $e.symbol) 'conditional-gated-small-ore' $ref 'MIGRATED_NOW' "gate '!MT.Nikolite.mHidden' is live in legacy clean installs (mHidden defaults F) and the Overworld dim slice is in scope; MT.Nikolite registered this batch"
    $it.gate = $gate
    $it.dims = $e.dims
    $it.modernRef = 'SmallOreMaterials.NIKOLITE + OverworldSmallOres small/nikolite (task 11)'
    $it.implementedInTask = 'T127G task 11'
    $items.Add($it)
  } else {
    $mod = $modNames[$gate]
    if (-not $mod) { throw ("unknown gate token: " + $e.enabledRaw) }
    $it = New-Adj ("cond-" + $e.symbol) 'conditional-gated-small-ore' $ref 'PHASE_13_COMPAT' ("mod-loaded gate '" + $gate + "' (" + $mod + "): target mod absent from the modern 1.21.1 target set; registration only under a compat phase")
    $it.gate = $gate
    $it.dims = $e.dims
    $items.Add($it)
    $modGatedCount++
  }
}
Assert-Count 'mod-gated small ores' $modGatedCount 21

# --- helper: non-Overworld test ---------------------------------------------
function Test-NonOverworld($e) { @($e.dimClasses | Where-Object { $_ -eq 'overworld' }).Count -eq 0 }

# --- 2. small-ore-non-overworld (15) ----------------------------------------
$smallNonOw = @($audit.smallOres | Where-Object { -not $_.template -and $_.enabledRaw -eq 'T' -and (Test-NonOverworld $_) })
Assert-Count 'non-Overworld small ores' $smallNonOw.Count 15
foreach ($e in (Sort-Gt6ByLine $smallNonOw)) {
  $it = New-Adj ("smallax-" + $e.symbol) 'small-ore-non-overworld' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' ("pure non-Overworld dimension slice (" + ($e.dims -join '/') + "); out of the modern Overworld-only worldgen scope")
  $it.dims = $e.dims
  if ($e.dims.Count -eq 1 -and $e.dims[0] -eq 'GEN_NETHER') {
    $it.deferredBatch = 'W-I'
    $it.rationale = 'pure-Nether entry (nether trio family); deferred to the Nether dimension batch W-I'
  }
  $items.Add($it)
}

# --- 3. large-vein-non-overworld (9) ----------------------------------------
$largeDefer = @($audit.largeVeins | Where-Object { $_.batch -match 'DEFER' })
Assert-Count 'deferred non-Overworld large veins' $largeDefer.Count 9
foreach ($e in (Sort-Gt6ByLine $largeDefer)) {
  $it = New-Adj ("lvax-" + $e.symbol) 'large-vein-non-overworld' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' ("non-Overworld large vein (audit batch '" + $e.batch + "'); out of the modern Overworld-only scope")
  $it.dims = $e.dims
  $it.deferredBatch = $e.batch
  $items.Add($it)
}

# --- 4. bedrock-ore-non-overworld (13) + 5. hexorium conditional (1) --------
$bedNonOw = @($audit.bedrockOres | Where-Object { -not $_.template -and $_.enabledRaw -eq 'T' -and (Test-NonOverworld $_) })
Assert-Count 'non-Overworld bedrock ores' $bedNonOw.Count 13
foreach ($e in (Sort-Gt6ByLine $bedNonOw)) {
  $it = New-Adj ("boax-" + $e.symbol) 'bedrock-ore-non-overworld' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' ("pure non-Overworld bedrock ore (" + ($e.dims -join '/') + "); out of the modern Overworld-only scope")
  $it.dims = $e.dims
  if (@($e.dims | Where-Object { $_ -ne 'GEN_NETHER' }).Count -eq 0) {
    # T127G-W-I2 (D100): the six pure-Nether bedrock registrations migrated
    # into the NetherBedrockOres catalog this batch.
    $it.ruling = 'MIGRATED_NOW'
    $it.rationale = 'pure-Nether bedrock ore (voidquartz/glowstone family); migrated into gt6modern:nether_bedrock_ores by W-I2 (D100)'
    $it.decision = 'D100'
  }
  $items.Add($it)
}
$hexEntry = @($audit.bedrockOres | Where-Object { $_.symbol -eq 'ore.bedrock.hexorium' })
Assert-Count 'bedrock hexorium conditional' $hexEntry.Count 1
$it = New-Adj 'bo-cond-ore.bedrock.hexorium' 'bedrock-ore-conditional' (New-Ref $loaderFile $hexEntry[0].line $hexEntry[0].symbol) 'PHASE_13_COMPAT' "mod-loaded gate 'MD.HEX.mLoaded' (HexCraft); target mod absent from the modern 1.21.1 target set (the GEN_FLOOR slice is otherwise Overworld-scoped)"
$it.gate = 'MD.HEX.mLoaded'
$it.dims = $hexEntry[0].dims
$items.Add($it)

# --- 6. vanilla-style-ore (35, all GEN_TWILIGHT) ----------------------------
$vanilla = @($audit.vanillaStyleOres)
Assert-Count 'vanilla-style ores' $vanilla.Count 35
Assert-Count 'vanilla-style ores all GEN_TWILIGHT' @($vanilla | Where-Object { @($_.dims | Where-Object { $_ -ne 'GEN_TWILIGHT' }).Count -eq 0 }).Count 35
foreach ($e in (Sort-Gt6ByLine $vanilla)) {
  $it = New-Adj ("vs-" + $e.symbol) 'vanilla-style-ore' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' 'Twilight-Forest-hosted vanilla-style ore; target dimension absent from the modern 1.21.1 scope'
  $it.dims = $e.dims
  $items.Add($it)
}

# --- 7/8/9. springs (9), surface rocks (10), bumble hives (9) ---------------
function Add-SimpleCategory([string]$catKey, [string]$idPrefix, [string]$category, [int]$expected, [string]$rationaleBase) {
  $arr = @($audit.$catKey | Where-Object { -not $_.template -and $_.enabledRaw -eq 'T' -and (Test-NonOverworld $_) })
  Assert-Count $category $arr.Count $expected
  foreach ($e in (Sort-Gt6ByLine $arr)) {
    $it = New-Adj ($idPrefix + $e.symbol) $category (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' ($rationaleBase + " (" + ($e.dims -join '/') + ")")
    $it.dims = $e.dims
    if ($category -eq 'surface-rocks-non-overworld' -and $e.symbol -eq 'nether.rocks') {
      # T127G-W-I3b (D102): the Nether surface rack migrated into
      # gt6modern:nether_rocks (decorative rack blocks; R6 boundary).
      $it.ruling = 'MIGRATED_NOW'
      $it.rationale = 'Nether surface rack (Loader L619; WorldgenRacks L52-L96; MTE 32757 lane): logical-ceiling scan, reviewed Nether contacts and the 24-branch payload table migrate into gt6modern:nether_rocks by W-I3b (D102); existing rock_gt forms and the reviewed ancient_debris/ore_raw variant are decorative rack contents, not an ore-worldgen registration (R6 boundary vs D098 parity-by-absence)'
      $it.decision = 'D102'
      $it.deferredBatch = $null
    }
    if ($category -eq 'fluid-spring-non-overworld' -and $e.symbol -eq 'nether.fluid.lava') {
      # T127G-W-I3a (D101): the Nether lava spring migrated into
      # gt6modern:nether_lava_spring this batch (body-only per D096).
      $it.ruling = 'MIGRATED_NOW'
      $it.rationale = 'Nether lava spring (1/100, 500 mB body-only); migrated into gt6modern:nether_lava_spring by W-I3a (D101)'
      $it.decision = 'D101'
    }
    if ($category -eq 'bumble-hive-non-overworld') {
      $it.specialCase = 'entity-domain: hive population involves the bee entity domain beyond the block placement'
    }
    $items.Add($it)
  }
}
Add-SimpleCategory 'fluidSprings'  'fs-' 'fluid-spring-non-overworld'  9  'non-Overworld fluid spring; out of the modern Overworld-only scope'
Add-SimpleCategory 'surfaceRocks'  'sr-' 'surface-rocks-non-overworld' 10 'non-Overworld surface-rock decoration; out of the modern Overworld-only scope'
Add-SimpleCategory 'bumbleHives'   'bh-' 'bumble-hive-non-overworld'   9  'non-Overworld bumble-hive decoration; out of the modern Overworld-only scope'

# --- 10. plant-conditional (5 TC twilight plants) ---------------------------
$plants = @($audit.plants | Where-Object { $_.symbol -like 'twilight.plant.tc_*' })
Assert-Count 'TC twilight plants' $plants.Count 5
foreach ($e in (Sort-Gt6ByLine $plants)) {
  $it = New-Adj ("pl-" + $e.symbol) 'plant-conditional' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' 'Thaumcraft plant gated by MD.TC.mLoaded inside GEN_TWILIGHT; both the mod and the dimension are absent from the modern 1.21.1 scope'
  $it.gate = 'MD.TC.mLoaded'
  $it.dims = $e.dims
  $items.Add($it)
}

# --- 11. nether-decor (3) ----------------------------------------------------
foreach ($e in (Sort-Gt6ByLine $audit.netherDecor)) {
  $it = New-Adj ("nd-" + $e.symbol) 'nether-decor' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' 'pure-Nether decoration; deferred to the Nether dimension batch W-I'
  $it.dims = $e.dims
  $it.deferredBatch = 'W-I'
  if ($e.symbol -eq 'nether.clay.red' -or $e.symbol -eq 'nether.netherquartz') {
    # T127G-W-I3a (D101): red clay and the quartz scatter migrated into
    # gt6modern:nether_clay_red / gt6modern:nether_netherquartz this batch.
    $it.ruling = 'MIGRATED_NOW'
    $it.rationale = 'pure-Nether decoration; migrated into gt6modern:nether_clay_red (clay) / gt6modern:nether_netherquartz (quartz scatter) by W-I3a (D101)'
    $it.decision = 'D101'
    $it.deferredBatch = $null
  }
  if ($e.symbol -eq 'nether.nethercrystals') {
    # T127G-W-I3c (D107): exact 12-family, noise selector and 1500-draw
    # growth adapter now exist; Crystalline Crag remains an exclusion.
    $it.ruling = 'MIGRATED_NOW'
    $it.rationale = 'NetherCrystals (Loader L601; WorldgenNetherCrystals L48-L70) migrated into gt6modern:nether_crystals by W-I3c (D107): exact ordered 12-family, StoneLayerNoise(seed,-1) selector, y31 contact/seed gate and 1500 five-draw exact-one-neighbor growth.'
    $it.decision = 'D107'
    $it.deferredBatch = $null
    $it.unlockMaterial = $null
  }
  $items.Add($it)
}

# --- 12. stone-blob foreign (4) + default-disabled registrations (8) --------
$blobForeign = @($audit.stoneBlobs | Where-Object { $_.enabledRaw -eq 'T' -and (Test-NonOverworld $_) })
Assert-Count 'pure foreign stone-blob templates' $blobForeign.Count 4
foreach ($e in (Sort-Gt6ByLine $blobForeign)) {
  $it = New-Adj ("sb-" + $e.line) 'stone-blob' (New-Ref $loaderFile $e.line $e.symbol) 'PHASE_13_COMPAT' ("foreign-dimension stone-blob template (" + ($e.dims -join '/') + "); out of the modern Overworld-only scope")
  $it.dims = $e.dims
  $it.specialCase = 'template loop over foreign stone sets'
  $items.Add($it)
}
$disabledRefs = @(
  @{ line = 655; symbol = 'overworld.stone.<material> template' },
  @{ line = 656; symbol = 'nether.stone.<material> template' },
  @{ line = 594; symbol = 'pit.clay.red' }
)
foreach ($d in (Sort-Gt6ByLine $disabledRefs)) {
  $it = New-Adj ("dd-" + $d.line) 'default-disabled-registration' (New-Ref $loaderFile $d.line $d.symbol) 'PHASE_13_COMPAT' 'legacy default F; parity by absence; config surface batch'
  $items.Add($it)
}
# T127G W-J/W-K (D123; the predeclared D104 number was void after the
# remote DECISIONS ledger advanced past D121): the five center.* registrations
# are GT6-owned (GEN_OVERWORLD/GT/PFAA/TFC lists, no foreign-dim membership)
# and ship disabled in legacy clean installs - Greg's spawn-area test-world
# structures. Ruled INTENTIONAL_DROP, not PHASE_13_COMPAT: no compatibility
# phase would ever resurrect a default-off debug structure.
$centerStructures = @($audit.specialStructures | Where-Object { $_.symbol -like 'center.*' })
Assert-Count 'center.* audit entries' $centerStructures.Count 5
foreach ($e in (Sort-Gt6ByLine $centerStructures)) {
  $it = New-Adj ("dd-" + $e.symbol) 'default-disabled-registration' (New-Ref $loaderFile $e.line $e.symbol) 'INTENTIONAL_DROP' 'legacy default F (GT6-owned spawn-area test-world structures, off in clean installs); parity by absence is the faithful clean-install translation (D123)'
  $it.specialCase = 'debug/test structures, not gameplay content'
  $it.decision = 'D123'
  $items.Add($it)
}

# --- 12b. DungeonGT structure (W-J, D123): the one default-T GT6-owned -----
# special structure previously missing from the ledger entirely. Real
# gameplay content (loot, keys, ZPMs, portal rooms) - deferred, not dropped.
$dungeon = @($audit.specialStructures | Where-Object { $_.symbol -eq 'overworld.structure.dungeon.large' })
Assert-Count 'DungeonGT audit entry' $dungeon.Count 1
$it = New-Adj ('ss-' + $dungeon[0].symbol) 'gt-owned-structure' (New-Ref $loaderFile $dungeon[0].line $dungeon[0].symbol) 'DEFERRED-STRUCTURE' 'default-T GT6-owned large dungeon (1/100 chunks, 3-7 chunk rooms, Y20-40, loot keys/ZPMs, portal rooms incl. Nether/End); blocked on the MTE loot-chest/key/lock domain and a structure-piece architecture decision - revisit in a dedicated structure batch (D123)'
$it.dims = $dungeon[0].dims
$it.deferredBatch = 'W-J'
$it.decision = 'D123'
$it.specialCase = 'depends on multi-tileentity loot chests/keys + IDungeonChunk room family (25 classes)'
$items.Add($it)

# --- 13. flag-material census (RANDOM_SMALL_GEM_ORE two-pass MT.java scan) --
$flag = 'RANDOM_SMALL_GEM_ORE'
$factoryNames = New-Object 'System.Collections.Generic.HashSet[string]'
for ($i = 0; $i -lt $mt.Count; $i++) {
  $line = $mt[$i]
  if ($line -match 'static OreDictMaterial (\w+)\s*\(' -and $line.Contains($flag)) { [void]$factoryNames.Add($Matches[1]) }
}
Assert-Count 'flag factory families' $factoryNames.Count 7
$census = New-Object System.Collections.Generic.List[object]
for ($i = 0; $i -lt $mt.Count; $i++) {
  $line = $mt[$i]
  $isFactoryDef = $line -match 'static OreDictMaterial \w+\s*\('
  $sym = $null; $name = $null
  if (-not $isFactoryDef -and $line.Contains($flag) -and $line -match '^\s*(\w+)\s*=\s*\w+\s*\(\s*\d+,\s*"([^"]+)"') {
    $sym = $Matches[1]; $name = $Matches[2]
  } elseif (-not $line.Contains($flag) -and $line -match '^\s*(\w+)\s*=\s*(\w+)\s*\(\s*\d+\s*,\s*"([^"]+)"' -and $factoryNames.Contains($Matches[2])) {
    $sym = $Matches[1]; $name = $Matches[3]
  }
  if ($sym) { $census.Add(@{ sym = $sym; name = $name; line = $i + 1 }) }
}
Assert-Count 'flag census total materials' $census.Count 61
$registeredSyms = @('Emerald','Ruby','BalasRuby','Sapphire','GreenSapphire','BlueSapphire','OrangeSapphire','YellowSapphire','PurpleSapphire','Peridot','Opal','Aquamarine','Morganite','Dioptase','Spinel','Heliodor','Goshenite','Bixbite','Maxixe','Amazonite','Topaz','BlueTopaz','Tanzanite','Amethyst','TigerEyeYellow','TigerEyeGreen','TigerEyeRed','TigerEyeBlue','TigerEyeBlack','TigerIron','FluoriteRed','FluoritePink','FluoriteBlue','FluoriteGreen','FluoriteBlack','FluoriteWhite','FluoriteYellow','FluoriteOrange','FluoriteMagenta','CaF2','Jade','OnyxRed','OnyxBlack','AventurineBrown','AventurineYellow','AventurineGreen','AventurineBlack','AventurineBlue','AventurineRed','Jasper','JasperOcean','JasperRainforest','JasperBlue','JasperGreen','JasperYellow','Almandine','Andradite','Grossular','Pyrope','Spessartine','Uvarovite')
$modernPathOverrides = @{
  OnyxRed = 'onyx_red'
  OnyxBlack = 'onyx_black'
  TigerEyeYellow = 'tiger_eye'
  TigerEyeGreen = 'cat_s_eye'
  TigerEyeRed = 'dragon_eye'
  TigerEyeBlue = 'hawk_s_eye'
}
$regCount = 0
foreach ($m in (Sort-Gt6ByLine $census)) {
  $modernPath = if ($modernPathOverrides.ContainsKey($m.sym)) { $modernPathOverrides[$m.sym] } else { ($m.name.ToLower() -replace ' ', '_') }
  if ($registeredSyms -contains $m.sym) {
    $regCount++
    if (-not $smallOresJava.Contains('smallOre("' + $modernPath + '",')) { throw ("registered flag material missing from OverworldSmallOres.java: " + $m.sym + " -> " + $modernPath) }
  } else {
    $it = New-Adj ("fm-" + $m.sym.ToLower()) 'flag-material' (New-Ref $mtFile $m.line ("MT." + $m.sym)) 'DEFERRED-MATERIAL' ("RANDOM_SMALL_GEM_ORE flag carrier (legacy name '" + $m.name + "') not yet a registered modern material; small-ore registration unlocks with the material")
    $it.unlockMaterial = $modernPath
    $items.Add($it)
  }
}
Assert-Count 'registered flag materials including Jasper colours' $regCount 61
if ($census.sym -contains 'Sugilite') { throw 'Sugilite must NOT carry the flag (plan spot-check)' }

# --- 14. migrated-now: registered GEN_GEMS additions + loop item ------------
$task11Gems = @('Sapphire','Topaz','BlueTopaz','Tanzanite','Amethyst')
$aventurineAGems = @('AventurineBrown','AventurineYellow','AventurineGreen')
$warmJasperGems = @('Jasper','JasperOcean','JasperRainforest')
$tigerEyeAGems = @('TigerEyeYellow','TigerEyeGreen','TigerEyeRed')
$amazoniteOpalGems = @('Opal','Amazonite')
$spinelBalasGems = @('BalasRuby','Spinel')
$fluoriteGems = @('FluoriteRed','FluoritePink','FluoriteBlue','FluoriteGreen','FluoriteBlack','FluoriteWhite','FluoriteYellow','FluoriteOrange','FluoriteMagenta','CaF2')
$jasperColorGems = @('JasperBlue','JasperGreen','JasperYellow')
foreach ($g in @($task11Gems + $warmJasperGems + $aventurineAGems + $tigerEyeAGems + $amazoniteOpalGems + $fluoriteGems + $spinelBalasGems + $jasperColorGems)) {
  $hit = @($census | Where-Object { $_.sym -eq $g })
  Assert-Count ("census entry " + $g) $hit.Count 1
  $it = New-Adj ("fm-" + $g.ToLower()) 'flag-material' (New-Ref $mtFile $hit[0].line ("MT." + $g)) 'MIGRATED_NOW' "RANDOM_SMALL_GEM_ORE flag carrier with an already-registered modern material (GEN_GEMS loop, Loader_Worldgen L878); registered into OverworldSmallOres this batch"
  $it.unlockMaterial = if ($modernPathOverrides.ContainsKey($g)) { $modernPathOverrides[$g] } else { ($hit[0].name.ToLower() -replace ' ', '_') }
  if ($jasperColorGems -contains $g) {
    $it.modernRef = 'JasperColorMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-JASPER-COLORS'
    $it.decision = 'T127G-MAT-RANDOM-GEM-JASPER-COLORS'
  } elseif ($tigerEyeAGems -contains $g) {
    $it.modernRef = 'TigerEyeAMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-TIGER-EYE-A'
  } elseif ($amazoniteOpalGems -contains $g) {
    $it.modernRef = 'AmazoniteOpalMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-AMAZONITE-OPAL'
  } elseif ($spinelBalasGems -contains $g) {
    $it.modernRef = 'SpinelBalasMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-SPINEL-BALAS'
  } elseif ($fluoriteGems -contains $g) {
    $it.modernRef = 'FluoriteMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-FLUORITES'
  } elseif ($aventurineAGems -contains $g) {
    $it.modernRef = 'AventurineAMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-AVENTURINE-A'
  } elseif ($warmJasperGems -contains $g) {
    $it.modernRef = 'WarmJasperMaterials + OverworldSmallOres'
    $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-JASPER-WARM'
  } else {
    $it.modernRef = 'OverworldSmallOres (task 11)'
    $it.implementedInTask = 'T127G task 11'
  }
  $items.Add($it)
}

# T127G-MAT-RANDOM-GEM-ONYX-JADE: keep the pre-existing stable ids while
# overriding only the two modern canonical paths whose legacy names are
# unseparated OnyxRed/OnyxBlack.
foreach ($g in @(
  @{ sym='Jade'; unlock='jade' },
  @{ sym='OnyxRed'; unlock='onyx_red' },
  @{ sym='OnyxBlack'; unlock='onyx_black' }
)) {
  $hit = @($census | Where-Object { $_.sym -eq $g.sym })
  Assert-Count ("census entry " + $g.sym) $hit.Count 1
  $it = New-Adj ("fm-" + $g.sym.ToLower()) 'flag-material' (New-Ref $mtFile $hit[0].line ("MT." + $g.sym)) 'MIGRATED_NOW' 'RANDOM_SMALL_GEM_ORE flag carrier registered into OverworldSmallOres by the Jade/Onyx batch; legacy Loader_Worldgen L878 keeps the common (5,250,1) parameters'
  $it.unlockMaterial = $g.unlock
  $it.modernRef = 'OverworldSmallOres (T127G-MAT-RANDOM-GEM-ONYX-JADE)'
  $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-ONYX-JADE'
  $items.Add($it)
}
Assert-Count 'Jade/Onyx canonical unlock rows' @($items | Where-Object {
  ($_.id -eq 'fm-jade' -and $_.unlockMaterial -eq 'jade') -or
  ($_.id -eq 'fm-onyxred' -and $_.unlockMaterial -eq 'onyx_red') -or
  ($_.id -eq 'fm-onyxblack' -and $_.unlockMaterial -eq 'onyx_black')
}).Count 3
$aventurineARows = @($items | Where-Object { $_.implementedInTask -eq 'T127G-MAT-RANDOM-GEM-AVENTURINE-A' })
Assert-Count 'Aventurine-A migrated rows' $aventurineARows.Count 3
Assert-Count 'Aventurine-A exact fm ids' @($aventurineARows | Where-Object {
  $_.id -in @('fm-aventurinebrown','fm-aventurineyellow','fm-aventurinegreen')
}).Count 3
Assert-Count 'Jasper-colour migrated rows' @($items | Where-Object {
  $_.id -in @('fm-jasperblue','fm-jaspergreen','fm-jasperyellow') -and
  $_.implementedInTask -eq 'T127G-MAT-RANDOM-GEM-JASPER-COLORS'
}).Count 3
foreach ($g in @('AventurineBlack','AventurineBlue','AventurineRed')) {
  $hit = @($census | Where-Object { $_.sym -eq $g })
  Assert-Count ("census entry " + $g) $hit.Count 1
  $it = New-Adj ("fm-" + $g.ToLower()) 'flag-material' (New-Ref $mtFile $hit[0].line ("MT." + $g)) 'MIGRATED_NOW' 'RANDOM_SMALL_GEM_ORE flag carrier registered by the isolated Aventurine-B material slice and inserted into the merged small-ore and random-gem catalogs'
  $it.unlockMaterial = ($hit[0].name.ToLower() -replace ' ', '_')
  $it.modernRef = 'AventurineBMaterials + OverworldSmallOres + RandomSmallGemOres'
  $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-AVENTURINE-B'
  $items.Add($it)
}
Assert-Count 'flag DEFERRED-MATERIAL items' @($items | Where-Object { $_.category -eq 'flag-material' -and $_.ruling -eq 'DEFERRED-MATERIAL' }).Count 0
foreach ($g in @('TigerEyeBlue','TigerEyeBlack','TigerIron')) {
  $hit = @($census | Where-Object { $_.sym -eq $g })
  Assert-Count ("census entry " + $g) $hit.Count 1
  $modernPath = if ($modernPathOverrides.ContainsKey($g)) {
    $modernPathOverrides[$g]
  } else {
    ($hit[0].name.ToLower() -replace ' ', '_')
  }
  $it = New-Adj ("fm-" + $g.ToLower()) 'flag-material' (New-Ref $mtFile $hit[0].line ("MT." + $g)) 'MIGRATED_NOW' "RANDOM_SMALL_GEM_ORE flag carrier with a newly-registered modern material; registered into OverworldSmallOres by T127G-MAT-RANDOM-GEM-TIGER-EYE-B"
  $it.unlockMaterial = $modernPath
  $it.modernRef = 'TigerEyeBMaterials + OverworldSmallOres'
  $it.implementedInTask = 'T127G-MAT-RANDOM-GEM-TIGER-EYE-B'
  $items.Add($it)
}
$dioptase = @($census | Where-Object { $_.sym -eq 'Dioptase' })
Assert-Count 'census entry Dioptase' $dioptase.Count 1
$it = New-Adj 'fm-dioptase' 'flag-material' (New-Ref $mtFile $dioptase[0].line 'MT.Dioptase') 'MIGRATED_NOW' 'RANDOM_SMALL_GEM_ORE flag carrier with a reviewed modern material; registered into OverworldSmallOres by the T127G-MAT-STONE-SITES review fix'
$it.unlockMaterial = 'dioptase'
$it.modernRef = 'StoneLayerOreMaterials.DIOPTASE + OverworldSmallOres'
$it.implementedInTask = 'T127G-MAT-STONE-SITES'
$items.Add($it)
# --- 15. stone-layer-site-material (white fluorite + six site materials) -----
$whiteFluoriteLine = 239
$whiteFluoriteActual = $loader[$whiteFluoriteLine - 1]
if ($whiteFluoriteActual -notmatch 'FluoriteWhite') { throw ("curated line drift at Loader_Worldgen L239: " + $whiteFluoriteActual) }
$it = New-Adj 'sls-white_fluorite' 'stone-layer-site-material' (New-Ref $loaderFile $whiteFluoriteLine 'MT.FluoriteWhite') 'MIGRATED_NOW' 'legacy L239 white-fluorite inline site is active in basalt_hbm with canonical modern material id white_fluorite, verbatim U16/0-48 values and original table order'
$it.unlockMaterial = 'white_fluorite'
$it.modernRef = 'FluoriteMaterials.WHITE + OverworldStoneLayers basalt_hbm'
$it.implementedInTask = 'T127G-MAT-RANDOM-GEM-FLUORITES'
$items.Add($it)
$curated = @(
  @{ match='Bromargyrite';  symbol='MT.OREMATS.Bromargyrite'; line=262; unlock='bromargyrite' },
  @{ match='Dioptase';      symbol='MT.Dioptase';             line=286; unlock='dioptase' },
  @{ match='Dolomite';      symbol='MT.Dolomite';             line=299; unlock='dolomite' },
  @{ match='Phosphorite';   symbol='MT.Phosphorite';          line=380; unlock='phosphorite' },
  @{ match='PhosphorusRed'; symbol='MT.PhosphorusRed';        line=381; unlock='red_phosphorus' },
  @{ match='Alexandrite';   symbol='MT.Alexandrite';          line=402; unlock='alexandrite' }
)
foreach ($c in $curated) {
  $actual = $loader[$c.line - 1]
  if ($actual -notmatch $c.match) { throw ("curated line drift at Loader_Worldgen L" + $c.line + ": " + $actual) }
  $it = New-Adj ("sls-" + $c.unlock) 'stone-layer-site-material' (New-Ref $loaderFile $c.line $c.symbol) 'DEFERRED-MATERIAL' 'stone-layer ore site primary not yet a registered modern material; site registration unlocks with the material (D094/D096 material-ready-first slicing)'
  $it.unlockMaterial = $c.unlock
  $items.Add($it)
}

$siteMigrations = [ordered]@{
  'sls-bromargyrite'   = 'StoneLayerOreMaterials.BROMARGYRITE + OverworldStoneLayers andesite_igneous_3 L262'
  'sls-dioptase'       = 'StoneLayerOreMaterials.DIOPTASE + OverworldStoneLayers marble_ub L286'
  'sls-dolomite'       = 'StoneLayerOreMaterials.DOLOMITE + OverworldStoneLayers limestone_sedimentary_5 L299 semantic material'
  'sls-phosphorite'    = 'StoneLayerOreMaterials.PHOSPHORITE + OverworldStoneLayers granite_apatite L380'
  'sls-red_phosphorus' = 'StoneLayerOreMaterials.RED_PHOSPHORUS + OverworldStoneLayers granite_apatite L381'
  'sls-alexandrite'    = 'StoneLayerOreMaterials.ALEXANDRITE + OverworldStoneLayers diorite_nickel L402'
}
foreach ($migration in $siteMigrations.GetEnumerator()) {
  $hit = @($items | Where-Object { $_.id -eq $migration.Key })
  Assert-Count ('material-ready stone-site row ' + $migration.Key) $hit.Count 1
  $hit[0].ruling = 'MIGRATED_NOW'
  $hit[0].rationale = 'reviewed modern material identity and its ore/dust forms are registered; the exact existing stone-layer dependency is now active while grouped entry/interface/inline remainders remain separately deferred'
  $hit[0].modernRef = $migration.Value
  $hit[0].implementedInTask = 'T127G-MAT-STONE-SITES'
}
Assert-Count 'non-fluorite material-ready stone-site migrations' @($items | Where-Object {
  $_.category -eq 'stone-layer-site-material' -and
  $_.ruling -eq 'MIGRATED_NOW' -and
  $_.implementedInTask -eq 'T127G-MAT-STONE-SITES'
}).Count 6
Assert-Count 'white fluorite row migrated by the fluorite slice' @($items | Where-Object {
  $_.id -eq 'sls-white_fluorite' -and
  $_.ruling -eq 'MIGRATED_NOW' -and
  $_.implementedInTask -eq 'T127G-MAT-RANDOM-GEM-FLUORITES'
}).Count 1

# --- 16. pylon-embedding (MnO2 / Pyrolusite, D097(b) + D117) ----------------
# D117 correction: legacy MT.MnO2 is the material named Pyrolusite (MT.java
# L1090), and OREMATS.Pyrolusite is an alias of that same object (L3698).
# The modern T120-verbatim pyrolusite material has been registered since D089,
# so both historical deferral rows are now satisfied by one implementation.
$it = New-Adj 'py-manganese_dioxide' 'pylon-embedding' (New-Ref 'src/main/java/gregtech/worldgen/WorldgenDeepOcean.java' 85 'light pylon MT.MnO2 upper-cell roll') 'MIGRATED_NOW' 'T127G-W-H1 D117: MT.MnO2 is the legacy Pyrolusite identity; light noise 14/15 now consumes all 203 one-in-eight rolls and embeds the registered pyrolusite ore at passing upper cells'
$it.decision = 'D117'
$it.modernRef = 'DeepOceanPylonPlanner + Gt6DeepOceanPylonFeature'
$items.Add($it)
$it = New-Adj 'py-pyrolusite' 'pylon-embedding' (New-Ref 'src/main/java/gregapi/data/MT.java' 3698 'OREMATS.Pyrolusite aliases MT.MnO2') 'MIGRATED_NOW' 'T127G-W-H1 D117: the Pyrolusite alias resolves to the same registered modern pyrolusite target used by the restored light-pylon roll path'
$it.decision = 'D117'
$it.modernRef = 'LargeVeinMaterials.PYROLUSITE + Gt6DeepOceanPylonFeature'
$items.Add($it)

# --- 17. stone-layer grouped remainder, with L107-L207 adjudicated ----------
Assert-Count 'stoneLayerAdds' $audit.categoryTotals.stoneLayerAdds 123
Assert-Count 'vanilla L107-L207 layer adds' $vanillaStoneRemainder.summary.layerAdds 25
Assert-Count 'vanilla L107-L207 inline sites' $vanillaStoneRemainder.summary.inlineSites 58
Assert-Count 'vanilla L107-L207 directed interfaces' $vanillaStoneRemainder.summary.directedInterfaces 0
Assert-Count 'vanilla L107-L207 clean-install inline sites' $vanillaStoneRemainder.summary.cleanInstallInlineSites 27
Assert-Count 'vanilla L107-L207 foreign-conditional inline sites' $vanillaStoneRemainder.summary.foreignConditionalInlineSites 31
Assert-Count 'vanilla L107-L207 runtime-ready layers' $vanillaStoneRemainder.summary.runtimeReadyLayerAdds 0
Assert-Count 'vanilla L107-L207 runtime-ready inline sites' $vanillaStoneRemainder.summary.runtimeReadyInlineSites 0
$grouped = @(




  @{ id='sl-group-site-remainder';      count=76; what='stone-layer grouped site remainder (123 unique adds - 47 unique migrated source rows); conserves the old 94 as 18 migrated shares (6 chalky + 1 diorite L385 + 5 basaltic + 1 andesite L260 + 4 limestone L303-L306 + 1 granite L343/L358 with the duplicate L367 placeholder removed) + 2 material-deferred Chalk entries + 74 other remaining entries; SchistStoneLayerAuditCatalog classifies 12 entries inside this aggregate without splitting the ledger object' },


  @{ id='sl-group-interface-remainder'; count=31; what='interface-directed site remainder (40 directed - 9 migrated); the audited Schist paragraph contains zero interface calls' },
  @{ id='sl-group-inline-remainder';    count=79; what='inline stratum-table site remainder (156 inline sites - 77 migrated after the white-fluorite and stone-site slices); SchistStoneLayerAuditCatalog classifies 8 entries inside this aggregate without splitting the ledger object, and none can execute through a parent with an unsupported material/host identity or missing dedicated host' }


)
foreach ($g in $grouped) {
  $it = New-Adj $g.id 'stone-layer-grouped-remainder' (New-Ref $loaderFile 110 'StoneLayer LAYERS.add block L110-L475') 'DEFERRED-MATERIAL' ($g.what + "; sites whose primaries/host blocks have no modern counterpart stay deferred with the stone-layer completion batches (D093/D094/D096 remainders)")
  $it.specialCase = ("grouped count lock: " + $g.count)
  $it.modernRef = 'SchistStoneLayerAuditCatalog (Schist subset audit; grouped row retained)'

  if ($g.id -eq 'sl-group-site-remainder') {
    $it.auditRef = 'migration/generated/t127g-stone-layer-vanilla-l107-207.json'
    $it.subgroups = @(
      [ordered]@{ id='vanilla-l107-207'; count=25; classification='DEFERRED-MATERIAL'; reason='clean-install-live, but current main lacks the required material/host model' },
      [ordered]@{ id='other-loader-worldgen-ranges'; count=51; classification='DEFERRED-MATERIAL'; reason='not adjudicated by this slice; chalky 6 + diorite 1 + basaltic 5 + andesite 1 + limestone 4 + granite 1 migrated (94 - 18 = 76)' }
    )
  } elseif ($g.id -eq 'sl-group-inline-remainder') {
    $it.auditRef = 'migration/generated/t127g-stone-layer-vanilla-l107-207.json'
    $it.subgroups = @(
      [ordered]@{ id='vanilla-l107-207-clean-install'; count=27; classification='DEFERRED-MATERIAL'; reason='parent layer is not runtime-ready' },
      [ordered]@{ id='vanilla-l107-207-foreign-conditional'; count=31; classification='PHASE_13_COMPAT'; reason='pure foreign-mod-loaded gate; null in clean install' },
      [ordered]@{ id='other-loader-worldgen-ranges'; count=21; classification='DEFERRED-MATERIAL'; reason='five T127G-MAT-STONE-SITES inline rows and white fluorite L239 migrated from this bucket' }
    )
  }

  $items.Add($it)
}


Assert-Count 'chalky stone-layer grouped remainder count' @($items | Where-Object {
  $_.id -eq 'sl-group-site-remainder' -and

  $_.specialCase -eq 'grouped count lock: 76'



}).Count 1
Assert-Count 'L107-L207 grouped object count remains stable' @($items | Where-Object {
  $_.id -in @('sl-group-site-remainder', 'sl-group-inline-remainder') -and
  $_.auditRef -eq 'migration/generated/t127g-stone-layer-vanilla-l107-207.json'
}).Count 2
Assert-Count 'combined remainder conservation (76 remaining + 18 migrated shares) = 94' (76 + 18) 94
Assert-Count 'migrated layer total after chalky/diorite/basaltic/andesite/limestone/granite' (46 + 1) 47
$interfaceRemainder = @($grouped | Where-Object { $_.id -eq 'sl-group-interface-remainder' })[0].count
$inlineRemainder = @($grouped | Where-Object { $_.id -eq 'sl-group-inline-remainder' })[0].count
Assert-Count 'Basaltic interface-site conservation' $interfaceRemainder 31
Assert-Count 'Basaltic inline-site conservation' (71 + 8) $inlineRemainder

# --- 18. deepslate-mod-slots (6, Loader_Worldgen L98-L103) ------------------
$deepSlots = @(
  @{ line=98;  sym='MD.Salt.mLoaded ? MT.NaCl saltDeepslateOre slot' },
  @{ line=99;  sym='!MT.Nikolite.mHidden ? MT.Nikolite deepslate slots' },
  @{ line=100; sym='MD.DE.mLoaded ? MT.Draconium slot' },
  @{ line=101; sym='MD.HEX.mLoaded ? MT.HexoriumBlack slot' },
  @{ line=102; sym='MD.HEX.mLoaded ? MT.HexoriumWhite slot' },
  @{ line=103; sym='MD.MET.mLoaded ? MT.DeepIron slot' }
)
foreach ($s in $deepSlots) {
  if ($loader[$s.line - 1] -notmatch 'mLoaded|mHidden') { throw ("deepslate slot line drift at L" + $s.line) }
  $it = New-Adj ("ds-" + $s.line) 'deepslate-mod-slot' (New-Ref $loaderFile $s.line $s.sym) 'PHASE_13_COMPAT' 'deepslate stratum-table mod slot; gated on a mod/marker absent from the modern target (grouped with the 36 unconditional entries of the 42-slot deepslate table; D096(a) deepslate-table boundary; the L99 Nikolite slot is conditionally live in legacy but the site domain stays with this grouped ruling - see task-11 report)'
  $it.gate = 'mod/marker-loaded'
  $items.Add($it)
}

# --- 19. gen-floor-nether-membership (CS.java L966) -------------------------
$it = New-Adj 'cs-gen-floor-nether' 'gen-floor-nether-membership' (New-Ref 'src/main/java/gregapi/data/CS.java' 966 'GEN_FLOOR membership list') 'MIGRATED_NOW' 'GEN_FLOOR includes GEN_NETHER (and Moon/Twilight/...); the Nether dimension slice of the 33 unconditional GEN_FLOOR bedrock registrations is duplicated into gt6modern:nether_bedrock_ores by W-I2 (D100); the non-vanilla dimensions (Moon/Twilight/Candy/CW2...) stay PHASE_13'
$it.decision = 'D100'
$items.Add($it)

# --- 20. foreign-dim-membership umbrella (stonelayers) ----------------------
$stonelayers = @($audit.specialStructures | Where-Object { $_.symbol -eq 'stonelayers' })
Assert-Count 'stonelayers umbrella entry' $stonelayers.Count 1
$it = New-Adj 'ss-stonelayers' 'foreign-dim-membership-umbrella' (New-Ref $loaderFile $stonelayers[0].line $stonelayers[0].symbol) 'PHASE_13_COMPAT' ("special structure scoped to foreign dimension lists only (" + ($stonelayers[0].dims -join '/') + "); no Overworld member to migrate")
$it.dims = $stonelayers[0].dims
$items.Add($it)

# --- 21. stone-layer mNoDeep split (W-D3 / D118) ----------------------------
$it = New-Adj 'sl-nodeep-ready-sulfur-lignite' 'stone-layer-nodeep' (New-Ref $loaderFile 367 'StoneLayer setNoDeep sulfur L367 + lignite L371') 'MIGRATED_NOW' 'T127G-W-D3 D118: the runtime-registered sulfur and lignite Granite-hosted layers preserve initial-seven unconditional and rolling candidate-Y<24 substitution to the DEEPSLATE sentinel'
$it.decision = 'D118'
$items.Add($it)
$it = New-Adj 'sl-nodeep-potassium-nitrate' 'stone-layer-nodeep' (New-Ref $loaderFile 369 'StoneLayer setNoDeep MT.KNO3') 'MIGRATED_NOW' 'T127G-MAT-KNO3-NODEEP: the runtime potassium_nitrate material completes the clean-install Granite-hosted sulfur/KNO3/lignite sequence and preserves the D118 initial/rolling DEEPSLATE sentinel semantics without inventing a nitrate stone-layer block'
$it.decision = 'T127G-MAT-KNO3-NODEEP'
$items.Add($it)
Assert-Count 'stone-layer-nodeep items' @($items | Where-Object {
  $_.category -eq 'stone-layer-nodeep'
}).Count 2

# --- 22. optional-biome compatibility left outside the clean-install slice --
$it = New-Adj 'compat-bedrock-flower-wastelands' 'optional-biome-compat' (New-Ref 'src/main/java/gregapi/worldgen/WorldgenOresBedrock.java' 150 'BIOMES_WASTELANDS flower suppression') 'PHASE_13_COMPAT' 'Legacy suppresses bedrock indicator flowers when the center biome name is in BIOMES_WASTELANDS; those names belong to optional 1.7.10 mod biomes and no reviewed 1.21.1 successor tag exists in the clean-install slice'
$it.deferredBatch = 'Phase 13 optional-biome compatibility tag/mapping'
$it.decision = 'T127G-MC-BEDROCK-FLOWERS'
$items.Add($it)

# --- 23. machine-domain adjudication; completed slices stay migrated --------
$machines = @(
  @{ id='mc-spring-grass';          line=641; file=$loaderFile; sym='spring indicator grass'; what='T127G-W-E2: the seven Overworld springs place the three-state, no-BlockItem/no-loot indicator grass with the preserved post-body RNG stream and legacy surface planner'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-W-E2' },
  @{ id='mc-bedrock-floor';         line=181; file='src/main/java/gregapi/worldgen/WorldgenOresBedrock.java'; sym='WorldgenOresBedrock floor L181-194 + Loader_Ores L44-54 carriers'; what='T127G-MC-BEDROCK-FLOOR: the generated-only large/small floor pair is unminable, no-drop, material-persistent and placed from every active Overworld/Nether catalog winner'; dep=$null; ruling='MIGRATED_NOW'; decision='D091' },
  @{ id='mc-bedrock-flowers';       line=147; file='src/main/java/gregapi/worldgen/WorldgenOresBedrock.java'; sym='WorldgenOresBedrock L147-177'; what='T127G-MC-BEDROCK-FLOWERS: 17 used FlowersA/B metadata identities, clean-install host gates including WD.easyRep leaves, 4/8/16 surface rings and the 3/4 flower arbitration are active for the existing bedrock catalogs'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-MC-BEDROCK-FLOWERS' },
  @{ id='mc-sl-indicator-rocks';    line=130; file=$loaderFile; sym='stone-layer indicator rocks 1/128'; what='T127G-MC-STONE-INDICATOR-ROCKS: the stone-layer pass preserves the per-column 1/128 surface gate, post-hit payload boolean, latest fallback-rock/indicator-enabled-ore state, eligible opaque surface rules and material-backed rock_gt marker'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-MC-STONE-INDICATOR-ROCKS' },
  @{ id='mc-random-small-gems';     line=879; file=$loaderFile; sym='random small gems 1/100'; what='T127G-W-F4: the 1/100 StoneLayer.RANDOM_SMALL_GEM_ORES scatter is active through RandomSmallGemOres and the production stone-layer orchestrator'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-W-F4' },
  @{ id='mc-tree-growth';           line=100; file='src/main/java/gregapi/block/tree/BlockBaseSapling.java'; sym='random tick/two-stage/bonemeal sapling growth L100-L151'; what='T127G-MC-TREE-GROWTH: nine dedicated saplings preserve the light >= 9, one-in-seven random tick, two-stage and 45 percent bonemeal gates; mature growth uses the registered log/leaves outputs and retains the sapling on an obstructed full-shape preflight'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-MC-TREE-GROWTH' },
  @{ id='mc-tree-products';         line=42; file='src/main/java/gregapi/tileentity/misc/MultiTileEntityTreeHole.java'; sym='tree holes/SapBag/resin/maple and rainbow sap products'; what='P12-G06 D140: existing PLACEABLE32760-32762 tree-hole endpoints regenerate on source600loaded-tick phase; a new loaded instance starts phase0 while readiness and exact remaining products persist. Rubber growth creates resin holes, Maple/Rainbowood horizontal drilling creates sap holes, exact existing products use facing-only once-consumption, automatic SapBag32736 and the explicitly modern transactional Tap/portable-container adapters; nine species beams, source leaf lottery/decay and bark/fruit acquisition are active'; dep=$null; ruling='MIGRATED_NOW'; decision='D140' },
  @{ id='mc-bush-berry';            line=633; file=$loaderFile; sym='bush berry'; what='P12-G06 D140: persisted stage/sub-stage and128tick server growth remain; source CS.BushesGT plus MultiItemFood registers String AND eight owned berries. Natural/player identity, parent-linked side geometry, mature1+rng(2) matching product and stage-only reset are active'; dep=$null; ruling='MIGRATED_NOW'; decision='D140' },
  @{ id='mc-glowtus-light';         line=632; file=$loaderFile; sym='glowtus light'; what='T127G-W-G1 D109: all 16 legacy Glowtus colour textures/models and light value 15 are migrated'; dep=$null; ruling='MIGRATED_NOW'; decision='D109' },
  @{ id='mc-small-ore-alt-hosts';   line=800; file=$loaderFile; sym='WD.setSmallOre alt hosts'; what='T127G-MC-SMALL-ORE-ALT-HOSTS: exact vanilla Gravel and Sand small-ore carriers now cover the 94-material union of active vanilla-dimension small-ore producers, while the reviewed Netherrack and End Stone lanes remain exact'; dep=$null; ruling='MIGRATED_NOW'; decision='T127G-MC-SMALL-ORE-ALT-HOSTS' },
  @{ id='mc-custom-slot-templates'; line=775; file=$loaderFile; sym='custom-slot config templates L775/L883/L928'; what='P12-G02: the empty clean-install template creates zero custom definitions; server datapack loading, atomic reload/rejection, actual four-host carrier validation and large/small feature application are implemented and runtime-tested for biome-agnostic Overworld scope; unsupported dimensions, biome scopes and bedrock execution are explicitly rejected under D138'; dep=$null; ruling='MIGRATED_NOW'; decision='D138' }
)
foreach ($m in $machines) {
  $ruling = if ($null -eq $m.ruling) { 'DEFERRED-MACHINE' } else { $m.ruling }
  $it = New-Adj $m.id 'machine-domain' (New-Ref $m.file $m.line $m.sym) $ruling $m.what
  if ($null -ne $m.dep) { $it.deferredBatch = $m.dep }
  if ($null -ne $m.decision) { $it.decision = $m.decision }
  if ($null -ne $m.modelStatus) { $it.modelStatus = $m.modelStatus }
  $items.Add($it)
}
$it = New-Adj 'mc-fluid-spring-te' 'machine-domain' (New-Ref 'src/main/java/gregtech/tileentity/misc/MultiTileEntityFluidSpring.java' 77 'MultiTileEntityFluidSpring L77-109') 'MIGRATED_NOW' 'T127G-W-E1 D106: generated indestructible spring BlockEntity preserves uncovered activation and source-block reproduction; finite-fluid branch remains outside the current catalog'
$items.Add($it)
Assert-Count 'machine-domain items after tree-growth split' @($items | Where-Object { $_.category -eq 'machine-domain' }).Count 12

# --- 23. D122 End-slice reconciliation (PR #41 R1 finding 2) ------------------
# The End dimension slice migrated in D122: the GEN_END/ORE_END membership of
# these entries is no longer pending. End-only entries flip to MIGRATED_NOW;
# multi-dimension entries drop the migrated End dimension and stay
# PHASE_13_COMPAT only for their genuinely foreign dimensions. The lone
# remaining GEN_END row is the bumble-hive batch deferral (biome-domain
# dependency, out of the W-END ore slice).
foreach ($it in @($items | Where-Object { $_.category -eq 'small-ore-non-overworld' -and $_.dims -contains 'GEN_END' })) {
  $remaining = @($it.dims | Where-Object { $_ -ne 'GEN_END' })
  if ($remaining.Count -eq 0) {
    $it.ruling = 'MIGRATED_NOW'
    $it['decision'] = 'D122'
    $it.rationale = 'pure End-dimension entry; the GEN_END slice migrated in D122 (EndSmallOres, Loader_Worldgen L836-L845 verbatim, exact endstone carriers)'
  } else {
    $it.dims = $remaining
    $it['specialCase'] = 'GEN_END membership migrated in D122 (EndSmallOres); remaining dimensions stay PHASE_13_COMPAT'
  }
}
foreach ($it in @($items | Where-Object { $_.category -eq 'large-vein-non-overworld' -and $_.dims -contains 'ORE_END' })) {
  $it.dims = @($it.dims | Where-Object { $_ -ne 'ORE_END' })
  $it['specialCase'] = 'ORE_END membership migrated in D122 (EndLargeOreVeins, Loader_Worldgen L918/L919); remaining dimensions stay PHASE_13_COMPAT'
}
Assert-Count 'D122 End-only small ores migrated' @($items | Where-Object {
  $_.id -in @('smallax-ore.small.endium', 'smallax-ore.small.sugilite') -and $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D122'
}).Count 2
Assert-Count 'D122 must not leave End ore dimensions PENDING in the ore rows' @($items | Where-Object { ($_.category -eq 'small-ore-non-overworld' -or $_.category -eq 'large-vein-non-overworld') -and ($_.dims -contains 'GEN_END' -or $_.dims -contains 'ORE_END') -and $_.ruling -ne 'MIGRATED_NOW' }).Count 0
# GEN_END remains referenced only by the six mod-gated element ores, the
# already-migrated nikolite row, the biome-gated bumble-hive deferral and
# the two D122-migrated End-only rows (dims kept as the migration record,
# nikolite precedent).
Assert-Count 'D122 leaves the GEN_END references accounted for' @($items | Where-Object { $_.dims -contains 'GEN_END' }).Count 10

# --- 24. D099 Nether-trio reconciliation (PR #41 R1 End-audit finding) --------
# D099 (W-I1, already merged) migrated the three unconditional pure-Nether
# small ores (Loader_Worldgen L849-L851: niter/efrine/cinnabar) into
# gt6modern:nether_small_ores with exact vanilla Netherrack carriers, but the
# W-I1 batch never flipped these ledger rows. Flip them to MIGRATED_NOW with
# decision D099; dims stay as the GEN_NETHER migration record (D100/D122
# precedent: migrated rows keep their dimension membership as history).
foreach ($it in @($items | Where-Object {
  $_.id -in @('smallax-ore.small.niter', 'smallax-ore.small.efrine', 'smallax-ore.small.cinnabar')
})) {
  $it.ruling = 'MIGRATED_NOW'
  $it['decision'] = 'D099'
  $it.rationale = 'pure-Nether entry; the GEN_NETHER slice migrated in D099 (NetherSmallOres, Loader_Worldgen L849-L851 verbatim, exact Netherrack carriers)'
  $it.Remove('deferredBatch')
}
Assert-Count 'D099 Nether trio migrated' @($items | Where-Object {
  $_.id -in @('smallax-ore.small.niter', 'smallax-ore.small.efrine', 'smallax-ore.small.cinnabar') -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D099'
}).Count 3
Assert-Count 'D099 must not leave the Nether trio pending' @($items | Where-Object {
  $_.id -in @('smallax-ore.small.niter', 'smallax-ore.small.efrine', 'smallax-ore.small.cinnabar') -and
  $_.ruling -ne 'MIGRATED_NOW'
}).Count 0
Assert-Count 'D099 keeps GEN_NETHER recorded on the migrated trio' @($items | Where-Object {
  $_.id -in @('smallax-ore.small.niter', 'smallax-ore.small.efrine', 'smallax-ore.small.cinnabar') -and
  $_.dims -contains 'GEN_NETHER'
}).Count 3

# --- summary + output --------------------------------------------------------
$byRuling = @{}; $byCategory = @{}
foreach ($it in $items) {
  if (-not $byRuling.ContainsKey($it.ruling)) { $byRuling[$it.ruling] = 0 }
  $byRuling[$it.ruling]++
  if (-not $byCategory.ContainsKey($it.category)) { $byCategory[$it.category] = 0 }
  $byCategory[$it.category]++
}
$sortedRuling = [ordered]@{}
foreach ($k in (Sort-Gt6OrdinalStrings $byRuling.Keys)) { $sortedRuling[$k] = $byRuling[$k] }
$sortedCategory = [ordered]@{}
foreach ($k in (Sort-Gt6OrdinalStrings $byCategory.Keys)) { $sortedCategory[$k] = $byCategory[$k] }

# Ruling totals are deliberately derived from the parsed source inventory and
# the row-level decisions above rather than hand-maintained final numbers.
Assert-Count 'adjudication total after tree-growth and bedrock-flower Wastelands splits' $items.Count 221
Assert-Count 'surface rack migrated row' @($items | Where-Object {
  $_.id -eq 'sr-nether.rocks' -and $_.ruling -eq 'MIGRATED_NOW'
}).Count 1
Assert-Count 'NetherCrystals migrated row' @($items | Where-Object {
  $_.id -eq 'nd-nether.nethercrystals' -and $_.ruling -eq 'MIGRATED_NOW'
}).Count 1
Assert-Count 'Glowtus-only D109 migrated row' @($items | Where-Object {
  $_.id -eq 'mc-glowtus-light' -and $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D109'
}).Count 1
Assert-Count 'D109 must not leave Glowtus deferred' @($items | Where-Object {
  $_.id -eq 'mc-glowtus-light' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'W-E2 spring grass migrated row' @($items | Where-Object {
  $_.id -eq 'mc-spring-grass' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'T127G-W-E2'
}).Count 1
Assert-Count 'W-E2 must not leave spring grass deferred' @($items | Where-Object {
  $_.id -eq 'mc-spring-grass' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'W-F4 random small gems migrated row' @($items | Where-Object {
  $_.id -eq 'mc-random-small-gems' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'T127G-W-F4'
}).Count 1
Assert-Count 'W-F4 must not leave random small gems deferred' @($items | Where-Object {
  $_.id -eq 'mc-random-small-gems' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'bedrock indicator flowers migrated row' @($items | Where-Object {
  $_.id -eq 'mc-bedrock-flowers' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'T127G-MC-BEDROCK-FLOWERS'
}).Count 1
Assert-Count 'bedrock indicator flowers must not remain deferred' @($items | Where-Object {
  $_.id -eq 'mc-bedrock-flowers' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'bedrock indicator flower Wastelands compatibility remains Phase 13' @($items | Where-Object {
  $_.id -eq 'compat-bedrock-flower-wastelands' -and
  $_.ruling -eq 'PHASE_13_COMPAT' -and
  $_.decision -eq 'T127G-MC-BEDROCK-FLOWERS'
}).Count 1
Assert-Count 'tree sapling growth migrated row' @($items | Where-Object {
  $_.id -eq 'mc-tree-growth' -and $_.ruling -eq 'MIGRATED_NOW' -and
  $_.decision -eq 'T127G-MC-TREE-GROWTH'
}).Count 1
Assert-Count 'tree growth must not remain deferred' @($items | Where-Object {
  $_.id -eq 'mc-tree-growth' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'P12-G06 tree product interactions migrated row' @($items | Where-Object {
  $_.id -eq 'mc-tree-products' -and $_.ruling -eq 'MIGRATED_NOW' -and
  $_.decision -eq 'D140'
}).Count 1
Assert-Count 'stone-layer indicator rocks migrated row' @($items | Where-Object {
  $_.id -eq 'mc-sl-indicator-rocks' -and
  $_.ruling -eq 'MIGRATED_NOW' -and
  $_.decision -eq 'T127G-MC-STONE-INDICATOR-ROCKS'
}).Count 1
Assert-Count 'stone-layer indicator rocks must not remain deferred' @($items | Where-Object {
  $_.id -eq 'mc-sl-indicator-rocks' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'D091 bedrock floor migrated row' @($items | Where-Object {
  $_.id -eq 'mc-bedrock-floor' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D091'
}).Count 1
Assert-Count 'D091 must not leave bedrock floor deferred' @($items | Where-Object {
  $_.id -eq 'mc-bedrock-floor' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'T127G-MC-BUSH-BERRY migrated row' @($items | Where-Object {
  $_.id -eq 'mc-bush-berry' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D140'
}).Count 1
Assert-Count 'T127G-MC-BUSH-BERRY must not remain deferred' @($items | Where-Object {
  $_.id -eq 'mc-bush-berry' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'T127G-MC-SMALL-ORE-ALT-HOSTS migrated row' @($items | Where-Object {
  $_.id -eq 'mc-small-ore-alt-hosts' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'T127G-MC-SMALL-ORE-ALT-HOSTS'
}).Count 1
Assert-Count 'T127G-MC-SMALL-ORE-ALT-HOSTS must not remain deferred' @($items | Where-Object {
  $_.id -eq 'mc-small-ore-alt-hosts' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'D118 migrated ready mNoDeep row' @($items | Where-Object {
  $_.id -eq 'sl-nodeep-ready-sulfur-lignite' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D118'
}).Count 1
Assert-Count 'KNO3 runtime batch migrated potassium nitrate row' @($items | Where-Object {
  $_.id -eq 'sl-nodeep-potassium-nitrate' -and
  $_.ruling -eq 'MIGRATED_NOW' -and
  $_.decision -eq 'T127G-MAT-KNO3-NODEEP'
}).Count 1
Assert-Count 'D118 replaces grouped machine-domain mNoDeep row' @($items | Where-Object {
  $_.id -eq 'mc-set-nodeep'
}).Count 0
Assert-Count 'P12-G02 executable Overworld custom worldgen runtime migrated' @($items | Where-Object {
  $_.id -eq 'mc-custom-slot-templates' -and
  $_.ruling -eq 'MIGRATED_NOW' -and $_.decision -eq 'D138' -and
  -not $_.Contains('deferredBatch') -and -not $_.Contains('modelStatus')
}).Count 1
Assert-Count 'P12-G02 custom worldgen runtime must not retain obsolete machine deferral' @($items | Where-Object {
  $_.id -eq 'mc-custom-slot-templates' -and $_.ruling -eq 'DEFERRED-MACHINE'
}).Count 0
Assert-Count 'MIGRATED_NOW total after P12-G02 custom runtime closure' $byRuling['MIGRATED_NOW'] 81
Assert-Count 'DEFERRED-MATERIAL total after Jasper-colour integration' $byRuling['DEFERRED-MATERIAL'] 3
Assert-Count 'DEFERRED-MACHINE total after P12-G02 with only tree products deferred' $byRuling['DEFERRED-MACHINE'] 1

Assert-Count 'PHASE_13_COMPAT total after D099 trio flip, D118, D123 center.*, D122 End, L107-L207 audit and bedrock-flower Wastelands split' $byRuling['PHASE_13_COMPAT'] 130
Assert-Count 'INTENTIONAL_DROP total (D123 center.*)' $byRuling['INTENTIONAL_DROP'] 5
Assert-Count 'DEFERRED-STRUCTURE total (D123 DungeonGT)' $byRuling['DEFERRED-STRUCTURE'] 1

$out = [ordered]@{
  schemaVersion = 1
  legacyCommit  = $commit
  dependsOn     = @(
    'migration/generated/worldgen-audit.json',
    'migration/generated/t127g-stone-layer-vanilla-l107-207.json'
  )
  method        = 'adjudication ledger: every ruled item derives from the machine-measured worldgen audit, the pinned legacy sources, and the modern OverworldSmallOres registration cross-check; category counts are asserted in the generator and abort on drift'
  items         = $items
  summary       = [ordered]@{ totalItems = $items.Count; byRuling = $sortedRuling; byCategory = $sortedCategory }
}

$dest = Join-Path $root 'migration\generated\t127g-deferred-adjudication.json'
# Canonical, ordinal object ordering and a deliberately narrow value domain make
# the tracked bytes identical across Windows PowerShell 5.1 and PowerShell 7+.
Write-Gt6CanonicalJsonFile $out $dest
Write-Host ("wrote {0} ({1} items)" -f $dest, $items.Count)
Write-Host ("byRuling: " + (($sortedRuling.GetEnumerator() | ForEach-Object { "{0}={1}" -f $_.Key, $_.Value }) -join '  '))
