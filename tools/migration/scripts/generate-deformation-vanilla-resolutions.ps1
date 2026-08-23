# Generate migration/resolutions/009-t127f-deformation-vanilla-recipes.json.
#
# T127F batch E arbitration-table generator. Deterministic: reads
# migration/generated/recipe-catalog.json + legacy-inventory.json +
# material-catalog.json + fluid-catalog.json and the pinned legacy FL.java, and
# classifies every Loader_Recipes_Other.java / Loader_Recipes_Extruder.java /
# Loader_Recipes_Furnace.java / Loader_Recipes_Vanilla.java T120 call site.
#
# Classification priority (recorded in D083):
#   1. migrated slices        - none this batch: the deformation matrix itself
#                               (ingot->plate/stick/... via Bender/Lathe/Wiremill/
#                               RollingMill/Anvil) is registered by dynamic
#                               RecipeMapHandlerPrefix handlers in
#                               Loader_Recipes_Handlers.java (R1), and the static
#                               rows of this domain are all blocked (forms,
#                               standalone IL/ST item I/O, stone-family materials,
#                               furnace component identity).
#   2. no-catalog-extraction  - inventory addrecipex multi-item rows the batch B
#                               extractor did not emit into recipe-catalog.json
#   3. dynamic-handler        - catalog unresolved (dynamic-argument/loop-context/
#                               non-rm-receiver); runtime expansion, R1
#   4. form-pending           - static row uses a legacy prefix form outside the
#                               core form catalog (plate/stick/bolt/foil/gearGt/
#                               wireFine/toolHead*/... ; dustSmall/dustTiny map to
#                               the reviewed small_dust/tiny_dust forms)
#   5. material-pending       - MT symbol outside the reviewed core material set
#   6. item-symbol-pending    - vanilla/cross-mod concrete item via ST.make(Blocks/Items)
#                               or IL.* symbols
#   7. circuit-selector-pending - ST.tag(N) programmable circuit item input
#   8. item-input-pending     - consumed OM.dust/OM.ingot/OP.*.mat item inputs
#   9. fluid-not-in-catalog-pending - a referenced fluid has no T127C catalog entry
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-deformation-vanilla-resolutions.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$cat = Get-Content "$root\migration\generated\recipe-catalog.json" -Raw | ConvertFrom-Json
$inv = Get-Content "$root\migration\generated\legacy-inventory.json" -Raw | ConvertFrom-Json
$matcat = Get-Content "$root\migration\generated\material-catalog.json" -Raw | ConvertFrom-Json
$flucat = Get-Content "$root\migration\generated\fluid-catalog.json" -Raw | ConvertFrom-Json
$batch5 = Get-Content "$root\migration\reviewed\batch-005-coke-oven.json" -Raw | ConvertFrom-Json

# T120 recipe keys for the deformation + vanilla interaction files
$domainKeys = @($inv.categories.recipes | Where-Object {
    $_.entryKey -match 'loader_recipes_other\.java|loader_recipes_extruder\.java|loader_recipes_furnace\.java|loader_recipes_vanilla\.java' })
"domain inventory keys: $($domainKeys.Count)"

# catalog entries keyed by (shortfile-lower, line)
$catalog = @{}
foreach ($c in $cat.recipeCalls) {
    if ($c.source.path -match 'Loader_Recipes_Other\.java|Loader_Recipes_Extruder\.java|Loader_Recipes_Furnace\.java|Loader_Recipes_Vanilla\.java') {
        $short = ($c.source.path -replace '.*[/\\]', '')
        $key = "$($short.ToLower())|$($c.source.line)"
        if ($catalog.ContainsKey($key)) { throw "dup catalog key $key" }
        $catalog[$key] = $c
    }
}
"catalog entries: $($catalog.Count)"

# reviewed core materials (legacy MT leaf -> modern id); the 25 starter/bulk
# materials plus the D081 chemistry extension and the T127G coal-family extension.
$modern = @{
  'Cu'='copper'; 'Fe'='iron'; 'Au'='gold'; 'Sn'='tin'; 'Bronze'='bronze';
  'Al'='aluminium'; 'Sb'='antimony'; 'Bi'='bismuth'; 'Cr'='chromium'; 'Co'='cobalt';
  'Ir'='iridium'; 'Pb'='lead'; 'Li'='lithium'; 'Mg'='magnesium'; 'Mn'='manganese';
  'Mo'='molybdenum'; 'Nd'='neodymium'; 'Ni'='nickel'; 'Os'='osmium'; 'Pd'='palladium';
  'Pt'='platinum'; 'Ag'='silver'; 'Ti'='titanium'; 'W'='tungsten'; 'Zn'='zinc';
  'OREMATS.Bauxite'='bauxite'; 'KOH'='potassium_hydroxide'; 'KAlO2'='potassium_aluminate';
  'OREMATS.Ilmenite'='ilmenite'; 'TiO2'='rutile'; 'NaOH'='sodium_hydroxide';
  'NaAlO2'='sodium_aluminate';
  'Coal'='coal'; 'CoalCoke'='coal_coke'; 'Lignite'='lignite'; 'LigniteCoke'='lignite_coke';
  'Oilshale'='oil_shale'; 'Asphalt'='asphalt'
}

$matSymbolToId = [System.Collections.Generic.Dictionary[string,string]]::new()
foreach ($i in $matcat.identities) {
    $sym = $i.legacySymbol
    if (-not $matSymbolToId.ContainsKey($sym)) { $matSymbolToId[$sym] = ($i.modernId -replace '^gt6modern:','') }
}

$fluidNames = [System.Collections.Generic.Dictionary[string,string]]::new()
$fluidByMaterial = [System.Collections.Generic.Dictionary[string,System.Collections.Generic.List[string]]]::new()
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

# T127G batch-005 reviewed CokeOven keys -> migrated decision
$migratedCokeOven = @{}
foreach ($r in $batch5.generalizedRecipes) { $migratedCokeOven[$r.sourceEntryKey] = $r.modernId }
"migrated coke-oven keys: $($migratedCokeOven.Count)"

# legacy prefix forms: the reviewed core set (dustSmall/dustTiny are the legacy
# spellings of small_dust/tiny_dust; crushedPurified/crushedCentrifuged(+Tiny)
# joined with the D081 extension) and the deformation-domain pending set
# derived from the pinned Loader_Recipes_{Other,Extruder,Furnace,Vanilla}.java
# sources (every prefix referenced through X.mat(/X.dat(/OP.X. that is neither
# core nor a loop variable).
$coreForms = @('dust','ingot','nugget','ore','crushed','dustSmall','dustTiny','crushedTiny','crushedPurified','crushedPurifiedTiny','crushedCentrifuged','crushedCentrifugedTiny')
$pendingFormTokens = @(
  'arrowGtPlastic','arrowGtWood','billet','blockDust','blockGem','blockIngot','blockPlate','blockPlateGem',
  'blockRaw','blockSolid','bolt','bouleGt','bulletGtLarge','bulletGtMedium','bulletGtSmall','casingSmall',
  'chemtube','chunk','chunkGt','cleanGravel','cluster','crystalline','dirtyGravel','dustDiv72','dustImpure',
  'dustPure','dustRefined','foil','gearGt','gearGtSmall','gem','gemChipped','gemExquisite','gemFlawed',
  'gemFlawless','gemLegendary','lens','minecartWheels','oreRaw','pebbles','pipeHuge','pipeLarge','pipeMedium',
  'pipeSmall','pipeTiny','plantGtFiber','plate','plateCurved','plateDense','plateDouble','plateGem',
  'plateQuadruple','plateQuintuple','plateTiny','plateTriple','rawOreChunk','reduced','ring','rockGt','rotor',
  'rubble','scrapGt','stick','stickLong','toolHeadArrow','toolHeadAxe','toolHeadHammer','toolHeadHoe',
  'toolHeadPickaxe','toolHeadRawAxe','toolHeadRawHoe','toolHeadRawPickaxe','toolHeadRawShovel','toolHeadRawSword',
  'toolHeadShovel','toolHeadSword','wireFine','wireGt01'
)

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

    if ($migratedCokeOven.ContainsKey($k.entryKey)) {
        Add-Entry $k.entryKey 'migration/reviewed/batch-005-coke-oven.json' 'T127G/migrated-coke-oven-slice' `
            "CokeOven call at $legacyRef reviewed and locked into batch-005 as $($migratedCokeOven[$k.entryKey]) under the D087 arbitration (verbatim item input form/count, Creosote/Oil mB evaluated from MT.X.liquid(U-fraction) with the default liquid unit U = 1000 mB, duration 3600, EUt 0 = heat-driven process per D081 zero-rate semantics; Oil resolved by its legacy fluid name because gt6modern:oil is EXPLICIT_CREATE without material binding); regenerated through the ProcessingRecipe.generalized pipeline and neoforge datagen." `
            @('CokeOvenGeneralizedRecipeBatchTest','ReviewedContentGeneratorTest')
        continue
    }

    $catalogKey = "$($fileToken.ToLower())|$($lineNo.ToString())"
    if (-not $catalog.ContainsKey($catalogKey)) {
        if ($method -eq 'addrecipex') {
            Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/no-catalog-extraction' `
                "Multi-item addRecipeX call at $legacyRef (ST.array inputs) has no entry in the batch B static recipe catalog; the extractor does not emit array-input rows. Revisit together with the static multi-input / rule-DSL batch (R1)." `
                @('LegacyRecipeCatalogGeneratorTest','DeformationVanillaResolutionLedgerTest')
        } elseif ($method -eq 'addfakerecipe') {
            Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/fake-recipe-not-migrated' `
                "NEI-only fake recipe at $legacyRef; fake/NEI display recipes are excluded from the core model per the T127F plan (R2) and remain a display-layer gap." `
                @('LegacyRecipeCatalogGeneratorTest')
        } else { throw "no catalog match for $($k.entryKey)" }
        continue
    }

    $c = $catalog[$catalogKey]
    $text = ($c.args | ForEach-Object { $_.text }) -join ' | '
    $compact = $text -replace '\s', ''

    # Task-6 review Important-2 (batch C Pyrotheum precedent): the CokeOven
    # coal/lignite/oilshale family (Loader_Recipes_Other.java L775-L815) is
    # fully constant, but the batch B extractor flags every bare-prefix
    # `nugget.mat(MT.Coal, 9)` literal as a dynamic argument. Rescue rows
    # whose every dynamic argument is a known-prefix .mat(MT.X, n) literal
    # and whose receiver is RM.CokeOven into the static blocker pipeline.
    $constantPrefixPattern = '^\s*([a-z][A-Za-z0-9_]*)\s*\.mat\s*\(\s*MT\.[A-Za-z_][A-Za-z0-9_.]*\s*,\s*[0-9]+\s*\)\s*$'
    $allKnownPrefixes = $coreForms + $pendingFormTokens
    $rescuedStatic = $false
    if ($c.status -eq 'unresolved' -and $c.unresolvedReason -eq 'dynamic-argument' -and $c.receiver -eq 'RM.CokeOven') {
        $trulyDynamic = @($c.args | Where-Object { $_.dynamic -eq $true } | Where-Object {
            $m = [regex]::Match($_.text, $constantPrefixPattern)
            -not ($m.Success -and $allKnownPrefixes -contains $m.Groups[1].Value)
        })
        if ($trulyDynamic.Count -eq 0) { $rescuedStatic = $true }
    }
    if ($c.status -ne 'resolved' -and -not $rescuedStatic) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/dynamic-handler' `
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

    # missing fluids: MT.X.state bindings and FL constants / FL.make literals.
    # T127G/D087 legacy-name fallback: gt6modern:oil is EXPLICIT_CREATE with no
    # material binding, so MT.Oil.liquid cannot resolve through fluidByMaterial;
    # it resolves through the T127C legacy fluid name "oil" instead (exact
    # case-sensitive legacy-name match with the wanted phase).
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
        if (-not $has -and $fluidNames.ContainsKey($sym.ToLower())) {
            $wantPhase = switch ($state) { 'liquid' {'LIQUID'} 'gas' {'GAS'} 'plasma' {'PLASMA'} default {$null} }
            $fdef = $flucat.fluids | Where-Object { "$($_.id)" -eq $fluidNames[$sym.ToLower()] }
            if ($fdef -and (-not $wantPhase -or $fdef.phase -eq $wantPhase)) { $has = $true }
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
    # that occur only as fluid-state expressions whose state binding resolves in
    # the T127C catalog (same rule as the batch D ledger).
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
    if ($rescuedStatic) {
        $blockers += '. [Rescued static row: fully constant CokeOven call site mis-flagged dynamic-argument by the batch B extractor - task-6 review Important-2, batch C Pyrotheum precedent; Creosote/Oil fluid bindings resolve in T127C, so this family is the cleanest first migration candidate once the coal-family materials join the catalog]'
    }

    if ($blockForms.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/form-pending' `
            "Concrete static call at $legacyRef blocked primarily by legacy prefix form(s) outside the core form catalog (the deformation output forms plate/stick/bolt/foil/gearGt/... are unregistered; see D083). Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest','DeformationVanillaResolutionLedgerTest')
    } elseif ($blockMats.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/material-pending' `
            "Concrete static call at $legacyRef references material symbol(s) outside the current reviewed material catalog. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest','DeformationVanillaResolutionLedgerTest')
    } elseif ($blockItemSymbol) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/item-symbol-pending' `
            "Concrete static call at $legacyRef binds a vanilla or cross-mod concrete item (ST.make(Blocks/Items) or IL.*, e.g. the Extruder IL.Shape_* templates and IL.Module_* generators) with no modern item identity yet. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest','DeformationVanillaResolutionLedgerTest')
    } elseif ($blockCircuit) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/circuit-selector-pending' `
            "Concrete static call at $legacyRef needs the ST.tag programmable-circuit selector item in a dedicated machine slot. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($blockItems) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/item-input-pending' `
            "Concrete static call at $legacyRef consumes item inputs (dust/ingot of in-catalog materials) which need the material/form item registration batches. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } elseif ($missingFluids.Count) {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/fluid-not-in-catalog-pending' `
            "Concrete static fluid call at $legacyRef is otherwise expressible but references fluid(s) absent from the T127C catalog. Blockers: $blockers." `
            @('LegacyRecipeCatalogGeneratorTest')
    } else {
        Add-Entry $k.entryKey 'migration/generated/recipe-catalog.json' 'T127F-E/migratable-not-yet-selected' `
            "Concrete static call at $legacyRef appears expressible with current catalogs but was not selected for batch E; queued for a follow-up reviewed batch. Blockers: none detected." `
            @('LegacyRecipeCatalogGeneratorTest','DeformationVanillaResolutionLedgerTest')
    }
}

$sorted = $entries | Sort-Object { $_.sourceEntryKey }
$summary = [ordered]@{}
foreach ($c2 in ($counts.Keys | Sort-Object)) { $summary[$c2] = $counts[$c2] }

$out = [ordered]@{
    schemaVersion = 1
    batchId = '009-t127f-deformation-vanilla-recipes'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    reviewStatus = 'APPROVED_FOR_COVERAGE'
    taskId = 'T127F-batch-E'
    domain = 'Deformation + vanilla interaction domain: Loader_Recipes_Other.java + Loader_Recipes_Extruder.java + Loader_Recipes_Furnace.java + Loader_Recipes_Vanilla.java (catalog ids -> legacy file:line)'
    reviewedBatch = 'migration/reviewed/batch-005-coke-oven.json'
    catalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-deformation-vanilla-resolutions.ps1'
    correctionNote = 'Batch E outcome (D083/D084): zero recipes migrate. The metal deformation matrix itself (ingot->plate/stick/bolt/foil/gearGt via Bender/Lathe/Wiremill/RollingMill/Anvil) is registered by dynamic RecipeMapHandlerPrefix handlers in Loader_Recipes_Handlers.java and belongs to the rule-DSL batch (R1); the static rows of this domain are all blocked by unregistered output forms, standalone IL.*/ST.make item I/O (incl. the Extruder IL.Shape_*/IL.Module_* templates), stone-family materials, or the ST.tag circuit selector. The vanilla furnace mirror (RecipeMapFurnace mirroring the vanilla smelting tables + Listener_Furnace_Smelting re-adds) stays deferred because vanilla smelting ingredients cannot filter the component-backed single-item gt6modern:form_* ids by MATERIAL_ID (input-side blocker; D083 correction — the result side does support components since 1.20.5). The CR.* vanilla crafting-table rewrites are inventoried machine-readably in migration/generated/vanilla-recipe-changes.json instead of a runtime rewrite (D084). Task-6 review Important-2: the fully constant CokeOven coal/lignite/oilshale family (Loader_Recipes_Other.java L775-L815, 39 rows) was initially misclassified as dynamic-handler because the batch B extractor flags bare-prefix .mat(MT.X, n) literals as dynamic arguments; following the batch C Pyrotheum precedent these rows are rescued into the static blocker pipeline (coal-family material/form blockers; Creosote and Oil fluids resolve in the T127C catalog), making this family the cleanest first migration candidate once the coal-family materials join the catalog. An estimated ~165 further fully-constant rows (Nanofab/Massfab/Mixer-alloy/etc.) match the same rescue pattern and stay for a follow-up batch. T127G (D087) rerun: the coal-family materials (Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt) joined the reviewed core set and the new crushed_tiny form (legacy crushedTiny, OP.java L136) joined the core form catalog, so the 15 core-form CokeOven rows migrated into batch-005 (T127G/migrated-coke-oven-slice; the remaining 24 gem/chunkGt/billet/oreRaw/block* rows stay form-pending); MT.Oil.liquid bindings now resolve through the legacy fluid name "oil" because gt6modern:oil is EXPLICIT_CREATE without material binding (D087 legacy-name resolution).'
    decisionSummary = $summary
    entries = $sorted
}
$json = $out | ConvertTo-Json -Depth 6
$json = $json.Replace('\u003e', '>').Replace('\u003c', '<').Replace('\u0026', '&').Replace('\u0027', "'")
[System.IO.File]::WriteAllText("$root\migration\resolutions\009-t127f-deformation-vanilla-recipes.json", $json + "`n")
"total entries: $($sorted.Count)"
$summary | Format-Table | Out-String
