# B04 Robot Arm Cover: independent source preparation

## Task

B04 — storage, transport and automatic control; Robot Arm source-preparation stage.
Base: `fdddd90a24ed78495e840077cc265879546a55c4` (Conveyor candidate).
Scope: sixteen new paths registered on main CLAIMS commit
`d1ab883137793ff3eb2dbe077a2f5a1fcb23cd9b`.
This is an **unconnected source candidate**, not a playable feature or B04 completion.

## Changed

- Core `RobotArmCoverProfile` and independent registration fixture: ten exact
  identities, global timing, signed raw-slot selection, independent direction,
  initial state, monkeywrench/screwdriver transformations and source tool work.
- NeoForge unregistered `RobotArmCoverCraftingRecipeProvider`: ten source recipes,
  real existing motor/piston IDs, component-backed sticks, actual transport
  conductors and tier circuit tags. No circuit provider is added.
- Unconnected `RobotArmCoverTexture`: exact-family front/back texture selection.
- Source unit/resource contracts, circuit availability fixture and four byte-exact
  pinned non-logo assets; provenance is in the companion asset report.
- No existing production, registration, renderer, tick/interaction, translation,
  shared provenance/coordination, B01 or generated file is changed. No event
  subscriber is added. The recipe provider is not registered with datagen.

## Legacy references

All source references are under `GregTech6/gregtech6` commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregtech/items/MultiItemTechnological.java:48–53,418–422,700–705`:
  ten registrations, motor/piston/Robot Arm recipes, six native circuit tiers.
- `src/main/java/gregapi/cover/covers/CoverRobotArm.java:42–116`: placement,
  configuration, scheduling, transfer selection, visuals and interception.
- `src/main/java/gregapi/util/ST.java:513–555,615–628,667–698`: selected raw slot,
  first successful slot pair, move limit and designated-end any-face permissions.
- `src/main/java/gregapi/util/CR.java:130–164,281`: MIR is independent from REV.
- `src/main/java/gregapi/data/MT.java:3631–3642,3691`: conductors and Electric_T.
- `src/main/java/gregapi/data/CS.java:166` and
  `src/main/java/gregapi/load/LoaderOreDictReRegistrations.java:375–383`:
  circuit0–9 and higher-tier acceptance by lower-tier requirements.
- `src/main/java/gregapi/tileentity/base/TileEntityBase06Covers.java:139–151`:
  crowbar removal work 10000.

## Behavior preserved

Only 12080–12089 exist: ULV/LV/MV/HV/EV/IV/LuV/ZPM/UV/PUV1, timing
512/256/128/64/32/16/8/4/2/1. `due` uses the global phase including signed
counter wrap. Constants describe a 64-item maximum; this stage does not move items.

Selection is a signed short. Negative values select source raw slot `-1-value`;
nonnegative values select destination raw slot `value`. This is independent of
outward/inward direction. Normal placement is outward, destination slot0. Pipe
placement is inward, source slot0. Monkeywrench costs1000, reverses normal direction,
and forces pipe inward/source selection without changing its represented slot.
Screwdriver costs200, steps +1 or sneaking -1 with short bounds; pipes cap at -1.
Magnifying glass costs1 and crowbar10000. No energy fee is introduced.

Recipe pattern is `CCC/MSM/PES`, output1: conductor3, motor2, stick2, piston1,
circuit1. Six low tiers use insulated Pb/Sn/Cu/Au/Al/Pt single cables; MV accepts
both copper and annealed copper. Upper four use actual Graphene single wire.
Electric_T stick materials are tin_alloy, steel_galvanized, aluminium,
stainless_steel, chromium, titanium, iridium, osmium_elemental, trinitanium,
trinaquadalloy. `CR.DEF_REV` excludes MIR: `CCC/MSM/SEP` is not an allowed mirror.

Circuit ingredient tags preserve the intended higher-to-lower contract instead
of hardcoding a same-tier item. The fixture records native source acceptance:
requirements0/1 accept30301–30306;2 accepts30302–30306; ...;6 accepts30306.
Requirements7–9 have no native source provider. This source contract is separate
from baseline modern availability: tags0–5/9 are missing;6 directly contains30306
and includes7;7 includes8;8 is empty. Existing motor12000–12009,
piston12060–12069 and native circuits30301–30306 are catalog identities, with
DEFERRED_RECIPE acquisition. Their existence is not a closed manufacturing chain.

## Intentional differences

None introduced in the modeled source semantics. This stage intentionally leaves
all activation and platform transfer integration pending within B04.

## Validation

- Static source review: exact identity bounds, signed selection/short clamp,
  ingredient counts/types/material IDs, MIR exclusion, current B01 tag definitions,
  absence of activation changes and asset provenance checked.
- Four source resources copied byte-for-byte; SHA-256, PNG16×64 RGBA and two-tick
  animation metadata inspected with Python. Git diff whitespace/scope checked.
- Java compilation, unit tests, `./gradlew test`, `./gradlew build`, official
  datagen, native GameTests, server/restart, multiplayer: **NOT_RUN**. The active
  Conveyor/Pump validation ownership explicitly forbids another JVM in this stage.
- Prepared tests include exact catalog/profile contracts, all direction/slot
  combinations and boundaries, JSON recipe/count/provider output contracts,
  real stick ingredient matching, current B01 output gaps and asset byte contracts.
  The B01-provider test is a preparation-baseline assertion and must be updated
  when its separately authorized circuit binding work lands.
- No full-recipe craft success, runtime mirror rejection, codec/network roundtrip,
  provider reachability or acquisition closure is claimed by static JSON checks.

## Documentation updated

Only this preparation report and the dedicated asset-source report. Shared
`LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` and
`topics/ASSET_PROVENANCE.md` are unchanged, as required by this stage's scope.

## Risks / TODO

The candidate is unconnected; acquisition remains open. After stable Pump parent
inheritance, an explicit shared-path window is needed for cover registration,
source-valid host/slot adapters, interaction/saved configuration, runtime transfer,
renderer/tooltip/localization, source recipe activation and circuit bindings.

The designated endpoint is a raw inventory slot with **any-face** extract/insert
permission, not a sided-handler index and not a physical-face-only assertion.
The other endpoint retains accessible-slot traversal. Destination validity and
limits still apply. Legacy performs at most one successful slot pair,1–64 items,
server-only, global due tick, and only while covers are not stopped. Preserve
component identity, loaded/current endpoints and exactly-once ownership; Queue
and Mass Storage require deliberate raw-slot mapping. Do not inherit Conveyor's
physical-face tests unchanged or expose an unrestricted raw handler. Unknown
aliases/third-party endpoints need a real supported contract before acceptance.

Complete runtime conservation, lifecycle/restart, stop gates, tool costs,
permissions, player/survival crafting and asymmetric mirror tests remain pending.
No new high-tier circuit provider or B01 rewrite is authorized here.

## Next task

Wait for the parent to allocate Robot Arm shared integration after Pump is stable;
do not start that integration from this preparation stage.
