# GT6 Modern World-Generation QA

## Purpose

World-generation review must not require a player to mine every block. T102
therefore produces authoritative fixed-seed statistics, while Amulet provides
an optional human-readable 3D/slice view of the same disposable test world.

Amulet is auxiliary evidence only. Its own documentation warns about incomplete
block translations, and editor compatibility must not become a prerequisite for
the server or mod.

## Authoritative automated report

For every pinned seed/config pair, generate a fresh bounded Overworld region and
export JSON and CSV containing at least:

- Minecraft and GT6 Modern versions, seed and worldgen configuration digest;
- generated chunk bounds and elapsed/chunk-time samples;
- block counts for every GT6-owned normal/deepslate Copper, Iron, Gold and Tin
  identity, plus all six vanilla Overworld Copper/Iron/Gold ore identities and
  Nether Gold Ore if unexpectedly present; replacement mode also tracks Raw
  Copper and Raw Iron Blocks from Minecraft's separate noise veins;
- counts split into signed-Y bands and relevant biome IDs;
- candidate-region/vein identity derived from seed and region coordinates;
- an unmodified vanilla baseline and a separate GT6 replacement mode using the
  same bounds; the latter must report zero vanilla Overworld Copper/Iron/Gold
  ore blocks in freshly generated test chunks;
- a deterministic digest so a repeated run can be compared exactly.

The automated lane must not depend on an Amulet GUI or paid installation. It may
use a separately pinned read-only world library only after its 1.21.1 behavior
is verified; otherwise it reads the Java Anvil/NBT copy through a project-owned
scanner or exports equivalent server-side evidence.

## T102 automated implementation

Run from the Linux build container:

```bash
bash qa/run-worldgen-audit.sh
```

The script creates two isolated fresh worlds and never reads or modifies the
player/server world. It generates the complete bounded chunk set before a
second pass scans final block state, avoiding observations that can be changed
later by neighbouring chunk features. The production mod registers the scanner
listener only when `GT6_WORLDGEN_AUDIT_MODE` is explicitly present. Each run
writes:

- `summary.json`: schema/version/seed/configuration, exact digest, invariants,
  tracked totals, combined block/Y/biome buckets and timing samples;
- `counts.csv`: stable non-zero block/Y/biome buckets;
- `chunk-timings.csv`: generation and scan time for every bounded chunk;
- `world.sha256`: a post-stop digest of the disposable world files.

The combined report is under
`neoforge/build/worldgen-audit/report/summary.json`, with a Chinese summary and
baseline CSV copies beside it. The default seed is `602214076000`; X/Z chunk
bounds are 64-76 (169 chunks), build height is -64 through 319 and Y bands are
32 blocks wide.

T102 observed that fresh vanilla worlds can differ by a few ore blocks at
feature-overlap edges despite identical seed/configuration. The two accepted
baseline runs counted 47,499 and 47,489 tracked blocks: 10 blocks of total
drift (about 0.0211%) and a maximum block/Y/biome bucket difference of 5. Both
exact digests are retained. Baseline acceptance therefore uses strict bounded
distribution drift; it does not mislabel upstream vanilla overlap ordering as
GT6 output. GT6's own planner has the stronger rule: reversed chunk traversal
must produce exactly the same digest, count buckets and vein identities.

## Driver contract regression

Issue #187 adds a lightweight contract gate for the Bash and PowerShell audit
drivers:

```bash
bash qa/test-worldgen-audit-driver-contract.sh
```

The gate executes both production drivers against the same complete summary,
surface-rock and CSV fixtures. A fake Gradle boundary supplies only the
otherwise expensive disposable-world/server artifacts; configuration text,
SHA-256 binding, classification, tolerance comparison, rejection and combined
report output all remain the real driver paths. The test requires `bash`,
`perl`, `pwsh` and `sha256sum`; CI checks each executable explicitly and fails
rather than skipping the contract.

The 42 assertions cover zero drift; vanilla bucket and block-total tolerances
while their absolute minima dominate; non-integral relative allowances and
their ceiling boundaries; exact-boundary acceptance and one-past rejection;
strict zero drift in replacement mode; a block appearing only in the second
run; equal-but-wrong and unequal configuration digests; byte-exact Overworld,
Nether and End configuration text/digests; and unsupported dimensions. The
configuration text used by a successful audit is recorded in the combined
`summary.json` beside its digest.

The 2026-09-08 remote validation ran the Bash driver with GNU Bash
5.1.16(1)-release on x86_64 Linux and the PowerShell driver with PowerShell
7.6.5/Linux. All 42 assertions passed. Six
mutations applied only to disposable copies were rejected by the revised
matrix: fixed rather than relative bucket/block allowances, floor rather than
ceiling, removal of the expected configuration binding, and leaking baseline
tolerance into replacement mode. Two further mutations lowering the absolute
minimum from 16 to 15 and from 32 to 31 were also rejected. Every mutant's
unchanged replacement control passed, so infrastructure failures were not
counted as kills.

This contract run does not generate or scan a real Minecraft world and does not
replace the full worldgen audit commands above. It verifies the comparison and
configuration drivers only.

## T103 replacement result

Run the activated replacement gate with:

```bash
GT6_WORLDGEN_AUDIT_MODE=gt6_replacement bash qa/run-worldgen-audit.sh
```

Replacement mode requires zero of the six vanilla Overworld Copper/Iron/Gold
ore IDs, zero Raw Copper/Raw Iron Blocks from `OreVeinifier`, non-zero GT6 ore,
at least one deterministic GT6 vein identity and exact equality across both
runs. The QA lane fixes Minecraft's `max.bg.threads` to 1 for reproducibility;
this does not lower the Docker builder's 16-CPU/32-GiB limit or normal build
parallelism.

Seed `602214076000`, chunks X/Z 64-76 and Y -64..319 passed twice with:

- exact digest `8e6f8f140aa950a3e18064d6678299b2a832c1bfeef31217e45cfef4853a9850`;
- 70,691 GT6-owned ore blocks and 25 vein identities;
- zero tracked vanilla ore/noise-vein raw blocks;
- zero total and block/Y/biome bucket drift;
- generation plus scan about 14.40 s and 14.37 s; maximum chunk samples below
  1.53 s.

The detailed committed result is `docs/archive/reports/WORLDGEN_T103_REPORT.zh_CN.md`.

## Amulet visual lane

As of the 2026-08-17 review, current Amulet 0.10 releases require a purchased
licence. Release 0.10.60 also includes a specific fix for BlockEntity corruption
in mod blocks. The official repository describes builds before 0.10.45 as
legacy downloads; 0.10.44 is therefore only a read-only compatibility candidate
until it successfully opens an actual GT6 Modern 1.21.1 copy.

The lane is:

1. Stop generation activity and create a distinct test-world snapshot; never
   point Amulet at the authoritative server directory.
2. Record the snapshot hash and make the filesystem copy read-only where the
   platform permits.
3. Open the copy with the exact recorded Amulet version. Do not press Save and
   do not run conversion, replacement or chunk-deletion operations.
4. Load a Java resource-pack directory assembled from GT6 Modern generated
   models/textures so every enabled normal/deepslate Copper, Iron, Gold and Tin
   identity is visually distinct. Record any custom-block mapping required by
   the tested Amulet version.
5. Inspect horizontal slices at each report Y band and vertical cuts through
   selected deterministic GT6 regions. Capture coordinates, palette/identity
   information and screenshots.
6. Close without saving, hash the copy again and require an exact match.

## Compatibility acceptance

- The Java 1.21.1 copy opens without red/unloadable generated chunks.
- Negative-Y sections down to the vanilla Overworld floor remain visible.
- Every enabled GT6-owned normal/deepslate Copper, Iron, Gold and Tin block
  remains a distinct non-air identity and its supplied resource-pack model is
  visible.
- Vanilla Overworld Copper, Iron and Gold ore blocks have a count of zero in
  freshly generated replacement-mode test chunks; Nether Gold remains present
  only where vanilla Nether generation would normally place it.
- Amulet does not write to the copied world during acceptance.
- Visual slices agree with the independent JSON/CSV report at sampled
  coordinates. A disagreement fails the visual lane but does not rewrite the
  authoritative report.

## Deferred visual deliverables

T103 completed both real replacement reports and static generated-resource
coverage for all eight ore identities. The owner deferred art/editor review;
Amulet was not run and no editor-open/save claim is made. A later authorized
visual pass may assemble a distinct resource-pack view and disposable read-only
world copy. No Amulet binary, licence or third-party package is vendored into
this repository.

## Upstream references

- <https://github.com/Amulet-Team/Amulet-Map-Editor>
- <https://github.com/Amulet-Team/Amulet-Map-Editor/releases/tag/0.10.60>
- <https://github.com/Amulet-Team/Amulet-Map-Editor/tree/0.10.44>
- <https://www.amuletmc.com/python>
- <https://www.amuletmc.com/readme>
