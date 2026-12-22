# Generate migration/resolutions/007-t127f-ore-processing-recipes.json.
#
# P12-F02 final arbitration. Classification is deliberately based on fixed
# legacy file/line ownership rules plus exact sourceEntryKeys. Recipe argument
# text is only carried as evidence; it never decides ownership.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$cat = Get-Content "$root\migration\generated\recipe-catalog.json" -Raw | ConvertFrom-Json
$inv = Get-Content "$root\migration\generated\legacy-inventory.json" -Raw | ConvertFrom-Json

$oreKeys = @($inv.categories.recipes | Where-Object {
    $_.entryKey -match 'loader_recipes_ores\.java|loader_oreprocessing\.java'
})

$catalog = @{}
foreach ($call in $cat.recipeCalls) {
    if ($call.source.path -notmatch 'Loader_Recipes_Ores\.java|Loader_OreProcessing\.java') {
        continue
    }
    $shortFile = ($call.source.path -replace '.*[/\\]', '').ToLowerInvariant()
    $key = "$shortFile|$($call.source.line)|$($call.method.ToLowerInvariant())"
    if ($catalog.ContainsKey($key)) { throw "duplicate catalog key $key" }
    $catalog[$key] = $call
}

function New-OwnershipRule {
    param(
        [string]$File,
        [int]$Start,
        [int]$End,
        [int[]]$Lines,
        [string]$Resolution,
        [string]$Decision,
        [string]$Target,
        [string]$Evidence,
        [string[]]$Tests
    )
    [pscustomobject]@{
        File = $File.ToLowerInvariant()
        Start = $Start
        End = $End
        Lines = @($Lines)
        Resolution = $Resolution
        Decision = $Decision
        Target = $Target
        Evidence = $Evidence
        Tests = @($Tests)
    }
}

$ledgerTest = @('OreProcessingResolutionLedgerTest')
$ruleTests = @('OreProcessingRuleCatalogTest', 'OreProcessingRecipeChainTest')
$ownershipRules = @(
    New-OwnershipRule 'Loader_Recipes_Ores.java' 43 190 @() 'PARTIALLY_MIGRATED' 'P12-F03/chemical-and-fluid-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f03' 'The primary capability is static chemical, thermal, fluid, or material processing outside the P12-F02 ore-chain package; P12-F03 retains ownership.' $ledgerTest
    New-OwnershipRule 'Loader_Recipes_Ores.java' 193 221 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Pyrotheum Bath rows emit optional Thermal Expansion or Immersive Engineering slag identities and remain Phase 13 compatibility work.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 0 0 @(224,225,242,254,264,267,271,272,273,274) 'PARTIALLY_MIGRATED' 'P12-F08/shared-handler-or-alternate-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f08' 'These fixed Sifting rows have a vanilla or GT-owned primary input and base-game output path. Optional bonus outputs do not make the whole recipe compatibility-only; P12-F08 retains shared-recipe ownership.' $ledgerTest
    New-OwnershipRule 'Loader_Recipes_Ores.java' 223 223 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'This Sifting row exists only for an optional external-mod input identity.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 226 241 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 243 253 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 255 263 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 265 266 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 268 270 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 275 279 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These Sifting rows exist only for optional external-mod input identities.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 284 320 @() 'PARTIALLY_MIGRATED' 'P12-F08/shared-handler-or-alternate-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f08' 'These fixed rows are specialized sifting or alternate sand-processing recipes, not the P12-F02 primary ore-to-dust chain; the shared recipe migration package retains ownership.' $ledgerTest
    New-OwnershipRule 'Loader_Recipes_Ores.java' 322 331 @() 'PHASE_13_COMPAT' 'PHASE_13_COMPAT/cross-mod-recipe' '' 'These fixed rows depend on optional PFAA or Tropicraft sand identities and therefore remain Phase 13 compatibility work.' @()
    New-OwnershipRule 'Loader_Recipes_Ores.java' 334 380 @() 'PARTIALLY_MIGRATED' 'P12-F03/chemical-and-fluid-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f03' 'The primary capability is isotope separation, smelting, mixing, lightning, or another chemical/material transformation outside P12-F02; P12-F03 retains ownership.' $ledgerTest
    New-OwnershipRule 'Loader_Recipes_Ores.java' 0 0 @(418,420,469,470) 'MIGRATED' 'P12-F02/rule-expanded-ore-chain' 'core/src/main/java/org/gt6modern/core/recipe/ore/OreProcessingRuleCatalog.java' 'P12-F02 deterministically expands the reviewed Sluice and Centrifuge rules for every currently reviewed ore profile, preserving normal/tiny amounts, ordered byproducts, chances, fluids, durations, and power.' $ruleTests
    New-OwnershipRule 'Loader_Recipes_Ores.java' 0 0 @(423,424,429,430,431,434,439,440,441,444) 'MIGRATED' 'P12-F02/reviewed-special-washes' 'core/src/main/java/org/gt6modern/core/recipe/ore/OreProcessingRuleCatalog.java' 'P12-F02 migrates the profile-gated Mercury, Persulfate, and Firestone Bath families with reviewed reagents, water variants, stable IDs, exact output order, and exact fluid ratios.' $ruleTests
    New-OwnershipRule 'Loader_Recipes_Ores.java' 0 0 @(455,456,460,461) 'PARTIALLY_MIGRATED' 'P12-F08/shared-handler-or-alternate-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f08' 'Magnetic-separator and gem-sifting alternatives are explicitly outside the P12-F02 primary chain and remain with the shared recipe migration package.' $ledgerTest
    New-OwnershipRule 'Loader_Recipes_Ores.java' 0 0 @(480,481) 'PARTIALLY_MIGRATED' 'P12-F03/chemical-and-fluid-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f03' 'Steam and wax cracking is a chemical-fluid route owned by P12-F03, not the P12-F02 mechanical ore chain.' $ledgerTest
    New-OwnershipRule 'Loader_OreProcessing.java' 0 0 @(247,249,322,323,351) 'PARTIALLY_MIGRATED' 'P12-F08/shared-handler-or-alternate-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f08' 'These fixed rows are generic recycling, rock-output, hammer, or sifting handlers outside the reviewed P12-F02 profile expansion; P12-F08 retains ownership.' $ledgerTest
    New-OwnershipRule 'Loader_OreProcessing.java' 0 0 @(290,291,300,409,411,416,418,441,474) 'PARTIALLY_MIGRATED' 'P12-F03/chemical-and-fluid-processing' 'docs/archive/plans/PHASE12-capability-packages.md#p12-f03' 'These fixed rows are melting, smelting, oilsand separation, canning, squeezing, or component decomposition; their primary chemical/fluid capability remains owned by P12-F03.' $ledgerTest
)

function Resolve-Ownership {
    param([string]$File, [int]$Line)
    $normalizedFile = $File.ToLowerInvariant()
    $matches = @($ownershipRules | Where-Object {
        if ($_.File -ne $normalizedFile) { return $false }
        if ($_.Lines.Count -gt 0) { return $_.Lines -contains $Line }
        return $Line -ge $_.Start -and $Line -le $_.End
    })
    if ($matches.Count -ne 1) {
        throw "expected exactly one ownership rule for $File line $Line, found $($matches.Count)"
    }
    return $matches[0]
}

$entries = New-Object System.Collections.Generic.List[object]
foreach ($inventoryEntry in $oreKeys) {
    $sourceKey = $inventoryEntry.entryKey
    if ($sourceKey -notmatch '-([A-Za-z_0-9]+\.java)-(\d+)-c\d+-([a-z0-9]+)-') {
        throw "unparsed key $sourceKey"
    }
    $file = $Matches[1]
    $line = [int]$Matches[2]
    $method = $Matches[3]

    if ($method -eq 'addfakerecipe') {
        $entries.Add([ordered]@{
            sourceEntryKey = $sourceKey
            resolution = 'INTENTIONAL_DROP'
            target = ''
            decision = 'INTENTIONAL_DROP/byproduct-list-display'
            evidence = 'D079 already records this Loader_OreProcessing.java:338 ByProductList call as a JEI/NEI-only display fake recipe. It has no runtime processing semantics and remains intentionally omitted.'
            testEvidence = @()
        })
        continue
    }

    $catalogKey = "$($file.ToLowerInvariant())|$line|$method"
    if (-not $catalog.ContainsKey($catalogKey)) {
        throw "no catalog match for $sourceKey ($catalogKey)"
    }
    $call = $catalog[$catalogKey]
    $rule = Resolve-Ownership $file $line
    $entries.Add([ordered]@{
        sourceEntryKey = $sourceKey
        resolution = $rule.Resolution
        target = $rule.Target
        decision = $rule.Decision
        evidence = "$($rule.Evidence) Legacy call: $file line $line ($($call.receiver).$($call.method))."
        testEvidence = @($rule.Tests)
    })
}

$entries.Add([ordered]@{
    sourceEntryKey = 'recipes/gt.recipe.crusher-0036f6fa75545c74'
    resolution = 'MIGRATED'
    target = 'migration/reviewed/batch-002-ore-processing.json'
    decision = 'P12-F02/reviewed-crusher-map'
    evidence = 'The legacy Crusher recipe-list identity is represented by the reviewed batch-002 recipes plus deterministic profile expansion. P12-F02 preserves the four public Crusher IDs, corrects the reviewed Iron profile, and publishes all currently reviewed Crusher rows.'
    testEvidence = @('OreProcessingRecipeChainTest', 'ReviewedContentGeneratorTest')
})

$sorted = @($entries | Sort-Object { $_.sourceEntryKey })
if ($sorted.Count -ne 296) { throw "expected 296 entries, found $($sorted.Count)" }
$counts = @{}
foreach ($entry in $sorted) {
    if (-not $counts.ContainsKey($entry.decision)) { $counts[$entry.decision] = 0 }
    $counts[$entry.decision]++
}
$summary = [ordered]@{}
foreach ($decision in ($counts.Keys | Sort-Object)) { $summary[$decision] = $counts[$decision] }

$out = [ordered]@{
    schemaVersion = 1
    batchId = '007-t127f-ore-processing-recipes'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    reviewStatus = 'APPROVED_FOR_COVERAGE'
    taskId = 'P12-F02'
    domain = 'Ore processing chain: Loader_Recipes_Ores.java + Loader_OreProcessing.java (catalog ids -> legacy file:line)'
    reviewedBatch = 'migration/reviewed/batch-002-ore-processing.json'
    catalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-ore-processing-resolutions.ps1'
    classificationMode = 'fixed-source-ownership-table'
    correctionNote = 'P12-F02 replaces the former heuristic T127F-C pending taxonomy with fixed file/line ownership rules. P12-F02-owned Sluice, Centrifuge, reviewed Bath, and Crusher-map entries are MIGRATED; chemical work remains P12-F03, shared/alternate handlers remain P12-F08, optional-mod rows remain PHASE_13_COMPAT, and the ByProductList display row remains the D079 intentional drop.'
    decisionSummary = $summary
    entries = $sorted
}
$json = $out | ConvertTo-Json -Depth 6
$json = $json.Replace('\u003e', '>').Replace('\u003c', '<').Replace('\u0026', '&').Replace('\u0027', "'")
[System.IO.File]::WriteAllText("$root\migration\resolutions\007-t127f-ore-processing-recipes.json", $json + [Environment]::NewLine)
"total entries: $($sorted.Count)"
$summary | Format-Table | Out-String
