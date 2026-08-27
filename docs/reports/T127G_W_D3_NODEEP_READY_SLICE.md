# T127G-W-D3 mNoDeep runtime-ready slice

Date: 2026-08-27
Decision: D118
Legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`

## Scope

This slice migrates only the Granite-hosted sulfur and lignite
`StoneLayer.setNoDeep()` registrations at Loader_Worldgen L367 and L371.
The adjacent KNO3 registration at L369 remains deferred because
`gt6modern:potassium_nitrate` is cataloged but not present in the runtime
material registry.

## Preserved behavior

- The initial seven window slots substitute every noDeep layer with the
  DEEPSLATE sentinel without a Y predicate (`WorldgenStoneLayers` L75-L78).
- A rolling slot substitutes only when its candidate Y is strictly below 24
  (L193-L196); Y=23 substitutes and Y=24 does not.
- A sentinel current slot consults the legacy DEEPSLATE special ore table on
  ordinary stone hosts as well as on the existing physical-deepslate-host
  path. When no ore or random gem places, the final target is vanilla
  Deepslate.
- Above the boundary, sulfur/lignite remain semantic layer identities while
  the clean-install physical fallback is Granite. No fictitious
  sulfur/lignite layer blocks are registered.

## Ledger

The grouped `mc-set-nodeep` DEFERRED-MACHINE row is replaced with:

- `sl-nodeep-ready-sulfur-lignite`: `MIGRATED_NOW`, D118.
- `sl-nodeep-potassium-nitrate`: `DEFERRED-MATERIAL`, unlock material
  `potassium_nitrate`.

The controller also reconciles two already-merged production slices that had
remained deferred only while the shared ledger was under another claim:
`mc-spring-grass` is MIGRATED_NOW under T127G-W-E2 and
`mc-random-small-gems` is MIGRATED_NOW under T127G-W-F4. The generated ledger
therefore contains 218 rows: 25 MIGRATED_NOW, 47 DEFERRED-MATERIAL,
7 DEFERRED-MACHINE and 139 PHASE_13_COMPAT.

## Validation boundary

Focused pure-core and NeoForge tests cover both window phases, the strict
23/24 boundary, production-used special-table/target resolution, real block
registrations and the absent nitrate/layer-block inventions. Full Gradle,
two-pass runData and independent Sol review are required before publication.
