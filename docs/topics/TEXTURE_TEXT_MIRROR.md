# Texture text mirror (TSL) — review aid, proposal

**Status:** Review-side tooling proposal. Read-only. **Not** a source-of-truth change, **not** wired
into the build, **no** package claim.
**Date:** 2026-10-30 (re-scoped to review on 2026-10-31; earlier source-of-truth framing withdrawn)
**Scope:** reading the shipped textures under `neoforge/src/main/resources/assets/gt6modern/textures/`

This document specifies a textual mirror of the shipped pixel art so that a human reviewer or an
agent can read, diff and describe a texture change without opening a binary blob. PNG stays the
shipped source of truth; the mirror is derived evidence.

## 0. Relationship to the PXL pipeline (PR #596, D191–D194)

**This proposal is largely already implemented elsewhere and should not be merged as a second
pixel-text format.**

PR #596 makes PXL the committed pixel *source* for every non-legacy texture: `neoforge/src/main/pxl/`
holds 4,855 `.pxl` text sources, `targets.tsv` maps each to the `.png` artifact it compiles to, and
`docs/reports/data/PXL-PIXEL-LOCK.tsv` locks every artifact's width, height and D192 alpha-weighted
pixel digest. The decisions are D191 (PXL is the source, PNG is the artifact), D192 (alpha-weighted
equivalence), D193 (sources beside artifacts, `.mcmeta` outside PXL) and D194 (the lock table's
carrier and the drift policy), with the plan in
`docs/PLANS/TEXEL-PXL-ASSET-PIPELINE-2026-11-18.md`.

Consequences for this document:

- the "readable text form of a texture" it proposes exists as `.pxl` for every texture PXL owns,
  and a change to those pixels is reviewed as a text diff in the `.pxl` plus a one-row diff in the
  lock table — which is the review property this document is after;
- the only textures without a PXL source are the frozen `textures/**/legacy/**` import, which is a
  byte-locked external reference set and out of scope for either format;
- every number in §1 and §4 is a snapshot at `0d8c76109` and changes after #596 lands (the
  `material_family` dedup alone takes 11,644 files down to 745 artifacts, and 4,855 `.pxl` sources
  are added).

If the PXL pipeline lands first, this document should be recorded as **superseded** rather than
kept as a competing spec; if it is kept, it must be re-scoped to the legacy set and to describing
how to read a `.pxl` diff, not to defining a second mirror format.

---

## 1. Why: measured baseline

Figures below were measured read-only in a review checkout at `0d8c76109` (2026-10-30).

| Fact | Value |
|---|---|
| Shipped PNGs (main resources) | **16,777** |
| Distinct bitmaps among them | **3,323 (80.2% of files are byte duplicates)** |
| 16×16 share | **97.2%** (16,374 / 16,849) |
| Single-colour images | 5,289 files drawn from only **57** colours |
| `.mcmeta` files | 394, 1:1 with a PNG, zero orphans |
| Subtree duplication | `item/material_family` 8,610 → **453**; `block/material_family` 3,034 → **85**; `block/machine` 2,554 → 621 |

The review problem is not the pixels, it is the medium: a texture review today means "PNG replaced,
binary", and in the pinned subtrees it also means several byte assertions moving at once
(`SpecializedCoverAssetLockTest.java:145-183`, `BookshelfAssetsTest.java:15-72`,
`VanillaCensusLedgerGuardTest.java:492-624`). Reviewers cannot see *what* changed, only *that* a
hash changed. `ASSET_PROVENANCE.md` (2,873 lines, 2,122 SHA rows) has the same shape: it records
identity, not appearance.

Two changes currently in flight make this acute: the multiblock directory rename (#544, hundreds of
PNG paths) and the provenance path repair (#539, 476 rows rewritten).

---

## 2. Mirror contract

| # | Rule |
|---|---|
| **M1** | **Pixel-identical round trip.** Re-rendering the mirror must produce pixel-for-pixel the same image as the PNG it mirrors (decoded ARGB compare). A mirror that is merely "similar" is useless for review. |
| **M2** | **Read-only, and it writes nowhere near the build.** Output goes to `docs/reports/` or outside the repository. It never lands in `src/main/resources` or `src/generated`. |
| **M3** | **Not wired into Gradle or CI.** No `check` dependency, no datagen provider, no verify task. If it ever needs one, that is a separate decision, not this. |
| **M4** | **Regenerable from any working-tree snapshot.** No state, no cache, no committed truth. Deleting the mirror costs nothing. |
| **M5** | **Neutral shape only.** The mirror encodes geometry and luminance, never material colour (see §4). |

A corollary of M2: the mirror must not add files under the resource roots, otherwise
`ResourcePathLowercaseTest` and the datagen `HashCache` purge treat it as a shipped asset and the
change stops being a review aid.

---

## 3. Mirror vocabulary

Four file kinds, deliberately small.

```yaml
# palette — named colour slots (never positional)
kind: palette
id: form/neutral
colors:
  ".": "00000000"    # transparent
  k:   "3A1E12"
  m:   "8C4A2F"
  l:   "B87333"
```

```yaml
# sprite — layers of drawing ops
kind: sprite
id: form/plate
size: 16x16
palette: form/neutral
encoding: char          # char (<=62 colours) | index (<=256 colours); one per file, never mixed
layers:
  - name: base
    ops:
      - fill: "."
      - rect: 1,1,14,14, m
      - rect: 2,2,12,12, l
      - mirror: x
  - name: shading
    blend: multiply     # normal | multiply | mask
    ops:
      - rect: 1,1,14,1, k
      - grid:           # explicit rows where the shape is irregular
          - "................"
          - "..k..........k.."
```

```yaml
# variant — a patch over a sprite, so 41 families share one definition
kind: variant
id: form/plate@variant
extends: form/plate
patch:
  - layer: shading          # same name -> ops replaced
    ops:
      - pixel: 3,3, hi
  - layer: highlight        # new name -> layer appended
    ops:
      - pixel: 4,4, hi
```

```
# bindings.tsv — path <- definition (one row per shipped file)
texture_path                                       description
item/material_family/copper/bolt.png               form/bolt
item/material_family/iron/bolt.png                 form/bolt
```

Ops (v0, eight): `fill`, `rect`, `pixel`, `line`, `grid`, `mirror`, `stamp`, `erase`.

**No anti-aliasing.** Every op is pixel-exact. Measured partial-alpha share is 0% for `armor` and
`gui`, 0.2% for `block/machine`; the only genuinely translucent subtree is `block/fluid/source`
(80.6%), which is a gradient and needs no geometric coverage.

Layer blending is limited to `normal` (integer src-over), `multiply` and `mask` — enough to express
every layer relationship found in the shipped art, and each additional blend mode widens the surface
where the mirror could silently stop matching the PNG.

---

## 4. Why the mirror must not carry material colour

Measured current state (2026-10-30):

| Fact | Value |
|---|---|
| Generated **item** models carrying `tintindex` | **0 / 12,950** |
| Generated **block** models carrying `tintindex` | 215 / 10,366 |
| Example item model | `models/item/form_bolt.json` uses `neoforge:item_layers` with a **fixed** `"color": "FFD8D8D8"` on layer 0 |
| Material colour source of truth | `CompleteMaterialAppearance`, which resolves `textureSet` + ARGB by parsing the pinned legacy `MT.java` factories at runtime |
| Colour handlers | `Gt6Client.java:48-53` (pipeline, F04, mass storage) |

Textures are **neutral shape masks**; colour is applied outside them. If the mirror baked material
colour into a palette, it would show a reviewer a colour that the game does not render, and it would
create a second source of truth for material colour. The mirror therefore mirrors the mask, exactly.

---

## 5. Decoder requirement

The mirror generator must read every shipped PNG, so it must not be Pillow-based: 12 files in
`block/fluid/source` carry `zTXt` + `iCCP` and a PIL survey failed to decode 10 of them, while Java
`ImageIO` decodes **255 / 255** (`aerotheum.png` = 16×512 = 32 frames) and .NET agrees. See #543.

Practical consequence: whatever generates the mirror must be validated against those 12 files before
its output is trusted, or the mirror will silently omit part of the fluid subtree.

---

## 6. What review gets

- **Diffable appearance.** A one-pixel change is a one-character diff in a `grid:` row, on a named
  layer, at a known coordinate — instead of "binary file differs".
- **Coordinate addressing.** A reviewer can say `form/plate`, layer `shading`, `pixel 3,3` and be
  understood, instead of describing where a pixel is by eye.
- **Deduplicated reading.** 16,777 files collapse to 3,323 definitions; reviewing `bolt` once covers
  every family that binds it.
- **Cheap cross-checking of asset batches.** The in-flight #544 (path renames) and #539 (ledger
  rewrites) move hundreds of files and rows without changing a single pixel; the mirror is what lets a
  reviewer confirm "pixels unchanged" instead of assuming it.

---

## 7. Non-goals

- **The mirror is not the source of truth.** PNG stays authoritative; no file in `src/**` changes.
- **No build integration.** No Gradle task, no datagen provider, no CI gate (M3).
- **No ledger or test changes.** `ASSET_PROVENANCE.md`, `SpecializedCoverAssetLockTest`,
  `BookshelfAssetsTest`, `VanillaCensusLedgerGuardTest` and the byte-equality rule all stay as they
  are.
- **No legacy-asset changes.** Nothing is removed, renamed or re-encoded.
- **No package claim.** This is review evidence, not a delivery package; it does not enter
  `docs/COORDINATION/CLAIMS.md`.
- **No GUI layout description.** Screen geometry is locked by `verifyMachineUiExtractionGate`
  (`neoforge/build.gradle:304-360`) and the extraction rule in `docs/topics/UI_COMPONENT_AUDIT.md`.

---

## 8. Appendix — what it would cost if text ever became the source of truth

Not adopted. Recorded so this document cannot be mistaken for an implementation proposal.

| # | Would need | Why it is not free |
|---|---|---|
| R1 | Text as the shipped source, PNG as a product | `AGENTS.md` asset rules, every asset batch's review shape |
| R2 | `ASSET_PROVENANCE.md` subject changes from "imported bytes" to "definition + output hash" | 2,122 rows; collides with the in-flight #539 rewrite |
| R3 | Equivalence redefined as pixel equality instead of SHA-256 | all byte-lock tests change meaning; re-encoding is **not** byte-stable (6/6 sampled legacy PNGs changed SHA on round trip while pixels were identical, because `pHYs`/`tIME`/`bKGD`/`iCCP` are dropped and `IDAT` is re-deflated) |
| R4 | `generate`/`verify` task pair wired into `check` | breaks the "no build integration" claim and adds a gate every later package must satisfy |
| R5 | Legacy PNGs leave `src/main/resources` | provenance narrative, decoder edge cases, one-off review churn |
| R6 | Change cost moves from "edit PNG + tests + ledger" to "edit definition" | different review skill, different failure modes |

If that path is ever chosen it needs its own decision record and its own delivery package; this
document deliberately ends before it.

---

## 9. Open items

| # | Question |
|---|---|
| O1 | Where does the mirror live: committed under `docs/reports/`, or generated on demand and never committed? |
| O2 | First scope: the 522 distinct bitmaps of batch-0 subtrees (`item/material_family` + `block/material_family`), which no in-flight PR touches, or a smaller sample first? |
| O3 | Does the mirror need to cover `block/fluid/source` frame strips in v1, or start at the static sprites? |
