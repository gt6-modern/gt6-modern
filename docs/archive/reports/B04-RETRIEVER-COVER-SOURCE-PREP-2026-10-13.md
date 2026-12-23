# B04 — Retriever1031 isolated source preparation

## Task

Prepare exactly one Retriever cover profile and an **unregistered** acquisition/reset
recipe provider inside the existing B04 package. This is source preparation, not
runtime delivery, natural-acquisition closure or completion of B04.

Product parent: `9d6b79fd1d928b3dfe7e42704d16f65f8dc55536`.
Coordination-only main: `6593e8645504bcc9bbed30c055a5e26c8c24cc4b`,
CLAIMS blob `bf164fb705cdaa776f026b0d41ad32e7b5f8c0d1`, seven-new-path
window “B04 Retriever1031 isolated source preparation (2026-10-13 20:00 UTC+8)”.
That claim was read at the fixed remote commit before edits. Main was not merged.
A normal separate Git worktree uses sparse checkout; existing product sources,
generated files and the active Robot Arm worktree were not edited.

## Changed

- `core/.../attachment/RetrieverCoverProfile.java`: exact identity1031 and item,
  ITEM_PIPE host requirement, ticking placement predicate, source tool costs,
  server-global phase and resume-marker entry/consumption logic. Its immutable
  configuration helper retains carrier+metadata-equivalent variant, discards
  optional data, toggles inversion and clears only the sample with soft hammer.
- `RetrieverCoverProfileTest.java` and `retriever-cover-source.tsv`: literal
  independently transcribed source expectations, real catalog cross-check,
  exact-ID exclusions, placement truth table, signed clock boundaries, every
  attempt gate, off-phase one-shot consumption, sample/inversion behavior.
- `neoforge/.../data/RetrieverCoverCraftingRecipeProvider.java`: source-crafting
  RPR/CQC plus a source-shapeless single1031 fresh reset. No registration.
- `RetrieverCoverCraftingRecipeProviderTest.java` and
  `retriever-cover-recipe-source.tsv`: literal pattern/count/ingredient/provenance
  checks; real registered component-aware Electrum curved-plate ingredients and
  exact LV-piston/Filter items; actual reset serializer, fresh output and rejected
  extra slots; isolated provider output contract of exactly two recipe files.
- This report is the only documentation changed.

## Legacy references

All references below are relative to `GregTech6/gregtech6`, pinned and locally
verified at `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `src/main/java/gregapi/cover/covers/CoverRetrieverItem.java:49–149`:
  placement50; resume55–56; pre-tick60–78; costs95–119; sample capture125–138;
  insert/extract interception141–142 and saved visual147.
- `src/main/java/gregtech/items/MultiItemTechnological.java:90,135,170,421`:
  exact identity, reset, cover recipe and source piston recipe respectively.
- `src/main/java/gregapi/tileentity/connectors/ITileEntityItemPipe.java:75–104`:
  inbound scan, step costs, capacity and directional connectivity.
- `src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeItem.java:189–273`:
  transfer counters and connection predicates; canAccept273 is connected-only.
- `src/main/java/gregapi/util/ST.java:455–479,613–629,702+`:
  physical sided order, first successful slot pair, bounded move, same-slot
  protection and world-target branch.
- `src/main/java/gregapi/tileentity/base/TileEntityBase06Covers.java:145–151`:
  inherited crowbar removal work10000, separate from the Retriever tool handler.

## Behavior preserved

One exact cover ID `gt6modern:cover_retriever_item`, paid item
`gt6modern:standalone_multi_item_technological_1031`. No prefix/tier inference.
Tools: screwdriver1000; soft hammer10000; magnifier1; inherited crowbar10000.
The core constants do not themselves authorize or charge platform tools.

Source pre-tick requires server authority, not stopped, an item-pipe host,
available host capacity and either `SERVER_TIME % 20 == 15` or any nonzero
resume marker. Resume sets marker1. Stop does not erase an existing marker.
Only entry past all conditions clears it, before scanning, even when no source
can move. Java's signed remainder is retained, including negative wrap values;
there is no host-local timer, floorMod substitution or catch-up.

An absent sample allows all valid items even in inverted mode. A configured
sample compares carrier and metadata-equivalent variant but ignores optional
NBT-like data. Empty-hand configuration does nothing; a second sample does not
overwrite the first. Soft hammer preserves inversion. No platform sample capture,
save codec, permission check or installed-cover consumer is implemented here.

Recipe L170: RPR/CQC, two Electrum curved plates, one LV piston12061,
two `gt6modern:circuit3` ingredients and one Item Filter1023, yielding one1031.
CR.DEF_REV has no MIR flag. L135 is a separate one-occupied-slot reset producing a
fresh fixed1031 stack, without configuration/name copying. Existing source recipe
serializers are reused; no synthetic ingredient providers are added.

## Intentional differences

No new gameplay difference is introduced by this unconsumed preparation.
The helper uses the existing finite Filter-block carrier/variant model in D172;
it does not claim universal pre-flattening metadata equivalence. Existing
Filter Cover1023 registry-only policy is unchanged, as documented in
LEGACY_MAPPING. Optional component data is deliberately ignored for Retriever.
No persistence format is invented or declared compatible with legacy saves.

## Validation

- Confirmed product parent and pinned legacy Git HEAD; active Robot Arm source
  was clean when inspected before worktree creation.
- Read the exact pinned source and the independent source rows; inspected actual
  attachment catalog entry at `migration/generated/energy-transport-cover-catalog.json:23812`.
- Static seven-path diff scope and `git diff --cached --check`: PASS before commit.
- New JUnit methods: six authored, **NOT_RUN**. Their existence is not test success.
- Focused Java tests, full `./gradlew test`, `./gradlew build`, datagen,
  GameTests, world/restart tests and client checks: **NOT_RUN**.
  Robot Arm exclusively owns the JVM/Gradle/datagen window. No JVM was started.
- Existing generated item tags inspected: circuit6/7/8 are present, circuit3
  absent. A search of generated recipes found no12061 reference. This proves
  the inspected provider gap, not a complete progression graph evaluation.
- No provider registration, generated outputs, fake circuit tag, seeded
  acquisition fixture, GitHub write or runtime acceptance claim.

## Documentation updated

Only this dedicated report. `LEGACY_MAPPING.md`, `DECISIONS.md`,
`PARITY_MATRIX.md`, CLAIMS and asset provenance are unchanged under this window.

## Risks / TODO

The future runtime must implement the real source consumer, **not reverse
Conveyor or existing outward/path-only item routing**:

1. Inbound scan with `scanPipes(host, map, 0, true, false)`, capacity and connector
   compatibility; order by accumulated step cost. Legacy HashMap ties have no
   stable ordering guarantee; any modern tie rule must be stated explicitly.
2. In each scanned pipe, inspect physical sides allowed by
   `canAcceptItemsFrom(side, host)`, skip the host's covered destination face,
   reject item-pipe sources, and move directly from an external inventory to the
   covered host neighbor. Do not route through or mutate pipe inventory.
3. First successful source/target slot pair only; one to64 items, item max-stack
   and target total limit included. Respect physical sided permissions. On success
   charge every pipe in the **already traversed prefix**, including earlier
   branches outside the actual source route. Failure charges none. Do not add
   pipe-inventory disabled-I/O or settling gates absent from these source calls.
4. Preserve existing separate Brass/catalog networks (D159), controller/pre-tick
   order, stopped/resume state, loaded-current owner checks, versioned saves and
   rollback of exact source slots/components. Existing pipe counters use level
   time buckets whereas this cover uses the global server phase; integration
   must explicitly reconcile that existing boundary.
5. Endpoint adapters must remain bounded. Existing owned storage and vanilla
   transfer support does not establish unknown capability/relay/portal/part
   support. Do not turn unknown block entities into world ejection. World target,
   short acceptance, exceptions, max-stack16/1, full targets, same-owner aliases,
   unload/replacement and permissions need real consumer tests.
6. Finite modern metadata extraction can reuse the reviewed Filter-block
   identities, but the current adapter still encodes optional patches and can
   fail. That failure boundary must be handled before runtime use. Do not reuse
   Filter Rule.item exact optional matching, progressive wildcard relaxation or
   empty whitelist semantics for Retriever.
7. Circuit3 provider and natural LV-piston12061 manufacturing remain open;
   source piston L421 further needs motor and material parts. The Electrum curved
   plate/tool chain and supplied Filter1023 also need natural-acquisition evidence.
   Neither fabricated tags nor a higher-tier item substitution closes this gate.
8. Runtime/save lifecycle, resources, paid interactions, independent-process
   restart, native acquisition and the six authored tests remain unvalidated.
   Existing generic Retriever fixtures remain legitimate until a separately
   coordinated runtime implementation replaces this generic consumer.

## Next task

Continue the existing B04 package with a separately coordinated Retriever
runtime/integration window and sole-JVM validation handoff. Do not implement it
within this seven-file preparation window.
