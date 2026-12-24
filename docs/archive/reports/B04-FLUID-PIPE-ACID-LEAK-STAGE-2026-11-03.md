# B04 fluid-pipe acid leakage — bounded implementation

Scope: #575 merged as `29bd5eb6b042aeadefea9a03154ee891b67b78f9`; branch `agent/dot/b04-acid-leak-20261103`, draft PR #577. This stage does not complete B04. The B00 aggregate-output window was used and released. The acid decision was appended in the separately granted DECISIONS window; CLAIMS remains separately coordinated.

The candidate admits catalog acid into fluid pipes while retaining magic and kind checks. It samples the original fluid before gas, plasma and acid handling, commits at most 16 mB acid per channel, applies chemical damage and poison, and rolls corrosion before the existing overtemperature path. Pool rejection preserves the full fluid components and does not count as throughput; successful corrosion recovers all channels before removing the host. Protection follows the pinned GT6 chemical hazmat membership, creative-player and exact Skeleton rules; the new damage type respects normal armor and supplies English and Chinese death-message entries.

## Evidence and status

- Baseline acid-admission red: `/workspace/b04-acid-evidence/red.log`. A separate native control deliberately disabled only the acid branch in an independent worktree: `acidgasemptiedstillpoisonsandrolls` reached its bound structure and failed as expected with `acid rolls even after gas empties` (`acid-branch-disabled-driver.log`, `acid-branch-disabled-server.log`, `acid-branch-disabled-results.jsonl` under the same evidence directory). The control source was restored byte-for-byte afterward; this expected red is not a product failure.
- Source head `5dc6a5a6c8b7ee2e647117af801d4923b2e310c1`: Java 21 `./gradlew test build --no-daemon --console=plain` passed, `BUILD SUCCESSFUL in 14m 21s`, 56 tasks (`/workspace/b04-acid-evidence/full-build-final.log`). An earlier candidate also passed the complete build (`full-build.log`); neither run validates later test changes.
- Source head `32a7af274728b0ad165755a88e28673441b8227b`: complete Java 21 `test build` passed in 17m 55s, 56 tasks (`/workspace/b04-acid-evidence/full-build-32a.log`). The final source head differs in one native test only. Its first isolated-worktree complete build failed because that worktree had an uninitialized `legacy-reference` submodule: `verifyReviewedContent` and two `ReviewedContentGeneratorTest` cases reported `Invalid universal source legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java`. Logs/XML are retained as `full-build-192.log` and `full-build-192-migration-failure.xml`; the rerun in the original worktree with the pinned submodule succeeded (`full-build-377.log`).
- Final code/test tree (`19260fd3d`, unchanged by report-only commits `3774fed85` and `55946c438`): Java 21 `./gradlew test build --no-daemon --console=plain` passed in 22m 21s; 56 tasks, 7 executed, 1 from cache, 48 up-to-date (`full-build-377.log`). Source submodule was `3703e40308c8c030763fd6297dea8b210d2a77b1`. XML archived at `full-build-final-xml.tar.gz`: core 2,384 tests, NeoForge 2,629 and migration 387, zero failures/errors/skips in these suites. Final NeoForge jar SHA-256: `c7fe4986c904039151aaf66b9f05d60f8d29166932b085185fcaa56e7818c875`.
- Source head `19260fd3d0b72085203233fcc5ae8a6a8926be33`: 36 individually invoked native tests passed (13 acid plus 23 gas/plasma/overtemperature/removal regressions), with exact test ID, binding metadata and pass marker per invocation in `/workspace/b04-acid-evidence/native-32a-results.jsonl` and server log `native-32a-server.log`. The independent worktree was at `32a7af274` with the tested GameTest source byte-identical to `19260fd3d` (SHA-256 `26626174e46cf61c3cdbcc7d555e9fa77164cdbd95e59e5af4bc51a0c12cbefd`); that is the only source difference between those commits. All 36 selected method names were checked globally unique in the GameTest source tree. Physical chunk eviction/reconstruction is tested; this is not a JVM restart.
- A later native test for armor initially failed at `normal armor reduces chemical damage` on candidate `960d25fc9`; the raw failing result and server log are retained in `native-960-results.jsonl` and `native-960-server.log`. The corrected test waits for equipment processing and passed on `19260fd3d`; retry and hot-acid/overtemperature cases also passed. The corrected code/test tree also passed the complete build above.
- Datagen ran twice with no second-run locale/coverage writes or hash change (`datagen1.log`, `datagen2.log`, `locale-hashes-before.txt`). Separate reviewed-content generation and verification passed; verification hash `6faa8907762b4aa0ba857b13bc2937f20b8abf3c2c095d19d89b5833f41fb5f3` (`migration-generate.log`, `migration-verify.log`). English and Chinese generated death-message keys were checked.
- Ordinary Codex review completed without unresolved findings on report-only head `55946c4388243edd88c170b53971b642098f9d2d`; subsequent changes require fresh review. The earlier death-message finding was fixed by `5dc6a5a` and the kill-credit native test passed; its old discussion and the later retry-test discussion are both outdated but remain unresolved pending coordination; the retry assertion was fixed by `32a7af274` and passed natively.
- Full GameTest suite: **NOT RUN**. #569 is an independent known issue and is not hidden or a reason to stop this stage. No B04-wide completion is asserted.

## Native method reachability

Each row was launched separately, returned `Running 1 tests`, and had its exact ID in the structure metadata and green terminal marker. Names were unique in the source tree.

| GameTest ID | Result |
| --- | --- |
| `acidgasemptiedstillpoisonsandrolls` | PASSED |
| `acidrangeprotectsequipmentandextendspoison` | PASSED |
| `acidcorrosionrecoversallchannelswithoutneighborflush` | PASSED |
| `acidrejectedpoolcannotdamageordestroy` | PASSED |
| `acidnativeproofprotectionandsimulation` | PASSED |
| `acidprotectionmixedpartialcreativeandskeleton` | PASSED |
| `acidphysicalevictionrestorescomponentsandstalehostisinert` | PASSED |
| `acidnaturaltickerdrainsandpoisons` | PASSED |
| `acidcorrosionrejectedrecoverykeepshostaftercommittedleak` | PASSED |
| `aciddeathmessagekeepschemicalkeywithkillcredit` | PASSED |
| `acidrespectsnormalarmorandhurtcooldown` | PASSED |
| `acidrejecteddebitretriesonnexttickandduplicatetickisinert` | PASSED |
| `hotacidcorrosionrollprecedesindependentoverheatroll` | PASSED |
| `plasmagasemptiedsamplestillattemptsbotheffectsandnormalcooldown` | PASSED |
| `plasmasourcerangeequipmentcreativeandimmuneentities` | PASSED |
| `plasmaorderedcapseverychannelproofandretainedheat` | PASSED |
| `plasmarejectionsuppresseseffectsandmeltdownrestoresexactcontents` | PASSED |
| `plasmaleakprecedesmeltingallchannelswithoutneighborflush` | PASSED |
| `plasmanaturaltickerrunsbothbranches` | PASSED |
| `plasmaphysicalunloadpreservescomponentsandresamples` | PASSED |
| `plasmadistributionfollowsleaksandinitiallyemptydoesnotleak` | PASSED |
| `gasleaknaturaltickerhassourcerangeandarmor` | PASSED |
| `gasleakchannelscommitonceandrejectedpoolrestores` | PASSED |
| `gasleakninechannelsanddownstreamconserve` | PASSED |
| `gasleakphysicalunloadconservespoolandremainingcomponents` | PASSED |
| `overheatperchannelandretainedemptyordering` | PASSED |
| `overheatmeltsafterallchannelrecoverywithoutneighborflush` | PASSED |
| `overheatpoolrejectionpreventsdestruction` | PASSED |
| `overheatconcretefireeligibilitymatrix` | PASSED |
| `overheatnaturaltickerignitesandconserves` | PASSED |
| `overheatphysicalunloadresetsandresamples` | PASSED |
| `removalsinglechannelnoneighbor` | PASSED |
| `removalfourchannelsnoneighbor` | PASSED |
| `removalninechannelsnoneighbor` | PASSED |
| `removalpartialneighborbeforerecovery` | PASSED |
| `removalneighborgarbagebinconserves` | PASSED |
