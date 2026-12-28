# B10 visual evidence — custom-element-cutout face crop fix (2026-12-29, D215)

## Task

B10 — public material presentation / visual-family evidence. Stage branch
`agent/captain/b10-visual-green-crop-20261229`, base `main` `1d8b02008`; **merged to main as
`803aa9c28` via PR #1051** (squash); official evidence captured at main `369d576a9` (see
`B10-VISUAL-EVIDENCE-2026-12-29.md`). Decision **D215**. Not a B10 completion claim.

## Problem

The first post-D214 evidence run (`1d8b02008` in container `gt6-visual-d214`, fresh dedicated
server world) failed at the `custom-element-cutout` control pixel assertion:

`Family custom-element-cutout scene green-dominant pixel count 4583 is outside [0, 20] in
t127h-control-custom-element-cutout-stone.png (420x360+430+150)`

The wide crop `420x360+430+150` around the ore cube also contains background terrain. On this
fresh world the foliage inside that crop is green; the stone control therefore had green pixels
even though it contains no ore overlay. The frame difference (family vs control) was still
3,721 px because the background is identical in both frames.

## Measurements

ImageMagick/PIL green-dominant rule: `G > R + 8` and `G > B + 8`.

| Frame | wide `420x360+430+150` | face `240x150+520+275` |
| --- | --- | --- |
| probe world (2026-12-28 23:2x UTC) family | 6,477 | 4,502 |
| probe world stone control | 0 | 0 |
| official world (2026-12-28 19:37 UTC) family | 11,060 | 4,502 |
| official world stone control | 4,583 (old assertion failed) | 0 |

The face-interior crop covers x 520..760, y 275..425 — the camera-facing ore face only, no
terrain. The frame difference stays 3,721 px on both worlds (wide crop; background cancels).

## Change

- `qa/run-visual-qa.sh` `custom-element-cutout` branch: green-dominant assertions now use
  `240x150+520+275` with family `500..100,000` and stone control `0..50`. The wide
  `420x360+430+150` difference assertion (`>= 200`) is unchanged.
- `VisualFamiliesManifestTest.captureLaneConsumesTheManifest`: extracts the
  `custom-element-cutout` branch and requires `'240x150+520+275'` and `green-dominant`.
- `docs/reference/DECISIONS.md` (D215), `docs/coordination/windows/B10.md`,
  `docs/coordination/CLAIMS.md` (B10 row), this report.
- No generated, registry, runtime or texture change. Manifest unchanged.

## Validation

- `node qa/verify-attestation.js` — 12/12 attested, `withdrawn: []`.
- `node qa/derive-visual-families.js --check` — fresh (12 families / 9,767 blocks / 0 skipped).
- `:neoforge:test --tests "*VisualFamiliesManifestTest"` — 7/7 pass.
- Full gate `test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in
  13m 5s, 61 actionable tasks (9 executed, 52 up-to-date). `:neoforge:test` 614 suites /
  3,173 tests, 0 failures / 0 errors (including `VisualFamiliesManifestTest` 7/7);
  `:core:test` 514 / 2,986; `:migration-tools:test` 153 / 467; `:localization-tools:test`
  2 / 3; `:neoforge:verifyPxl` 4,877 committed artifacts pixel-identical;
  `:migration-tools:verifyGeneratedArtifacts` passed.
- Final real-client evidence on merged main `369d576a9`: PASS, 12/12 families captured,
  attestation commit `369d576a9`; `custom-element-cutout` face-crop green-dominant **4,502** for
  the family frame and **0** for the stone control; frame difference 3,861 px. Recorded in
  `docs/evidence/reports/B10-VISUAL-EVIDENCE-2026-12-29.md`.

## Test reachability

- `qa/run-visual-qa.sh` custom-element-cutout branch — locked by
  `VisualFamiliesManifestTest.captureLaneConsumesTheManifest` (static coverage) and executed by
  the real-client mainline run on merged main `369d576a9` (PASS, 12/12 captured, face-crop
  green-dominant 4,502 vs stone control 0), recorded in
  `docs/evidence/reports/B10-VISUAL-EVIDENCE-2026-12-29.md`.

## Duplication / size

None. No production class changed.

## Risks / TODO

- Official 12-family evidence was regenerated on merged main `369d576a9` and committed in
  `docs/evidence/reports/B10-VISUAL-EVIDENCE-2026-12-29.md` (12/12 captured).
- Remaining placeholder rows (#416-class), #393 phase 2 and closeout remain open.
