# B03 five Electric CO2 Laser paid runtime evidence — 2026-12-31

Status: bounded five exact supplied-host runtime cases PASS on product `a252693bd6c355659f70956b96871e1168081657`, tree `aa0e314640005f8ae538ca92a1836b82fc1f9d42`, based on scope [#1221](https://github.com/gt6-modern/gt6-modern/pull/1221) merged as `aae87ee2cc3a8f43d760d06e77e3419eb328cb69`. Final synchronization, applicable integration checks and latest exact review/CI are tracked separately in [#1222](https://github.com/gt6-modern/gt6-modern/pull/1222); the following receipts are not claimed for a later tree.

## Source and reproduced defect

Pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`: [MultiTileEntityLaserElectric](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/energy/converters/MultiTileEntityLaserElectric.java), Loader L930–934, TileEntityBase10EnergyConverter and Base01Root L717. Valid nonzero EU below nominal V/2 is consumed without charging even when a previous payment is already buffered. Five non-FRONT input sides and FRONT LU output, minimum V/2, nominal V and maximum 2V, nominal output V/2, waste enabled.

[Historical RED](https://github.com/gt6-modern/gt6-modern/pull/1218#issuecomment-8246706623): exact `6020e6408a8d2d7d06889d9276b14fc71fe31592` / `82a6632cb59190b579360594b4373dfcc88551ff`, five saved red markers, driver10/server0/queue10. All nominal conversion and two direct calibration payments per tier worked; only `subminimum-cold` and `subminimum-with-paid-buffer` failed in each tier. No conversion/receiver defect. Raw archive SHA-256 `a6141273e74632731a616fb7f783b26fc36a948013af6e95bdae0fc68ced5311`. The source diagnostic remains unchanged: blob `8938d0d7a39e81994111291b60ad91d0a0cf0a5a`.

Product adds only a class-and-ID-qualified admission return to the existing NeoForge EnergyConverterBlockEntity. It runs after existing side/type/stopped checks and before generic storage/overload; existing paid buffer and all other converter families remain unchanged. No new core logic or generator/registration changes.

## Actual five native cases

[Focused and native receipt](https://github.com/gt6-modern/gt6-modern/pull/1222#issuecomment-8248835665): all seven approved focused classes, 30 tests, zero failures/errors/skips, exit0 at 07:58:01 UTC. Five original native cases all PASS, persisted lime markers and independently verified decoded region bytes. Driver0 08:02:22 UTC; server0/queue0 08:02:23 UTC. Raw archive SHA-256 `5d53ff795156702fdcc8068979538bd6b5fb33064efc37aea8c7c5be4a4d2979`.

| Legacy source ID | Nominal EU | Valid subminimum EU consumed without credit | Prior paid EU retained unchanged | Actual natural FRONT LU |
|---|---:|---:|---:|---:|
| 10101 | 32 | 15 | 16 | 16 |
| 10102 | 128 | 63 | 64 | 64 |
| 10103 | 512 | 255 | 256 | 256 |
| 10104 | 2048 | 1023 | 1024 | 1024 |
| 10105 | 8192 | 4095 | 4096 | 4096 |

Two independent real direct LU payments per tier (ten total) remained calibrated/stable. Each source case retained legal side/type/min/max and above-max simulated-overload boundaries; actual nominal output was observed on natural ticks, lateral0, source retained0, no-sink emitted/retained0, repeat0. Both cold and existing-paid-buffer subminimum offers consumed one packet without storage; sourceIssues and conversionIssues empty. These are supplied registered host/receiver fixtures physically placed in a server, not earned-host operation; no actual destructive above-max overload claim.

## Actual full regression and build

[Full receipt](https://github.com/gt6-modern/gt6-modern/pull/1222#issuecomment-8250069848) on the same exact product tree: seven fresh groups, light3513/702 XML, machine1592/202, data615/158, client128/46, other596/139, recipe138/55 and worldgen208/51, total 6790 tests / 1353 XML, zero failures/errors/skips. Forced reviewed-content verifier exit0 08:29:10 UTC, digest `b72eef7e92cb0b91e35abc7e227faaa155bd796e3cd4500e3211a27488806665`. Full and package exit0 at 09:02:35 UTC; 46 tasks, 4877 PXL tracked outputs pixel-identical. Both JARs independently SHA and full-entry CRC verified:

- Runtime SHA-256 `d976d19643449370c7e13ba6b4e6fcf4be651b5d5f0508e17dfd961670edd2f5` (62336 entries).
- Sources SHA-256 `0a38b3b4b04c29291af7c17717ac85e95653d30996c04c15ea0852f8b190abee` (61467 entries).
- Raw full archive SHA-256 `5aae27e482129e210b334e0e654253a6fdb4ff8d75c5c241cb5d41fb04d587f1`.

No generated output change expected or claimed. Scope excludes upstream CO2 Emitter production, source acquisition (separately covered by [#1207](https://github.com/gt6-modern/gt6-modern/pull/1207)), Absorber acquisition, wiring/transport/B04, other receiver families, storage schema, MP01 and entire B03 completion.
