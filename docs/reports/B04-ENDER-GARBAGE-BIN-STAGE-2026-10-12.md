# B04 Ender Garbage Bin / shared recovery stage — 2026-10-12

## Delivery boundary

This stage adds catalog Bin32709 as a usable nine-slot source-crafting, GUI and
automation endpoint, and extends the existing Dump32710 to consume the same
save-owned fluid garbage as the Bin. It is an independent main-based B04 stage,
not a stack on the unmerged storage inserter, filter or long-distance item PRs.
It does not complete B04 or authorize merging.

Source baseline: `fe9eccced89a2f9b3c6e9aa94e74335c7d676ab7`, tree
`797773442234df73c48c58150fcb2355da8327de`. The pinned legacy reference remains
`3703e40308c8c030763fd6297dea8b210d2a77b1`. Later main coordination-only claims
are recorded separately; baseline runs execute the untouched source tree.

## Source contract and consumers

- Nine real slots use the source 3×3 positions and vanilla menu/cursor ownership.
  All sides accept item insertion; automation cannot extract. Players can take
  pending items back through the menu. Redstone pauses item processing but does
  not refuse item insertion.
- The host's natural timer processes at `timer % 100 == 50` or a neighbor update.
  Processing sends each slot to the existing shared item pool and clears the
  slot even when an existing blacklist or saturated count rejects recovery.
- Ordinary destruction follows the source `canDrop=false` branch: pending
  slots disappear without a garbage deposit. Explosion uses the source per-slot
  two-thirds recovery chance. Chunk unloading only invalidates live access;
  it does not perform destruction or deposit.
- Fluid insertion is immediate and redstone-gated. Components are part of fluid
  identity. Overworld SavedData owns ordered long-count rows across dimensions;
  excess above `Long.MAX_VALUE` is intentionally lost while input is accepted.
  Simulation of a fresh save does not create or dirty garbage data.
- Dump's existing item behavior remains. Its independent natural fluid pass
  offers each row to the loaded handler below, up to `Integer.MAX_VALUE`, and
  debits actual accepted quantities. A Bin below is excluded to avoid a loop.
  No arbitrary 1000 mB/t cap or local Dump fluid buffer is introduced.
- The top-mounted funnel feeds the Bin. Tap and nozzle extract from the Dump,
  preferring non-gas and gas/plasma respectively, with fallback. Their existing
  transactional contracts are used. A failed funnel restores the pre-fill row
  amount exactly, including saturation; source rollback restores only the
  transaction's own outstanding drain. Stale hosts cannot start new transfers.
- The actual source crafting pattern is `OOO/OXO/PPP`: five Obsidian plates,
  three source Iron-group plates and one canonical vanilla Ender Eye produce
  one Bin. Source material1289 adds only EnderEye/gem→minecraft:ender_eye to the
  existing provider. The registered Bin stack limit is16; the Dump gains no
  invented survival recipe.
- New Bin covers are forbidden. Covers saved by the previous generic shell
  remain recoverable data, with no active policy, tick or redstone output.

## Presentation and persistence

The Bin retains its existing catalog identity/name and source textures. Its
render model uses the top full-width slab and inset body, while collision remains
the inherited full block (`TileEntityBase01Root:833`, `TileEntityBase06Covers:471–478`); only
32709 gains the matching material tint. The source trash GUI texture is CC0,
without the GregTech logo. Three bilingual tooltips explain shared recovery,
redstone behavior and irrecoverable blacklisted/overflow input.

The existing machine envelope contains a versioned Bin inventory payload.
Parsing validates every slot before replacing live contents. An older generic
shell without the payload loads as an empty Bin and retains recoverable covers.
The fluid pool has its own versioned save payload. Route/cache/player state is
not substituted for persisted item/fluid contents.

## Validation status

This is a draft implementation for independent review, not a completed B04 package.
All counts below identify their actual source binding; an invalid capture is not a pass.

| Evidence | Result and binding |
| --- | --- |
| Untouched affected main Java baseline | 85 fresh tests passed; zero failures/errors/skips |
| Untouched affected main native baseline | 21/21 passed; normal stop and exit0 |
| Untouched main official full native | INVALID: original1800-second capture timed out, child exit-9, no COMPLETE/XML |
| Java and aggregate build | 4156 tests passed across fresh executions: core1993, NeoForge1832, migration328, localization3. Final fixture-version test/build passed and reran NeoForge1832 fresh; other modules were reused. This precedes the later restart-test registration-only repair; no new full Java run is claimed for that repair. |
| Affected native development lane | First run37/38; the Bin reload fixture then waited for a real observed host tick while still paused. The original2tick release,23-item conservation and600tick ceiling stayed intact. Single-case rerun and complete38/38 passed, normal stop/exit0. These runs precede the registration-only repair. |
| Independent-process persistence | Original60000ms and development180000ms startup attempts were INVALID before any test, in existing global recipe bootstrap. The300000ms development lane passed three distinct JVMs with normal save-all flush/stop/exit0. Repeated on the repaired registration class: all3 passed; same-save recovery conserved52 items and5000mB, with110 further ticks without duplication; independent fresh-save simulation created no fluid SavedData. This is development evidence, not default-watchdog acceptance. |
| Original-configuration candidate full | INVALID: default60000ms watchdog and1800-second capture, timeout1800.088s/native exit-9,949 discovered, no COMPLETE/XML. Three restart helpers were wrongly included; same-process verification and fresh-save assumptions failed in this run. These new failures are not relabeled as old environmental failures. |
| Restart helper registration repair | Removed unconditional GameTestHolder registration; the MOD RegisterGameTestsEvent registers the three helpers only with explicit JVM property gt6modern.enderGarbageRestartTests=true. Original method bodies/timeouts remain. Missing/false property registers0, true registers exactly3. Real default discovery is946, exactly the prior949 minus those3 with every other ID/required flag unchanged. This short discovery run is INVALID_DISCOVERY_ONLY, not a full pass. New-source three-process restart passed as above; formal full was not rerun after repair. |
| Full comparison | BLOCKED: no complete valid full main baseline; no zero-regression claim |
| Official generation | Two actual passes passed; second run executed both generators,47529 payloads unchanged (47490 resources +39 migration outputs), HashCache written0/removed0 |
| Final packaged resources | Rebuilt after registration repair;92 runtime/source JAR entries and7 pinned PNGs byte-exact. Final runtime SHA256645184a803363e38ba05a7b292edf137ab6dc0d85b9030442b5b683f3ed699f4; sources SHA256672471dbdd19907417021005ff07772bbf0dba636e467c3fc32d5c5f4c9073aa. Compile/package captures' reused XML are not fresh tests. |
| Python QA | 53 fresh tests passed |
| Real two-client TCP gameplay | Not verified; embedded ServerPlayers and RCON are not TCP gameplay clients |

The restart helpers must run in their prescribed sequence on separate normally
stopped processes; they are not ordinary full-suite tests. Enabling their property
for a normal full GameTest capture would reintroduce their incompatible preconditions.
The production runtime and recipes were unchanged by this registration repair.

The acceptance lane must exercise actual source crafting and placement from
explicitly supplied source ingredients, nine-slot GUI requests and disconnect,
natural recovery into real item and fluid consumers, physical chunk unloading,
redstone, saturation/rollback and separate JVM restart. Supplying plates/tools
as a fixture is not evidence of an ore-to-all-plates manufacturing chain.

Original failures, logs, XML and capture terminal records remain retained under
their own source bindings. Invalid historical captures are not baselines and
interim result markers are not complete aggregate runs. The only native JVM is
serialized; candidate edits never enter the untouched baseline run.
