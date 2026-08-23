# Generate migration/resolutions/008-t127f-chem-fluids-recipes.json.
#
# T127F batch D arbitration-table generator. Deterministic: reads
# migration/generated/recipe-catalog.json + legacy-inventory.json +
# material-catalog.json + fluid-catalog.json and the pinned legacy FL.java, and
# classifies every Loader_Recipes_Chem.java / Loader_Recipes_Alloys.java /
# Loader_Recipes_Decomp.java T120 call site.
#
# Classification priority (recorded in D080):
#   1. migrated-fluid-slice     - the 18 reviewed fluid-only recipes of batch-003
#   2. dynamic-handler          - catalog unresolved (dynamic-argument/loop-context/
#                                 non-rm-receiver); runtime expansion, R1
#   3. form-pending             - static row uses a legacy prefix form outside the
#                                 core form catalog (blockDust/gem/dustDiv72/
#                                 crushedCentrifugedTiny; dustSmall/dustTiny map to
#                                 the reviewed small_dust/tiny_dust forms)
#   4. material-pending         - MT symbol outside the reviewed core material set
#   5. item-symbol-pending      - vanilla/cross-mod concrete item via ST.make(Blocks/Items)
#                                 or IL.* symbols
#   6. circuit-selector-pending - ST.tag(N) programmable circuit item input
#   7. item-input-pending       - consumed OM.dust/OM.ingot/OP.*.mat item inputs
#   8. fluid-not-in-catalog-pending - a referenced fluid has no T127C catalog entry
#                                 (vanilla water family, IC2/RC/GT++ cross-mod fluids)
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-chem-fluids-resolutions.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$cat = Get-Content "$root\migration\generated\recipe-catalog.json" -Raw | ConvertFrom-Json
$inv = Get-Content "$root\migration\generated\legacy-inventory.json" -Raw | ConvertFrom-Json
$matcat = Get-Content "$root\migration\generated\material-catalog.json" -Raw | ConvertFrom-Json
$flucat = Get-Content "$root\migration\generated\fluid-catalog.json" -Raw | ConvertFrom-Json
$batch = Get-Content "$root\migration\reviewed\batch-003-chem-fluids.json" -Raw | ConvertFrom-Json
$batch4 = Get-Content "$root\migration\reviewed\batch-004-autoclave-bauxite.json" -Raw | ConvertFrom-Json

# T120 recipe keys for the three chemistry-domain files
$domainKeys = @($inv.categories.recipes | Where-Object {
    $_.entryKey -match 'loader_recipes_chem\.java|loader_recipes_alloys\.java|loader_recipes_decomp\.java' })
"domain inventory keys: $($domainKeys.Count)"

# catalog entries keyed by (shortfile-lower, line, method)
$catalog = @{}
foreach ($c in $cat.recipeCalls) {
    if ($c.source.path -match 'Loader_Recipes_Chem\.java|Loader_Recipes_Alloys\.java|Loader_Recipes_Decomp\.java') {
        $short = ($c.source.path -replace '.*[/\\]', '')
        $key = "$($short.ToLower())|$($c.source.line)|$($c.method)"
        if ($catalog.ContainsKey($key)) { throw "dup catalog key $key" }
        $catalog[$key] = $c
    }
}
"catalog entries: $($catalog.Count)"

# reviewed core materials (legacy MT leaf -> modern id); T127F batch D2 (D081) appends the
# ChemistryMaterials catalog extension that unlocks the Autoclave bauxite family.
$modern = @{
  'Cu'='copper'; 'Fe'='iron'; 'Au'='gold'; 'Sn'='tin'; 'Bronze'='bronze';
  'Al'='aluminium'; 'Sb'='antimony'; 'Bi'='bismuth'; 'Cr'='chromium'; 'Co'='cobalt';
  'Ir'='iridium'; 'Pb'='lead'; 'Li'='lithium'; 'Mg'='magnesium'; 'Mn'='manganese';
  'Mo'='molybdenum'; 'Nd'='neodymium'; 'Ni'='nickel'; 'Os'='osmium'; 'Pd'='palladium';
  'Pt'='platinum'; 'Ag'='silver'; 'Ti'='titanium'; 'W'='tungsten'; 'Zn'='zinc';
  'OREMATS.Bauxite'='bauxite'; 'KOH'='potassium_hydroxide'; 'KAlO2'='potassium_aluminate';
  'OREMATS.Ilmenite'='ilmenite'; 'TiO2'='rutile'; 'NaOH'='sodium_hydroxide';
  'NaAlO2'='sodium_aluminate';
  # T127G coal-family extension (D087): forced rerun per the arbitration-map rule.
  'Coal'='coal'; 'CoalCoke'='coal_coke'; 'Lignite'='lignite'; 'LigniteCoke'='lignite_coke';
  'Oilshale'='oil_shale'; 'Asphalt'='asphalt'
}

# T127A material symbol -> modern id (for fluid material binding checks).
# IMPORTANT: legacy symbols are case-sensitive (MT.NO = nitrogen monoxide,
# MT.No = nobelium); PowerShell hashtables and -eq are case-INSENSITIVE by
# default, so this must be an ordinal dictionary and comparisons must use -ceq
# (task-4 review fix: the case-insensitive lookup misresolved MT.NO.gas to
# nobelium and produced a phantom "no T127C binding" blocker).
$matSymbolToId = [System.Collections.Generic.Dictionary[string,string]]::new()
foreach ($i in $matcat.identities) {
    $sym = $i.legacySymbol
    if (-not $matSymbolToId.ContainsKey($sym)) { $matSymbolToId[$sym] = ($i.modernId -replace '^gt6modern:','') }
}

# T127C fluid catalog lookup sets (ordinal case-sensitive dictionaries: legacy
# fluid names and FL constants are case-sensitive identifiers)
$fluidNames = [System.Collections.Generic.Dictionary[string,string]]::new()   # legacy name -> fluid id
$fluidByMaterial = [System.Collections.Generic.Dictionary[string,System.Collections.Generic.List[string]]]::new()  # modern material id -> fluid ids
foreach ($f in $flucat.fluids) {
    foreach ($n in $f.legacyNames) { if (-not $fluidNames.ContainsKey($n)) { $fluidNames[$n] = "$($f.id)" } }
    if ($f.materialId) {
        $mid = $f.materialId -replace '^gt6modern:',''
        if (-not $fluidByMaterial.ContainsKey($mid)) {
            $fluidByMaterial[$mid] = [System.Collections.Generic.List[string]]::new()
        }
        $fluidByMaterial[$mid].Add("$($f.id)")
    }
}

# FL.java constant -> legacy fluid names (parsed from the pinned source;
# ordinal case-sensitive dictionary)
$flConstants = [System.Collections.Generic.Dictionary[string,System.Collections.Generic.List[string]]]::new()
$flSource = Get-Content "$root\legacy-reference\src\main\java\gregapi\data\FL.java" -Raw
foreach ($m in [regex]::Matches($flSource, '(?m),\s*([A-Za-z_][A-Za-z0-9_]*)\s*\(((?:"[^"]+"\s*,?\s*)+)')) {
    $const = $m.Groups[1].Value
    if (-not $flConstants.ContainsKey($const)) {
        $names = [System.Collections.Generic.List[string]]::new()
        foreach ($q in [regex]::Matches($m.Groups[2].Value, '"([^"]+)"')) { $names.Add($q.Groups[1].Value) }
        $flConstants[$const] = $names
    }
}
"FL constants parsed: $($flConstants.Count)"

# reviewed batch-003 keys -> migrated decision; batch-004 generalized keys likewise
$migrated = @{}
foreach ($r in $batch.fluidRecipes) { $migrated[$r.sourceEntryKey] = $r.modernId }
$migratedGeneralized = @{}
foreach ($r in $batch4.generalizedRecipes) { $migratedGeneralized[$r.sourceEntryKey] = $r.modernId }
"migrated keys: $($migrated.Count); migrated generalized keys: $($migratedGeneralized.Count)"

# legacy prefix forms outside the reviewed core form set. dustSmall/dustTiny map to
# the reviewed small_dust/tiny_dust forms; the D081 batch D2 extension adds the
# crushedPurified/crushedCentrifuged(+Tiny) processed-ore forms; the rest are not representable.
$coreForms = @('dust','ingot','nugget','ore','crushed','dustSmall','dustTiny','crushedPurified','crushedPurifiedTiny','crushedCentrifuged','crushedCentrifugedTiny')
$pendingFormTokens = @('blockDust','gem','dustDiv72','rockGt','chunkGt')

$entries = New-Object System.Collections.Generic.List[object]
$counts = @{}

function Add-Entry([string]$key, [string]$target, [string]$decision, [string]$evidence, [string[]]$tests) {
    if (-not $counts.ContainsKey($decision)) { $counts[$decision] = 0 }
    $counts[$decision]++
    $entries.Add([ordered]@{
        sourceEntryKey = $key
        resolution = 'PARTIALLY_MIGRATED'
        target = $target
        decision = $decision
        evidence = $evidence
        testEvidence = $tests
    })
}

foreach ($k in $domainKeys) {
    if ($k.entryKey -match '-([A-Za-z_0-9]+\.java)-(\d+)-c\d+-([a-z0-9]+)-') {
        $fileToken = $Matches[1]; $lineNo = [int]$Matches[2]; $method = $Matches[3]
    } else { throw "unparsed key $($k.entryKey)" }
    $legacyRef = "${fileToken}:$lineNo"

    if ($migrated.ContainsKey($k.entryKey)) {
        Add-Entry $k.entryKey 'migration/reviewed/batch-003-chem-fluids.json' 'T127F-D/migrated-fluid-slice' `
            "Fluid-only call at $legacyRef reviewed and locked into batch-003 as $($migrated[$k.entryKey]) under the D080 arbitration (FL.make/material-unit amounts, UT.Code.units rounding, EUt bound to ELECTRICITY); regenerated through the fluid-processing-recipe pipeline and neoforge datagen." `
            @('ChemFluidRecipeBatchTest','ReviewedContentGeneratorTest')
        continue
    }

    if ($migratedGeneralized.ContainsKey($k.entryKey)) {
        Add-Entry $k.entryKey 'migration/reviewed/batch-004-autoclave-bauxite.json' 'T127F-D/migrated-generalized-slice' `
            "Chance-bearing item+fluid call at $legacyRef reviewed and locked into batch-004 as $($migratedGeneralized[$k.entryKey]) under the D082 arbitration (verbatim item counts incl. dust/dustSmall/dustTiny mixes, FL.Steam/FL.DistW mB amounts, legacy mChances basis points with EUt 0 = steam-carried process energy per D081); regenerated through the ProcessingRecipe.generalized pipeline and neoforge datagen." `
            @('AutoclaveGeneralizedRecipeBatchTest','ReviewedContentGeneratorTest')
        continue
    }

    $catalogKey = $null
    foreach ($ck in $catalog.Keys) {
        $parts = $ck.Split('|')
        if ($parts[1] -eq $lineNo.ToString() -and $parts[0] -eq $fileToken.ToLower()) { $catalogKey = $ck; break }
    }
    if (-not $catalogKey) {
        if ($method -eq 'addfakerecipe') {
            Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/fake-recipe-not-migrated' `
                "NEI-only fake recipe at $legacyRef; fake/NEI display recipes are excluded from the core model per the T127F plan (R2) and remain a display-layer gap." `
                @('LegacyRecipeCatalogGeneratorTest')
        } else { throw "no catalog match for $($k.entryKey)" }
        continue
    }

    $c = $catalog[$catalogKey]
    $text = ($c.args | ForEach-Object { $_.text }) -join ' | '
    # Whitespace-compacted view for symbol matching: the legacy source separates
    # material symbol and state suffix with spaces ("MT.NO2   .gas"), which would
    # otherwise defeat the state-boundary lookahead below.
    $compact = $text -replace '\s', ''
    if ($c.status -ne 'resolved') {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/dynamic-handler' `
            "Call site $legacyRef is not statically resolvable (catalog unresolvedReason=$($c.unresolvedReason)); GT6 expands this family at runtime, deferred to the rule-DSL batch (R1)." `
            @('LegacyRecipeCatalogGeneratorTest')
        continue
    }

    # ---- static resolved row: collect concrete blockers ----
    $blockForms = @()
    foreach ($f in $pendingFormTokens) {
        if ($compact -match "(^|[^A-Za-z0-9_])$f([^A-Za-z0-9_]|$)" -or $compact -match "OP\.$f") { $blockForms += $f }
    }
    $blockCircuit = $compact -match 'ST\.tag\('
    $blockItemSymbol = $compact -match 'ST\.make\((Blocks|Items)\.' -or $compact -match '(^|[^A-Za-z0-9_.])IL\.'
    $blockItems = $compact -match '(^|[^A-Za-z0-9_.])(OM\.(dust|ingot)|OP\.[a-z][A-Za-z0-9]*\.mat)\('

    # missing fluids: MT.X.state bindings and FL constants / FL.make literals
    $missingFluids = @()
    foreach ($m2 in [regex]::Matches($compact, 'MT\.([A-Za-z_][A-Za-z0-9_]*)\.(liquid|gas|fluid|plasma)\b')) {
        $sym = $m2.Groups[1].Value; $state = $m2.Groups[2].Value
        $mid = $matSymbolToId["MT.$sym"]
        $has = $false
        if ($mid -and $fluidByMaterial.ContainsKey($mid)) {
            $wantPhase = switch ($state) { 'liquid' {'LIQUID'} 'gas' {'GAS'} 'plasma' {'PLASMA'} default {$null} }
            foreach ($fid in $fluidByMaterial[$mid]) {
                if (-not $wantPhase) { $has = $true; break }
                $fdef = $flucat.fluids | Where-Object { "$($_.id)" -eq $fid }
                if ($fdef.phase -eq $wantPhase) { $has = $true; break }
            }
        }
        if (-not $has) { $missingFluids += "$sym.$state" }
    }
    foreach ($m2 in [regex]::Matches($compact, 'FL\.([A-Za-z_][A-Za-z0-9_]*)\.make\b')) {
        $const = $m2.Groups[1].Value
        $has = $false
        if ($flConstants.ContainsKey($const)) {
            foreach ($n in $flConstants[$const]) { if ($fluidNames.ContainsKey($n)) { $has = $true; break } }
        }
        if (-not $has) { $missingFluids += "FL.$const" }
    }
    foreach ($m2 in [regex]::Matches($compact, 'FL\.make\("([^"]+)"')) {
        if (-not $fluidNames.ContainsKey($m2.Groups[1].Value)) { $missingFluids += $m2.Groups[1].Value }
    }
    $missingFluids = @($missingFluids | Select-Object -Unique)

    # Material blockers: MT symbols outside the reviewed core set, EXCEPT symbols
    # that occur only as fluid-state expressions (MT.X.liquid/gas/fluid/plasma)
    # whose state binding resolves in the T127C catalog — those are consumed as
    # fluids, not item materials, so they cannot block a fluid-only row (task-4
    # review Minor-1: L350/L351 listed Glycerol as a material blocker although
    # gt6modern:glycerol is a bound catalog fluid).
    $mats = @([regex]::Matches($compact, 'MT\.([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)*)') |
        ForEach-Object { $_.Groups[1].Value } |
        ForEach-Object { ($_ -split '\.(liquid|gas|fluid|plasma)$')[0] } |
        Where-Object { $_ -notmatch '\.(liquid|gas|fluid|plasma)$' } | Select-Object -Unique)
    $blockMats = @($mats | Where-Object { -not $modern.ContainsKey($_) } | Where-Object {
        $mat = $_
        $itemUsePattern = 'MT\.' + [regex]::Escape($mat) + '\b(?!\.(?:liquid|gas|fluid|plasma))'
        if ($compact -match $itemUsePattern) { return $true }
        foreach ($state in @('liquid','gas','fluid','plasma')) {
            if ($missingFluids -contains "$mat.$state") { return $true }
        }
        return $false
    })

    $blockerParts = @()
    if ($blockForms.Count)   { $blockerParts += "form(s): $($blockForms -join ', ')" }
    if ($blockMats.Count)    { $blockerParts += "material(s) outside the reviewed core set: $($blockMats -join ', ')" }
    if ($blockItemSymbol)    { $blockerParts += 'vanilla/cross-mod concrete item via ST.make(Blocks/Items) or IL.* with no modern item identity' }
    if ($blockCircuit)       { $blockerParts += 'ST.tag programmable-circuit item input has no modern item identity yet' }
    if ($blockItems)         { $blockerParts += 'consumed OM.dust/OM.ingot/OP.*.mat item inputs need the material/form item batches' }
    if ($missingFluids.Count){ $blockerParts += "fluid(s) without a T127C catalog binding: $($missingFluids -join ', ')" }
    $blockers = $blockerParts -join '; '

    if ($blockForms.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/form-pending' `
            "Concrete static call at $legacyRef blocked primarily by legacy prefix form(s) outside the core form catalog. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($blockMats.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/material-pending' `
            "Concrete static call at $legacyRef references material symbol(s) outside the current reviewed material catalog. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($blockItemSymbol) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/item-symbol-pending' `
            "Concrete static call at $legacyRef binds a vanilla or cross-mod concrete item (ST.make(Blocks/Items) or IL.*) with no modern item identity yet. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($blockCircuit) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/circuit-selector-pending' `
            "Concrete static call at $legacyRef needs the ST.tag programmable-circuit selector item in a dedicated machine slot. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($blockItems) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/item-input-pending' `
            "Concrete static call at $legacyRef consumes item inputs (dust/ingot of in-catalog materials) which need the material/form item registration batches. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($missingFluids.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/fluid-not-in-catalog-pending' `
            "Concrete static fluid call at $legacyRef is otherwise expressible but references fluid(s) absent from the T127C catalog (vanilla water family / cross-mod IC2-RC-GT++ fluids). Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } else {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-D/migratable-not-yet-selected' `
            "Concrete static call at $legacyRef appears expressible with current catalogs but was not selected for batch D; queued for a follow-up reviewed batch. Blockers: none detected." `
            @('LegacyRecipeCatalogGeneratorTest')
    }
}

$sorted = $entries | Sort-Object { $_.sourceEntryKey }
$summary = [ordered]@{}
foreach ($c2 in ($counts.Keys | Sort-Object)) { $summary[$c2] = $counts[$c2] }

$out = [ordered]@{
    schemaVersion = 1
    batchId = '008-t127f-chem-fluids-recipes'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    reviewStatus = 'APPROVED_FOR_COVERAGE'
    taskId = 'T127F-batch-D'
    domain = 'Chemistry/fluid domain: Loader_Recipes_Chem.java + Loader_Recipes_Alloys.java + Loader_Recipes_Decomp.java (catalog ids -> legacy file:line)'
    reviewedBatch = 'migration/reviewed/batch-003-chem-fluids.json'
    catalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-chem-fluids-resolutions.ps1'
    decisionSummary = $summary
    entries = $sorted
}
$json = $out | ConvertTo-Json -Depth 6
$json = $json.Replace('\u003e', '>').Replace('\u003c', '<').Replace('\u0026', '&').Replace('\u0027', "'")
[System.IO.File]::WriteAllText("$root\migration\resolutions\008-t127f-chem-fluids-recipes.json", $json + "`n")
"total entries: $($sorted.Count)"
$summary | Format-Table | Out-String
