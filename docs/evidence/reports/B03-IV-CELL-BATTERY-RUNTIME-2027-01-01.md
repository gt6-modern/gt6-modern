# B03 ordinary/large higher battery boxes and supplied IV power cell — 2027-01-01

Status: bounded native runtime PASS, latest full integration and final review pending. Functional batch [#1280](https://github.com/gt6-modern/gt6-modern/pull/1280) on `agent/dot/b03-energy-power`, based on accepted [#1277](https://github.com/gt6-modern/gt6-modern/pull/1277) family acquisition. B03 remains ACTIVE.

## Source and historical observations

Pinned [Loader_MultiTileEntities L1099–1100](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L1099-L1100) identifies 14600/14601 as portable single-block cells. `MultiTileEntityAneutronicFusion` extends `TileEntityBase09PowerCell`, which disallows injection, exposes a filled source creative identity, and collapses the depleted item to its own empty variant. The filled catalog row has EU minimum 1, recommended/maximum 8192, capacity 1,024,000,000. This is a portable energy consumer, not a reactor or multiblock simulation.

Actual pre-product executable `849db824e0e7834dc3b6b27a49be598abd06558a`, tree `b0d08555337faf601aa40794b781caa07c1bcbc5`: four real ordinary/large HV/EV natural charge/drain/emission PASS and two bounded IV compatibility controls PASS. The latter admitted a lower EV item with zero IV budget, rejected wrong LU, recovered exactly once, and observed 14601 registered but lacking a portable adapter. Eight outcomes were not inferred from six tests. Original native raw SHA256 `af32932d055082765b0e0f7722dfc909a2be0e84c28a349df392e71f3ac3652a`.

Actual next diagnostic `2e4f0966bc7cc6ea3adfa1a345f55d2ab856e2ae`, tree `1c59c7f29c036640d1afc4ab8e69b4ffad72d7af`: 10085 and 10095 physically earned and placed (large real transformer payment included). Both supplied real registered 14601 failed at SOURCE_CELL_BOUNDARY, no portable interface. Two saved red, driver/queue10, server0. Original native raw SHA256 `9b9139687750e08bafe740a7d94013079b078c2ed83b9f4979bb13d01fd98521`.

## Actual product acceptance

Exact source `22514d2cb6d11fbeb626b7d416d9655ba7d59207` / tree `d220d7efd2b8cc087a86bbd033ca0b63945b7deb`: register the two exact existing catalog IDs as passive battery identities, own empty variant, immutable source capacity and one-way packet window. No generic widening of existing lead-acid, LU, or other power-cell parameters. Existing item and block paths preserve category IDs. A focused unit test covers wrong family, wrong voltage, stack size, injection refusal, actual registry/BE identity and own empty-variant collapse (near-threshold unit fixture only; no survival manufacture claim).

Eight unique saved native green markers, driver/server/queue0; source entire raw archive SHA256 `360d0239b86bc9f34ac53f12a63b750146178a6c138c0df79eb1650bb7d8bbb4`, all decoded region hashes verified. [Actual receipt](https://github.com/gt6-modern/gt6-modern/pull/1280#issuecomment-8280548744).

| Earned host / slot | Initial or paid EU | Recovered cell EU | Host buffer EU | Front receiver EU |
| --- | ---: | ---: | ---: | ---: |
| Ordinary HV 10083 / 3 | 499,712 | 10,240 | 478,720 | 10,752 |
| Ordinary EV 10084 / 3 | 2,007,040 | 40,960 | 1,923,072 | 43,008 |
| Large HV 10093 / 15 | 1,967,104 | 10,240 | 1,946,112 | 10,752 |
| Large EV 10094 / 15 | 7,933,952 | 40,960 | 7,849,984 | 43,008 |
| Ordinary IV 10085 / 3 | 1,024,000,000 (supplied cell) | 1,023,672,320 | 327,680 | Not tested |
| Large IV 10095 / 15 | 1,024,000,000 (supplied cell) | 1,023,672,320 | 327,680 | Not tested |

HV/EV: actual same-tier cell low-band natural drain and high-band recharge, front-only receiver, lateral0, exact total conservation, exact physical recovery once. IV: genuine separately supplied charged registered cell, exact actual natural low-band drain, no injection, recovery once. Separate IV lower-EV negative controls still receive no IV budget, reject LU and recover exact source stack once; `IV_RUNTIME_NOT_PROVEN` denotes unproved broader charge/emission, not a failure or a claim that the supplied-cell drain is unimplemented. No source manufacture is tested here. Focus 25 tests/5 XML all F/E/S0, raw SHA256 `c0e5938feb2ab103f5a737df8d82b02ecdfcd5170112d038fc31aec7217933e1`.

## Latest integrated validation

An initial full run on `d220d7ef` failed a single data assertion: the old aggregate passive battery count expected 39 while the actual 41 registered passive identities include 14600/14601. Every per-identity model, facing, texture and path check preceding the count passed. Historical failing raw SHA256 `fc603b1ecd9a5cccebfcd08cbe956b389d6f720e7047453be77f0c2b1029f621`. The correction now asserts the exact additional pair, total 41, without weakening any asset check; production code unchanged.

On `528a1bcdec7d73c7995fc1a491683345953fbde4` / tree `19627206eafa81284e2ce3d05e375cb8cb02eb96`, both official data generation passes wrote no tracked change, all 51,038 manifests identical; forced reviewed content verifier passed. Fresh groups 3,517+1,602+620+129+619+140+211 = 6,838 tests / 1,360 original JUnit XML, zero failures/errors/skips, all group exits 0. Build exit 0, 46 tasks, 4,877 PXL files; both JAR byte hashes and CRC independently checked. Sources JAR SHA256 `38e4f2d282caec81b625d3eb34c0d809b8c30e03ac6ed5b42556508f7c762d9c`, runtime JAR SHA256 `7bc271c8010b40193a02b1c587618b44cf4f06f534f5c5255b291e5753882771`. Raw full archive SHA256 `2cd5475d7038f358e4c37715b6cdc5eba3da231ce1ac70eecf6bb1b9727d9d76`, dual-JAR archive SHA256 `e849ee0304d870089b5da447aece10518dde12997d4fe077bbf6a9bef7aa022b`. [Full run receipt](https://github.com/gt6-modern/gt6-modern/pull/1280#issuecomment-8281638153).

Latest actual `204b7c946904ce14070a8aa143ad4d300daf5dda` / tree `6372f4df1932f36a5a554c46fca40de133eb3ccf` synchronizes #1283 main `0fcf4643b889cac2dbb996d9f897bd63ca7913dc` five upstream B06 worldgen GameTest/evidence paths without changing the product. [Codex](https://github.com/gt6-modern/gt6-modern/pull/1280#issuecomment-8281210039) no major findings, [ordinary CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53139578725) success. Actual forced compile, reviewed-content verifier, 101 tests/17 original XML all zero failures/errors/skips, build46 tasks and both JAR byte/CRC verification completed at 13:45:19 UTC. Raw SHA256 `63adbe7841cc9b1b7f1a4cd1feb386f388a9919f5316125481acc8c1481c7e32`, dual-JAR archive SHA256 `809d88c1e3932ea43920c2de78c19117d38fee67a1b496001e414b006b476c01`.

After #1282 accepted main `810dade1ef4cbdb173f1b9c35626d4743dc771d2`, seven upstream B02 paths entered latest `1e8eeaf04bce314493b6318c246275a66813e1cb` / tree `3881e32fee04643f6186eeebb9c1636e9d2bf792` without changing B03 product/native witness. Latest forced compile, reviewed-content verification, 113 fresh focused tests /20 original XML zero failures/errors/skips, build46 tasks and 4,877 PXL, both JAR bytes and CRC independently verified, wrapper exit0 13:53:14 UTC. Sources SHA256 `d8fdc9ff4f14e7e317b8fe6298b6258a05500d784b06840809a354a730246c9a`, runtime SHA256 `6d8c82ae6d7266bc0c201a7e8207750fb9e79a6f404dc42774a7cf2f388e5c52`; raw archive SHA256 `1b0d3e1ae879fa990128c4cc7c35e18ceafff4393096c1606cb0c4548d96a276`; dual-JAR archive SHA256 `178783f3351041bb94ee7d3e7d14275d6a2ea43c2381a0824933d491616ec0ef`. [Codex](https://github.com/gt6-modern/gt6-modern/pull/1280#issuecomment-8282440787) clean and [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53147254770) passed on executable head. Each receipt remains bound to its executable tree; final docs and newest exact review/CI after any later update.

Not proved: IV recharging, IV ordinary/large front output, physical empty-cell transition over a full discharge, survival manufacturing/filling, other rechargeable source families, all B03 power chains and whole-package completion. Unit collapse logic proof is not a physical long natural run.
