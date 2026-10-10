# B04 four-tier weight sensors — stage candidate (2026-10-10)

## Task

**B04 — Storage, transport and automatic control: four-tier weight-sensor consumer stage.** This is a reviewable functional stage within the active B04 package, not whole-package completion or `COMPLETE_ON_MAIN`.

Evidence cutoff: 2026-10-10 03:38 UTC. **Validated candidate awaiting exact-head independent review.** The earlier PR #381 head `cdc9` and its preceding review do not certify this new stage. The ten-path implementation window was recorded on main `ae891398`; that coordination change is not a weight implementation commit. Combined candidate validation is recorded below. Backup, publication and independent review of the exact resulting head remain pending.

## Changed

The implementation window comprises exactly these ten code/test paths:

- `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java`: classify the four existing weight-sensor identities and expose their weight family.
- `core/src/main/java/org/gt6modern/core/machine/sensor/SensorWeightMeasurements.java`: pure tier conversion, slot accumulation, saturation and final cast.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ItemStackWeightAdapter.java`: read-only material/form, coin and three fixed-vessel item weights using existing core material profiles.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorWeightMeasurements.java`: loaded-neighbour source selection and read-only inventory sampling.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`: ordinary-tick weight sampling through the existing reading, dirty-state and output flow.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolSmelteryBlockEntity.java`: a contents-only, non-initializing `contentsWeightKg()` getter.
- `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorWeightMeasurementsTest.java`.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ItemStackWeightAdapterTest.java`.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorWeightMeasurementsTest.java`.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04WeightSensorGameTests.java` (the native holder is in the machine package).

Core owns platform-independent arithmetic and existing material-profile semantics. NeoForge owns ItemStack identity, components, actual BlockEntities, sided inventory access and runtime sampling. No new registry entries, GUI, renderer, packet or persistent schema are introduced. The existing panel renderer already provides g/kg/t/kt; the existing full/visual panel schemas remain unchanged. EU/LU stay in their Post phase and TPS retains its existing cadence.

## Legacy references

All links refer to the read-only behavioral specification `GregTech6/gregtech6` at **`3703e40308c8c030763fd6297dea8b210d2a77b1`**, licensed LGPL-3.0-or-later. This stage adapts behavior into the modern architecture; it does not import or compile whole legacy classes.

- Weight tier source selection, accumulation, limits and conversion: [`MultiTileEntityWeightometerLight.java`, lines 43–67](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityWeightometerLight.java#L43-L67), and the corresponding [`Medium`](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityWeightometerMedium.java#L43-L67), [`Heavy`](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityWeightometerHeavy.java#L43-L67) and [`SuperHeavy`](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityWeightometerSuperHeavy.java#L43-L67) classes.
- Material override lookup and stack multiplication: [`OM.java`, lines 174–178 and 315–327](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/util/OM.java#L315-L327); prefix weight plus byproducts: [`OreDictItemData.getAllMaterialWeights`, lines 153–163](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/oredict/OreDictItemData.java#L153-L163); density conversion: [`OreDictMaterial.getWeight`, lines 1391–1403](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/oredict/OreDictMaterial.java#L1391-L1403).
- Coin `U9` recycling material: [`gregtech/tileentity/placeables/MultiTileEntityCoin.writeItemNBT`, lines 97–103](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/placeables/MultiTileEntityCoin.java#L97-L103).
- Cup/jug explicit material data and thermos reversible recipe: [`Loader_MultiTileEntities.java`, lines 2094–2100](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L2094-L2100). Thermos amounts follow `OP.java` lines 200, 204, 297–298; recipe registration follows `MultiTileEntityRegistry.java:208` and `CR.java:405–409`. `MultiTileEntityItemInternal.getOreDictItemData:262–279` aggregates base data, covers, foam and explicit overrides, without generically adding contained fluid mass.
- Small smeltery contents-only provider: [`MultiTileEntitySmeltery.getWeightValue`, line 388](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/tools/MultiTileEntitySmeltery.java#L388).

## Behavior preserved

1. Existing sensor IDs 31010–31013 report respectively grams, kilograms, tonnes and kilotonnes. Their kilogram saturation thresholds are 65.535, 65,535, 65,535,000 and 65,535,000,000. Maximum reading is always **65,535**, including an unavailable/empty source, whose reading is `(0, 65535)`.
2. Each visible slot contributes its `double` mass. Accumulation stops as soon as the tier threshold is reached; subsequent slots are not read. Saturation occurs before one final unit conversion and Java `long` cast. There is no per-stack truncation or epsilon adjustment.
3. Legal catalog form items/block items use their actual form weight, not smelting quantity. Main-material mass and all form byproduct masses are summed before multiplying by stack count. Existing canonical/tag/vanilla/starter identity resolution supplies the fallback path. This supports the legal component-backed catalog forms rather than only the starter form subset.
4. Real coin items read their coin material component at `U/9` per coin; an unrelated item merely carrying the component does not become a coin. Cup32739 uses `1U Porcelain`, jug32740 uses `6U Ceramic`, and thermos32737 uses `9U Aluminium + 3U ANY.Plastic + U/2 Silver`, multiplied by count. Contained liquid does not add mass to these fixed mappings.
5. Source priority is actual small-smeltery contents provider, then `WorldlyContainer` visible slots, then a `Container`'s own slots, then the existing sided capability of the explicitly supported GT6 host types. The sampled face points back toward the sensor. Vanilla double-chest sampling reads only the adjacent BlockEntity half, not the combined capability inventory. No null-side fallback, simulated extraction or inventory/component mutation is used.
6. A small-smeltery provider returning zero remains authoritative; it does not fall back to an inventory. The getter reads existing contents without initializing state and excludes both the vessel and pending input.

## Intentional differences

None within the supported gameplay mappings. Existing no-forced-load platform policy is retained: neighbour lookup only uses already-loaded chunks, and NeoForge sided capabilities bridge supported GT6 hosts. Limited composition coverage below is unimplemented support, not an intentional change or an assertion that every unmapped item is weightless in legacy. No new decision-ledger entry is proposed.

## Validation

Final candidate evidence was checked against the test XML, completed native report, per-ID comparison and restart logs. No test result from an earlier PR head substitutes for these runs.

- **Fresh core focused gate: PASS, 31 tests**, exit 0, no failures/errors/skips. `:core:test` selected `B04SensorWeightMeasurementsTest` (17 new), `B04SensorMeasurementKindTest` (8) and `B04TransportSensorKindTest` (6).
- **Fresh NeoForge focused gate: PASS, 95 tests**, exit 0, no failures/errors/skips. The two new suites contain 12 item-adapter and 10 source-helper tests; 73 existing regression tests cover container, dirty persistence, panel codec, transport/world runtime, platform integration, transport measurements and rendering (nine renderer tests).
- **Targeted development evidence: all 11 weight cases PASS**, across incremental runs. The original targeted captures remain separate, explicitly `full_gate: false`; they are not represented as one final combined run.
- **Full `test build`: PASS, exit 0.** Java XML contains **3,821 tests: 3,818 freshly executed and three cached localization tests**, with zero failures/errors/skips. Module totals are core 1,891, NeoForge 1,599, migration 328 and localization 3. The separate Python run freshly passes **53 tests**, exit 0.
- **Complete official native run: 743 cases, 739 PASS and four required failures; driver exit 1.** The report is complete and fresh, using the existing test world. All 11 newly added required weight cases pass in this full run: the four tiers, adjacent-half double chest, sided furnace, actual GT6 Drawer capability, empty smeltery, smeltery contents/pending-input preservation, absent neighbour chunk, and real lamp on/off notification. The per-ID comparison retains all 732 prior IDs and adds exactly these 11. Its sole prior-ID status change is `verifytreeproductsafteractualserverrestart`, previously PASS, now rejected by the same-JVM prepare/verify guard.
- **Four native prerequisite failures, retained verbatim in the full result:** `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` and `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` require normal terrain instead of the flat fixture; `verifytreeproductsafteractualserverrestart` requires an actual server restart. This run is not all-green and is not reclassified as 740 passes.
- **Separate actual-restart supplement: PASS.** After the prior server's clean shutdown, a new official `:neoforge:runWorldgenAuditServer` launch reopened the same `gameTestRuntime/world`. Without invoking prepare, `verifytreeproductsafteractualserverrestart` passed its unchanged same-JVM guard and produced `G06_RESTART_VERIFIED bagResin=1 mapleCup=250 blueberry=1 repeatNoDuplicate=true`, matching test-method metadata and a lime success marker. The server stopped normally, exit 0; original server properties were restored byte-for-byte. The separate launch, previous shutdown, absence of a prepare marker and intact guard establish the cross-process supplement; no server child PID was recorded or inferred from a Gradle daemon PID. This evidence supplements, but does not rewrite, the 743-case full report. The three normal-terrain prerequisites are not claimed as freshly rerun here.
- **Source stability:** 89,280 protected paths showed zero drift before/after combined validation and after the restart supplement. The final report update is documentation-only; runtime code is unchanged.
- Manual client visual acceptance was waived by the user. Automated renderer, synchronization and resource regressions remain in the acceptance scope and the completed Java suite. No new resources or schemas are generated by this stage, and no separate datagen execution or real network multiplayer acceptance is claimed.

## Documentation updated

This stage updates this report and appends the registered sections “B04 weight sensor source mapping (2026-10-10)” in `LEGACY_MAPPING.md` and “B04 weight sensor stage (2026-10-10)” in `PARITY_MATRIX.md`. The explicit three-document window is registered on main `04b51f587c7dfaaaeb9701c9ff6b06f44e71d15c`. The sole integration writer applies the final evidence wording against current preimages; no runtime code or historical aggregate section is changed. B01 PR #380's unmerged additions remain on their original branch; this stage neither imports nor rewrites them or claims them complete. Any later EOF reconciliation must retain both owners' additions. `DECISIONS.md` remains unchanged because this stage introduces no newly approved gameplay divergence.

## Risks / TODO

- Backup, publication and independent review of the actual weight-stage head remain open. The complete native run retains the four prerequisite failures described above, with a separate successful real-restart supplement. B04 stays active.
- General `OM.anydata`/recycling composites, arbitrary machine-item and container-item composition, covers/foam contribution and general tool-item composition are not bridged. Unknown composition returning zero is not full parity.
- Legal component-backed pipe/cable forms can use the form-weight path; this does **not** establish complete composition parity for every separately registered transport pipe/cable block item, machine item or future prefix mapping. No pipe runtime, pipe registration, stack-limit migration or acquisition work is included.
- Large-crucible/multiblock-part weight providers are outside this stage. The small-smeltery provider must not stand in for them.
- Remaining storage/control families and all other B04 package acceptance obligations are unchanged. No broad recipe, UI, resource or save-compatibility closure follows from the four sensor kinds.

## Next task

Complete backup and publication of this validated B04 weight-sensor candidate, then obtain independent review of the exact published head. Do not begin a new delivery package or claim whole-B04 completion from this report.
