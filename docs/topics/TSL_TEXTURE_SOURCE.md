# TSL — Texel Source Language (proposal, spec v0)

**Status:** Proposal for Owner ruling. No implementation, no asset change, no generator exists.
**Date:** 2026-10-30 (P6/P7 rulings added 2026-10-31)
**Scope:** all shipped texture assets under `neoforge/src/main/resources/assets/gt6modern/textures/`

This document specifies a textual source representation for GT6 Modern's pixel art. PNG stops
being the source of truth and becomes a build product. It does not change any machine, recipe,
worldgen or GUI behaviour.

---

## 1. Why: measured baseline

All figures below were measured read-only in a review checkout at `0d8c76109` (2026-10-30).

| Fact | Value |
|---|---|
| Shipped PNGs (main resources) | **16,777** |
| Generated PNGs (`src/generated`) | 72 |
| Distinct bitmaps among all shipped PNGs | **3,323 (80.2% of files are byte duplicates)** |
| Non-PNG image formats | none |
| 16×16 share | **97.2%** (16,374 / 16,849) |
| `.mcmeta` files | 394, 1:1 with a PNG, zero orphans (350 `frametime`-only, 44 explicit ping-pong `frames`, `interpolate` never used) |
| Files with partial alpha (`0<alpha<255`) | 6.5% overall; `block/fluid/source` **80.6%**, `block/machine` 0.2%, `armor`/`gui` 0% |
| Single-colour images | 5,289 files drawn from only **57** colours |

Per-subtree duplication:

| Subtree | Files | Distinct bitmaps | Median colours |
|---|---|---|---|
| `item/material_family` | 8,610 | **453** | 6 |
| `block/material_family` | 3,034 | **85** | 1 |
| `block/machine` | 2,554 | 621 | 65 |
| `item/legacy` | 1,503 | 1,427 | 40 |
| `block/legacy` | 529 | ~480 | 21 |
| `block/fluid/source` | 247 | 196 | 38 |
| `armor` | 24 | — | 5 |
| `gui` | 3 | 3 | 7 |

The duplication is structural, not accidental: `bolt.png` is byte-identical across texture sets, and
the material families differ only by their bound texture-set directory and (later) their colour.

The cost today is not the pixels; it is that **any** change to a texture is a change to a binary
blob, and in the pinned subtrees a change to binary blobs pinned by byte assertions
(`SpecializedCoverAssetLockTest.java:145-183`, `BookshelfAssetsTest.java:15-72`,
`VanillaCensusLedgerGuardTest.java:492-624`).

---

## 2. Decisions (P1–P7, all accepted)

| # | Decision |
|---|---|
| **P1** | Equivalence is defined as **pixel equality** (decoded ARGB), not byte equality. |
| **P2** | Legacy-imported PNGs are removed from `src/main/resources` in batches as generated replacements land; `legacy-reference` stays read-only reference. |
| **P3** | **No mixed encodings inside one file.** A file declares exactly one representation (`char` or `index`, §5.2); a file never mixes them. |
| **P4** | All colour arithmetic is **integer fixed-point**. No floating point, no RNG, in any part of the pipeline. |
| **P5** | Generated PNGs are **committed to git** and act as a build cache; rendering is skipped when the cache key matches (§12). |
| **P6** | **TSL does not bake material colour.** Textures stay neutral shape masks; material colour remains owned by `CompleteMaterialAppearance` and is applied through the existing model `color` / `tintindex` channel (§7). |
| **P7** | `manifest.tsv` **is committed to git** alongside the PNGs, as the auditable pixel-equality baseline (§12.6). |

P1 is forced by measurement: re-encoding 6 sampled legacy PNGs through `ImageIO` produced 6/6
different SHA-256 values with identical pixels, because the originals carry `pHYs`/`tIME`/`bKGD`
(and `zTXt`/`iCCP` for fluids) and `ImageIO` drops ancillary chunks and re-deflates `IDAT`.
A byte-equality acceptance rule makes any textual source impossible.

---

## 3. Mental model: HTML + CSS + build output

| Web | TSL | Purpose |
|---|---|---|
| DOM structure | `sprite` `layers` / `ops` | shape, authored once |
| CSS custom properties | named `palette` slots (`m`, `l`, `hi`) | colour identity, swappable |
| Themes / skins | derived palettes (`hue`, `saturate`, `remap`) | whole-image tonal change |
| Cascade / overrides | `extends` + `patch` | one base, N variants |
| Selectors | `bindings.tsv` | path ← definition × palette |
| Build output | PNG + `.mcmeta` | what Minecraft loads |

---

## 4. Repository layout

The source tree is a sibling of the resource roots, so it never ships:

```
neoforge/texture-src/
  palettes/metal/copper.tsl
  sprites/form/plate.tsl
  variants/form/plate@copper.tsl        # optional; trivial variants live in bindings
  bindings/material_family.tsv
  manifest.tsv                          # committed build cache (P7, §12)
neoforge/src/generated/resources/assets/gt6modern/textures/...   # build product
```

Generated PNGs **must** be written through a `DataProvider` using `CachedOutput.writeIfNeeded`.
Raw `Files.write` into `src/generated` is unsafe: `FormIconAssetsProvider.java:37-40` records that
the datagen `HashCache` purge deletes untracked files under the generated root.

---

## 5. Language

### 5.1 `palette`

```yaml
kind: palette
id: metal/copper
colors:
  ".": "00000000"    # transparent
  k:   "3A1E12"
  m:   "8C4A2F"
  l:   "B87333"
  hi:  "E0A070"
```

Values are `RRGGBB` or `RRGGBBAA`. Slots are semantic, never positional, so a palette can be
replaced without touching any shape.

Derived palettes carry the tonal transforms:

```yaml
kind: palette
id: metal/copper.warm
derives: metal/copper
transform:
  - hue: 12            # integer degrees, HSV rotation
  - saturate: 1150     # per-mille, integer
  - brightness: -8     # integer offset, -255..255
  - remap: { hi: "FFF2D0" }   # applied last, highest priority
```

### 5.2 `sprite`

```yaml
kind: sprite
id: form/plate
size: 16x16
palette: neutral
encoding: char          # char (<=62 colours) | index (<=256 colours), never mixed
frames: 1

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
      - line: 2,2, 13,13, k

  - name: detail
    ops:
      - grid:
          - "................"
          - "..k..........k.."
```

`encoding: index` uses two-digit decimal slots, e.g. `grid: ["[00][00][12]..."]`, for the 19.2%
of images with 65–256 colours (`block/machine` median 65).

### 5.3 Op vocabulary (v0, deliberately eight ops)

| Op | Semantics |
|---|---|
| `fill: C` | fill the whole layer |
| `rect: x,y,w,h,C` | axis-aligned rectangle, half-open on the far edge |
| `pixel: x,y,C` | single pixel |
| `line: x1,y1,x2,y2,C` | Bresenham, both endpoints inclusive |
| `grid: [rows]` | explicit pixel rows, same colour-slot syntax as the file encoding |
| `mirror: x \| y` | mirror already-drawn content onto the other half |
| `stamp: <sprite>@x,y` | composite another sprite's opaque pixels |
| `erase: rect/…` | clear to transparent |

No anti-aliasing, ever. Every op is pixel-exact; `rect` and `line` have no half-covered pixels.
This is a hard rule, not a preference: measured partial-alpha share is 0% for `armor` and `gui`
and 0.2% for `block/machine`, and a half-transparent outline both breaks the hard-edged style and
mixes incorrectly with the model tint applied at render time.

### 5.4 `variant`

```yaml
kind: variant
id: form/plate@copper
extends: form/plate
palette: metal/copper
patch:
  - layer: shading          # same name -> ops replaced
    ops:
      - rect: 1,1,14,1, k
      - pixel: 3,3, hi
  - layer: highlight        # new name -> layer appended
    blend: normal
    ops:
      - pixel: 4,4, hi
```

Patch semantics are exactly two rules: **same layer name replaces that layer's ops**, **new layer
name appends a layer**. No attribute-level deep merge — deep merging makes the resulting diff
unpredictable, which defeats the purpose.

### 5.5 `bindings.tsv`

```
texture_path                            description   palette   tint
block/material_family/copper/plate      form/plate    neutral   model
block/material_family/iron/plate        form/plate    neutral   model
item/material_family/copper/bolt        form/bolt     neutral   model
```

Loaded with the existing strict TSV loader discipline (`core/.../catalog/TsvCatalogLoader.java:37-67`:
exact header, strict field count, fail closed).

### 5.6 Frames

`frames: N` + `frametime` + `pingpong` generate the `.mcmeta` alongside the PNG, removing the 394
separate files. A single variable `f` (frame index) may appear in coordinates, so a shifting fluid
gradient is one line instead of 32 copies.

---

## 6. Rendering and determinism

- Layers composite bottom-up. `normal` = integer src-over; `multiply` = RGB product with alpha taken
  from source; `mask` = alpha only. `screen`/`overlay`/`softlight` are deliberately absent: no
  shipped texture shows a need, and each one widens the pixel-equality surface.
- Colour math: HSV in integers, `saturate`/`brightness` in per-mille/integers, `remap` last.
- PNG encoder: fixed deflate parameters, no `pHYs`/`tIME`/`bKGD`/`iCCP` ancillary chunks. Output SHA
  is pinned in a manifest and re-checked by the verify task, so the generator itself is covered.

---

## 7. Material colour stays outside the texture (P6)

Measured current state (2026-10-30):

| Fact | Value |
|---|---|
| Generated **item** models carrying `tintindex` | **0 / 12,950** |
| Generated **block** models carrying `tintindex` | 215 / 10,366 |
| Example item model | `models/item/form_bolt.json` uses `neoforge:item_layers` with a **fixed** `"color": "FFD8D8D8"` on layer 0 |
| Material appearance source | `CompleteMaterialAppearance` resolves `textureSet` + ARGB by parsing the pinned legacy `MT.java` factories at runtime |
| Colour handlers registered | `Gt6Client.java:48-53` (pipeline, F04, mass storage) |

Textures are therefore **neutral shape masks**; colour is applied outside the texture (block
`tintindex` + handler where it exists, a constant multiplier for form items, and per-material
colour still deferred per the recorded D-series placeholders).

**P6 (accepted):** TSL stores shape and neutral luminance only and does **not** bake material
colour. Baking colour into a per-material palette would duplicate what `CompleteMaterialAppearance`
already computes from legacy source, create a second source of truth for material colour, and
multiply against the model-side `color`/`tintindex` channel to produce a colour shift that does not
exist today.

---

## 8. Migration (`png2tsl`, one-shot)

1. Decode every shipped PNG; group by bytes -> 3,323 groups.
2. Per group: extract the palette; single-colour images collapse to `fill:`; ≤62 colours emit
   `encoding: char`, otherwise `encoding: index`.
3. Identical-byte groups become one `sprite` plus N binding rows (`bolt.png` -> 1 definition, N rows).
4. Names derive mechanically from the directory structure (`sprites/<form>.tsl`,
   `palettes/<set>/<name>.tsl`), so no hand-invented names drift.
5. Immediately re-render and compare **pixels**; anything unequal is written to
   `migration/reports/tsl-exceptions.json` and never guessed.

---

## 9. Acceptance criteria

| # | Assertion | Mechanism |
|---|---|---|
| A1 | Converted output is pixel-identical to the reference PNG | `assertPixelsEqual` over decoded ARGB |
| A2 | Generation is idempotent | second datagen pass writes 0 files (`CachedOutput`) |
| A3 | No orphan definitions or dead bindings | `verifyTextureSources`: every binding resolves, every sprite is bound or marked `unused` |
| A4 | Paths stay lowercase; `.mcmeta` frame count matches | reuse `ResourcePathLowercaseTest` rules |
| A5 | Generator output is deterministic | fixed encoder settings + committed `manifest.tsv` (P7) |
| A6 | Untouched subtrees keep their existing byte assertions green | no change to the pinned subtrees in the same PR |

`generateTextureSources` / `verifyTextureSources` follow the existing paired-task discipline
(`tools/migration/build.gradle:171-191` and siblings), wired into `check`.

---

## 10. Batch plan

| Batch | Scope | Files / distinct bitmaps | Risk |
|---|---|---|---|
| **0** | `item/material_family` + `block/material_family` | 10,955 / **522** | Lowest: unregistered in `ASSET_PROVENANCE`, no provider writes them, no byte locks, median 1–6 colours |
| 1 | `item/legacy` + `block/legacy` non-pinned subtrees | ~1,900 | Medium: needs P1/P2 ledger rework first |
| 2 | `block/machine` | 621 | High colour counts; weakest language payoff |
| 3 | `block/fluid/source` | 196 | Verify decoder compatibility first (§11) |

Never touched by this work: `block/legacy/cover` + `item/legacy/cover` (exact 107-file manifest plus
byte locks), `block/legacy/books` (40 SHA locks plus logo negative assertions), any texture reachable
from an `A-legacy-imported` census row through its model chain, and the provider-owned subtrees
`block/tree/**`, `item/form_shape/**`, `block/legacy/grass/**`, `block/b01/**`.

---

## 11. Decoder compatibility note (`block/fluid/source`)

12 files in `block/fluid/source` carry `zTXt` + `iCCP` (2 more carry `iTXt`). A PIL-based survey
failed to decode 10 of them; the same files decode correctly under .NET `System.Drawing` and under
Java `ImageIO` (255 / 255 files decoded, `aerotheum.png` = 16×512 = 32 frames). They are **not
corrupt** — they simply carry ancillary chunks some decoders reject. Any tooling that reads shipped
textures should be validated against these 12 files before being trusted.

---

## 12. Incremental build and manifest

Goal: a committed PNG is a **cache entry**, not a source. Nothing is re-rendered when the cache key
matches, and the expensive checks do not re-run when nothing changed.

### 12.1 Cache key is a transitive closure, not a file hash

A `sprite` references a `palette`; a `variant` extends a `sprite`; a `palette` may `derives` another
`palette`. The key is therefore:

```
key = hash( sprite source
          + every reachable palette source (full closure)
          + the expanded binding row
          + generatorVersion
          + encoder settings )
```

Hashing only the `.tsl` file itself is the classic silent failure: editing a base palette leaves
every dependent key unchanged, so every PNG is stale while the build reports success.

### 12.2 The skip must happen *inside* the provider

If the whole provider is skipped on a cache hit, the committed PNG becomes an **untracked file under
the generated root** and the next full datagen run deletes it during the `HashCache` purge
(`FormIconAssetsProvider.java:37-40` is the precedent).

Correct shape: on a cache hit, do not render, but still call
`writeIfNeeded(path, cachedBytes)` so tracking is preserved. Cost is a file read plus a hash — no
rasterisation.

### 12.3 Do not use git state as the skip predicate

`git diff` is not a usable gate here: CI runs with `fetch-depth: 1` and is manually triggered
(`.github/workflows/ci.yml`), so "no changes since the last commit" is trivially true in CI and the
gate would never execute.

Use content hashing plus the build system's own up-to-date mechanism (`inputs.dir` / `outputs.dir`,
`@CacheableTask`) instead. That behaves identically locally and in CI, and forcing a full pass is
`--rerun-tasks`, not "pretend there is no diff".

### 12.4 `java.version` must not enter the key

CI uses `setup-java` with `temurin` 21, whose patch level drifts. In the key it invalidates the whole
cache on every image bump; out of the key it risks a **false hit** after a `Deflater`/`ImageIO`
behaviour change.

Therefore: the key carries a hand-bumped `generatorVersion` constant only, and encoder drift is
caught on the slow path (§12.5, level C).

### 12.5 Three test levels instead of "run or skip"

| Level | When | Content | Cost |
|---|---|---|---|
| **A — always** | every `check` | manifest self-consistency, bindings resolve, no orphan definitions or dead bindings, lowercase paths, `.mcmeta` frame count | sub-second, reads no images |
| **B — incremental** | cache-key closure changed | re-render only the affected outputs and compare pixels | proportional to the change |
| **C — full** | explicit / nightly | re-render everything and compare against the committed PNGs, catching encoder drift | whole library |

This satisfies both requirements without weakening the gate: a matching key skips rendering (B), and an
unchanged tree still runs level A — which never touches image bytes and therefore costs nothing.

### 12.6 Manifest format (P7: committed)

One line per output, human-reviewable and diffable:

```
output_path                                   def_closure_hash   gen_ver   output_sha256
block/material_family/copper/plate.png        a3f19c…            3         7C59F0F8…
item/material_family/iron/bolt.png            c81b04…            3         2E9A5D41…
```

The manifest carries three jobs at once: the incremental-build decision, the pixel-equality baseline
after P2 removes the legacy PNGs from `src/main/resources`, and the review trail that shows which
outputs changed and why.

**P7 (accepted):** `manifest.tsv` is committed. Once P2 lands it is the only auditable baseline for
pixel equality, and an uncommitted baseline can neither be reviewed nor rolled back.

---

## 13. Question ledger

| # | Question | Outcome |
|---|---|---|
| Q1 | Pixel equality as the equivalence definition | **Accepted (P1)** |
| Q2 | Legacy PNGs leave `src/main/resources` in batches | **Accepted (P2)** |
| Q3 | Mixed `char`/`index` inside one file | **Rejected (P3): one encoding per file, declared** |
| Q4 | Integer fixed-point colour math only | **Accepted (P4)** |
| Q5 | Does TSL bake material colour, or keep the existing tint channel? | **Accepted (P6): keep the tint channel** |
| Q6 | The 12 `iCCP` fluid textures | **Resolved as a non-defect** (§11) |
| Q7 | Is `manifest.tsv` committed to git? | **Accepted (P7): yes** |

No open questions remain. Implementation still requires a separate approved task; this document is a
specification, not a delivery claim.

---

## 14. Non-goals

- No GUI layout description. Screen geometry is locked by `verifyMachineUiExtractionGate`
  (`neoforge/build.gradle:304-360`) and by the extraction rule in `docs/topics/UI_COMPONENT_AUDIT.md`;
  changing that requires a separate T113/D061 review (note: `D061` currently has no entry in
  `docs/DECISIONS.md`).
- No external tool in the build. CI runs `ubuntu-24.04` with JDK 21 only and
  `submodules: false` (`.github/workflows/ci.yml`); any editor is an authoring-side tool.
- No machine, recipe, worldgen or datapack behaviour change.
- No change to material identity: `CompleteMaterialAppearance` remains the only source of material
  colour (P6).
