# B10 visual-family evidence scenes — stage evidence (2026-12-28, D214)

## Task

B10 — public material presentation / visual-family evidence. Stage branch
`agent/captain/b10-visual-evidence-scenes-20261228`, base `main` `146c28f69`;
**merged to main as `de71de095` via PR #1050** (squash); final mainline evidence captured
at `369d576a9` (see `B10-VISUAL-EVIDENCE-2026-12-29.md`). Decision **D214**. Not a B10
completion claim.

## Problem on main

The tracked `docs/evidence/screenshots/visual-families-manifest.json` recorded 8 of 12 families
captured. `cross-plant`, `custom-element-cutout`, `multipart-connection` and `plain-cube` were
withdrawn under an earlier coordination ruling: the capture lane's generic scene (clear a small
area, place the representative alone, one camera) could not show each family's defining
behaviour. In addition the alphabetical `plain-cube` representative `bars_adamantium` was still
a `minecraft:block/stone` placeholder, so its frame showed a vanilla cube.
D213 (`cf2aba348`) fixed the two rendering defects behind the first two families: the opaque
material tint (`FFC8FFAA` alexandrite overlay now visible instead of dropped at alpha 0x7F) and
`render_type: minecraft:cutout` on the bedrock-indicator cross models (which previously drew an
opaque white cube).

## Change

### `qa/run-visual-qa.sh`

- The family loop clears the wider stage (`-8..8, 70..76, -3..3`, plus the optional camera
  pillar) and branches on the family name; the default single-block scene and camera
  (`tp VisualQA 2.5 71 2.5 135 30`) are unchanged for the other eight families.
- New helpers:
  - `assert_block_state` — `execute if block <pos> <block>[state]` must answer `Test passed`
    (the server-side predicate; an empty `run data get block` response could not prove it).
  - `count_pixels` / `assert_family_pixel_range` — ImageMagick `txt:-` crop counts for
    `green-dominant` (`G > R+8` and `G > B+8`), `magenta-dominant` (`R > G+20`, `B > G+10`)
    and `near-white` (all channels > 225) with a required range.
  - `assert_scene_differs_from_control` — ImageMagick difference composite against a
    same-camera control frame, cropped to the block area, counting pixels changing by more
    than 8% (minimum per family).
- Dedicated scenes and thresholds:
  - `cross-plant`: five copies in a plus at `(0,70,0)` and `(±1,70,0)`,`(0,70,±1)` on a 3×3
    `minecraft:grass_block` host at y=69 (the flower extends `BushBlock`; PLAINS flowers survive
    only on grass/mycileum, so on the plain stone stage each plant popped off). Control:
    `minecraft:stone` at the centre, captured from the raised camera `0.5 74 4.5 180 45` (a
    smooth_stone pillar at `(0,70..73,4)` holds the player at y=74). After the control the scene
    restores `(0,69,0)` to `grass_block` (the covered grass turned to dirt) before placing the
    centre plant. Asserts all five positions; diff ≥ 4,000; magenta 150–100,000; near-white
    0–4,000. The pre-D213 bug rendered ~21,520 near-white pixels in this crop.
  - `custom-element-cutout`: control `minecraft:stone` at `(0,70,0)`, same standard camera;
    after the control places the representative. Asserts the block; diff ≥ 200; green-dominant
    100–100,000 in the family frame and 0–20 in the stone control. The D213 alexandrite overlay
    is the only green-dominant content.
  - `multipart-connection`: control is a single isolated pipe at `(2,70,1)`; then places pipes at
    `(1,70,1)`, `(3,70,1)` and `minecraft:chest[facing=south]` at `(4,70,1)`; camera
    `tp VisualQA 0.5 72 8.5 180 18` (same geometry as the earlier phase-8 item-pipe capture).
    Asserts middle `[east=true,west=true]`, west end `[east=true]`, east pipe
    `[east=true,west=true]`; diff ≥ 800.
    Review round: the overall difference is also produced by the added pipes/chest if the
    client omits the arms, so the pixel proof is bound to the arms themselves. The middle
    pipe body projects to x 768..806 at rows 273..306 and the neighbour bodies lie outside
    the two 31×34 crops `31x34+737+273` (west arm gap) and `31x34+807+273` (east arm gap).
    New `pipe-yellow` mode counts `R>140, G>95, B<110, R>B+60`: the connected family frame
    must have 900–4,000 such pixels in each gap crop, while the isolated core-only control
    frame must have 0–60. Probe measurements: connected 1,054 / 1,054 yellow pixels;
    isolated control 4 / 0. A client that rendered only the pipe cores would fail these
    assertions even though the scene difference and server states would both pass.
  - `plain-cube`: control `minecraft:stone` at `(0,70,0)`, standard camera; replaces with the
    representative; asserts the block; diff ≥ 800.
- Control frames are written as `t127h-control-<family>-*.png` in the run's own screenshot
  directory; they never match the `t127h-family-*.png` publication glob, so they stay out of
  `staged_dir` and the tracked tree. Measurements are appended to
  `neoforge/build/visual-qa/report/t127h-family-scene-assertions.txt`.
- Publication rollback (review round): before the first tracked write the lane backs up the
  attestation, the manifest and every published `t127h-family-*.png` into
  `report/publish-backup/` (including previously published PNGs). `publication_active=1`
  makes the EXIT trap call `restore_publication` on any non-PASS exit until the final
  `status=passed` / `publication_committed=1` lines are written; `restore_publication`
  restores or removes the attestation and manifest and restores/removes every published
  family PNG, so a failure or interrupt cannot leave a partially published set behind.
  INT/TERM exit through traps 130/143 into the same cleanup.

### Attestation writer and verification

- The JSATT heredoc's `NOT_ATTESTABLE` set is now empty and `WITHDRAWAL_REASONS` is `{}`; the
  output records `withdrawn: []` and attests all twelve families. The filter mechanism is kept
  for a future withdrawal.
- `qa/verify-attestation-withdrawal.js` is replaced by `qa/verify-attestation.js`: it runs the
  real writer heredoc with a twelve-family report and synthetic PNGs and checks every entry's
  `status=passed`, representative, screenshot name and sha256; `withdrawn` is empty; the four
  reinstated families are present; commit is recorded.

### Manifest derivation and tests

- `qa/derive-visual-families.js`: `representativeOf(name)` keeps the first-by-name member for
  every family except `plain-cube`, where it picks the first member whose generated `cube_all`
  model's `all` texture starts with `gt6modern:` (not a `minecraft:block/*` vanilla placeholder).
  Result: `plain-cube` representative `basalt_bricks` (`gt6modern:block/legacy/stone_hosts/
  gt.stone.basalt/bricks`, fully opaque 16×16 legacy brick texture). Family membership and
  counts are unchanged (12 families / 9,767 blockstates; `plain-cube` 397).
- `docs/evidence/screenshots/visual-families-manifest.json` regenerated (`--check` fresh): only
  the `plain-cube` representative line changes; captured remains 8/12 until the evidence run.
- `VisualFamiliesManifestTest`: new `plainCubeRepresentativeIsARealTexturedCube` asserts the
  plain-cube representative resolves to a `minecraft:block/cube_all` model whose `all` texture
  is `gt6modern:*` and not `minecraft:block/*`; `captureLaneConsumesTheManifest` extracts each
  dedicated case branch separately and requires, inside every branch,
  `assert_block_state`, `assert_scene_differs_from_control` and an unpublished
  `t127h-control-` frame; the multipart branch must also contain both arm-gap crop strings
  and `pipe-yellow`. 7 tests.

## Legacy references

- None copied or changed. `BedrockIndicatorFlowerBlock.isSupportedGround` (PLAINS flowers):
  `Blocks.GRASS_BLOCK`, `Blocks.MYCELIUM` — the reason the cross-plant scene needs a grass host.

## Validation

- `node qa/verify-attestation.js` — all twelve families attested, `withdrawn: []`, sha256
  bindings match; PASS.
- `node qa/derive-visual-families.js --check` — fresh; 12 families, 9,767 blocks, 0 skipped.
- `:neoforge:test --tests "*VisualFamiliesManifestTest"` — 7/7 pass (before and after the
  review-round branch-extraction/multipart changes).
- Pre-merge real lane probe in wslc container `gt6-visual-d214` (Ubuntu 26.04,
  `gt6-builder:21-jdk-node`, Xvfb :99 + llvmpipe software GL, `:neoforge:runAcceptanceServer`
  RCON 25596 / port 25576, `qa/run-visual-qa.sh` with `GT6_VISUAL_SERVER_LOG=/root/server.log`),
  on branch tree `a17645871` + a single script copy carrying the centre-grass restore:
  - `[GT6 visual QA] PASS`, `status=passed`, `captured_families=12`
  - manifest `captureAttestation`: `recordedFamilies: 12`, `capturedFamilies: 12`; all twelve
    families `status: captured`; `withdrawn: []`
  - `t127h-family-scene-assertions.txt`:
    - cross-plant diff 6,240 px / magenta-dominant 3,089 / near-white 0
    - custom-element-cutout diff 3,721 px / green-dominant 6,477 (stone control 0)
    - multipart-connection diff 12,548 px
    - plain-cube diff 46,165 px
  - all other pre-existing lane gates (`missing model/texture`, server stack-trace scan,
    T110/T111/T112/T127 checks, phase 8/9 checks) passed in the same run.
- Review-round re-validation on a fresh server world (an earlier re-run reused a world that
  still held machinery from the prior pass and failed the pre-existing T112 blue-colour
  check; restarting the dedicated server restored the fresh-world precondition):
  `[GT6 visual QA] PASS`, `status=passed`, `publication_committed=1`, `captured_families=12`;
  cross-plant diff 6,240 / magenta 3,089 / near-white 0 (centre grass restored);
  custom-element-cutout diff 3,721 / green 6,477 vs stone control 0; multipart-connection
  diff 12,548 with arm-gap `pipe-yellow` 1,054 + 1,054 (connected) vs 4 + 0 (isolated
  core-only control); plain-cube diff 46,165.
- The probe is not committed evidence: its attestation cites the branch tree. The evidence run on
  the merged main commit in the same container follows in its own evidence commit.

### Full gate (working tree)

`test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in 15m 36s, 61 actionable
tasks (9 executed, 52 up-to-date).

- `:neoforge:test` 614 suites / 3,173 tests, 0 failures / 0 errors (including
  `VisualFamiliesManifestTest` 7/7); `:core:test` 514 / 2,986; `:migration-tools:test` 153 / 467;
  `:localization-tools:test` 2 / 3 — all 0 failures / 0 errors.
- `:neoforge:verifyPackagedData` 9,610 packaged loot tables match the declared sources;
  `:neoforge:verifyPxl` 4,877 committed artifacts pixel-identical to a fresh compile;
  `:migration-tools:verifyGeneratedArtifacts` passed.

## Test reachability

- `qa/derive-visual-families.js` `representativeOf` / `isRealPlainCube` —
  `VisualFamiliesManifestTest.plainCubeRepresentativeIsARealTexturedCube` and
  `trackedManifestIsTheExactDeterministicDerivation`.
- `qa/run-visual-qa.sh` dedicated scene branches and helpers —
  `VisualFamiliesManifestTest.captureLaneConsumesTheManifest` (static wiring) plus the
  pre-merge real lane probe above; `qa/verify-attestation.js` exercises the JSATT attestation
  writer for all twelve families.
- No Java production class was added or changed; only `VisualFamiliesManifestTest`, the two
  `qa/` Node scripts and `qa/run-visual-qa.sh`.

## Duplication

None. No production class exceeds 800 lines.

## Risks / TODO

- Committed evidence was regenerated on merged main `369d576a9` and committed: 12 published
  PNGs, `t127h-capture-attestation.json` (commit `369d576a9`, 12 passed, `withdrawn: []`),
  `visual-families-manifest.json` (`capturedFamilies: 12`) and
  `docs/evidence/reports/B10-VISUAL-EVIDENCE-2026-12-29.md`. Official measurements: cross-plant
  diff 6,799 / magenta 3,089 / near-white 0; custom-element-cutout diff 3,861 / green 4,502
  vs 0; multipart-connection diff 12,854 + arm-gap `pipe-yellow` 1,054/1,054 vs 4/0; plain-cube
  diff 46,402.
- Remaining placeholder rows (#416-class), #393 phase 2 and final closeout remain open.

## Files

- `qa/run-visual-qa.sh`, `qa/derive-visual-families.js`, `qa/verify-attestation.js` (renamed
  from `qa/verify-attestation-withdrawal.js`),
  `neoforge/src/test/java/org/gt6modern/neoforge/data/VisualFamiliesManifestTest.java`,
  `docs/evidence/screenshots/visual-families-manifest.json`,
  `docs/reference/DECISIONS.md` (D214), `docs/coordination/windows/B10.md`,
  `docs/coordination/CLAIMS.md` (B10 row), this report.
