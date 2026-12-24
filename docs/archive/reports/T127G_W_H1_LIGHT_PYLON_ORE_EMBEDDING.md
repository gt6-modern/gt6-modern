# T127G W-H1 light-pylon ore embedding report

Date: 2026-08-27
Task: `T127G-W-H1-LIGHT-PYLON-ORE-EMBEDDING`

## Scope

This slice closes the light branch of the existing deep-ocean pylon feature. Noise variants 14 and 15 retain the D097 prismarine body and now restore the inherited Pyrolusite ore rolls without changing dark variants or the surrounding water-decoration scheduler.

## Preserved behavior

- Each pylon contains 203 mirrored bodies and 406 placement records.
- Exactly one `nextInt(8)` roll is consumed per body in legacy loop order.
- Only the upper mirrored cell receives ore on a passing roll.
- Light variants use Pyrolusite; dark variants remain Garnierite.
- Each body writes upper and lower prismarine before the optional ore write. This keeps a passing level-zero roll from being overwritten when the two mirrored coordinates coincide.

## Corrected prior assumption

The D097 ledger described MnO2/Pyrolusite as unregistered. The T120-verbatim material is already registered as `LargeVeinMaterials.PYROLUSITE`: legacy `MT.MnO2` is named Pyrolusite and `OREMATS.Pyrolusite` is an alias of the same object. Both historical deferral rows therefore move to `MIGRATED_NOW` under D117.

## Deliberate modern boundary

Legacy selected the light-prismarine ore carrier `ores_normal[13]`. The current modern host-aware catalog has stone/deepslate ore families but no prismarine-host carrier family, so the target is the registered ordinary `gt6modern:pyrolusite_ore`, matching D097's existing dark-Garnierite translation. A fixed-seed full-world distribution audit is not claimed by this narrow correction.

## Verification

- The pure planner is compared with an independent literal seeded legacy oracle and locks all 406 placements, 203 RNG calls, upper-only ore flags and 14/15 parity.
- NeoForge tests lock the real registered Pyrolusite and Garnierite targets.
- A platform write-order oracle proves the coincident level-zero mirror emits body, body, then ore.
- The generated deferred ledger is rebuilt from its source script with 217 total rows and ruling totals `MIGRATED_NOW=22`, `DEFERRED-MATERIAL=46`, `DEFERRED-MACHINE=10`, `PHASE_13_COMPAT=139`.
