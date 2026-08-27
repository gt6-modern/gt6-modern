### Task
`T127G-W-G1-GLOWTUS-LIGHT-ASSETS — Glowtus light assets`

### Changed
- Copied the 16 pinned CC0 legacy `GLOWTUS_*.png` files byte-for-byte to
  `textures/block/glowtus/`, using normalized lowercase colour IDs.
- Generated one cross model per `GlowtusBlock.VARIANT` state in the pinned
  legacy order; the BlockItem explicitly uses default variant 0 / black.
- Restored state-independent light level 15 without changing no-collision or
  non-occluding behavior.
- Added `GlowtusResourcesTest`, which locks exact texture/model inventories,
  all state-to-model/texture mappings, fixed source/destination SHA-256 values,
  runtime light/collision/occlusion behavior, and rejects a temporary shared
  model mutation.
- Added D109 and updated asset provenance, mapping, parity, worldgen and the
  deterministic deferred-adjudication generator/ledger. Only
  `mc-glowtus-light` now changes ruling.

### Legacy references
- `gregtech/blocks/plants/BlockGlowtus.java` L35, L51-L52.
- `gregapi/old/Textures.java` L476-L492 (`BlockIcons.GLOWTUS`).
- `gregapi/data/CS.java` L459 (pinned dye/meta order).
- `assets/gregtech/textures/blocks/iconsets/GLOWTUS_*.png` and
  `LICENSE.assets` at `3703e40308c8c030763fd6297dea8b210d2a77b1`.

### Behavior preserved
- Variants 0..15 map exactly to black, red, green, brown, blue, purple, cyan,
  light_gray, gray, pink, lime, yellow, light_blue, magenta, orange, white.
- Every state emits legacy light value 15, is non-occluding and has empty
  collision shape. The default BlockItem model is explicitly black (variant 0).

### Intentional differences
None.

### Validation
- `generate-t127g-deferred-adjudication.ps1` twice: byte-identical
  `71e990db7b17c4c190fb1d804ee7e7989e2be3fece5548cd7007540bd4bafdd3`.
  Semantic result: 217 rows; `MIGRATED_NOW 20`, `DEFERRED-MATERIAL 48`,
  `DEFERRED-MACHINE 10`, `PHASE_13_COMPAT 139`; one D109 row only.
- `:neoforge:runData` twice with Java 21.0.12.1: second run reports
  `written: 0`.
- `:neoforge:test --tests org.gt6modern.neoforge.worldgen.GlowtusResourcesTest`:
  3/3 passed; its mutation test changes red's generated model reference to
  black in a temporary resource tree and the oracle rejects it.
- `:neoforge:validateLocales`: passed, 3 catalogs / 12,599 translations.
- standalone `gradle test`: passed (22 actionable tasks).
- standalone `gradle build`: passed (48 actionable tasks).
- `git diff --check`: passed.
- All 16 source/destination SHA-256 pairs were rechecked equal; the fixed
  values are encoded in `GlowtusResourcesTest`.

### Documentation updated
`LEGACY_MAPPING.md`, `DECISIONS.md` (D109), `PARITY_MATRIX.md`,
`topics/WORLDGEN_MODEL.md`, and `topics/ASSET_PROVENANCE.md`.

### Risks / TODO
No client screenshot or physical-device validation was requested or run. Drops,
biomass/mortar/extractor recipes, Lilypad Glowtus identity, and bush/tree/
sapling behavior remain outside this brief.

### Next task
T127H — final art/localization follow-up, as scheduled by the porting plan;
do not implement it in this task.

### Self-assessment
1. Compliance: all brief requirements are satisfied, including exact 16 assets,
   one-to-one state models, light 15, mutation-sensitive oracle, dual generator
   and dual datagen proof, documentation, report, and full gates.
2. Deviations: none.
3. Known risk points: generated resource inventory uses the `glowtus_` filename
   namespace deliberately; future Glowtus model names in that namespace must
   update the focused oracle.
4. Improvement suggestion: future asset briefs should state the desired modern
   texture directory explicitly, although `textures/block/glowtus/` is the
   natural normalized path here.
