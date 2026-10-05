param(
    [switch]$Verify
)

# Generate the fail-closed T128 adjudication catalog for
# Loader_Recipes_Crops.java. This catalog classifies every T120 key, but it
# deliberately does not turn blocked rows into PARTIALLY_MIGRATED resolutions.

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$inventoryPath = Join-Path $root 'migration/generated/legacy-inventory.json'
$recipeCatalogPath = Join-Path $root 'migration/generated/recipe-catalog.json'
$outputPath = Join-Path $root 'migration/generated/t128-recipes-crops-adjudication.json'
$sourcePath = 'src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java'
$catalogSourcePath = "legacy-reference/$sourcePath"
$legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
$terminalKey = 'recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-742-c32-addrecipe1-4124a7aed8c50674'

$inventory = Get-Content -Raw $inventoryPath | ConvertFrom-Json
$recipeCatalog = Get-Content -Raw $recipeCatalogPath | ConvertFrom-Json

if ($inventory.legacyCommit -ne $legacyCommit) {
    throw "legacy inventory commit drift: $($inventory.legacyCommit)"
}
if ($recipeCatalog.legacyCommit -ne $legacyCommit) {
    throw "recipe catalog commit drift: $($recipeCatalog.legacyCommit)"
}

$inventoryRows = @($inventory.categories.recipes | Where-Object {
    $_.source.path -eq $sourcePath
} | Sort-Object { [int]$_.source.line }, entryKey)
if ($inventoryRows.Count -ne 133) {
    throw "expected 133 crop recipe inventory rows, found $($inventoryRows.Count)"
}
if (@($inventoryRows.entryKey | Select-Object -Unique).Count -ne 133) {
    throw 'crop recipe inventory contains duplicate sourceEntryKeys'
}
if (@($inventoryRows | Where-Object { $_.reviewState -ne 'UNREVIEWED' }).Count -ne 0) {
    throw 'the pinned crop inventory baseline is no longer wholly UNREVIEWED'
}

$catalogRows = @($recipeCatalog.recipeCalls | Where-Object {
    $_.source.path -eq $catalogSourcePath
})
if ($catalogRows.Count -ne 132) {
    throw "expected 132 extracted crop recipe calls, found $($catalogRows.Count)"
}

$catalogByLine = @{}
foreach ($call in $catalogRows) {
    $line = [int]$call.source.line
    if ($catalogByLine.ContainsKey($line)) {
        throw "duplicate crop recipe-catalog line $line"
    }
    $catalogByLine[$line] = $call
}

$entries = New-Object System.Collections.Generic.List[object]
$counts = [ordered]@{
    'T128-CROPS/runtime-oredict-listener' = 0
    'T128-CROPS/runtime-loop-context' = 0
    'T128-CROPS/extractor-addreciplex-gap' = 0
    'T128-CROPS/optional-harvestcraft-phase13' = 0
}

foreach ($row in $inventoryRows) {
    $line = [int]$row.source.line
    $classification = $null
    $outcome = 'UNREVIEWED_BLOCKED'
    $catalogStatus = $null
    $unresolvedReason = $null
    $evidence = $null

    if ($line -eq 49) {
        if ($catalogByLine.ContainsKey($line)) {
            throw 'Loader_Recipes_Crops.java L49 unexpectedly entered recipe-catalog.json'
        }
        if ($row.source.evidence -notmatch 'addRecipeX' -or $row.source.evidence -notmatch 'aStack1' -or $row.source.evidence -notmatch 'aStack2') {
            throw 'Loader_Recipes_Crops.java L49 evidence drifted from the two-name addRecipeX listener'
        }
        $classification = 'T128-CROPS/extractor-addreciplex-gap'
        $catalogStatus = 'missing'
        $unresolvedReason = 'extractor-gap'
        $evidence = 'The T120 inventory sees the addRecipeX call, but recipe-catalog.json has no L49 row. The callback fires only after both cropVinteum and dustVinteum register and consumes the two first-registration stacks; no current rule DSL models that two-name listener or its registration-order identity, so this key remains UNREVIEWED.'
    } elseif ($line -eq 742) {
        if ($row.entryKey -ne $terminalKey) {
            throw "unexpected L742 sourceEntryKey $($row.entryKey)"
        }
        if (-not $catalogByLine.ContainsKey($line)) {
            throw 'Loader_Recipes_Crops.java L742 is missing from recipe-catalog.json'
        }
        $call = $catalogByLine[$line]
        $text = ($call.args | ForEach-Object { $_.text }) -join ' | '
        if ($call.status -ne 'resolved' -or $row.source.evidence -notmatch 'if \(MD\.HaC\.mLoaded\)' -or
            $text -notmatch 'ST\.make\(MD\.HaC, "grapeItem"' -or
            $text -notmatch 'ST\.make\(MD\.HaC, "raisinsItem"' -or
            $text -notmatch 'FL\.DistW\.make\(50\)') {
            throw 'Loader_Recipes_Crops.java L742 no longer proves the isolated HarvestCraft recipe'
        }
        $classification = 'T128-CROPS/optional-harvestcraft-phase13'
        $outcome = 'PHASE_13_COMPAT'
        $catalogStatus = $call.status
        $evidence = 'The pinned row is guarded by MD.HaC.mLoaded, and both item input and item output are MD.HaC-owned identities. With HarvestCraft absent it registers nothing; the only GT6-owned dependencies are the already cataloged Drying map and distilled-water fluid. It is therefore isolated optional-mod integration, not missing base progression.'
    } else {
        if (-not $catalogByLine.ContainsKey($line)) {
            throw "missing crop recipe-catalog row at line $line"
        }
        $call = $catalogByLine[$line]
        $catalogStatus = $call.status
        $unresolvedReason = $call.unresolvedReason
        $text = ($call.args | ForEach-Object { $_.text }) -join ' | '
        if ($text -notmatch 'aEvent\.mStack') {
            throw "crop callback line $line no longer consumes aEvent.mStack"
        }
        if ($unresolvedReason -eq 'dynamic-argument') {
            $classification = 'T128-CROPS/runtime-oredict-listener'
            $evidence = 'The call consumes aEvent.mStack inside an IOreDictListenerEvent callback. The concrete accepted stack and first-registration order exist only at runtime; current-main has no OreDict listener/tag rule DSL with expansion-parity proof, so the complete source entry remains UNREVIEWED.'
        } elseif ($unresolvedReason -eq 'loop-context') {
            if ($text -notmatch '(^| \| )(tWater|OP\.stick\.mat\(tMat|FL\.make\(tFluid)') {
                throw "crop loop-context line $line lost its tWater/tMat/tFluid dependency"
            }
            $classification = 'T128-CROPS/runtime-loop-context'
            $evidence = 'The call consumes aEvent.mStack and expands a runtime loop value (tWater, tMat or tFluid). Freezing one iteration would change listener expansion and registration order; current-main has no reviewed rule DSL with legacy-expansion parity proof, so the complete source entry remains UNREVIEWED.'
        } else {
            throw "unexpected crop catalog state at line ${line}: status=$catalogStatus unresolvedReason=$unresolvedReason"
        }
    }

    $counts[$classification]++
    $entry = [ordered]@{
        sourceEntryKey = $row.entryKey
        sourceLine = $line
        classification = $classification
        outcome = $outcome
        catalogStatus = $catalogStatus
        blockerEvidence = $evidence
    }
    if ($unresolvedReason) {
        $entry.unresolvedReason = $unresolvedReason
    }
    $entries.Add($entry)
}

$expectedCounts = [ordered]@{
    'T128-CROPS/runtime-oredict-listener' = 120
    'T128-CROPS/runtime-loop-context' = 11
    'T128-CROPS/extractor-addreciplex-gap' = 1
    'T128-CROPS/optional-harvestcraft-phase13' = 1
}
foreach ($name in $expectedCounts.Keys) {
    if ($counts[$name] -ne $expectedCounts[$name]) {
        throw "classification count drift for ${name}: expected $($expectedCounts[$name]), found $($counts[$name])"
    }
}

$entryArray = @($entries | ForEach-Object { $_ })
$output = [ordered]@{
    schemaVersion = 1
    catalogId = 't128-recipes-crops-adjudication'
    taskId = 'T128-RCP-SRC-CROPS'
    legacyCommit = $legacyCommit
    sourcePath = $sourcePath
    sourceFileSha256 = '82500dd7440d00c8fbc22330fd7d1e2abc3a058827c13277dd0cf540299fabd1'
    inventory = 'migration/generated/legacy-inventory.json'
    recipeCatalog = 'migration/generated/recipe-catalog.json'
    generatedBy = 'tools/migration/scripts/generate-crops-adjudication.ps1'
    entryCount = 133
    runtimeReadyCount = 0
    terminalCount = 1
    unchangedUnreviewedCount = 132
    terminalSourceEntryKeys = @($terminalKey)
    classificationCounts = $counts
    entries = $entryArray
}

$json = $output | ConvertTo-Json -Depth 8
$json = $json.Replace("`r`n", "`n") + "`n"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

if ($Verify) {
    if (-not (Test-Path $outputPath)) {
        throw "missing generated catalog: $outputPath"
    }
    $existing = [System.IO.File]::ReadAllText($outputPath)
    if ($existing -ne $json) {
        throw 't128-recipes-crops-adjudication.json is stale; run this script without -Verify'
    }
    Write-Output 'verified t128 crop adjudication: 133 keys, 0 runtime-ready, 1 PHASE_13_COMPAT, 132 UNREVIEWED'
    return
}

[System.IO.File]::WriteAllText($outputPath, $json, $utf8NoBom)
Write-Output 'generated t128 crop adjudication: 133 keys, 0 runtime-ready, 1 PHASE_13_COMPAT, 132 UNREVIEWED'
