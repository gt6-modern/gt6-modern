# B10 StarterTranslations domain split — stage evidence (2026-12-27, issue #393 phase 1)

## Task

B10 — public material presentation and text. Stage branch
`agent/captain/b10-translations-split-20261227`, base `main` `e53a02123`;
**merged to main as `19313be42` via PR #1047** (squash). Decision **D211**. Issue **#393 phase 1
only** (domain split; the TSV data source and the key-deletion whitelist guard are phase 2 and
not in this stage). Not a B10 completion claim.

## Problem found on main

`neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java` was a single
5,166-line hand-written class holding every player-visible language entry, and a merge-conflict
hotspot for every package that adds text (#393 measured 4,749 lines at its baseline; the class grew
further since). No open PR touched it when this stage started (checked via `gh pr list --state open`
files filter).

## Change (D211)

- `StarterTranslations.java` is now a 93-line delegating shell keeping the public contract:
  `EN_US`, `ZH_CN`, `catalog(String)`, `machineVariantTranslationKey`, `hasMachineVariantKey`,
  `translationKey`, and the package-private `replayParameterizedMachineName` /
  `isSpecialCasedMachineName` used by tests and `MachineBlockItem`/`MachineBlockEntity`. The moved
  helper `put(...)` stays here as package-private static for the split classes.
- Seven sibling package-private classes hold the original code verbatim, each with one domain:

| Class | Lines | Holds |
| --- | --- | --- |
| `StarterInterfaceTranslations` | 502 | basic-processing UI + advanced-button/USB-switch delegation, builder wand, prospector, fluid container/pipeline tools, mass-storage tools, ender garbage bin, filter, gearbox/machine messages, mold, container/cover tooltips, loot/arrow/dungeon key names |
| `StarterBumbleTranslations` | 238 | Bumble species names (640 keys) and death messages |
| `StarterWorldTranslations` | 352 | bedrock ore floor, deepslate ore, decor blocks, bedrock-indicator flowers, colored clay pits, stone layer |
| `StarterCatalogTranslations` | 128 | complete catalog registry paths and material/form item display names |
| `StarterMachineNameTranslations` | 1331 | machine variant key + name replay, legacy symbol/tier/override tables, machine family names |
| `StarterMaterialTerms` | 2200 | material and form terminology tables and name builders |
| `StarterBootstrapTranslations` | 496 | the long locale-specific bootstrap switch and legacy names |

- Only declaration homes and visibility changed (`private` -> package-private on the moved helpers;
  a few `{@link #...}` self-javadoc links rewritten to cross-class references or `{@code}`). No
  key, English or Chinese value, format string, ordering or catalog assembly order changed: the
  `catalog()` body calls the same operations in the same order.
- New `TranslationSplitGovernanceTest` (4 test methods).
- One existing test was a source-text reader: `PressureValveCoverTextureResourceContractTest.fourUnresolvedTooltipKeysHaveBothLocalesAndNoInventedModeControls`
  did `Files.readString(StarterTranslations.java)` and asserted the pressure-valve tooltip `put(...)` lines and phrases.
  It was the only such reader (`git grep StarterTranslations.java neoforge/src/test`). Fixed in this stage to
  concatenate every `Starter*Translations.java` in the data package (sorted) and run the same assertions, with one
  extra guard that the sources were actually found. No production change; `PressureValveCoverTextureResourceContractTest`
  4/4 after the fix; rewritten in the review round to assert the live `catalog(EN_US)` / `catalog(ZH_CN)` values of the
  four pressure-valve keys (English and Chinese) instead of source text, per CodeRabbit.

## Generated impact

None. `:neoforge:runData` reports `written: 0` and `git status` shows no generated file changed.

## Validation

Host Gradle 9.2.1 wrapper main via JDK 21 (`GRADLE_USER_HOME=.gradle-cache`, offline):

| Check | Result |
| --- | --- |
| `:neoforge:compileJava` | BUILD SUCCESSFUL in 21s |
| `:neoforge:runData` | BUILD SUCCESSFUL in 47s; `written: 0` (HashCache `written: 0`), no generated file changed |
| Generated lang SHA-256 | `en_us.json` `7956ced8…338d1b`, `zh_cn.json` `1d3030f4…62b` — identical to `git show HEAD:` on main `e53a02123` |
| Targeted tests (translation) | `BumbleBeeItemKeyTest` 4, `FilterScreenResourcesTest` 5, `StarterMachineVariantTranslationTest` 11, `FormTemplateTerminologyTest` 2, `FoodCannedNameLocalizationTest` 1, `B00EnergyMachineTranslationTest` 2, `GeneratedStarterResourcesTest` 28 — all 0 failures / 0 errors |
| `TranslationSplitGovernanceTest` | 5/5, 0 failures / 0 errors (after the review fix) |
| First full gate (before the source-reader test fix) | BUILD FAILED in 15m 16s: one pre-existing test read `StarterTranslations.java` source text directly (`PressureValveCoverTextureResourceContractTest.fourUnresolvedTooltipKeysHaveBothLocalesAndNoInventedModeControls`) |
| `PressureValveCoverTextureResourceContractTest` after fix | BUILD SUCCESSFUL in 1m 18s; 4/4 |
| Full gate (after source-reader fix) | BUILD SUCCESSFUL in 14m 34s, 61 actionable tasks (9 executed, 52 up-to-date) |
| Full gate (after review-round test improvements: live catalog comparison + live pressure-valve values) | BUILD SUCCESSFUL in 12m 53s, 61 actionable tasks (9 executed, 52 up-to-date) |

Full gate after the review round (`test build :migration-tools:verifyGeneratedArtifacts`):

- `:neoforge:test` 612 suites / 3,166 tests, 0 failures / 0 errors (`TranslationSplitGovernanceTest`
  5/5; `PressureValveCoverTextureResourceContractTest` 4/4); `:core:test` 514 / 2,986;
  `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3 — all 0 failures / 0 errors.
- `:neoforge:validateLocales`, `:neoforge:verifyPackagedData` (9,610 packaged loot tables match),
  `:neoforge:verifyPxl` (4,877 committed artifacts pixel-identical),
  `:migration-tools:verifyGeneratedArtifacts` and `:neoforge:build` passed.

## Test reachability

`TranslationSplitGovernanceTest` has 5 test methods / 16 assertion calls; the pressure-valve test
was rewritten to assert live catalog values (15 assertion calls in that method).

Mapping each new production class to the test class and test method that actually executes it:

| Production class | Covering test class.method |
| --- | --- |
| `StarterTranslations` (public delegating shell; `catalog`, `machineVariant*`, `translationKey`, `put`) | `TranslationSplitGovernanceTest.publicCatalogClassIsASmallDelegatingShell`, `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry` (calls `StarterTranslations.catalog(EN_US)` / `catalog(ZH_CN)` and compares every entry), `TranslationSplitGovernanceTest.splitKeepsBothLocalesAndDistinctTranslations`, `StarterMachineVariantTranslationTest.*`, `BumbleBeeItemKeyTest.*` |
| `StarterInterfaceTranslations` | `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry` (every interface key reaches the returned map through its method), `PressureValveCoverTextureResourceContractTest.fourUnresolvedTooltipKeysHaveBothLocalesAndNoInventedModeControls` (cover tooltip keys and English/Chinese values through `catalog`), `FilterScreenResourcesTest.*`, `CustomGearboxTranslationsTest.*`, `FoodCannedNameLocalizationTest.*` |
| `StarterBootstrapTranslations` | `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry`, `LocalizationResourcesTest.*`, `SteamBoilerFamilyRuntimeTest.*`, `SteamTurbineAssetsTest.*` |
| `StarterWorldTranslations` | `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry`, `GeneratedStarterResourcesTest.*` (ore/stone-layer/decor block display names through `catalog`), `FormTemplateTerminologyTest.*` |
| `StarterCatalogTranslations` | `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry`, `GeneratedStarterResourcesTest.*`, `ItemPipelineEndpointAssetsTest.*`, `FormTemplateTerminologyTest.*` |
| `StarterMachineNameTranslations` | `StarterMachineVariantTranslationTest.*` (11 methods: key/name replay, family names, legacy symbols), `NativeWoodStorageAssetsTest.*` (`replayParameterizedMachineName`), `BasicProcessingMenuTest.*` (`hasMachineVariantKey` / `machineVariantTranslationKey`), `GeneratedStarterResourcesTest.*` |
| `StarterMaterialTerms` | `TranslationSplitGovernanceTest.liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry` (material/form item names), `FormTemplateTerminologyTest.*`, `B00EnergyMachineTranslationTest.*`, `StarterMachineVariantTranslationTest.*`, `GeneratedStarterResourcesTest.*` |

All the listed existing test classes passed unchanged in the full gate. `everyDomainClassExistsAsItsOwnSourceFile`
only checks that the seven source files exist, so it is not counted as behavioural coverage above.

## Duplication

No structural clone; the split classes are the original single-class bodies moved apart, not a
second implementation. `StarterTranslations` keeps one delegation wrapper per public method.

## Risks / TODO

- Behaviour is unchanged, so no code path changed; the only risk is a missed `private` -> package
  visibility on a moved helper, caught at compile time.
- Issue #393 phase 2 (move translations to datagen TSV inputs, add the key-deletion whitelist
  guard, fail-closed duplicate/column checks) is not in this stage; the issue stays OPEN.
- Two of the new production classes exceed the 800-line guideline in `docs/workflow/CONVENTIONS.md`
  §9.4: `StarterMaterialTerms` is 2,200 lines (material/form terminology tables) and
  `StarterMachineNameTranslations` is 1,331 lines (machine variant name tables and legacy symbol
  tables). They are the original single-class data bodies moved verbatim, not new handwritten
  logic, and phase 1's acceptance only bounded the public main class (<500 lines). They are
  scheduled for issue #393 phase 2, which moves this translation data out of Java into datagen TSV
  inputs (the tables become TSV rows, and the two classes reduce to the pure name-composition code).
  Both are tracked in the CLAIMS B10 row and the window file.
- B10 remains open for real-client evidence of the 4 withdrawn visual families, remaining
  placeholder rows and final closeout.
