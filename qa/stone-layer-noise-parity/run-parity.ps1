# GT6 Modern stone-layer noise parity — legacy NoiseGenerator vs core StoneLayerNoise
#
# T127G task 7 (D093, review fix round 1): archives the one-off parity harness
# used to prove that core StoneLayerNoise is a bit-identical port of the pinned
# legacy gregtech/worldgen/NoiseGenerator.java. Independently re-verified by
# the task-7 verifier (own stub, own seeds, 200k points, zero float-bit
# mismatches across get/index/offsetY paths); this script makes the check a
# repeatable asset instead of a one-off claim.
#
# What it does, deterministically (fixed seeds, no network):
#   1. Reads legacy-reference/src/main/java/gregtech/worldgen/NoiseGenerator.java
#      (read-only pinned source), strips the license header/package/imports,
#      and stubs the `NoiseGenerator(World)` constructor away (the modern port
#      models it as (long seed, int dimensionId); offsetY defaults to 0 here,
#      matching the Overworld dimension used by the layer feature).
#   2. Compiles the stubbed legacy class plus the ParityDriver below against
#      the compiled core classes (core/build/classes/java/main; run
#      :core:compileJava first).
#   3. Compares Float.floatToIntBits of legacy.get(...) vs modern get(...) over
#      200,000 fixed-RNG points, and the index(..., 8) path likewise.
#      Exits non-zero on any mismatch; prints the checked/mismatch counts.
#
# Usage:  pwsh -NoProfile -File qa/stone-layer-noise-parity/run-parity.ps1
# Requires: JDK 21 javac/java on PATH (or pass -JavacHome), core compiled.

[CmdletBinding()]
param(
    [string]$JavacHome = '',
    [int]$PointCount = 200000,
    [long]$RngSeed = 20260823
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$legacySource = Join-Path $root 'legacy-reference\src\main\java\gregtech\worldgen\NoiseGenerator.java'
$coreClasses = Join-Path $root 'core\build\classes\java\main'
$work = Join-Path $root '.tmp\stone-layer-noise-parity'

if (-not $JavacHome) {
    $javac = (Get-Command javac -ErrorAction Stop).Source
    $java = (Get-Command java -ErrorAction Stop).Source
} else {
    $javac = Join-Path $JavacHome 'bin\javac.exe'
    $java = Join-Path $JavacHome 'bin\java.exe'
}
foreach ($required in @($legacySource, $coreClasses, $javac, $java)) {
    if (-not (Test-Path $required)) { throw "Missing prerequisite: $required" }
}

New-Item -ItemType Directory -Force -Path $work | Out-Null

# --- 1. stub the legacy class ------------------------------------------------
$source = Get-Content -LiteralPath $legacySource -Raw
# Drop everything before the class declaration (license header, package, imports).
if ($source -notmatch '(?s)(public class NoiseGenerator.*)') {
    throw 'Could not locate the NoiseGenerator class declaration in the legacy source'
}
$source = $Matches[1]
# Stub the World-dependent constructor (keep the long-seed constructor).
$worldCtor = '(?s)\tpublic NoiseGenerator\(World aWorld\) \{.*?\n\t\}'
if ($source -notmatch $worldCtor) {
    throw 'Could not locate the NoiseGenerator(World) constructor to stub'
}
$source = $source -replace $worldCtor, ''
# Fold the inner Float3 class and CELL_3D table in untouched.
$stubPath = Join-Path $work 'NoiseGenerator.java'
[IO.File]::WriteAllText($stubPath, $source, [Text.UTF8Encoding]::new($false))

# --- 2. the driver ------------------------------------------------------------
$driver = @'
/**
 * T127G task 7 (D093) parity driver: legacy NoiseGenerator (World constructor
 * stubbed by run-parity.ps1) vs core StoneLayerNoise. Compares
 * Float.floatToIntBits over fixed-RNG points; exits 1 on any mismatch.
 */
public class ParityDriver {
    public static void main(String[] args) throws Exception {
        int points = Integer.parseInt(args[0]);
        long rngSeed = Long.parseLong(args[1]);

        NoiseGenerator legacy = new NoiseGenerator(42L);
        Class<?> modernClass = Class.forName("org.gt6modern.core.worldgen.StoneLayerNoise");
        var modernCtor = modernClass.getConstructor(long.class, int.class);
        Object modern = modernCtor.newInstance(42L, 0);
        var modernGet = modernClass.getMethod("get", float.class, float.class, float.class);
        var modernIndex = modernClass.getMethod(
            "index", float.class, float.class, float.class, int.class);

        java.util.Random rnd = new java.util.Random(rngSeed);
        int mismatches = 0;
        int indexMismatches = 0;
        for (int i = 0; i < points; i++) {
            float x = rnd.nextInt(4001) - 2000;
            float y = rnd.nextInt(4001) - 2000;
            float z = rnd.nextInt(4001) - 2000;
            float a = legacy.get(x, y, z);
            float b = (Float) modernGet.invoke(modern, x, y, z);
            if (Float.floatToIntBits(a) != Float.floatToIntBits(b)) {
                if (mismatches++ < 5) {
                    System.out.println("GET MISMATCH " + x + "," + y + "," + z
                        + " legacy=" + a + " modern=" + b);
                }
            }
            // Legacy has no index helper; mirror its own mapping (L49-51):
            int legacyIndex = Math.min(7, (int) (((legacy.get(x, y, z) + 1) / 2.0F) * 8));
            int modernIdx = (Integer) modernIndex.invoke(modern, x, y, z, 8);
            if (legacyIndex != modernIdx) {
                indexMismatches++;
            }
        }
        System.out.println("checked=" + points
            + " getMismatches=" + mismatches
            + " indexMismatches=" + indexMismatches);
        if (mismatches != 0 || indexMismatches != 0) {
            System.exit(1);
        }
    }
}
'@
$driverPath = Join-Path $work 'ParityDriver.java'
[IO.File]::WriteAllText($driverPath, $driver, [Text.UTF8Encoding]::new($false))

# --- 3. compile and run -------------------------------------------------------
& $javac -encoding UTF-8 -d $work $stubPath $driverPath
if ($LASTEXITCODE -ne 0) { throw 'Parity stub compilation failed' }
& $java -cp "$work;$coreClasses" ParityDriver "$PointCount" "$RngSeed"
if ($LASTEXITCODE -ne 0) { throw 'Noise parity FAILED' }
Write-Host 'Stone-layer noise parity: PASS (legacy vs core bit-identical)'
