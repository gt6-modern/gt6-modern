# Regression coverage for Read-RconResponseId in qa/run-worldgen-audit.ps1.
#
# The audit lane sends RCON 'stop' over a loopback TCP stream whose reads may
# split anywhere. These tests extract the real function from the audit script
# (without executing it) and pin its behavior on split reads and genuine EOF:
#
#   1. a valid 2+2-byte split header decodes normally;
#   2. a split header followed by genuine EOF (zero read) throws;
#   3. an immediate EOF throws;
#   4. a split body (3+rest) decodes normally;
#   5. a mid-body EOF throws.
#
# Run with: pwsh -File qa/tests/rcon-reader-test.ps1

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$scriptPath = Join-Path $PSScriptRoot '..' 'run-worldgen-audit.ps1'
$ast = [System.Management.Automation.Language.Parser]::ParseFile(
    (Resolve-Path $scriptPath), [ref]$null, [ref]$null)
$functionAst = $ast.FindAll({
    param($node)
    $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and
    $node.Name -eq 'Read-RconResponseId'
}, $true)
if ($functionAst.Count -ne 1) {
    throw "expected exactly one Read-RconResponseId definition, found $($functionAst.Count)"
}
Invoke-Expression $functionAst[0].Extent.Text

# A stream that returns at most the current chunk's bytes per Read call, so a
# multi-write packet genuinely exercises partial reads instead of being served
# from one buffered block.
class ChunkedStream : System.IO.Stream {
    hidden [byte[]]$_bytes
    hidden [int]$_position
    hidden [int[]]$_chunkSizes

    ChunkedStream([byte[]]$bytes, [int[]]$chunkSizes) {
        $this._bytes = $bytes
        $this._chunkSizes = $chunkSizes
    }

    hidden [int]NextChunkSize() {
        if ($this._chunkSizes.Count -eq 0) { return 0 }
        $size = $this._chunkSizes[0]
        if ($this._chunkSizes.Count -eq 1) {
            $this._chunkSizes = @()
        } else {
            $this._chunkSizes = $this._chunkSizes[1..($this._chunkSizes.Count - 1)]
        }
        return $size
    }

    [int]Read([byte[]]$buffer, [int]$offset, [int]$count) {
        if ($count -le 0) { return 0 }
        $limit = [Math]::Min($count, $this.NextChunkSize())
        $limit = [Math]::Min($limit, $this._bytes.Length - $this._position)
        if ($limit -le 0) { return 0 }
        [Array]::Copy($this._bytes, $this._position, $buffer, $offset, $limit)
        $this._position += $limit
        return $limit
    }

    [void]Write([byte[]]$buffer, [int]$offset, [int]$count) { throw [NotImplementedException]::new() }
    [void]SetLength([long]$value) { throw [NotImplementedException]::new() }
    [long]Seek([long]$offset, [System.IO.SeekOrigin]$origin) { throw [NotImplementedException]::new() }
    [void]Flush() { }
    [bool]get_CanRead() { return $true }
    [bool]get_CanSeek() { return $false }
    [bool]get_CanWrite() { return $false }
    [long]get_Length() { return $this._bytes.Length }
    [long]get_Position() { return $this._position }
    [void]set_Position([long]$value) { $this._position = [int]$value }
}

function New-RconPacketBytes([int]$RequestId, [int[]]$byteSplits) {
    # length = 4 (id) + 4 (type) + 1 (body) + 2 (trailing NULs)
    $packet = [byte[]]::new(4 + 11)
    [BitConverter]::GetBytes([int]11).CopyTo($packet, 0)
    [BitConverter]::GetBytes([int]$RequestId).CopyTo($packet, 4)
    [BitConverter]::GetBytes([int]2).CopyTo($packet, 8)
    $packet[12] = 0x41 # 'A'
    return ,@($packet, $byteSplits)
}

function New-StreamFromChunks([byte[]]$bytes, [int[]]$splits) {
    $sizes = [System.Collections.Generic.List[int]]::new()
    $consumed = 0
    foreach ($split in $splits) {
        $sizes.Add($split)
        $consumed += $split
    }
    if ($consumed -lt $bytes.Length) { $sizes.Add($bytes.Length - $consumed) }
    return [ChunkedStream]::new($bytes, $sizes.ToArray())
}

$failures = 0

# 1. valid 2+2-byte split header decodes normally.
$case = New-RconPacketBytes 7 @(2, 2)
$stream = New-StreamFromChunks $case[0] $case[1]
$id = Read-RconResponseId $stream
if ($id -ne 7) { Write-Host "FAIL split-header: expected id 7, got $id"; $failures++ }
else { Write-Host 'PASS split-header (2+2)' }

# 2. split header (1+1) followed by genuine EOF throws truncated header.
$case = New-RconPacketBytes 7 @(1, 1)
$truncated = [byte[]]::new(2); [Array]::Copy($case[0], $truncated, 2)
$stream = New-StreamFromChunks $truncated $case[1]
try {
    $null = Read-RconResponseId $stream
    Write-Host 'FAIL partial-header-eof: expected throw'
    $failures++
} catch {
    if ($_.Exception.Message -notlike '*truncated packet header*') {
        Write-Host "FAIL partial-header-eof: wrong message '$($_.Exception.Message)'"
        $failures++
    } else { Write-Host 'PASS partial-header-eof (genuine EOF after split)' }
}

# 3. immediate EOF throws truncated header.
$stream = New-StreamFromChunks ([byte[]]::new(0)) @()
try {
    $null = Read-RconResponseId $stream
    Write-Host 'FAIL immediate-eof: expected throw'
    $failures++
} catch {
    if ($_.Exception.Message -notlike '*truncated packet header*') {
        Write-Host "FAIL immediate-eof: wrong message '$($_.Exception.Message)'"
        $failures++
    } else { Write-Host 'PASS immediate-eof' }
}

# 4. split body (header 4 + body 3 + rest) decodes normally.
$case = New-RconPacketBytes -3 @(4, 3)
$stream = New-StreamFromChunks $case[0] $case[1]
$id = Read-RconResponseId $stream
if ($id -ne -3) { Write-Host "FAIL split-body: expected id -3, got $id"; $failures++ }
else { Write-Host 'PASS split-body (3+rest)' }

# 5. mid-body genuine EOF throws truncated body.
$case = New-RconPacketBytes 7 @(4, 3)
$short = [byte[]]::new(7); [Array]::Copy($case[0], $short, 7)
$stream = New-StreamFromChunks $short @(4, 3)
try {
    $null = Read-RconResponseId $stream
    Write-Host 'FAIL mid-body-eof: expected throw'
    $failures++
} catch {
    if ($_.Exception.Message -notlike '*truncated packet body*') {
        Write-Host "FAIL mid-body-eof: wrong message '$($_.Exception.Message)'"
        $failures++
    } else { Write-Host 'PASS mid-body-eof' }
}

if ($failures -gt 0) { Write-Host "$failures failure(s)"; exit 1 }
Write-Host 'All rcon-reader regression cases passed.'
