# T127G-MAT-RANDOM-GEM-AVENTURINE-A

Legacy pin: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

This batch registers exactly three adjacent `MT.aventurine` identities in
legacy numeric-id order:

| Legacy id | Modern id | RGBA | Legacy dye |
|---:|---|---|---|
| 8446 | `brown_aventurine` | 185,110,35,200 | brown |
| 8447 | `yellow_aventurine` | 200,179,121,200 | yellow |
| 8448 | `green_aventurine` | 66,189,133,200 | green |

The shared legacy factory uses `SET_GLASS`, assigns `SiO2 * 1U`, reaches the
decomposable VGE chain and carries `RANDOM_SMALL_GEM_ORE`; Green also owns the
legacy alias `Aventurine`. The modern minimum therefore exposes only
`ORE_FORMS`, `DUST_FORMS`, `DECOMPOSABLE`, the exact SiO2 component and the
six derived ore/dust item forms. It deliberately does not grant processed ore,
mortar, ingot, molten or unrelated capabilities.

The Overworld GEN_GEMS loop and the random stone-layer small-gem list insert
Brown, Yellow and Green immediately after Maxixe and before Almandine. Each
small-ore definition preserves the D092 remapped band `[-59,186)` and amount
1. This grows the Overworld catalog from 63 to 66 and the vanilla-dimension
SMALL_ORE producer union from 94 to 97.

`SET_GLASS` is retained as explicit core legacy metadata, but the current
NeoForge presentation catalog has no GLASS asset family. Following the
existing D081 placeholder policy, these three profiles temporarily use the
METALLIC shape with their exact alpha-aware material colours. No new asset
family is invented in this batch.

The adjudication ledger changes exactly the three `fm-aventurine*` rows from
`DEFERRED-MATERIAL` to `MIGRATED_NOW`, retaining 219 total rows with ruling
counts 33 migrated and 44 material-deferred. All batch07 materials remain
outside this branch.

Validation completed in the isolated `local/gt6-modern-builder:java21` image:

- focused core material/worldgen tests: passed;
- focused NeoForge resources/registration/audit/resolver tests: 53/53 passed;
- full `./gradlew test`: passed;
- separate `./gradlew build`: passed, including every migration catalog gate;
- `:neoforge:runData` twice: second run reported `written: 0` and left no diff;
- deferred-adjudication generator twice: identical SHA-256
  `AAA80F4AC54E312674DEDB828D3514394BEAEA741D0CAB2F299432CE98E5399E`;
- reviewed-content generate twice plus verify: passed with digest
  `341e0ed65703a5a98f7778d1fd8ad222062545c7232dd583228a2f4c00a2dcac`.
