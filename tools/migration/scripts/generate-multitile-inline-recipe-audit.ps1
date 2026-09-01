# Generate migration/generated/t128-recipes-multitile-audit.json.
#
# T128-RCP-SRC-MULTITILE owns only the 77 recipe-registration calls embedded in
# Loader_MultiTileEntities.java. The machine catalog and its resolutions remain
# under T127E ownership. This generator records the minimum sufficient blockers
# that prevent each inline call from becoming a reviewed runtime recipe. It is
# deliberately not a resolution batch: blocker-only review leaves the T128
# coverage entries UNREVIEWED.
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-multitile-inline-recipe-audit.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$inventoryPath = Join-Path $root 'migration\generated\legacy-inventory.json'
$outputPath = Join-Path $root 'migration\generated\t128-recipes-multitile-audit.json'
$sourcePath = 'src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java'
$inventory = Get-Content -LiteralPath $inventoryPath -Raw | ConvertFrom-Json

$sourceEntries = @($inventory.categories.recipes | Where-Object {
    $_.source.path -ceq $sourcePath
} | Sort-Object @{ Expression = { [int]$_.source.line } }, @{ Expression = { $_.entryKey } })

if ($sourceEntries.Count -ne 77) {
    throw "Expected 77 Loader_MultiTileEntities.java recipe keys, found $($sourceEntries.Count)"
}

$decisionCounts = [ordered]@{
    'T128-RCP-SRC-MULTITILE/reactor-canner-item-form-pending' = 0
    'T128-RCP-SRC-MULTITILE/reactor-canner-item-pending' = 0
    'T128-RCP-SRC-MULTITILE/reactor-centrifuge-item-form-pending' = 0
    'T128-RCP-SRC-MULTITILE/power-cell-energy-item-pending' = 0
    'T128-RCP-SRC-MULTITILE/wall-welder-selector-item-form-pending' = 0
    'T128-RCP-SRC-MULTITILE/redstone-laminator-loop-item-form-pending' = 0
}
$blockerCounts = [ordered]@{
    'item-reference-model' = 0
    'form-runtime-model' = 0
    'circuit-selector' = 0
    'energy-bearing-stack-state' = 0
    'dynamic-material-expansion' = 0
}

function Classify-Entry([int]$line) {
    if (($line -ge 742 -and $line -le 762) -or ($line -ge 782 -and $line -le 785)) {
        $form = if ($line -le 762) { 'stick' } else { 'bolt' }
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/reactor-canner-item-form-pending'
            blockers = @('item-reference-model', 'form-runtime-model')
            evidence = "Pinned Loader_MultiTileEntities.java:$line registers a Canner recipe from OP.$form.mat(aMat, ...) plus IL.Reactor_Rod_Empty to the just-registered reactor-rod item. The modern ProcessingRecipe item input/output surface accepts only MaterialFormVariant stacks, so it cannot name IL.Reactor_Rod_Empty or the machine BlockItem, and StarterMaterialForms has no $form form. No runtime recipe is ready."
        }
    }
    if (($line -ge 764 -and $line -le 780) -or ($line -ge 787 -and $line -le 788) -or $line -eq 790) {
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/reactor-centrifuge-item-form-pending'
            blockers = @('item-reference-model', 'form-runtime-model')
            evidence = "Pinned Loader_MultiTileEntities.java:$line centrifuges the just-registered depleted/enriched reactor-rod item into OP.scrapGt, OP.dustTiny and OP.dustDiv72 outputs. The modern ProcessingRecipe cannot name the arbitrary machine-item input, and StarterMaterialForms lacks scrapGt and dustDiv72. No runtime recipe is ready."
        }
    }
    if ($line -eq 789) {
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/reactor-canner-item-pending'
            blockers = @('item-reference-model')
            evidence = 'Pinned Loader_MultiTileEntities.java:789 drains 500 mB of Tritium gas from the just-registered enriched rod and returns IL.Reactor_Rod_Empty. Tritium already has a T127C fluid identity, but ProcessingRecipe cannot name either arbitrary reactor-rod item stack, so the item-reference boundary alone blocks a faithful runtime recipe.'
        }
    }
    if ($line -eq 1096 -or $line -eq 1100) {
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/power-cell-energy-item-pending'
            blockers = @('item-reference-model', 'energy-bearing-stack-state')
            evidence = "Pinned Loader_MultiTileEntities.java:$line registers the fill/drain Canner pair for a Hydrogen or Helium-3 power cell. The filled output carries NBT_ACTIVE_ENERGY and the inverse call returns the distinct empty IL item. The current recipe item model cannot encode arbitrary item identities or state-bearing charged/empty stacks, so neither half of the pair is ready despite the catalogued gas and Canner map."
        }
    }
    if (($line -ge 1143 -and $line -le 1153) -or ($line -ge 1155 -and $line -le 1165)) {
        $form = if ($line -le 1153) { 'plate' } else { 'plateDense' }
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/wall-welder-selector-item-form-pending'
            blockers = @('item-reference-model', 'form-runtime-model', 'circuit-selector')
            evidence = "Pinned Loader_MultiTileEntities.java:$line welds four OP.$form material items with ST.tag(10) into the just-registered wall BlockItem. StarterMaterialForms has no $form form, ProcessingRecipe cannot name the arbitrary wall item, and the programmable-circuit selector has no modern recipe-item representation. No runtime recipe is ready."
        }
    }
    if ($line -ge 1905 -and $line -le 1910) {
        return [ordered]@{
            decision = 'T128-RCP-SRC-MULTITILE/redstone-laminator-loop-item-form-pending'
            blockers = @('item-reference-model', 'form-runtime-model', 'dynamic-material-expansion')
            evidence = "Pinned Loader_MultiTileEntities.java:$line is inside ANY.Rubber.mToThis and laminates an OP.plate/OP.foil rubber-family input with a registered redstone wire into its cable variant. The six source calls require runtime material expansion, missing plate/foil forms, and arbitrary transport BlockItem input/output identities; static hand-expansion would not be parity evidence."
        }
    }
    throw "Unexpected Loader_MultiTileEntities.java recipe line $line"
}

$entries = New-Object System.Collections.Generic.List[object]
foreach ($sourceEntry in $sourceEntries) {
    $line = [int]$sourceEntry.source.line
    $classification = Classify-Entry $line
    $decisionCounts[$classification.decision]++
    foreach ($blocker in $classification.blockers) {
        $blockerCounts[$blocker]++
    }
    $entries.Add([ordered]@{
        sourceEntryKey = $sourceEntry.entryKey
        readiness = 'BLOCKED'
        ledgerResolution = 'UNREVIEWED'
        catalogTarget = 'migration/generated/recipe-catalog.json'
        classification = $classification.decision
        evidence = $classification.evidence
        testEvidence = @('LegacyRecipeCatalogGeneratorTest', 'MultiTileInlineRecipeAuditTest')
        sourceLine = $line
        blockers = @($classification.blockers)
    })
}

$expectedDecisionCounts = [ordered]@{
    'T128-RCP-SRC-MULTITILE/reactor-canner-item-form-pending' = 24
    'T128-RCP-SRC-MULTITILE/reactor-canner-item-pending' = 1
    'T128-RCP-SRC-MULTITILE/reactor-centrifuge-item-form-pending' = 20
    'T128-RCP-SRC-MULTITILE/power-cell-energy-item-pending' = 4
    'T128-RCP-SRC-MULTITILE/wall-welder-selector-item-form-pending' = 22
    'T128-RCP-SRC-MULTITILE/redstone-laminator-loop-item-form-pending' = 6
}
$expectedBlockerCounts = [ordered]@{
    'item-reference-model' = 77
    'form-runtime-model' = 72
    'circuit-selector' = 22
    'energy-bearing-stack-state' = 4
    'dynamic-material-expansion' = 6
}
foreach ($name in $expectedDecisionCounts.Keys) {
    if ($decisionCounts[$name] -ne $expectedDecisionCounts[$name]) {
        throw "Decision count drift for ${name}: $($decisionCounts[$name]) != $($expectedDecisionCounts[$name])"
    }
}
foreach ($name in $expectedBlockerCounts.Keys) {
    if ($blockerCounts[$name] -ne $expectedBlockerCounts[$name]) {
        throw "Blocker count drift for ${name}: $($blockerCounts[$name]) != $($expectedBlockerCounts[$name])"
    }
}

$document = [ordered]@{
    schemaVersion = 1
    auditId = 't128-recipes-multitile-audit'
    reservedResolutionBatch = '022-t128-recipes-multitile'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    auditStatus = 'BLOCKER_AUDIT_ONLY'
    resolutionEmitted = $false
    taskId = 'T128-RCP-SRC-MULTITILE'
    domain = 'The 77 recipe-registration calls embedded in Loader_MultiTileEntities.java; machine catalog and machine-resolution ownership are explicitly excluded.'
    catalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-multitile-inline-recipe-audit.ps1'
    runtimeBatch = ''
    readyRecipeCount = 0
    scopeNote = 'All 77 calls have a minimum sufficient item-reference blocker. The additional form, selector, energy-stack-state and dynamic-expansion blockers are locked independently. Blocker-only review leaves all 77 source keys UNREVIEWED; no resolution022 file, terminal resolution or runtime recipe is claimed.'
    classificationSummary = $decisionCounts
    blockerSummary = $blockerCounts
    entries = $entries
}

$json = $document | ConvertTo-Json -Depth 12
$json = ($json -replace "`r`n", "`n").TrimEnd() + "`n"
[System.IO.File]::WriteAllText($outputPath, $json, [System.Text.UTF8Encoding]::new($false))
"wrote $outputPath ($($entries.Count) entries)"
