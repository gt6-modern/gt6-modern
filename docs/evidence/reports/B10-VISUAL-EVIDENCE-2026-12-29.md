# B10 visual-family evidence — official real-client run (2026-12-29)

## Task

B10 — public material presentation / visual-family evidence. Records the real-client capture
lane run on **main `369d576a902675a2c11f7a4d0ab9bfb9e48db558`** (contains D213 `cf2aba348`,
D214 `de71de095` and D215 `803aa9c28`). This is the evidence run the D214 and D215 stage
reports marked as pending; D214 and D215 were not claiming B10 complete.

## Environment and input

- wslc container `gt6-visual-d214` (`gt6-builder:21-jdk-node`, Ubuntu 26.04, JDK 21, Node).
- Xvfb `:99` 1280×720 with openbox + `scrot`; Mesa llvmpipe software GL
  (`LIBGL_ALWAYS_SOFTWARE=1`, `GALLIUM_DRIVER=llvmpipe`).
- Dedicated server `:neoforge:runAcceptanceServer` (RCON 25596, game port 25576,
  `GT6_VISUAL_SERVER_LOG=/root/server.log`), started on a **fresh world** (server root wiped
  before start).
- Tree: `git archive` of main `369d576a9`; the container's `git rev-parse HEAD` hook reports
  that commit. `bash qa/run-visual-qa.sh` → `[GT6 visual QA] PASS`.

## Result

- `t127h-family-scene-assertions.txt` / `summary.txt`:
  `capture_attestation=.../t127h-capture-attestation.json`, `captured_families=12`,
  `status=passed`, `publication_committed=1`.
- `docs/evidence/screenshots/t127h-capture-attestation.json`:
  `commit = 369d576a902675a2c11f7a4d0ab9bfb9e48db558`, 12 family entries all
  `status = passed`, `withdrawn = []`; every published PNG sha256 matches its entry.
- `docs/evidence/screenshots/visual-families-manifest.json`:
  `captureAttestation = {commit: 369d576a9…, recordedFamilies: 12, capturedFamilies: 12}`;
  all 12 families `status: captured`; `node qa/derive-visual-families.js --check` →
  `fresh: manifest matches the deterministic derivation` (12 families / 9,767 blocks / 0
  skipped).

## Published family evidence

| Family | Representative | Screenshot | Published PNG sha256 |
| --- | --- | --- | --- |
| `cross-plant` | `bedrock_indicator_alpine_catchfly` | `t127h-family-cross-plant.png` | `57ae1f5654cd12a3ec7be0232edb60d1a7d6623ec6b29e7e8b39d6615a9152df` |
| `custom-element-cutout` | `alexandrite_ore` | `t127h-family-custom-element-cutout.png` | `f53c4202fe8a8ee24f6e777896b035521c71c2627120c1e015d05c84f3272ef1` |
| `liquid-fallback` | `gas_natural_gas` | `t127h-family-liquid-fallback.png` | `92d0d0c2f19e700965ca89cc8f69335606e284bff99ebcf4b8ad3c1af4d2f7d2` |
| `low-tinted-table` | `machine/placeable/1850` | `t127h-family-low-tinted-table.png` | `3314f0229da6df3f001d12e5a273bcd0b6f71219f0376e1ad9bed61f6cfa2527` |
| `machine-oriented` | `asphalt_slab` | `t127h-family-machine-oriented.png` | `8111719db6f2299dad7623666bb27704836dcc074fd447c123105125e5227947` |
| `multi-variant` | `fluid_spring` | `t127h-family-multi-variant.png` | `75ea5cc702ce4c88d40996fddd61012217772ad9a8d0cfb2c0c93ebe54e929c2` |
| `multipart-connection` | `brass_item_pipe` | `t127h-family-multipart-connection.png` | `446f297292e8f1606be8c06675fe17dae8e2a3d2d2eead4630e883be5ecad788` |
| `plain-cube` | `basalt_bricks` | `t127h-family-plain-cube.png` | `5d5396826e0243599398326907a4c4b8af701d9dcf540e3e55143158589909a8` |
| `rotatable-pillar` | `bale_crop` | `t127h-family-rotatable-pillar.png` | `90cde72dbccf7f521e3c39d3263a8419c0eda3f20f1e7475fe85b3f3803edd68` |
| `single-variant` | `machine/boiler_tank/1200` | `t127h-family-single-variant.png` | `0819c8f998e49782bdb1e9f5d26884d6d14c1e8280242d0cf4631da5acf2077c` |
| `top-bottom-side` | `fluid_spring_indicator_grass` | `t127h-family-top-bottom-side.png` | `e1ec94d2ae3a1b28f308118735c544029ec2f3cf078a6d280a0c837ce9519d98` |
| `translucent-elements` | `machine/portal/32000` | `t127h-family-translucent-elements.png` | `2cb6feadc1d92418093b6a4e5dc9260eebabc2cc6df984e8e4dc6cdd1968220e` |

## Dedicated-scene measurements (from `t127h-family-scene-assertions.txt`)

- `cross-plant`: diff over solid control 6,799 px; magenta-dominant 3,089; near-white 0
  (crop `620x420+330+110`). Five plants in a plus on the 3×3 grass host; centre grass restored
  before the frame.
- `custom-element-cutout`: frame difference 3,861 px (wide `420x360+430+150`); face crop
  `240x150+520+275`: green-dominant **4,502** for the alexandrite ore frame, **0** for the
  stone control (D215).
- `multipart-connection`: frame difference 12,854 px; arm-gap `pipe-yellow` pixels
  **1,054 / 1,054** (west/east gaps) in the connected frame vs **4 / 0** in the isolated
  core-only control. Server states asserted `[east=true,west=true]` on the middle and east
  pipes and `[east=true]` on the west end.
- `plain-cube`: frame difference 46,402 px against the `minecraft:stone` control; the
  representative `basalt_bricks` renders its dark legacy brick texture.

## Visual review of the four reinstated families

- `cross-plant`: five magenta alpine-catchfly crosses in a plus cluster on a green 3×3 grass
  patch; alpha-cutout silhouette with no opaque white cube (the pre-D213 defect).
- `custom-element-cutout`: stone cube with visible green alexandrite ore speckles over the
  host texture (the overlay was invisible before the D213 opaque tint).
- `multipart-connection`: three brass pipes in a continuous connected row terminating at a
  chest, with the server-owned connection states asserted.
- `plain-cube`: opaque dark `basalt_bricks` cube, not the vanilla stone placeholder.

The other eight families were re-captured by the same run and their PNGs/hashes refreshed in
the attestation and manifest.

## Other lane gates in the same run

- Client log scanned for missing GT6 Modern models/textures — none.
- Server log scanned for stack traces through `gt6modern` — none.
- T110/T111/T112/T127 checks, phase 8 fluid/item connections, phase 9 cover/shutter visual
  checks and the `server_gt6_stack_trace_scan` all recorded `passed` in `summary.txt`.

## Operational note

The visual lane assumes a fresh server world. An earlier attempt on a world reused from a
previous run failed the pre-existing T112 blue-colour check because machinery left by the
prior run occluded that camera; restarting the dedicated server on a clean world restored the
documented precondition. The lane script was not changed for this; D214's publication
rollback did restore the tracked evidence on the failed run.

## Files

- `docs/evidence/screenshots/` — 12 published `t127h-family-<family>.png` screenshots
- `docs/evidence/screenshots/t127h-capture-attestation.json`
- `docs/evidence/screenshots/visual-families-manifest.json`
- this report; D214/D215 stage reports updated to point at this run.
