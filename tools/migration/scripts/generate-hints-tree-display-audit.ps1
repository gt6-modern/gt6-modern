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
param(
    [string]$LegacySourceOverride = '',
    [string]$OutputOverride = ''
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$inventoryPath = Join-Path $root 'migration\generated\legacy-inventory.json'
$outputPath = if ($OutputOverride) {
    [System.IO.Path]::GetFullPath($OutputOverride)
} else {
    Join-Path $root 'migration\generated\t128-hints-trees-audit.json'
}
$sourcePath = 'src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java'
$legacySourcePath = if ($LegacySourceOverride) {
    [System.IO.Path]::GetFullPath($LegacySourceOverride)
} else {
    Join-Path $root ('legacy-reference\' + ($sourcePath -replace '/', '\'))
}
$inventory = Get-Content -LiteralPath $inventoryPath -Raw | ConvertFrom-Json
$legacyText = [System.IO.File]::ReadAllText($legacySourcePath)
$legacyText = $legacyText.Replace("`r`n", "`n").Replace("`r", "`n")
$legacyLines = $legacyText -split "`n"
$expectedSourceFileSha256 = '98166f3dc9247a9ad8fe38d558d8054eda61d6dc9a8c85d406dbc54a6827342e'

function Get-Sha256Text([string]$Text) {
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [System.Text.UTF8Encoding]::new($false).GetBytes($Text)
        return ([BitConverter]::ToString($sha.ComputeHash($bytes)) -replace '-', '').ToLowerInvariant()
    } finally {
        $sha.Dispose()
    }
}

function Get-Sha256File([string]$Path) {
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $stream = [System.IO.File]::OpenRead($Path)
        try {
            return ([BitConverter]::ToString($sha.ComputeHash($stream)) -replace '-', '').ToLowerInvariant()
        } finally {
            $stream.Dispose()
        }
    } finally {
        $sha.Dispose()
    }
}

function Get-FullCallText([string]$Text, [int]$OneBasedLine) {
    $lineStart = 0
    for ($line = 1; $line -lt $OneBasedLine; $line++) {
        $newline = $Text.IndexOf("`n", $lineStart, [StringComparison]::Ordinal)
        if ($newline -lt 0) {
            throw "Source ended before owned line $OneBasedLine"
        }
        $lineStart = $newline + 1
    }
    $lineEnd = $Text.IndexOf("`n", $lineStart, [StringComparison]::Ordinal)
    if ($lineEnd -lt 0) {
        $lineEnd = $Text.Length
    }
    $methodStart = $Text.IndexOf('addFakeRecipe(', $lineStart, [StringComparison]::Ordinal)
    if ($methodStart -lt 0 -or $methodStart -ge $lineEnd) {
        throw "Owned line $OneBasedLine no longer contains addFakeRecipe("
    }

    $callStart = $lineStart
    while ($callStart -lt $methodStart -and [char]::IsWhiteSpace($Text[$callStart])) {
        $callStart++
    }
    $openingParenthesis = $methodStart + 'addFakeRecipe'.Length
    $depth = 0
    $inString = $false
    $inChar = $false
    $escaped = $false
    for ($index = $openingParenthesis; $index -lt $Text.Length; $index++) {
        $character = $Text[$index]
        if ($inString) {
            if ($escaped) {
                $escaped = $false
            } elseif ($character -eq '\') {
                $escaped = $true
            } elseif ($character -eq '"') {
                $inString = $false
            }
            continue
        }
        if ($inChar) {
            if ($escaped) {
                $escaped = $false
            } elseif ($character -eq '\') {
                $escaped = $true
            } elseif ($character -eq "'") {
                $inChar = $false
            }
            continue
        }
        if ($character -eq '"') {
            $inString = $true
            continue
        }
        if ($character -eq "'") {
            $inChar = $true
            continue
        }
        if ($character -eq '(') {
            $depth++
        } elseif ($character -eq ')') {
            $depth--
            if ($depth -eq 0) {
                return $Text.Substring($callStart, $index - $callStart + 1).Trim()
            }
            if ($depth -lt 0) {
                throw "Unbalanced addFakeRecipe call at owned line $OneBasedLine"
            }
        }
    }
    throw "Unterminated addFakeRecipe call at owned line $OneBasedLine"
}

$scope = @(
    [ordered]@{
        line = 128
        callSha256 = '0c2142b7de162e2d59850939b01a5d466b6f897cc1ac64abd9bc8ed04727114e'
        classification = 'T128-RCP-HINTS-TREES/dust-block-display-pending'
        subject = 'black-sand dust blocks'
        evidence = 'Pinned Loader_Recipes_Hints.java:128 is a DidYouKnow addFakeRecipe display card for six mineral-sand blockDust stacks and their nine-dust crafting reminder. It is not an executable processing recipe; no modern JEI/EMI display equivalent is cited.'
    },
    [ordered]@{
        line = 144
        callSha256 = '9955906f836b1bc20fe45c363c14a6a11011683bfc1e8ce4ca70d5cec06ff1ad'
        classification = 'T128-RCP-HINTS-TREES/dust-block-display-pending'
        subject = 'sand-family dust blocks'
        evidence = 'Pinned Loader_Recipes_Hints.java:144 is a DidYouKnow addFakeRecipe display card for Sand, RedSand, SoulSand, Stone, Glass and QuartzSand blockDust stacks and their nine-dust reminder. It is not an executable processing recipe; no modern JEI/EMI display equivalent is cited.'
    },
    [ordered]@{
        line = 162
        callSha256 = 'a6431ce77fae470d56a79533c741933905cd15afcd1fddea622cfd8827cea5a3'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'rubber tree resin guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:162 displays the Rubber sapling/leaves/log/resin-bag sequence, Resin plus optional IC2 Resin, and 250 mB Rubber Resin fluid. The GT-owned guidance is not pure foreign compatibility, and no modern viewer card preserves the sequence.'
    },
    [ordered]@{
        line = 171
        callSha256 = '643bd347fca7721029b52dc75e5c03122e6ffb6ec60daa4744d1c6360289a049'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'maple tree sap guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:171 displays the Maple sapling/leaves/log, hand/electric drill and sap-bag sequence with 250 mB Maple Sap. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 180
        callSha256 = '85cfb56bab3abf4602e37cadaf6731022bd8ccbcb012daf06f87224ff70e3cb9'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'willow tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:180 displays Willow habitat, leaf-stick harvest and double-charcoal Coke Oven guidance. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 189
        callSha256 = '1e1f8c5bdbeeaa4ef7c02197961e1a96bbc500d5df4f62b9028bd273c08d90c8'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'blue mahoe tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:189 displays Blue Mahoe habitat, leaf-stick harvest and log guidance. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 198
        callSha256 = '5956a7ca9c77d679e6f6872ef1218ea8496e1950d8a4c64cba8176e4ba8d71a4'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'hazel tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:198 displays Hazel habitat and Hazelnut plus stick leaf yields. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 207
        callSha256 = 'ac7f625881f31fa96a1392fc80a6b02fca369af60ab4d47687c612548b6e92d6'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'cinnamon bark guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:207 displays Cinnamon habitat, non-regrowing bark, knife/axe/saw harvesting, GT Cinnamon outputs and one optional HarvestCraft output. Because the card contains GT-owned guidance, the optional output does not make the whole call PHASE_13_COMPAT; no modern viewer card preserves it.'
    },
    [ordered]@{
        line = 216
        callSha256 = '639963652d3cace3410e738078e443a9db8c6a23e7b1d68adebf46743d4b8346'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'coconut tree yield guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:216 displays Coconut habitat and leaf Coconut yield. The worldgen tree identity alone does not replace this player-facing display sequence.'
    },
    [ordered]@{
        line = 225
        callSha256 = 'd93f78b56ec2e8b19176933116c149df8a7b4d5fc6ec4954b12c970aaf18413b'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'rainbow tree sap guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:225 displays the Rainbow sapling/leaves/log, drills and sap-bag sequence with 250 mB Rainbow Sap. No modern viewer card preserves this non-executable guidance.'
    },
    [ordered]@{
        line = 234
        callSha256 = '3bd0b6e8c736d6f225ced6d71442db1ade4150ed005b778426689529bb932e8d'
        classification = 'T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending'
        subject = 'blue spruce tree identification guidance'
        evidence = 'Pinned Loader_Recipes_Hints.java:234 displays Blue Spruce habitat plus sapling/leaves/log identities with intentionally empty outputs. The worldgen tree identity alone does not replace this player-facing identification card.'
    },
    [ordered]@{
        line = 244
        callSha256 = '299f32627ce77ae6ccd3866ab217d199b964d378bb9d1ef2a7741137fe6cdd2c'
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
$inventoryFileHashes = @($sourceEntries | ForEach-Object {
    $_.source.fileSha256
} | Select-Object -Unique)
if ($inventoryFileHashes.Count -ne 1 -or $inventoryFileHashes[0] -cne $expectedSourceFileSha256) {
    throw "Owned inventory keys no longer pin Loader_Recipes_Hints.java SHA-256 $expectedSourceFileSha256"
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
    if ($line -eq 244) {
        if ($lineText -cnotmatch 'RM\.Trees\.addFakeRecipe') {
            throw 'Line 244 no longer targets RM.Trees'
        }
    } elseif ($lineText -cnotmatch 'RM\.DidYouKnow\.addFakeRecipe') {
        throw "Line $line no longer targets RM.DidYouKnow"
    }
    $callText = Get-FullCallText $legacyText $line
    $callSha256 = Get-Sha256Text $callText
    if ($callSha256 -cne $definition.callSha256) {
        throw "Call digest drift at Loader_Recipes_Hints.java:${line}: $callSha256 != $($definition.callSha256)"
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
        callSha256 = $callSha256
        subject = $definition.subject
        readiness = 'BLOCKED'
        ledgerResolution = 'UNREVIEWED'
        classification = $definition.classification
        evidence = $definition.evidence
        blockers = @($blockers)
        testEvidence = @('HintsTreeDisplayAuditTest', 'SemanticCoverageGeneratorTest')
    })
}

$actualSourceFileSha256 = Get-Sha256File $legacySourcePath
if ($actualSourceFileSha256 -cne $expectedSourceFileSha256) {
    throw "Pinned Loader_Recipes_Hints.java SHA-256 drift: $actualSourceFileSha256 != $expectedSourceFileSha256"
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
    sourceFileSha256 = $actualSourceFileSha256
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
