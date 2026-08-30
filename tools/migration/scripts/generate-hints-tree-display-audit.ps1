# Generate migration/generated/t128-hints-trees-audit.json.
#
# T128-RCP-HINTS-TREES owns only twelve addFakeRecipe call sites in
# Loader_Recipes_Hints.java: two dust-block display hints, nine fixed GT6 tree
# guidance cards, and one WoodDictionary-driven tree display loop. Pinned
# Recipe.java explicitly says addFakeRecipe is NEI display data that findRecipe
# will not return. D086 keeps fake entries out of core until a JEI/EMI display
# decision exists, so this audit records the display blocker without emitting a
# terminal T128 resolution.
#
# Usage: powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-hints-tree-display-audit.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$inventoryPath = Join-Path $root 'migration\generated\legacy-inventory.json'
$outputPath = Join-Path $root 'migration\generated\t128-hints-trees-audit.json'
$sourcePath = 'src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java'
$legacySourcePath = Join-Path $root ('legacy-reference\' + ($sourcePath -replace '/', '\'))
$inventory = Get-Content -LiteralPath $inventoryPath -Raw | ConvertFrom-Json
$legacyLines = Get-Content -LiteralPath $legacySourcePath

$scope = @(
    [ordered]@{
        line = 128
        classification = 'T128-RCP-HINTS-TREES/dust-block-display-pending'
        subject = 'black-sand dust blocks'
        evidence = 'Pinned Loader_Recipes_Hints.java:128 is a DidYouKnow addFakeRecipe display card for six mineral-sand blockDust stacks and their nine-dust crafting reminder. It is not an executable processing recipe; no modern JEI/EMI display equivalent is cited.'
    },
    [ordered]@{
        line = 144
        classification = 'T128-RCP-HINTS-TREES/dust-block-display-pending'
        subject = 'sand-family dust blocks'
        evidence = 'Pinned Loader_Recipes_Hints.java:144 is a DidYouKnow addFakeRecipe display card for Sand, RedSand, SoulSand, Stone, Glass and QuartzSand blockDust stacks and their nine-dust reminder. It is not an executable processing recipe; no modern JEI/EMI display equivalent is cited.'
    },
    [ordered]@{
        line = 162
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'rubber tree resin guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:162 displays the Rubber sapling/leaves/log/resin-bag sequence, Resin plus optional IC2 Resin, and 250 mB Rubber Resin fluid. The GT-owned guidance is not pure foreign compatibility, and no modern viewer card preserves the sequence.'
    },
    [ordered]@{
        line = 171
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'maple tree sap guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:171 displays the Maple sapling/leaves/log, hand/electric drill and sap-bag sequence with 250 mB Maple Sap. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 180
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'willow tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:180 displays Willow habitat, leaf-stick harvest and double-charcoal Coke Oven guidance. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 189
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'blue mahoe tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:189 displays Blue Mahoe habitat, leaf-stick harvest and log guidance. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 198
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'hazel tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:198 displays Hazel habitat and Hazelnut plus stick leaf yields. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 207
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'cinnamon bark guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:207 displays Cinnamon habitat, non-regrowing bark, knife/axe/saw harvesting, GT Cinnamon outputs and one optional HarvestCraft output. Because the card contains GT-owned guidance, the optional output does not make the whole call PHASE_13_COMPAT; no modern viewer card preserves it.'
    },
    [ordered]@{
        line = 216
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'coconut tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:216 displays Coconut habitat and leaf Coconut yield. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 225
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'rainbow tree sap guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:225 displays the Rainbow sapling/leaves/log, drills and sap-bag sequence with 250 mB Rainbow Sap. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 234
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'blue spruce tree identification guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:234 displays Blue Spruce habitat plus sapling/leaves/log identities with intentionally empty outputs. The worldgen tree identity alone does not replace this player-facing identification card.'
    },
    [ordered]@{
        line = 244
        classification = 'T128-RCP-HINTS-TREES/dynamic-tree-dictionary-display-pending'
        subject = 'WoodDictionary sapling yield display loop'
        evidence = 'Pinned Loader_Recipes_Hints.java:243-257 expands one RM.Trees addFakeRecipe per WoodDictionary.LIST_SAPLINGS entry, including conditional leaf/log/beam/plank/slab/stair/stick/crate/dust/bark/charcoal outputs. The T120 row is one syntactic loop key, not a proven runtime expansion, and no modern tree-viewer display model exists.'
    }
)

$ownedLines = @($scope | ForEach-Object { [int]$_.line })
$sourceEntries = @($inventory.categories.recipes | Where-Object {
    $_.source.path -ceq $sourcePath -and $ownedLines -contains [int]$_.source.line
} | Sort-Object @{ Expression = { [int]$_.source.line } }, @{ Expression = { $_.entryKey } })

if ($sourceEntries.Count -ne 12) {
    throw "Expected 12 owned Loader_Recipes_Hints.java recipe keys, found $($sourceEntries.Count)"
}
if ((@($sourceEntries | ForEach-Object { [int]$_.source.line } | Select-Object -Unique)).Count -ne 12) {
    throw 'Expected exactly one inventory key at each owned source line'
}

$classificationCounts = [ordered]@{
    'T128-RCP-HINTS-TREES/dust-block-display-pending' = 0
    'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending' = 0
    'T128-RCP-HINTS-TREES/dynamic-tree-dictionary-display-pending' = 0
}
$blockerCounts = [ordered]@{
    'recipe-viewer-display-layer' = 0
    'dynamic-tree-dictionary-expansion' = 0
}

$entries = New-Object System.Collections.Generic.List[object]
foreach ($sourceEntry in $sourceEntries) {
    $line = [int]$sourceEntry.source.line
    $definition = @($scope | Where-Object { [int]$_.line -eq $line })
    if ($definition.Count -ne 1) {
        throw "Expected one scope definition for Loader_Recipes_Hints.java:$line"
    }
    $definition = $definition[0]
    $lineText = $legacyLines[$line - 1]
    if ($lineText -cnotmatch 'addFakeRecipe\(') {
        throw "Owned line $line no longer starts an addFakeRecipe call"
    }
    if ($line -eq 244) {
        if ($lineText -cnotmatch 'RM\.Trees\.addFakeRecipe') {
            throw 'Line 244 no longer targets RM.Trees'
        }
    } elseif ($lineText -cnotmatch 'RM\.DidYouKnow\.addFakeRecipe') {
        throw "Line $line no longer targets RM.DidYouKnow"
    }

    $blockers = @('recipe-viewer-display-layer')
    if ($line -eq 244) {
        $blockers += 'dynamic-tree-dictionary-expansion'
    }
    $classificationCounts[$definition.classification]++
    foreach ($blocker in $blockers) {
        $blockerCounts[$blocker]++
    }
    $entries.Add([ordered]@{
        sourceEntryKey = $sourceEntry.entryKey
        sourceLine = $line
        subject = $definition.subject
        readiness = 'BLOCKED'
        ledgerResolution = 'UNREVIEWED'
        classification = $definition.classification
        evidence = $definition.evidence
        blockers = @($blockers)
        testEvidence = @('HintsTreeDisplayAuditTest', 'SemanticCoverageGeneratorTest')
    })
}

$expectedClassificationCounts = [ordered]@{
    'T128-RCP-HINTS-TREES/dust-block-display-pending' = 2
    'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending' = 9
    'T128-RCP-HINTS-TREES/dynamic-tree-dictionary-display-pending' = 1
}
$expectedBlockerCounts = [ordered]@{
    'recipe-viewer-display-layer' = 12
    'dynamic-tree-dictionary-expansion' = 1
}
foreach ($name in $expectedClassificationCounts.Keys) {
    if ($classificationCounts[$name] -ne $expectedClassificationCounts[$name]) {
        throw "Classification count drift for ${name}: $($classificationCounts[$name]) != $($expectedClassificationCounts[$name])"
    }
}
foreach ($name in $expectedBlockerCounts.Keys) {
    if ($blockerCounts[$name] -ne $expectedBlockerCounts[$name]) {
        throw "Blocker count drift for ${name}: $($blockerCounts[$name]) != $($expectedBlockerCounts[$name])"
    }
}

$document = [ordered]@{
    schemaVersion = 1
    auditId = 't128-hints-trees-audit'
    reservedResolutionBatch = '028-t128-hints-trees'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    auditStatus = 'BLOCKER_AUDIT_ONLY'
    resolutionEmitted = $false
    taskId = 'T128-RCP-HINTS-TREES'
    domain = 'The twelve owned addFakeRecipe display calls in Loader_Recipes_Hints.java at lines 128, 144, 162, 171, 180, 189, 198, 207, 216, 225, 234 and 244.'
    inventory = 'migration/generated/legacy-inventory.json'
    generatedBy = 'tools/migration/scripts/generate-hints-tree-display-audit.ps1'
    runtimeBatch = ''
    readyEntryCount = 0
    scopeNote = 'Pinned Recipe.java states that addFakeRecipe is NEI-only and findRecipe will not return it. D086 forbids migrating fake rows into core and defers their display equivalent to JEI/EMI. The modern tree worldgen catalog does not preserve these display cards. All twelve keys therefore remain UNREVIEWED; no resolution028 or runtime recipe is emitted.'
    classificationSummary = $classificationCounts
    blockerSummary = $blockerCounts
    entries = $entries
}

$json = $document | ConvertTo-Json -Depth 12
$json = ($json -replace "`r`n", "`n").TrimEnd() + "`n"
[System.IO.File]::WriteAllText($outputPath, $json, [System.Text.UTF8Encoding]::new($false))
"wrote $outputPath ($($entries.Count) entries)"
