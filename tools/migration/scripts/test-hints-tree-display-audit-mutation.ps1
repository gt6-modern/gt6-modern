# Proves the hints/tree audit generator fails closed when an owned call body drifts.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSCommandPath)))
$generator = Join-Path $root 'tools\migration\scripts\generate-hints-tree-display-audit.ps1'
$source = Join-Path $root 'legacy-reference\src\main\java\gregtech\loaders\c\Loader_Recipes_Hints.java'
$tempBase = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$tempRoot = Join-Path $tempBase ('gt6-hints-tree-mutation-' + [Guid]::NewGuid().ToString('N'))
$tempRoot = [System.IO.Path]::GetFullPath($tempRoot)
if (-not $tempRoot.StartsWith($tempBase, [StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing temporary mutation outside system temp: $tempRoot"
}

[System.IO.Directory]::CreateDirectory($tempRoot) | Out-Null
try {
    $mutatedSource = Join-Path $tempRoot 'Loader_Recipes_Hints.java'
    $unexpectedOutput = Join-Path $tempRoot 'unexpected-audit.json'
    $stdout = Join-Path $tempRoot 'stdout.txt'
    $stderr = Join-Path $tempRoot 'stderr.txt'
    $sourceText = [System.IO.File]::ReadAllText($source)
    $needle = 'IL.Food_Hazelnut.get(1)'
    $replacement = 'IL.Food_Hazelnut.get(2)'
    $first = $sourceText.IndexOf($needle, [StringComparison]::Ordinal)
    $last = $sourceText.LastIndexOf($needle, [StringComparison]::Ordinal)
    if ($first -lt 0 -or $first -ne $last) {
        throw "Mutation fixture expected exactly one occurrence of $needle"
    }
    $mutatedText = $sourceText.Substring(0, $first) + $replacement +
        $sourceText.Substring($first + $needle.Length)
    [System.IO.File]::WriteAllText(
        $mutatedSource,
        $mutatedText,
        [System.Text.UTF8Encoding]::new($false)
    )

    $engine = [Diagnostics.Process]::GetCurrentProcess().MainModule.FileName
    $arguments = @(
        '-NoProfile',
        '-ExecutionPolicy', 'Bypass',
        '-File', $generator,
        '-LegacySourceOverride', $mutatedSource,
        '-OutputOverride', $unexpectedOutput
    )
    $process = Start-Process -FilePath $engine -ArgumentList $arguments -Wait -PassThru `
        -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    if ($process.ExitCode -eq 0) {
        throw 'Mutated owned call body unexpectedly passed the audit generator'
    }
    $diagnostic = ([System.IO.File]::ReadAllText($stdout) + "`n" +
        [System.IO.File]::ReadAllText($stderr))
    if ($diagnostic -cnotmatch 'Call digest drift at Loader_Recipes_Hints\.java:198') {
        throw "Mutation failed for the wrong reason:`n$diagnostic"
    }
    if (Test-Path -LiteralPath $unexpectedOutput) {
        throw 'Fail-closed mutation unexpectedly emitted an audit JSON'
    }
    'mutation rejected: Loader_Recipes_Hints.java:198 call digest drifted and no output was written'
} finally {
    if (Test-Path -LiteralPath $tempRoot) {
        $verified = [System.IO.Path]::GetFullPath($tempRoot)
        if (-not $verified.StartsWith($tempBase, [StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing cleanup outside system temp: $verified"
        }
        Remove-Item -LiteralPath $verified -Recurse -Force
    }
}
