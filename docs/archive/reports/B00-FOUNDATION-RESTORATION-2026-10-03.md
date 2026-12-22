# B00 foundation restoration candidate — 2026-10-03

Latest review-fix candidate and validation: [B00 Codex review fixes](B00-CODEX-REVIEW-FIXES-2026-10-03.md). The results below describe the initial candidate.

### Task

B00 — 恢复主线和统一基础契约. Restores the applicable T127A/B/E,
T128 and P12-E02/E06/F08 maintenance deliveries under
[delivery plan §3](../../plans/PROJECT-DELIVERY-2026-10-03.md#3-先交付-b00恢复已合并成果和基础合同),
while preserving P12-G08 (#360).

Status: **DELIVERED_PR — [draft PR #370](https://github.com/gt6-modern/gt6-modern/pull/370), awaiting human review; not COMPLETE_ON_MAIN**.
Branch: `agent/dot/b00-foundation-restoration`.
Comparison baseline: claim commit `8ee71ec23a19d7d2668d702bf823a1ae2e50884f`
(the claim records code base `ceba3b4bea013010b40008dadba0778177b209fc`).
Implementation: Viito `CodeBuddy-CN/deepseek-v4.1-flash`; coordination and independent review: dot.
Runtime/source commit: `30d703334d4c2fbe9e94426c018f65739fbed53f` (final evidence/documentation commit follows).
NeoForge JAR: `gt6modern-neoforge-0.0.1-dev.jar`, SHA-256 `31ae5970720d1dd91aa59500743c0b840952bddf2eb8fb312e58f6d5807cc283`; 36,773,304 bytes.
Draft PR: [#370](https://github.com/gt6-modern/gt6-modern/pull/370). No merge is authorized by this delivery.

### Changed

The seven package checkpoints are accounted for below. “Restored” describes the
candidate source tree; final runtime evidence remains separately stated under Validation.

| Plan §3 checkpoint | Historical references | Candidate restoration / adjudication |
| --- | --- | --- |
| Catalog completeness | PR #359; issue #354; issue #350 | `LegacyMachineCatalogGenerator` restores the two pinned battery-box/crystal-charger loop expansions. The generated catalog has 1,390 definitions, restoring 36 tier rows, their resources and en/zh names. Source-class metadata is corrected for 48 metal axles; with four wood axles there are 52 axles and 13 custom gearboxes. Existing modern IDs remain unchanged: metal axles retain `machine/gear_box/<id>`, wood axles retain `machine/transport/<id>`. `B00MachineIdentityTest` pins each identity. This does not implement the remaining B03 axle/gearbox gameplay. |
| Delivered energy endpoints | PR #341 | Restores `BatteryBoxBlock`, `BatteryBoxBlockEntity`, `BatteryItemEnergy`, `LegacyVoltages`, `EnergyConverterBlock`, `EnergyConverterBlockEntity`, `PassiveBatteryBlock`, and `PassiveBatteryBlockEntity`; restores block/BE dispatch, native packet/item capabilities, the battery component and the corresponding regression suites. Dedicated endpoint behavior is restored rather than replaced by a generic generator shell. |
| Machine covers | PR #331; PRs #340/#344 adjudicated to B04 | Restores `PolicyGatedItemHandler` and `PolicyGatedFluidHandler`, `MachineBlockEntity`'s `SideAttachmentHost` integration, resource predicates, interactions, capability invalidation, visual synchronization and cover-state persistence. Preserves the old side+ID payload upgrade path. Restoration is bounded to the previously delivered host contract; the later #340/#344 cover behavior work remains B04. |
| Form / recipe contracts | PR #335; issues #312/#362/#363/#365/#366 | `CatalogFormVocabulary` owns `small_dust ↔ dust_small` and `tiny_dust ↔ dust_tiny`. `CatalogRecipeFormResolver`, `MaterialFormStacks`, selectors and `ItemStackRecipeAdapter` carry actual item identity through resolution, matching and reconstruction. `StarterRegistrationPlan` invokes the guards in production. Unknown material/form identities fail explicitly. The catalog already contains normalized starter forms; no form guard is removed and no dust amount is substituted on the rejected #365/#366 premise. |
| Model / provider boundaries | PRs #343/#349; issues #277/#283/#348 | Preserves two bounded recipe models. Native universal chance `0` means no output; only the `ProcessingRecipe` adapter converts legacy unset `0` to guaranteed basis points. `CatalogMaterialBindings` owns the three exact material aliases and eight explicit vanilla-provider pairs. Runtime/catalog checks are directional and provider-aware, rather than requiring equal catalogs. #349's ore/gem-only checks are covered by the broader current base-form guard. |
| Verification baseline | PR #339; issue #325 | Restores the 14-row historical known-red TSV as provenance only. `Gt6GameTestReportSubscriber` and `qa/gametest_gate.py` record actual discovery, native results, a completion marker and raw process status; comparison uses exact current IDs/messages. Duplicate tap/nozzle and rain method IDs are distinguished; the automatic-tool diagnostic avoids the former null dereference. Historical failure counts never suppress current failures. Execution remains manual, with commands in `qa/README.md`. |
| Other merged maintenance | PRs #343/#345/#346/#347/#349/#352/#356/#358/#361 | #343/#349 are covered above. #345's `MaterialFormKeys` helpers are restored at concrete prefix consumers without changing ID spelling. #346 restores the existing transport host's per-tick budget regression without moving reset ownership. #347 restores the flat generated-material package, its generator target and D157 guard. #352 restores packed-value and `formed_v1`/`v1` persistence regressions without changing either format. #356's structure implementation remains present in the platform package; moving it again is adjudicated unnecessary for restoration. #358's tests remain in the existing source/package layout and are not counted as deleted merely because a former path moved; discovery/report reliability is handled by the current runner. #361 restores pinned Git-blob-content byte digests and regenerates affected audit/provenance records while retaining D160's distinct hash-input contracts. |

Shared registration changes are incremental. #360's bee, exploration, entity,
loot and dungeon code is retained. Existing Cell/Mold/Juicer installers from #336
remain present; B00 does not claim to have reimplemented that wiring. The rejected
#334 behavior of converting every native universal zero chance to guaranteed output
is not restored.

Implementation boundary: pure form/material identities, selectors and recipe/energy
math stay in `core`; registries, live ItemStack/Data Component adaptation, world
endpoints, cover hosts and native GameTest reporting stay in `neoforge`. Generator
and source-provenance recovery belongs to `tools/migration`.

### Legacy references

All paths below are under `legacy-reference/src/main/java`, pinned to
`3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `gregtech/loaders/b/Loader_MultiTileEntities.java`: registration loops L893 and L969,
  battery-box/crystal-charger variants, converter parameters, and axle/custom-gearbox identities.
- `gregapi/tileentity/energy/TileEntityBase10EnergyBatBox.java`: `readFromNBT2`,
  `onTick2`, `doInject`, inventory and sided packet semantics.
- `gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java` and
  `gregapi/tileentity/behavior/TE_Behavior_Energy_Stats.java` /
  `TE_Behavior_Energy_Converter.java`: reception, conversion, waste and overload behavior.
- `gregapi/tileentity/energy/TileEntityBase08Battery.java` and
  `TileEntityBase09PowerCell.java`: passive storage, injection and depleted-cell behavior.
- `gregapi/data/OP.java`: prefix names and material quantities; `gregapi/data/MT.java`
  L633 (`Os` / OsmiumElemental), L1090 (`MnO2` / Pyrolusite), and L1108 (`CaCO3` / Calcite).
- `gregapi/load/LoaderUnificationTargets.java` L1298–1310: canonical iron/gold ingot,
  sugar/bone/redstone/gunpowder/glowstone dust, and blaze tiny-dust providers.
- `gregapi/recipes/Recipe.java`: legacy unset chance/default-output contract, retained
  through `ProcessingRecipe.outputChanceBasisPoints` at the adaptation boundary.

The maintenance items also restore existing modern contracts: D157 material-package
ownership, D158 directional catalog authority (with MnO₂ corrected to pyrolusite),
D159 bounded transport coexistence, and D160 distinct fingerprint inputs.

### Behavior preserved

- Existing registry IDs and G08 additions survive the restoration; the 36 recovered
  tiers extend the catalog without renaming the representative rows.
- Battery boxes retain packet family, front emission, sided reception and tier/slot
  parameters; converters and passive batteries recover their delivered dedicated endpoints.
- Configured cover data survives the versioned modern save, and old side+ID saves can
  still recover default attachments. Resource-level filters remain distinct from coarse access.
- Starter and catalog dust spelling differences preserve the original quantities and
  item IDs. CaCO₃ maps to calcite, MnO₂ to pyrolusite, and elemental osmium to osmium_elemental.
- Vanilla provider resolution uses actual registered carriers; ItemStack component
  additions/removals survive supported round trips. Unrelated or forged items do not acquire
  material identity merely by carrying a material component.
- Legacy default chance is resolved once at adaptation; explicit universal zero chance
  remains zero. Existing valid packed formed-state numbers and both modern save keys are unchanged.
- Provenance hashes read pinned Git blob content bytes, independent of checkout LF/CRLF,
  without merging text, ordered-map and raw-byte digest contracts.

### Intentional differences

- Corrects the restored BatteryBox item-handler simulation result: a slot accepts one
  battery, and both simulation and execution return the incoming stack minus exactly one.
  Previously simulation returned an empty remainder for a multi-item offered stack.
- Existing modern adaptations from the restored endpoint implementation remain in force,
  including passive-battery front push dispatch in the modern receive-only packet API.
  This restoration does not claim completion of B03's full energy surface.
- Modern names, registries and versioned save formats remain in use; no raw 1.7.10 save
  compatibility is introduced. The current B00 decision addendum in `DECISIONS.md`
  records the restoration boundaries and accepted corrections.
- The semantic coverage ledger is losslessly compact JSON to fit the connector publication envelope. Its schema, 29,119 rows, every field/value and key/array order are unchanged; the authoritative generator and pinned-byte tests use the same output. The summary remains pretty-printed. No record is dropped or split.

### Validation

The current candidate passes `./gradlew test build`; all 2,843 Java unit tests are green: core 1,501, NeoForge 1,020, migration 319 and localization 3, with zero failures/errors/skips. The final NeoForge suite reran; unaffected tasks were up-to-date. This does **not** mean the full GameTest suite is green.

| Check | Observed result |
| --- | --- |
| `./gradlew test build` | PASS, 5m12s. [Complete command log](data/B00-test-build-2026-10-03.log) and [artifact/count summary](data/B00-VALIDATION-SUMMARY-2026-10-03.json). |
| `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` | 50/50 PASS. [Log](data/B00-python-gate-tests-2026-10-03.log). |
| `:neoforge:runData` and generated-content checks | PASS; last datagen wrote zero of 47,243 provider files. Reviewed migration projection and actual platform provider agree byte-for-byte for all 1,073 universal resources. Native zero chance is unchanged. [Focused tests](data/B00-generator-contract-tests-2026-10-03.log). |
| Source provenance | Pinned Git blob-content digest tests cover actual LF/CRLF checkouts and absent blobs. Real generator/ledger verification passed with the separate pinned legacy checkout. No comparison gate was weakened. |
| Bootstrap/UI/resource gates | 1,390 machine definitions, bilingual recovered tiers and production form/provider validation passed. The strict UI gate now inventories all four already-existing G08/core screens and bindings; no new UI was added. The existing visual-family generator refreshed its manifest to 9 families / 9,176 blocks / zero skipped variants. |
| Initial full GameTest observation A | COMPLETE, 479 unique tests, 17 required failures, raw exit1. [Native evidence and summary](data/B00-gametest-2026-10-03/run1/summary.json). |
| Initial full GameTest observation B | COMPLETE, same 479 IDs, 15 required failures, raw exit1. [Evidence](data/B00-gametest-2026-10-03/run2/summary.json). |
| A→B exact comparison | PASS for comparison only: no new/changed failures, missing IDs or required-flag changes; igniter and spring passed B without code changes, so they are intermittent, not repaired. [Comparison](data/B00-gametest-2026-10-03/comparison.json). |
| Final full GameTest C on `30d7033` | COMPLETE,479 IDs,14 required failures, raw exit1. Powered cooler assertion passes. [Native evidence](data/B00-gametest-2026-10-03/run3/summary.json). |
| C→B comparison | **FAIL/exit1**, correctly reporting the newly observed `coldironmaterialreturnsninescrapsandcannotduplicate` assertion. No missing IDs or changed existing failure messages. Cooler is corrected; drill merely passed this observation. [Unsuppressed comparator result](data/B00-gametest-2026-10-03/comparison-run3-vs-run2.json). |
| Review and publication | Independent contract review found no actionable introduced bug. Human draft-PR review remains required. Draft PR [#370](https://github.com/gt6-modern/gt6-modern/pull/370); no merge performed. |

The first two captures were made from the restored working tree before the final cooler fixture correction. Their `git_revision` is the claim/base HEAD, not a claim that unmodified main was tested. The final capture is separately attributed. Generated-content changes after A/B only made migration output match unchanged runtime bytes, and the lossless ledger format does not affect gameplay.

B00 explicitly permits a classified residual baseline: delivery plan §3 says known failures must be traced per ID and restoration is not equivalent to clearing all product issues. [Current triage TSV](data/B00-GAMETEST-CANDIDATE-2026-10-03.tsv) contains exact observed messages, source/stack evidence, category, confidence and B-package owner for the union of 18 observed failure IDs across all three runs. It is not an allowlist. Across all three runs, the union is classified as 11 test (including provisional cold-iron), 5 environment, and 2 product findings; confidence and unresolved alternatives stay visible. The initial two-run categories were 10 test, 5 environment and 2 product findings (confirmed slab/full-block COLOR mismatch, provisional brass compound accounting). Several normal-terrain or separate-server-restart tests deliberately reject the flat/same-JVM full suite. Stale fluid fixtures violate real host policies. Historical matches and unchanged direct source are recorded where established; two same-candidate observations alone do not prove all failures predate B00.

The cooler mismatch was directly caused by restoring the real previously delivered converter: its old fixture assumed free generic emission. B00 repairs that fixture by facing the converter toward the crucible, supplying one real 32 EU packet through an allowed side and checking simulation purity; the original normal-tick signed-cooling assertion remains. Other package gameplay is not changed merely to turn this baseline green. The final cold-iron assertion is newly observed, passed A/B, and remains explicitly unresolved; its exact held-item/count condition does not expose the failed conjunct. The test and smeltery implementation are byte-identical to the claim baseline, while actual iron adapter resolution has focused passing coverage. This is evidence for provisional B02 ownership, not proof that the runtime cannot regress. The comparator remains red; the draft requests human review of the classified baseline rather than a whole-product pass.

Reproduce with `python3 qa/gametest_gate.py run --report-dir <fresh-dir>` and compare actual captured summaries as documented in [qa/README.md](../../../qa/README.md). Missing completion, duplicate/missing IDs, inconsistent status or changed failures fail the gate; an unchanged red remains red.

Actual Viito usage returned by the provider totals **846,037 tokens; 21.23 reported credit units**, including reviewed/rejected revisions. No currency equivalence was supplied. [Usage breakdown](data/B00-VIITO-USAGE-2026-10-03.json).

### Documentation updated

- `docs/LEGACY_MAPPING.md`: adds candidate mappings above historical evidence.
- `docs/PARITY_MATRIX.md`: adds current restoration/validation state without rewriting
  the `241aecc6…` audit or historic subsystem claims.
- This report: records all seven B00 checkpoints and per-reference adjudications.
- `docs/DECISIONS.md`: B00 decision addendum is coordinated separately by the package owner.
- `qa/README.md` and the restored historical TSV describe the manual evidence workflow
  and its provenance-only legacy baseline.

### Risks / TODO

- Full-server GameTests remain red: 479 tests with 17/15/14 required failures. The final comparison is red for the newly observed cold-iron assertion. Each observed ID has category/confidence/source/package evidence; the brass/cold-iron conservation findings retain uncertainty and require B02 investigation. The confirmed slab COLOR mismatch belongs to B10. Do not describe the successful Java build as a full-gameplay pass.
- Publish only a draft PR awaiting human review. B00 remains unmerged and must not be
  marked `COMPLETE_ON_MAIN`; dependent packages are not unlocked by this draft report.
- B03 retains its complete-energy/axle/gearbox gameplay obligations; B04 retains the
  #340/#344 cover behavior corrections. No unrelated package is started here.

### Next task

B01 — 世界资源与勘探开采, after the relevant B00 contracts have been reviewed,
merged and verified under the delivery plan. Not started by this candidate.
