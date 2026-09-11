# GT6 Modern worldgen audit — Windows PowerShell port of qa/run-worldgen-audit.sh
# (T127G task 4 fix round: lands the pwsh lane used by tasks 3/4 so the two-run
# deterministic evidence is reproducible on this sandbox; see task-4-report.md.)
#
#requires -Version 7.0

# Ordinal-string discipline (CONVENTIONS 8.1, re-hit in task 4): any script that
# reads the T120 material catalog or other legacy symbol tables MUST use
# [StringComparer]::Ordinal dictionaries — PowerShell's default hashtables are
# case-insensitive and silently collapse e.g. MT.P (Phosphor) into MT.p (Proton).
# All lookup tables in this script therefore use ordinal comparers.

[CmdletBinding()]
param(
    [ValidateSet('vanilla_baseline', 'gt6_replacement')]
    [string]$AuditMode = 'gt6_replacement',
    # T127G-W-I2 (D100): audit window dimension. The Nether stance keeps the
    # vanilla Nether ores untracked/allowed and drops the Overworld-only
    # vein/surface-rock assertions.
    # T127G-W-END (D122): the End main-island window joins the audit set.
    [ValidateSet('minecraft:overworld', 'minecraft:the_nether', 'minecraft:the_end')]
    [string]$AuditDimension = 'minecraft:overworld',
    [string]$AuditCatalog = 'gt6modern:starter_overworld',
    [int]$GridSpacing = 3,
    [long]$AuditSeed = 602214076000,
    [int]$MinimumChunk = 64,
    [int]$MaximumChunk = 76,
    [int]$MaximumTotalMs = 180000,
    [int]$MaximumChunkMs = 30000,
    [int]$RconPort = 25595,
    # ISSUE-188: the old default 25585 collided with the acceptance lane's
    # RCON port (25585); the audit server now defaults to 25590 (mirrors the
    # bash lane).
    [int]$ServerPort = 25590,
    [string]$GradleCommand = (Join-Path $PSScriptRoot '..\gradlew.bat')
)

$ErrorActionPreference = 'Stop'
$script:RepositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$script:AuditRoot = Join-Path $script:RepositoryRoot 'neoforge\build\worldgen-audit'
$script:ReportRoot = Join-Path $script:AuditRoot 'report'
$script:RconPassword = 'gt6-worldgen-audit-local-only'
$runPrefix = if ($AuditMode -eq 'gt6_replacement') { 'replacement' } else { 'baseline' }

function Write-Log([string]$Message) {
    Write-Host "[GT6 worldgen audit] $Message"
}

function Read-Json([string]$Path) {
    # PowerShell 7 ConvertFrom-Json preserves duplicate-key last-wins only; the
    # audit summaries contain unique keys, so this is safe.
    return Get-Content -LiteralPath $Path -Raw -Encoding UTF8 | ConvertFrom-Json
}

function Write-ServerConfiguration([string]$RuntimeDirectory) {
    New-Item -ItemType Directory -Force -Path $RuntimeDirectory | Out-Null
    Set-Content -LiteralPath (Join-Path $RuntimeDirectory 'eula.txt') -Value "eula=true`n" -NoNewline
    Set-Content -LiteralPath (Join-Path $RuntimeDirectory 'server.properties') -NoNewline -Value @"
difficulty=peaceful
enable-rcon=true
enable-status=false
generate-structures=false
level-name=world
level-seed=$AuditSeed
level-type=minecraft:normal
max-players=1
max-tick-time=300000
motd=GT6 Modern worldgen audit
online-mode=false
rcon.password=$script:RconPassword
rcon.port=$RconPort
server-port=$ServerPort
spawn-protection=0
sync-chunk-writes=true
view-distance=2
simulation-distance=2
"@
}

function Write-RconPacket([System.IO.Stream]$Stream, [int]$RequestId, [int]$Type, [string]$Body) {
    $bodyBytes = [System.Text.Encoding]::ASCII.GetBytes($Body)
    $length = 4 + 4 + $bodyBytes.Length + 2
    $buffer = [byte[]]::new(4 + $length)
    [BitConverter]::GetBytes([int]$length).CopyTo($buffer, 0)
    [BitConverter]::GetBytes([int]$RequestId).CopyTo($buffer, 4)
    [BitConverter]::GetBytes([int]$Type).CopyTo($buffer, 8)
    $bodyBytes.CopyTo($buffer, 12)
    # trailing two NUL bytes are already zero-initialized.
    $Stream.Write($buffer, 0, $buffer.Length)
}

function Read-RconResponseId([System.IO.Stream]$Stream) {
    # Reads one length-prefixed RCON packet and returns its response id
    # (-1 means authentication was rejected by the server).
    $header = [byte[]]::new(4)
    $offset = 0
    while ($offset -lt 4) {
        # A healthy TCP response may deliver the four header bytes in any
        # split; only a zero read (genuine EOF) means the connection died.
        $read = $Stream.Read($header, $offset, 4 - $offset)
        if ($read -le 0) { throw "rcon: truncated packet header (got $offset of 4 bytes)" }
        $offset += $read
    }
    $length = [BitConverter]::ToInt32($header, 0)
    $rest = [byte[]]::new($length)
    $offset = 0
    while ($offset -lt $length) {
        $read = $Stream.Read($rest, $offset, $length - $offset)
        if ($read -le 0) { throw "rcon: truncated packet body" }
        $offset += $read
    }
    return [BitConverter]::ToInt32($rest, 0)
}

# The audit server writes summary.json but keeps running (the mod never stops
# it; the bash lane force-kills via rcon 'stop'). Send the RCON stop command so
# the blocking gradle runWorldgenAuditServer invocation exits cleanly.
function Stop-AuditServer([string]$RunName) {
    try {
        $client = [System.Net.Sockets.TcpClient]::new()
        $client.Connect('127.0.0.1', $RconPort)
        $client.ReceiveTimeout = 5000
        $client.SendTimeout = 5000
        $stream = $client.GetStream()
        Write-RconPacket $stream 1 3 $script:RconPassword   # login
        $loginId = Read-RconResponseId $stream
        if ($loginId -eq -1) { throw "rcon: authentication rejected (id -1)" }
        Write-RconPacket $stream 2 2 'stop'                 # command
        $null = Read-RconResponseId $stream
        $stream.Close()
        $client.Close()
        Write-Log "Sent rcon stop for $RunName"
    } catch {
        Write-Log "rcon stop for $RunName failed (server may already be down): $($_.Exception.Message)"
    }
}

function Invoke-AuditRun([string]$RunName, [string]$ConfigurationDigest) {
    $runtimeDirectory = Join-Path $script:AuditRoot "runtime-$RunName"
    $outputDirectory = Join-Path $script:ReportRoot "$runPrefix-$RunName"
    Write-ServerConfiguration $runtimeDirectory
    New-Item -ItemType Directory -Force -Path $outputDirectory | Out-Null

    Write-Log "Generating $AuditMode world $RunName"
    $environment = @{
        GT6_WORLDGEN_AUDIT_MODE = $AuditMode
        GT6_WORLDGEN_AUDIT_DIMENSION = $AuditDimension
        GT6_WORLDGEN_AUDIT_OUTPUT = $outputDirectory
        GT6_WORLDGEN_AUDIT_CONFIG_DIGEST = $ConfigurationDigest
        GT6_WORLDGEN_AUDIT_CATALOG = $AuditCatalog
        GT6_WORLDGEN_AUDIT_GRID_SPACING = "$GridSpacing"
        GT6_WORLDGEN_AUDIT_MIN_CHUNK_X = "$MinimumChunk"
        GT6_WORLDGEN_AUDIT_MAX_CHUNK_X = "$MaximumChunk"
        GT6_WORLDGEN_AUDIT_MIN_CHUNK_Z = "$MinimumChunk"
        GT6_WORLDGEN_AUDIT_MAX_CHUNK_Z = "$MaximumChunk"
        GT6_WORLDGEN_AUDIT_Y_BAND_WIDTH = '32'
        JAVA_TOOL_OPTIONS = '-Dmax.bg.threads=1'
    }
    foreach ($entry in $environment.GetEnumerator()) {
        Set-Item -Path "Env:$($entry.Key)" -Value $entry.Value
    }
    $summaryPath = Join-Path $outputDirectory 'summary.json'
    $failurePath = Join-Path $outputDirectory 'failure.txt'
    try {
        $arguments = @(
            ':neoforge:runWorldgenAuditServer',
            "-Pgt6WorldgenAuditRoot=$runtimeDirectory",
            '--console=plain', '--no-daemon'
        )
        # Run gradle asynchronously: the audit server keeps running after it
        # writes summary.json (see Stop-AuditServer note), so a synchronous
        # call would block forever. Poll for the artifacts, then stop the
        # server via rcon and collect the gradle exit code.
        $gradleJob = Start-ThreadJob -ScriptBlock {
            param($GradleCommand, $arguments)
            & $GradleCommand @arguments 2>&1 | Out-Null
            $LASTEXITCODE
        } -ArgumentList $GradleCommand, $arguments
        $gradleExitCode = $null
        $summary = $null
        try {
            for ($attempt = 0; $attempt -lt 360; $attempt++) {
                if (Test-Path -LiteralPath $failurePath) {
                    throw "Worldgen audit $RunName reported failure"
                }
                if (Test-Path -LiteralPath $summaryPath) {
                    $summary = Read-Json $summaryPath
                    break
                }
                if ($gradleJob.State -in @('Failed', 'Stopped', 'Disconnected')) {
                    break
                }
                Start-Sleep -Seconds 1
            }
            if ($null -eq $summary -and $gradleJob.State -eq 'Completed') {
                $gradleExitCode = Receive-Job -Job $gradleJob -Wait
                throw "Worldgen audit $RunName gradle run failed with exit code $gradleExitCode"
            }
            if ($null -eq $summary) {
                throw "Worldgen audit $RunName timed out waiting for summary.json"
            }
        } finally {
            Stop-AuditServer $RunName
            if ($gradleJob.State -eq 'Running') {
                $gradleExitCode = Receive-Job -Job $gradleJob -Wait -AutoRemoveJob
            } else {
                Remove-Job -Job $gradleJob -Force -ErrorAction SilentlyContinue
            }
        }
        if ($gradleExitCode -is [int] -and $gradleExitCode -ne 0) {
            throw "Worldgen audit $RunName gradle run failed with exit code $gradleExitCode"
        }
        return $summary
    } finally {
        foreach ($key in $environment.Keys) {
            Remove-Item -Path "Env:$key" -ErrorAction SilentlyContinue
        }
    }
}

# --- main -------------------------------------------------------------------

# Safety gate must not require the directories to exist yet: on a clean
# checkout neither the audit root nor neoforge\build has been created, and
# Resolve-Path would abort the run before anything gets built.
$auditRootFull = [System.IO.Path]::GetFullPath($script:AuditRoot)
$buildRootFull = [System.IO.Path]::GetFullPath((Join-Path $script:RepositoryRoot 'neoforge\build'))
# ISSUE-188: require the build root plus a separator prefix so a sibling such
# as 'neoforge\build-worldgen-audit' cannot slip through the wildcard match.
if ($auditRootFull -notlike (Join-Path $buildRootFull '*')) {
    throw "Unsafe worldgen audit directory: $script:AuditRoot"
}
if (Test-Path -LiteralPath $script:AuditRoot) {
    Remove-Item -LiteralPath $script:AuditRoot -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $script:ReportRoot | Out-Null

$isOverworldAudit = $AuditDimension -eq 'minecraft:overworld'
$configurationText = "minecraft=1.21.1;neoforge=21.1.230;gt6modern=0.0.1-dev;mode=$AuditMode;seed=$AuditSeed;chunks=$MinimumChunk..$MaximumChunk;y_band=32;structures=false;max_bg_threads=1"
# D100: the Overworld configuration text (and therefore its digest) stays
# byte-identical to the pre-W-I2 baseline; only non-default dimensions are
# named in the text.
if (-not $isOverworldAudit) {
    $configurationText += ";dimension=$AuditDimension"
}
if ($AuditMode -eq 'gt6_replacement') {
    $configurationText += ";catalog=$AuditCatalog;grid_spacing=$GridSpacing"
}
$configurationDigest = [BitConverter]::ToString(
    [System.Security.Cryptography.SHA256]::Create().ComputeHash(
        [System.Text.Encoding]::UTF8.GetBytes($configurationText)
    )
).Replace('-', '').ToLowerInvariant()

Write-Log 'Compiling the isolated audit server'
& $GradleCommand ':neoforge:classes' '--console=plain' '--no-daemon' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Audit server compilation failed' }

$first = Invoke-AuditRun 'a' $configurationDigest
$second = Invoke-AuditRun 'b' $configurationDigest
$firstSurface = Read-Json (Join-Path $script:ReportRoot "$runPrefix-a\surface-rocks.json")
$secondSurface = Read-Json (Join-Path $script:ReportRoot "$runPrefix-b\surface-rocks.json")

foreach ($label in @('run-a', 'run-b')) {
    $report = if ($label -eq 'run-a') { $first } else { $second }
    if ($report.status -ne 'passed') { throw "$label invariant status is not passed" }
    if ($report.mode -ne $AuditMode) { throw "$label has wrong mode" }
    $totalMs = [long]$report.performance.generation_elapsed_ms
        + [long]$report.performance.scan_elapsed_ms
    if ($totalMs -gt $MaximumTotalMs) { throw "$label total time $totalMs ms exceeds $MaximumTotalMs ms" }
    if ([long]$report.performance.maximum_chunk_elapsed_ms -gt $MaximumChunkMs) {
        throw "$label maximum chunk time exceeds $MaximumChunkMs ms"
    }
}

if ($first.configuration_digest -ne $second.configuration_digest) {
    throw 'Repeated worldgen configuration digests differ'
}
if ($first.configuration_digest -ne $configurationDigest) {
    throw 'run-a worldgen configuration digest does not match the driver configuration'
}
if ($second.configuration_digest -ne $configurationDigest) {
    throw 'run-b worldgen configuration digest does not match the driver configuration'
}
$exactDigestMatch = $first.deterministic_digest -eq $second.deterministic_digest

# Bucket comparison through ORDINAL key sets (see header note).
function Get-BucketMap($Report) {
    $map = [System.Collections.Generic.Dictionary[string, long]]::new([StringComparer]::Ordinal)
    foreach ($bucket in $Report.counts) {
        $key = "$($bucket.block)|$($bucket.minimum_y)|$($bucket.maximum_y_exclusive)|$($bucket.biome)"
        $map[$key] = [long]$bucket.count
    }
    return $map
}
$firstBuckets = Get-BucketMap $first
$secondBuckets = Get-BucketMap $second
$maximumBucketDelta = [long]0
$bucketKeys = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
foreach ($key in $firstBuckets.Keys) { [void]$bucketKeys.Add($key) }
foreach ($key in $secondBuckets.Keys) { [void]$bucketKeys.Add($key) }
foreach ($key in $bucketKeys) {
    $firstCount = if ($firstBuckets.ContainsKey($key)) { $firstBuckets[$key] } else { [long]0 }
    $secondCount = if ($secondBuckets.ContainsKey($key)) { $secondBuckets[$key] } else { [long]0 }
    $delta = [Math]::Abs($firstCount - $secondCount)
    if ($delta -gt $maximumBucketDelta) { $maximumBucketDelta = $delta }
    $largest = [Math]::Max($firstCount, $secondCount)
    $relativeAllowance = [int][Math]::Floor($largest * 0.01 + 0.999999)
    $allowance = [Math]::Max($relativeAllowance, 16)
    if ($AuditMode -eq 'vanilla_baseline') {
        if ($delta -gt $allowance) { throw "Vanilla baseline bucket drift $delta exceeds $allowance for $key" }
    } elseif ($delta -ne 0) {
        throw "GT6 replacement bucket differs by $delta for $key"
    }
}

function Get-TotalMap($Report) {
    $map = [System.Collections.Generic.Dictionary[string, long]]::new([StringComparer]::Ordinal)
    foreach ($total in $Report.block_totals) { $map[[string]$total.block] = [long]$total.count }
    return $map
}
$totals = Get-TotalMap $first
$vanillaIds = @(
    'minecraft:copper_ore', 'minecraft:deepslate_copper_ore',
    'minecraft:iron_ore', 'minecraft:deepslate_iron_ore',
    'minecraft:gold_ore', 'minecraft:deepslate_gold_ore',
    'minecraft:raw_copper_block', 'minecraft:raw_iron_block'
)
$vanilla = [long]0
foreach ($id in $vanillaIds) {
    if ($totals.ContainsKey($id)) { $vanilla += $totals[$id] }
}
# D139, pinned Loader_Worldgen L163-L173: exact source targets, not a
# restoration of vanilla placed features. Subtract only tracked identities.
$sourceVanillaTargets = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
foreach ($id in @(
    'minecraft:emerald_ore', 'minecraft:diamond_ore', 'minecraft:lapis_ore',
    'minecraft:redstone_ore', 'minecraft:gold_ore', 'minecraft:iron_ore',
    'minecraft:coal_ore', 'minecraft:infested_stone'
)) { [void]$sourceVanillaTargets.Add($id) }
$allowedSourceTracked = [long]0
if ($AuditMode -eq 'gt6_replacement' -and $isOverworldAudit) {
    foreach ($id in $vanillaIds) {
        if ($sourceVanillaTargets.Contains($id) -and $totals.ContainsKey($id)) {
            $allowedSourceTracked += $totals[$id]
        }
    }
}
$forbiddenTracked = $vanilla - $allowedSourceTracked
$gt6 = [long]0
$springFluidIds = @(
    'gt6modern:liquid_extra_heavy_oil', 'gt6modern:liquid_heavy_oil',
    'gt6modern:liquid_medium_oil', 'gt6modern:liquid_light_oil',
    'gt6modern:gas_natural_gas', 'gt6modern:watergeothermal'
)
# T127G task 10 + W-I3a/W-I3b (D097/D101/D102): decoration blocks
# (water/prismarine/sands/peat/logs/leaves/plants/red clay/Nether racks)
# are tracked for digest coverage but are not ore.
$decorBlockIds = @(
    'gt6modern:sea_water', 'gt6modern:riverwater', 'gt6modern:water_dirty',
    'gt6modern:prismarine_dark', 'gt6modern:prismarine_light',
    'gt6modern:sand_magnetite', 'gt6modern:sand_basaltic_mineral',
    'gt6modern:sand_granitic_mineral', 'gt6modern:peat',
    'gt6modern:log_dry', 'gt6modern:log_rotten', 'gt6modern:log_mossy',
    'gt6modern:log_frozen',
    'gt6modern:rubber_log', 'gt6modern:rubber_leaves',
    'gt6modern:maple_log', 'gt6modern:maple_leaves',
    'gt6modern:willow_log', 'gt6modern:willow_leaves',
    'gt6modern:bluemahoe_log', 'gt6modern:bluemahoe_leaves',
    'gt6modern:hazel_log', 'gt6modern:hazel_leaves',
    'gt6modern:cinnamon_log', 'gt6modern:cinnamon_leaves',
    'gt6modern:coconut_log', 'gt6modern:coconut_leaves',
    'gt6modern:rainbowood_log', 'gt6modern:rainbowood_leaves',
    'gt6modern:bluespruce_log', 'gt6modern:bluespruce_leaves',
    'gt6modern:sticks', 'gt6modern:glowtus', 'gt6modern:bush',
    'gt6modern:red_clay', 'gt6modern:nether_rock_indicator',
    'gt6modern:nether_crystal_arsenopyrite', 'gt6modern:nether_crystal_chalcopyrite',
    'gt6modern:nether_crystal_cinnabar', 'gt6modern:nether_crystal_cobaltite',
    'gt6modern:nether_crystal_galena', 'gt6modern:nether_crystal_kesterite',
    'gt6modern:nether_crystal_molybdenite', 'gt6modern:nether_crystal_pyrite',
    'gt6modern:nether_crystal_sphalerite', 'gt6modern:nether_crystal_stannite',
    'gt6modern:nether_crystal_stibnite', 'gt6modern:nether_crystal_tetrahedrite'
)
foreach ($key in $totals.Keys) {
    if ($key.StartsWith('gt6modern:', [StringComparison]::Ordinal) -and -not $springFluidIds.Contains($key) -and -not $decorBlockIds.Contains($key)) {
        $gt6 += $totals[$key]
    }
}
# T127G task 9 (D096): spring body blocks are tracked for digest coverage
# but are not ore; counted separately.
$springFluidBodies = [long]0
foreach ($id in $springFluidIds) {
    if ($totals.ContainsKey($id)) { $springFluidBodies += $totals[$id] }
}
# T127G task 10 (D097): decoration blocks, counted separately.
$decorBlocks = [long]0
foreach ($id in $decorBlockIds) {
    if ($totals.ContainsKey($id)) { $decorBlocks += $totals[$id] }
}

if ($AuditMode -eq 'vanilla_baseline') {
    if ($isOverworldAudit -and $vanilla -le 0) { throw 'Vanilla baseline contains no tracked Overworld ore' }
    if ($gt6 -ne 0) { throw 'Vanilla baseline unexpectedly contains GT6 ore' }
} else {
    if ($forbiddenTracked -ne 0) { throw 'GT6 replacement still contains forbidden vanilla Overworld ore' }
    if ($gt6 -le 0) { throw 'GT6 replacement contains no GT6 ore' }
    # T127G-W-I2 (D100): veins and surface rocks are Overworld-slice
    # features; the Nether window carries none by design.
    if ($isOverworldAudit) {
        if (@($first.veins).Count -eq 0) { throw 'GT6 replacement contains no vein identities' }
    }
    if (-not $exactDigestMatch) { throw 'GT6 replacement deterministic digests differ' }
    $firstVeins = ConvertTo-Json $first.veins -Depth 8 -Compress
    $secondVeins = ConvertTo-Json $second.veins -Depth 8 -Compress
    if ($firstVeins -ne $secondVeins) { throw 'GT6 replacement vein identities differ' }
    $firstSurfaceCount = [long]$firstSurface.observed_surface_rocks
    $secondSurfaceCount = [long]$secondSurface.observed_surface_rocks
    if ($isOverworldAudit -and $firstSurfaceCount -le 0) {
        throw 'GT6 replacement contains no surface rocks'
    }
    if ($firstSurfaceCount -ne $secondSurfaceCount) {
        throw 'GT6 replacement surface-rock counts differ'
    }
    if ($firstSurface.deterministic_digest -ne $secondSurface.deterministic_digest) {
        throw 'GT6 replacement surface-rock digests differ'
    }
    $firstRocks = ConvertTo-Json $firstSurface.rocks -Depth 8 -Compress
    $secondRocks = ConvertTo-Json $secondSurface.rocks -Depth 8 -Compress
    if ($firstRocks -ne $secondRocks) {
        throw 'GT6 replacement surface-rock observations differ'
    }
}

$secondTotals = Get-TotalMap $second
$totalKeys = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
foreach ($key in $totals.Keys) { [void]$totalKeys.Add($key) }
foreach ($key in $secondTotals.Keys) { [void]$totalKeys.Add($key) }
foreach ($key in $totalKeys) {
    $firstCount = if ($totals.ContainsKey($key)) { $totals[$key] } else { [long]0 }
    $secondCount = if ($secondTotals.ContainsKey($key)) { $secondTotals[$key] } else { [long]0 }
    $delta = [Math]::Abs($firstCount - $secondCount)
    $largest = [Math]::Max($firstCount, $secondCount)
    $relativeAllowance = [int][Math]::Floor($largest * 0.005 + 0.999999)
    $allowance = [Math]::Max($relativeAllowance, 32)
    if ($AuditMode -eq 'vanilla_baseline') {
        if ($delta -gt $allowance) { throw "Vanilla baseline block-total drift $delta exceeds $allowance for $key" }
    } elseif ($delta -ne 0) {
        throw "GT6 replacement block-total drift $delta for $key"
    }
}

$totalDelta = [Math]::Abs([long]$first.observed_ore_blocks - [long]$second.observed_ore_blocks)
$totalRelativeDelta = $totalDelta / [double]$first.observed_ore_blocks

$combined = [ordered]@{
    status = 'passed'
    seed = $first.seed
    configuration_text = $configurationText
    configuration_digest = $first.configuration_digest
    first_deterministic_digest = $first.deterministic_digest
    second_deterministic_digest = $second.deterministic_digest
    exact_digest_match = $exactDigestMatch
    total_delta = $totalDelta
    total_relative_delta = $totalRelativeDelta
    maximum_bucket_delta = $maximumBucketDelta
    chunk_count = $first.bounds.chunk_count
    vanilla_tracked_ore_blocks = $vanilla
    allowed_source_tracked_ore_blocks = $allowedSourceTracked
    forbidden_tracked_ore_blocks = $forbiddenTracked
    gt6_ore_blocks = $gt6
    spring_fluid_body_blocks = $springFluidBodies
    decor_blocks = $decorBlocks
    surface_rock_count = [long]$firstSurface.observed_surface_rocks
    first_surface_rock_digest = $firstSurface.deterministic_digest
    second_surface_rock_digest = $secondSurface.deterministic_digest
    first_performance = $first.performance
    second_performance = $second.performance
    mode = $AuditMode
    dimension = $AuditDimension
}
$combined | ConvertTo-Json -Depth 8 |
    Set-Content -LiteralPath (Join-Path $script:ReportRoot 'summary.json') -Encoding utf8

$markdown = @()
$markdown += if ($AuditMode -eq 'vanilla_baseline') { '# GT6 Modern T102 原版世界生成审计' } else { '# GT6 Modern T103 替代世界生成审计' }
$markdown += ''
$markdown += '- 结果：通过'
$markdown += "- 固定种子：$($first.seed)"
$markdown += "- 审计维度：$AuditDimension"
$markdown += "- 两次生成区块数：各 $($first.bounds.chunk_count)"
$markdown += "- 第一次摘要：``$($first.deterministic_digest)``"
$markdown += "- 第二次摘要：``$($second.deterministic_digest)``"
$markdown += "- 两次逐块摘要完全一致：$(if ($exactDigestMatch) { '是' } else { '否（仅原版基线允许受控边界噪声）' })"
$markdown += "- 两次目标矿石总数差：$totalDelta（比例 $totalRelativeDelta）"
$markdown += "- 最大 block/Y/biome 桶差：$maximumBucketDelta"
$markdown += "- 原版目标矿石/噪声矿脉粗金属方块数：$vanilla"
$markdown += "- D139 源明确允许的已跟踪方块数：$allowedSourceTracked"
$markdown += "- 禁止的已跟踪原版方块数：$forbiddenTracked"
$markdown += "- GT6 自有矿石方块数：$gt6"
$markdown += "- 流体泉体方块数（task 9 D096，单独计）：$springFluidBodies"
$markdown += "decor blocks (task 10 D097, separate): $decorBlocks"
if ($AuditMode -eq 'gt6_replacement') {
    $markdown += "- 地表岩石数：$($firstSurface.observed_surface_rocks)"
    $markdown += "- 地表岩石坐标+载荷摘要：``$($firstSurface.deterministic_digest)``"
    $markdown += '- 两次地表岩石摘要完全一致：是'
}
$markdown += if ($AuditMode -eq 'vanilla_baseline') {
    '- 替代模式禁止原版矿石门：此为原版基线，不适用'
} else {
    '- 替代模式硬门：禁止的已跟踪原版方块为零、GT6 矿石非空、适用维度矿脉检查及两次精确一致，全部通过'
}
$markdown | Set-Content -LiteralPath (Join-Path $script:ReportRoot 'summary.zh_CN.md') -Encoding utf8
Copy-Item -LiteralPath (Join-Path $script:ReportRoot "$runPrefix-a\surface-rocks.json") `
    -Destination (Join-Path $script:ReportRoot "$runPrefix-surface-rocks.json")

Write-Log "Audit passed: $($script:ReportRoot)\summary.zh_CN.md"
