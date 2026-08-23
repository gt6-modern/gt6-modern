# Generate migration/resolutions/007-t127f-ore-processing-recipes.json.
#
# T127F batch C arbitration-table draft generator (checked in after the task-3
# review; see D079 correction note). Deterministic: reads
# migration/generated/recipe-catalog.json + legacy-inventory.json and classifies
# every Loader_Recipes_Ores.java / Loader_OreProcessing.java T120 call site.
#
# Classification priority (recorded in D079):
#   1. dynamic-handler        - listener/loop variables expand per material at runtime
#   2. form-fluid-item-pending- straight-line static rows blocked simultaneously by a
#                               missing form, a missing fluid binding and an IL./ST.
#                               concrete-item symbol (the L193-221 Pyrotheum family,
#                               whose only "dynamic" tokens are the local aliases
#                               tStack/tPyrotheum defined from concrete expressions)
#   3. form-pending           - static row uses a legacy prefix form outside the core
#                               form catalog
#   4. material-pending       - static row references materials outside the reviewed
#                               material catalog
#   5. item-symbol-pending    - static row binds vanilla/cross-mod items via IL./ST.
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-ore-processing-resolutions.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$cat = Get-Content "$root\migration\generated\recipe-catalog.json" -Raw | ConvertFrom-Json
$inv = Get-Content "$root\migration\generated\legacy-inventory.json" -Raw | ConvertFrom-Json

# T120 recipe keys for the two ore files
$oreKeys = @($inv.categories.recipes | Where-Object {
    $_.entryKey -match 'loader_recipes_ores\.java|loader_oreprocessing\.java' })
"ore inventory keys: $($oreKeys.Count)"

# catalog entries keyed by (shortfile, line, method)
$catalog = @{}
foreach ($c in $cat.recipeCalls) {
    if ($c.source.path -match 'Loader_Recipes_Ores\.java|Loader_OreProcessing\.java') {
        $short = ($c.source.path -replace '.*[/\\]', '')
        $key = "$short|$($c.source.line)|$($c.method)"
        if ($catalog.ContainsKey($key)) { throw "dup catalog key $key" }
        $catalog[$key] = $c
    }
}
"catalog entries: $($catalog.Count)"

# modern material map (legacy MT leaf -> modern id)
$modern = @{
  'Cu'='copper'; 'Fe'='iron'; 'Au'='gold'; 'Sn'='tin'; 'Bronze'='bronze';
  'Al'='aluminium'; 'Sb'='antimony'; 'Bi'='bismuth'; 'Cr'='chromium'; 'Co'='cobalt';
  'Ir'='iridium'; 'Pb'='lead'; 'Li'='lithium'; 'Mg'='magnesium'; 'Mn'='manganese';
  'Mo'='molybdenum'; 'Nd'='neodymium'; 'Ni'='nickel'; 'Os'='osmium'; 'Pd'='palladium';
  'Pt'='platinum'; 'Ag'='silver'; 'Ti'='titanium'; 'W'='tungsten'; 'Zn'='zinc';
  # T127G coal-family extension (D087): forced rerun per the arbitration-map rule.
  'Coal'='coal'; 'CoalCoke'='coal_coke'; 'Lignite'='lignite'; 'LigniteCoke'='lignite_coke';
  'Oilshale'='oil_shale'; 'Asphalt'='asphalt'
}
$modernForms = @('crushed','crushedTiny','crushedPurified','crushedPurifiedTiny','crushedCentrifuged','crushedCentrifugedTiny','dust','dustTiny','dustSmall','ore','oreRaw','ingot','nugget')
# Runtime variables that truly expand per material. The straight-line aliases
# tStack/tPyrotheum (assigned once at Loader_Recipes_Ores.java L191-192 from
# concrete OP.chunkGt / MT.Pyrotheum.liquid expressions) are deliberately NOT
# dynamic: their rows are static calls (task-3 review Important-1).
$dynamicVars = '(^|[^A-Za-z0-9_.])(aMat|tMat|aEvent|tMaterial|aMaterial|aPrefix|aOreStack|tSluiceProducts|tWater|tFluid|tStackOutputs|tComponents|tRecipeMap|mTargetRecipeMap|tMagnetList|tDust|tCrushed|tCrushedTiny|tPurified|tPurifiedTiny|tRefined|tRefinedTiny|tByProduct\w*|tByproduct\w*|tPersulfate|tFirestone|tWax|tMat1|tMat2|tMat3|tFluid1|tFluid2|tFluid3|tGem)([^A-Za-z0-9_]|$)'

$entries = New-Object System.Collections.Generic.List[object]
$counts = @{}

foreach ($k in $oreKeys) {
    if ($k.entryKey -match '-([A-Za-z_0-9]+\.java)-(\d+)-c\d+-([a-z0-9]+)-') {
        $fileToken = $Matches[1]; $lineNo = [int]$Matches[2]; $method = $Matches[3]
    } else { throw "unparsed key $($k.entryKey)" }
    $catalogKey = $null
    foreach ($ck in $catalog.Keys) {
        $parts = $ck.Split('|')
        if ($parts[1] -eq $lineNo.ToString() -and $parts[0].ToLower() -eq $fileToken.ToLower()) { $catalogKey = $ck; break }
    }
    $decision = $null; $evidence = $null
    if (-not $catalogKey) {
        if ($method -eq 'addfakerecipe') {
            $decision = 'T127F-C/fake-recipe-not-migrated'
            $evidence = 'NEI-only ByProductList fake recipe (Loader_OreProcessing.java L338); fake/NEI display recipes are excluded from the core model per the T127F plan (R2) and remain a display-layer gap.'
        } else { throw "no catalog match for $($k.entryKey)" }
    } else {
        $c = $catalog[$catalogKey]
        $unresolved = $c.unresolvedReason
        $text = ($c.args | ForEach-Object { $_.text }) -join ' | '
        $line = $c.source.line
        $file = ($c.source.path -replace '.*[/\\]', '')
        $legacyRef = "${file}:$line"
        if ($text -match $dynamicVars) {
            $decision = 'T127F-C/dynamic-handler'
            $evidence = "Call site $legacyRef expands per material at runtime (listener/loop variables; catalog unresolvedReason=$unresolved). GT6 generates this family through RecipeMapHandler*/IOreDictListenerEvent, so static extraction cannot enumerate it; deferred to the rule-DSL batch (R1)."
        } else {
            $forms = @()
            foreach ($f in @('crushedPurifiedTiny','crushedPurified','crushedCentrifugedTiny','crushedCentrifuged','crushedTiny','crushed','blockDust','dustSmall','dustTiny','dustDiv72','dust','rockGt','chunkGt','gemLegendary','gemExquisite','gemFlawless','gemFlawed','gemChipped','gem','oreRaw','ingot','nugget','plate','stick','rawOreChunk','crystal','bouleGt')) {
                if ($text -match "(^|[^A-Za-z0-9_])$f([^A-Za-z0-9_]|$)" -or $text -match "OP\.$f") { $forms += $f }
            }
            $blockingForms = @($forms | Where-Object { $modernForms -notcontains $_ } | Select-Object -Unique)
            $hasFluidAlias = $text -match 'tPyrotheum'
            $hasItemSymbol = $text -match '(^|[^A-Za-z0-9_.])(IL|ST)\.'
            if ($blockingForms.Count -gt 0 -and $hasFluidAlias -and $hasItemSymbol) {
                $decision = 'T127F-C/form-fluid-item-pending'
                $evidence = "Straight-line static call at $legacyRef with concrete materials and the in-catalog crushed form; the catalog marks it dynamic-argument only because outputs reuse the local aliases tStack/tPyrotheum (assigned at L191-192 from concrete OP.chunkGt/MT.Pyrotheum.liquid expressions), so it is NOT runtime-generated. Real blockers: output form(s) missing from the core form catalog ($($blockingForms -join ', ')), fluid Pyrotheum has no reviewed core fluid binding (batch D scope), and the slag output binds the cross-mod item IL.TE_Slag_Rich.get(1, IL.IE_Slag.get(1))."
            } elseif ($blockingForms.Count -gt 0) {
                $decision = 'T127F-C/form-pending'
                $evidence = "Concrete static call at $legacyRef but outputs/inputs use legacy prefix form(s) not yet present in the core form catalog: $($blockingForms -join ', '). Blocked until the form batch adds them."
            } else {
                $mats = @([regex]::Matches($text, 'MT\.([A-Za-z_][A-Za-z0-9_]*)') | ForEach-Object { $_.Groups[1].Value } | Select-Object -Unique)
                $blockingMats = @($mats | Where-Object { -not $modern.ContainsKey($_) })
                if ($blockingMats.Count -gt 0) {
                    $decision = 'T127F-C/material-pending'
                    $evidence = "Concrete static call at $legacyRef references material symbol(s) outside the current reviewed material catalog: $($blockingMats -join ', '). Blocked until the owning material batch lands."
                } elseif ($hasItemSymbol) {
                    $decision = 'T127F-C/item-symbol-pending'
                    $evidence = "Concrete static call at $legacyRef binds vanilla or cross-mod concrete items via IL./ST. symbols with no modern item identity yet; blocked until those items exist."
                } elseif ($text -match 'FL\.[A-Za-z_0-9]+|MT\.[A-Za-z_0-9.]*\.(liquid|gas|fluid|plasma)') {
                    $decision = 'T127F-C/fluid-binding-pending'
                    $evidence = "Concrete static call at $legacyRef is expressible in item terms but its fluid inputs/outputs still need a reviewed core fluid binding (batch D scope)."
                } else {
                    $decision = 'T127F-C/migratable-not-yet-selected'
                    $evidence = "Concrete static call at $legacyRef appears expressible with current catalogs but was not selected for batch C; queued for the next reviewed batch."
                }
            }
        }
    }
    if (-not $decision) { throw "no decision for $($k.entryKey)" }
    if (-not $counts.ContainsKey($decision)) { $counts[$decision] = 0 }
    $counts[$decision]++
    $entries.Add([ordered]@{
        sourceEntryKey = $k.entryKey
        resolution = 'PARTIALLY_MIGRATED'
        target = 'migration/generated/recipe-catalog.json'
        decision = $decision
        evidence = $evidence
        testEvidence = @('LegacyRecipeCatalogGeneratorTest')
    })
}

# the crusher map recipe-list key carried by batch-002
$entries.Add([ordered]@{
    sourceEntryKey = 'recipes/gt.recipe.crusher-0036f6fa75545c74'
    resolution = 'PARTIALLY_MIGRATED'
    target = 'migration/reviewed/batch-002-ore-processing.json'
    decision = 'T127F-C/carried-crusher-slice'
    evidence = 'The T120-reviewed hand expansion of RecipeMapHandlerCrushing for Copper/Gold/Iron/Tin is regenerated unchanged (ratios/duration/EUt locked) through the processing-recipe batch pipeline; per-material expansion to the remaining catalog materials stays deferred (needs mOreMultiplier/mToolQuality per material).'
    testEvidence = @('OreProcessingRecipeChainTest', 'ReviewedContentGeneratorTest')
})
if (-not $counts.ContainsKey('T127F-C/carried-crusher-slice')) { $counts['T127F-C/carried-crusher-slice'] = 0 }
$counts['T127F-C/carried-crusher-slice']++

$sorted = $entries | Sort-Object { $_.sourceEntryKey }
$summary = [ordered]@{}
foreach ($c in ($counts.Keys | Sort-Object)) { $summary[$c] = $counts[$c] }

$out = [ordered]@{
    schemaVersion = 1
    batchId = '007-t127f-ore-processing-recipes'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    reviewStatus = 'APPROVED_FOR_COVERAGE'
    taskId = 'T127F-batch-C'
    domain = 'Ore processing chain: Loader_Recipes_Ores.java + Loader_OreProcessing.java (catalog ids -> legacy file:line)'
    reviewedBatch = 'migration/reviewed/batch-002-ore-processing.json'
    catalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-ore-processing-resolutions.ps1'
    correctionNote = 'Task-3 review Important-1: the 29 straight-line static Bath Pyrotheum rows (Loader_Recipes_Ores.java L193-221) were initially misclassified as dynamic-handler because their only dynamic tokens are the local aliases tStack/tPyrotheum; they are now T127F-C/form-fluid-item-pending (blockers: chunkGt form, Pyrotheum fluid, IL.TE_Slag_Rich item). dynamic-handler 100 -> 71. Task-5 batch D2 (D081) rerun: the crushedPurified/crushedPurifiedTiny/crushedCentrifuged/crushedCentrifugedTiny forms joined the core form catalog, reclassifying form-pending 95 -> 43 into material-pending 69 -> 121; no row of this domain is migratable yet (remaining blockers: gem/rockGt/chunkGt/blockDust forms, stone-family materials, IL./ST. item symbols, dynamic handlers).'
    decisionSummary = $summary
    entries = $sorted
}
$json = $out | ConvertTo-Json -Depth 6
$json = $json.Replace('\u003e', '>').Replace('\u003c', '<').Replace('\u0026', '&').Replace('\u0027', "'")
[System.IO.File]::WriteAllText("$root\migration\resolutions\007-t127f-ore-processing-recipes.json", $json + "`n")
"total entries: $($sorted.Count)"
$summary | Format-Table | Out-String
