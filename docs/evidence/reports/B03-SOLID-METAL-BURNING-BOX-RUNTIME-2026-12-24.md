# B03 metal solid burning-box runtime — 2026-12-24

Diagnostic [#886](https://github.com/gt6-modern/gt6-modern/pull/886),
runtime scope [#887](https://github.com/gt6-modern/gt6-modern/pull/887),
product [#888](https://github.com/gt6-modern/gt6-modern/pull/888).
The actual baseline on diagnostic commit `71828bb4` showed all 26 legal
source workbench patterns had no preview/no debit. Independently, 1100,
1104, 1152, 1154 had no paid fuel capability, fuel debit, ignition or
bound runtime yet adjacent boiler observed 120/144/144/144 HU after 12
ticks. Original 1102 and 1199 controls paid one coal and emitted 264
and 176 HU. [Actual diagnostic receipts](https://github.com/gt6-modern/gt6-modern/pull/886#issuecomment-8027924537).
This is a runtime-only correction; the workbench acquisition gap remains
outside this scope.

## Fixed source contract

Pinned GregTech6 revision `3703e40308c8c030763fd6297dea8b210d2a77b1`,
[Loader 522–548](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L522-L548)
and [GeneratorSolid](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/energy/generators/MultiTileEntityGeneratorSolid.java).
Each ordinary metal ID has its source rate/efficiency; dense IDs at +50
share efficiency and use 4× rate. The actual mechanical source test compared
all 26 rows against the runtime parameters, and ensured the specified fuel
map and HU family. Existing 1199 brick and 1102 bronze save formats and
fuel behavior remain intact. New variants use a distinct identity-bound
payload, with legacy_id required. An exactly validated empty old generic
shell can become an empty solid box, never paid fuel/heat; invalid, nonempty
or unexplained data is retained as raw blocked state. In particular, the
former generic catalog-shell emission fallback is no longer used for
these registered identities.

## Focused actual gates

On initial candidate `79a513e3567adb2bd7a8330302931dbcedfc83ae`,
tree `811916571c3ad3dc23c00088e5d30c33f7490add`, actual Gradle
SurvivalSteamTest 50 and pinned source parity 1, plus NeoForge
SurvivalSteamRuntimeTest 95 and MachineBlockEntityTest 47, all 193
passing with no failures, errors or skips. Both focused commands exited
zero. [Focused receipt](https://github.com/gt6-modern/gt6-modern/pull/888#issuecomment-8028420642).

## Native dedicated-world evidence

The exact initial candidate ran four separately dispatched dedicated-world
tests: ordinarylow, ordinaryhigh, denselow, densehigh. All four native
saved lime markers were observed, no simulated success. Driver and server
exit 0/0 at 09:44:47 UTC. All 27 actual registered world fixtures (26
metal plus old brick1199) passed empty/unpaid zero heat, wrong sided
activation no debit, correct non-front item capability, no receive energy,
one actual coal paid through the front, real ignition, and natural tick
conservation. Each observed 12 ticks, the first burns the coal and the
following eleven send the measured source rate to the actual adjacent
boiler. The same server's NBT reconstruction preserved the exact paid
state and pending ash. Actual measured values (not inferred rates):

| Legacy ID | Rate HU/t | Efficiency (bp) | Paid coal potential HU | Actual boiler HU | Retained HU |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 1100 | 16 | 5000 | 20000 | 176 | 19824 |
| 1101 | 20 | 4500 | 18000 | 220 | 17780 |
| 1102 | 24 | 7500 | 30000 | 264 | 29736 |
| 1103 | 16 | 10000 | 40000 | 176 | 39824 |
| 1104 | 32 | 7000 | 28000 | 352 | 27648 |
| 1105 | 112 | 8500 | 34000 | 1232 | 32768 |
| 1106 | 96 | 8500 | 34000 | 1056 | 32944 |
| 1107 | 128 | 10000 | 40000 | 1408 | 38592 |
| 1108 | 128 | 9000 | 36000 | 1408 | 34592 |
| 1109 | 256 | 10000 | 40000 | 2816 | 37184 |
| 1110 | 96 | 9000 | 36000 | 1056 | 34944 |
| 1111 | 24 | 8000 | 32000 | 264 | 31736 |
| 1112 | 28 | 9000 | 36000 | 308 | 35692 |
| 1199 | 16 | 2500 | 10000 | 176 | 9824 |
| 1150 | 64 | 5000 | 20000 | 704 | 19296 |
| 1151 | 80 | 4500 | 18000 | 880 | 17120 |
| 1152 | 96 | 7500 | 30000 | 1056 | 28944 |
| 1153 | 64 | 10000 | 40000 | 704 | 39296 |
| 1154 | 128 | 7000 | 28000 | 1408 | 26592 |
| 1155 | 448 | 8500 | 34000 | 4928 | 29072 |
| 1156 | 384 | 8500 | 34000 | 4224 | 29776 |
| 1157 | 512 | 10000 | 40000 | 5632 | 34368 |
| 1158 | 512 | 9000 | 36000 | 5632 | 30368 |
| 1159 | 1024 | 10000 | 40000 | 11264 | 28736 |
| 1160 | 384 | 9000 | 36000 | 4224 | 31776 |
| 1161 | 96 | 8000 | 32000 | 1056 | 30944 |
| 1162 | 112 | 9000 | 36000 | 1232 | 34768 |

All rows independently reconciled paid potential = actual supplied +
retained. Actual 27-row receipt SHA256
`a9a1a051a42ede44929320881f57c443012c6d35bfcdd3860ab852b582ad09c0`.
Native marker hashes (ordinarylow, ordinaryhigh, denselow, densehigh):
`cc4b56a9fdea7bbc46e7de07fa04021882553d31b04d280bb5f58a1bd1f11b22`,
`07cb8b8997b72bd3e439a05a497f9a3ba359caeb1bbe00a849972c6da9677cf7`,
`2d21581ffa760d128771735f6978e8ca5638dd74c493ba69586a0ea4c1ba3d5f`,
`a2027d147ee045d7209ae210a574efd57bf63f79a1e0e48a78d983634e461092`.
[Native receipt](https://github.com/gt6-modern/gt6-modern/pull/888#issuecomment-8028619498).

## Full combined regression and build

Actual clean combined checkout 24bf6594e513ac08b37393b7ab383ae550e4f1e6,
tree 22801dcd4192f1263f18cd9a82a440748ed8452a, completed all 6,465
Java tests with zero failure, error, skip or duplicate NeoForge classes:

| Stage | Tests | JUnit XML classes |
| --- | ---: | ---: |
| Core | 2,966 | 509 |
| Migration | 435 | 122 |
| Localization | 3 | 2 |
| NeoForge machine | 1,517 | 185 |
| NeoForge data | 499 | 115 |
| NeoForge client | 128 | 46 |
| NeoForge other | 571 | 134 |
| NeoForge recipe | 138 | 55 |
| NeoForge worldgen | 208 | 51 |

The memory-heavy groups really executed in isolated fork-every-eight JVMs.
An initial Gradle cache journal contention occurred before the machine
group could run; the previously proven independent cache enabled the
actual run without discarding the light gate already passed. No claimed
product test passed based on an environment failure.

Actual build with completed tests excluded (previously verified Minecraft
artifacts reused) exited 0 at 11:38:01 UTC; 45 tasks, 31 executed and
14 up-to-date. 9,610 packaged loot tables, 4,872 PXL artifacts and 32,115
translations validated. Both actual JARs passed ZIP CRC:

- Runtime 39,625,554 bytes SHA256 `5e9c5f54eb289729844501019ddaf006c52d2209b276e234ef3441b724711980`
- Sources 32,767,036 bytes SHA256 `494aa6e757937bc51077ae1cca4e661aef267e2b851e7d95b3806f5108cc9d5f`

The main synchronization after actual source composition added only
scope/evidence documents from #885/#889/#890, not product/test/generated
source changes. The exact [complete gate receipt](https://github.com/gt6-modern/gt6-modern/pull/888#issuecomment-8031616945)
records the results and digests.

## Limits

The registered hosts were explicit fixtures, not acquired through a
survival workbench. No acquisition, from-zero production chain,
full B03 package, MP01 multiplayer or user hardware claim is made.
Any NBT reconstruction is in one dedicated server, not a cold restart.
