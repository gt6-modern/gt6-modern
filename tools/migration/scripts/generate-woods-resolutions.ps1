# Generate migration/resolutions/024-t128-recipes-woods.json.
#
# T128-RCP-SRC-WOODS audits exactly the 71 T120 recipe-registration keys from
# Loader_Recipes_Woods.java but resolves only the 15 proven optional-foreign
# rows. The remaining 56 have no existing proven implementation slice and stay
# UNREVIEWED. The explicit line sets are the human-reviewed boundary that keeps
# dynamic WoodDictionary species/yield/tool semantics from being flattened into
# guessed static rows or mislabeled PARTIALLY_MIGRATED.
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-woods-resolutions.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$inventory = Get-Content "$root\migration\generated\legacy-inventory.json" -Raw | ConvertFrom-Json
$catalog = Get-Content "$root\migration\generated\recipe-catalog.json" -Raw | ConvertFrom-Json

$sourcePath = 'src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java'
$woodsKeys = @($inventory.categories.recipes | Where-Object { $_.source.path -eq $sourcePath })
if ($woodsKeys.Count -ne 71) {
    throw "Expected 71 Woods recipe keys, found $($woodsKeys.Count)"
}

$catalogByLine = @{}
foreach ($call in $catalog.recipeCalls) {
    if ($call.source.path -like '*Loader_Recipes_Woods.java') {
        $line = [int]$call.source.line
        if ($catalogByLine.ContainsKey($line)) {
            throw "Duplicate Woods recipe-catalog line $line"
        }
        $catalogByLine[$line] = $call
    }
}
if ($catalogByLine.Count -ne 71) {
    throw "Expected 71 Woods recipe-catalog calls, found $($catalogByLine.Count)"
}

$fireproofGtLines = @(48,49,50,51,53,54,55,56,57,58,61,62,63,64,66,67,68,69,70,71,74,75,76,77,78,79,80,81,82,86,87,88,89,91,92,93,94,96,97,98,99)
$forestryLines = @(104,105,106,107,109,110,111,112,114,115,116,117)
$gtTreeLines = @(122,123,124,125)
$unreachableSqueezerLines = @(126,127,128,129,130)
$railcraftLines = @(157,158,172)
$woodDictionaryLines = @(179,200,215,262,285,302)

$allReviewedLines = @($fireproofGtLines + $forestryLines + $gtTreeLines + $unreachableSqueezerLines + $railcraftLines + $woodDictionaryLines)
if (($allReviewedLines | Sort-Object -Unique).Count -ne 71) {
    throw 'Woods reviewed line sets must contain exactly 71 unique lines'
}

function Has-Line([int[]]$lines, [int]$line) {
    return [Array]::IndexOf($lines, $line) -ge 0
}

$entries = New-Object System.Collections.Generic.List[object]
foreach ($source in $woodsKeys) {
    $line = [int]$source.source.line
    if (-not $catalogByLine.ContainsKey($line)) {
        throw "No recipe-catalog call for Woods line $line"
    }
    $call = $catalogByLine[$line]
    $callText = (($call.args | ForEach-Object { $_.text }) -join ' | ')

    if ((Has-Line $forestryLines $line) -or (Has-Line $railcraftLines $line)) {
        $mod = if (Has-Line $forestryLines $line) { 'Forestry' } else { 'Railcraft/Immersive Engineering' }
        $entry = [ordered]@{
            sourceEntryKey = $source.entryKey
            resolution = 'PHASE_13_COMPAT'
            decision = 'T128-WOODS/optional-foreign-compat'
            evidence = "Loader_Recipes_Woods.java:$line is gated by optional $mod identities and has no GT6-owned base-progression output. The call remains Phase 13 soft compatibility; no foreign item is fabricated on current main. Legacy call: $callText"
            testEvidence = @('T128RecipesWoodsResolutionTest')
        }
        $entries.Add([pscustomobject]$entry)
    } elseif ((Has-Line $fireproofGtLines $line) -or
            (Has-Line $gtTreeLines $line) -or
            (Has-Line $unreachableSqueezerLines $line) -or
            (Has-Line $woodDictionaryLines $line)) {
        # Audited base-content blocker: intentionally emit no resolution.
        # With no already-proven slice, changing UNREVIEWED to PARTIALLY_MIGRATED
        # would overstate the current implementation state.  The batch-local
        # test/report lock these 56 keys and their blocker families instead.
        continue
    } else {
        throw "Unclassified Woods line $line"
    }
}

$orderedEntries = @($entries | Sort-Object sourceEntryKey)
if ($orderedEntries.Count -ne 15) {
    throw "Expected exactly 15 terminal Woods resolutions, found $($orderedEntries.Count)"
}
$result = [ordered]@{
    schemaVersion = 1
    batchId = 't128-recipes-woods'
    legacyCommit = '3703e40308c8c030763fd6297dea8b210d2a77b1'
    reviewStatus = 'APPROVED_FOR_COVERAGE'
    entries = $orderedEntries
}

$output = "$root\migration\resolutions\024-t128-recipes-woods.json"
$json = $result | ConvertTo-Json -Depth 10
[IO.File]::WriteAllText($output, (($json -replace "`r`n", "`n") + "`n"), [Text.UTF8Encoding]::new($false))

$counts = $orderedEntries | Group-Object resolution | Sort-Object Name
foreach ($count in $counts) {
    "$($count.Name): $($count.Count)"
}
