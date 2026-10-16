# B04 Robot Arm isolated runtime candidate

## Task

B04 — storage, transport and automatic control: Robot Arm finite runtime stage.
The finite runtime has completed source-bound validation below. Acquisition remains
OPEN; this private functional stage does not complete B04 or replace external review.

Normal merge base: Pump `ca6035f5ce558450e1dda70ee88b81e3a07b4f8c` plus the
reviewed preparation `aa19093601dc9168c870a22c455f7e2e8221117c`.
Merge commit `25e39d50691a23deb0ce02248d2acb9d0ef9e5a1`, tree
`1fb5fc211649ee4327c0fa891166d2a78ec4779d`.
The exact 11-new/14-existing-path candidate scope was recorded on main CLAIMS
`bfc08f5b9e7cc3e4747efc2111653587cc4a30ba` before implementation.
One additional existing asset-lock test was separately authorized on main
`a2f99154856e904ab7984264c2e72a0d5f7e5af1`: retain all111 original asset
rows, add the two exact Robot Arm PNG hashes, lock113 and the renderer/animation
consumer. Final candidate window is11 new plus15 existing paths.

## Changed

- `RobotArmCoverHosts` proves finite local inventory ownership with actual known
  block-entity classes, local family runtimes and exact vanilla block/type checks.
  Unknown capability, subclass, relay/part/delegate and Safe endpoints are denied.
  Loaded double chests retain ordered raw slots and both physical owners.
  Intersecting owner sets are rejected before transfer.
- `RobotArmItemEndpoints` distinguishes designated raw slots with any-face
  permission from ordinary physical sided traversal. Every source view grants
  only operation-local restitution of the extracted slot/components/quantity.
- `RobotArmCoverRuntime` handles only12080–12089 on the global server tick phase,
  cover stopped gate and first successful slot pair. It reuses the existing
  bounded Hopper helper and transaction helper without changing either algorithm.
- Exact-family initial defaults, paid platform tools and visual state are added
  to the existing catalog/component/interaction paths. Only Robot Arm bypasses
  the old generic empty-hand interaction. Saved signed slots are retained.
- Four existing host pre-tick hooks, exact-family loaded signal view, early
  Drawer/Hopper/Bookshelf tool routing and historical Chest paid-cover recovery
  are connected. Battery energy and both pipe routing algorithms are unchanged.
- The prepared texture resolver is consumed by the renderer. Five bilingual
  source messages and their official generated outputs are added. Two independent
  official generation rounds agree on all 51,677 resource hashes.
- Dedicated core/unit tests (34 methods), native world tests (24), lifecycle
  tests (11), and opt-in three-process-restart tests (3) are supplied.
  The 38 native definitions comprise 35 automatic and 3 manual ABC tests.
  All 35 automatic cases and all three real restart processes passed on the final
  executable/test head recorded below.

## Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregtech/items/MultiItemTechnological.java:48–53,422`: exact ten identities,
  intervals and separate source recipe; recipe provider remains unregistered.
- `gregapi/cover/covers/CoverRobotArm.java:42–116`: normal/pipe initial state,
  signed slot, independent direction, tools, global phase, stopped and visuals.
- `gregapi/cover/CoverData.java:185–186` (`tickPre`) and `CoverRobotArm.onTickPre`:
  retained live covers tick on their saved world side; placement-face permission
  is not rechecked during ticking.
- `gregapi/util/ST.java:513–555,615–628,667–698`: raw selected slot, sided other
  endpoint, first successful pair, any-face permission and physical fallback.
- `gregtech/tileentity/inventories/MultiTileEntityQueueHopper.java:227–229`:
  raw0 insert/raw-last extraction versus accessible array0/last.
- `gregtech/tileentity/inventories/MultiTileEntityDrawerQuad.java:118–121`:
  accessible compartments affect enumeration; insert/extract predicates allow
  every raw slot.
- `gregapi/tileentity/inventories/MultiTileEntityBookShelf.java:368–369`:
  book validity, single-item and manual-only controls.
- `gregapi/tileentity/inventories/MultiTileEntityMassStorage.java:372–374,542–549`:
  raw0 input and raw1 virtual whole-count output.
- `gregapi/tileentity/connectors/MultiTileEntityPipeItem.java:264–273`:
  source input origin, empty-slot insertion and active output exclusion.
- `gregapi/tileentity/base/TileEntityBase06Covers.java:139–151,326–342`:
  crowbar payment and per-face cover interception before inventory predicates.

## Behavior preserved

Placement face eligibility remains mandatory for new installation. A live Robot Arm
retained by a finite supported owner after rotation (such as Bookshelf) keeps
its world side, selection and direction; tick does not reapply the installation
face gate. Existing host-specific cover removal during rotation (such as Drawer
removing the new-front cover) is unchanged. This does not activate private historical recovery-only records or
unsupported hosts, and does not change Conveyor/Pump behavior.

Normal placement is OUT/target raw0; item-pipe placement is IN/source raw0.
Negative selection maps to source raw slot `-1-selection`; nonnegative selection
maps to destination raw slot. Direction is independent. Crowbar10000,
monkeywrench1000, screwdriver200 and magnifier1 use the actual tool adapter and
sufficient remaining durability before mutation. Ordinary monkeywrench reverses;
pipe monkeywrench forces IN and maps nonnegative selection to source without
changing represented raw index. Screwdriver clamps short bounds and pipe maximum
-1, with sneaking decrement. Magnifier reports without changing configuration.

Queue explicitly maps raw0 to public0 and raw-last to public1; intermediate raw
slots are denied, never silently mapped to the last slot. Drawer selected views
use all144 owned raw slots plus existential face cover permission; ordinary
views keep their existing compressed compartment mapping. Bookshelf retains
actual slot numbers/book validity/manual controls, Locker its local inventory,
and Battery its single-item battery-family admission with no voltage fee.

Mass storage keeps virtual input0/output1 and its existing full-components
snapshot rollback. It does not reinsert returned output through input conversion,
voiding or auto-output. Local source any-face views retain the selected physical
source handler for restitution; they do not publish an inverse-write capability.

For known pipe insertion, the physical face is used when it can accept, otherwise
the first permitted face is used. This preserves the source any-face authorization
and empty-pipe physical-fallback origin effect. Simulations do not record origins;
only actual insertion invokes the existing pipe handler. Existing nonempty-origin
restrictions and the two lanes' separate masks/routing budgets remain unchanged.
Source restitution bypasses public insertion solely for the extracted items and
therefore does not overwrite received-from state.

Unknown block entities cannot become ejection targets. World ejection is limited
to the existing non-BE world-target contract; ST.moveTo ignores its selected target
slot when the destination is not an inventory. No catch-up or energy charge is added.

## Intentional differences / bounded platform support

The source allows ticking IInventory hosts more broadly. This stage implements
only the explicitly verified local storage/Battery/two-pipe families and exact
vanilla Chest/Trapped Chest/Barrel/Hopper/Furnace/Blast Furnace/Smoker neighbors.
Safe and unverified hosts cannot newly install/configure Robot Arms; retained
paid covers remain removable through the guarded recovery path. This is finite
implementation coverage, not proof that every original host is ported.

Historical pipe OUT/target states are preserved but inactive; a paid monkeywrench
restores the supported source-IN state. Unknown relays/aliases remain unsupported.
Existing modern pipe lane policy and source helper transaction assumptions are
inherited, not generalized to arbitrary mod callbacks. Commit-then-throw, lying
acceptance counts and unsupported reentrant third-party inventories are outside
the owned-endpoint contract.

## Validation

Final executable/test head **89b40ffacbc0f970565cee08b3dd5d0b5e399cee**,
tree **8e4a510b528ccd348bec45ef94d76728386e71a1**. It normally inherits final
Pump runtime2965b985 and doc-only7952cc35; later documentation-only commits do
not change the tested source. Source remained frozen and clean through each run.

- Final `test build` r3: **4,733 PASS**, zero failures/errors/skips. NeoForge2,274
  executed fresh; core2,107, migration349 and localization3 were UP-TO-DATE.
  Locale, extraction and build gates passed. This is not4,733 fresh executions.
- Focused Java: core17 and NeoForge41 passed earlier in the same source lineage;
  final aggregate includes the exact113-row asset lock and all Robot unit tests.
- Official form catalog/runData/reviewed generation plus independent repeat:
  **51,677** resources, identical full SHA manifest
  `88bb29cfc4c096f2a44693c90814728664462d01320455fdeba788969694fc0c`.
  Only the six registered locale/reviewed outputs changed. Five keys grow en/zh
  from15,982 to15,987; catalogs, recipes and tags are unchanged.
- Native lifecycle correction round: **2/2 PASS**; full Robot targeted r5:
  **35/35 PASS**, retained world, actual official metadata/markers and normal stop.
- Actual three-process ABC r1: **A/B/C PASS** on the same retained world, three
  distinct JVM process tokens/PIDs, persisted player inventory, paid tools and
  original payload. B/C do not reseed. Embedded server players are not TCP clients.
- Default formal r1: **1,300 discovered /1,292 PASS /8 required FAIL**, complete,
  no timeout; independently validated actual raw report equals summary. All35
  Robot cases pass. The eight failure IDs exactly equal final Pump formal-r3:
  two fire-precondition cases and six natural terrain/seed/real-restart cases.
  Default formal remains **FAIL**; fire was not globally enabled.

Evidence directories are `validation/full-java-build-r3`, `lifecycle-native-r4`,
`targeted-native-r5`, `robot-arm-restart-r1` and `formal-native-r1` in the stage
recovery artifact, with source bindings, full logs, JUnit/native reports and worlds.
Client visual observation and independent TCP multiplayer are not claimed.

Prepared tests distinguish raw from sided slots; verify selected-slot bounds,
first-pair limits/components, Queue/Drawer/Bookshelf/Mass/Battery restrictions,
pipe-origin simulation/execution, isolated restitution, permissions, actual tools,
natural host ticks, source global timing and preserved/reloaded saved state.
Unit-only hostile handlers and reflected active predicates are labelled fixtures,
not evidence of an actual server or supported third-party transaction contract.
Opt-in restart definitions require separate processes and the retained world;
the actual A/B/C result above is distinct from defining those fixtures. Lifecycle definitions
include a real retained Bookshelf rotation followed by the next global phase,
new-install refusal on its forbidden front, physical owner chunk eviction/reload,
and a separately labelled FULL-only double-chest missing-half resolution boundary.
The physical-unload and ABC fixtures complete chunk-holder futures, wait for
same-owner BLOCK/entity-ticking visibility, drain queued entity IO via level save,
and then require entity availability plus a natural tick above a captured owner
baseline. ABC final snapshots wait for a fresh controller-off tick, not idle2 or
an old saved positive counter.

Native definitions now cover actual BatteryBox raw target1, one-cell/family
admission and unchanged neutral EU buffer; joined physical double-chest raw27,
two resolved views with intersecting physical owners, and refusal to load an
absent partner. The Bookshelf last-button-pulse regression compares pure Robot
Arm and Robot Arm plus an unrelated inward Conveyor through real dust/controller
feedback. The host pre-tick ordering condition includes exact live Robot Arms.
These cases passed in both targeted and formal native execution. Pipe physical-face
fallback and rollback remain adapter-unit coverage. Unknown/relay/alias rejection
beyond the actual double-chest identity case, and world-ejection fallback do not
currently have dedicated native acceptance in this Robot Arm candidate.

## Documentation updated

This report and append-only Robot Arm entries in `LEGACY_MAPPING.md`,
`PARITY_MATRIX.md`, `DECISIONS.md` and `topics/ASSET_PROVENANCE.md`. Earlier
preparation reports retain their historical source-only status. CLAIMS is parent-owned.

### First execution corrections

On merged/generated head 9d6b79fd, Java/build passed 4733 cases (fresh and inherited
up-to-date evidence are separately recorded). Targeted native r1 completed only
27 results: 6 PASS and 21 FAIL. The 28th historical recovery fixture crashed by
decoding an absent empty covers envelope; six later methods were NOT_RUN.
All logs, per-method results, crash and stopped world are preserved outside source.
The production issue was actual vanilla secondary-use suppression of the block
interaction before a paid sneak screwdriver could reach Robot Arm. A separately
registered exact Robot Arm routing event now permits only that block route, honors
third-party denial/cancel, and leaves payment/permission/configuration to the
existing handler. The historical fixture accepts legitimately omitted empty
covers while rejecting malformed present envelopes. COBBLESTONE remains the
source-permitted manual-only Bookshelf fixture; its reported failure was a later
sequence error masking the earlier routing failure. The corrected routing head passed five targeted checks; full r3 then completed
33/35 with two fixture errors, both retained. A reused mirror crossed server-owner
revision epochs; the corrected test explicitly pairs a fresh server owner and fresh
client mirror, then tests current-epoch stale packet replay after removal. A FULL
owner ticket keeps its neighbor as a generation dependency, so inaccessible FULL
state did not prove physical eviction. The corrected fixture first physically
evicts both actual owners, then reloads only the owner FULL and observes45 ticks
of all four modes without loading the missing partner. It retains900-tick timeout
and real removed-owner requirements. These Lifecycle-only changes produced final
89b40ffa; the two targeted checks and complete35-case rerun then passed.

## Risks / TODO

- Recipe provider remains unregistered; low-tier circuit bindings and high-tier
  native providers/manufacturing are not invented. Acquisition remains OPEN.
- Default formal retains the eight environmental failures described above.
- Full unsupported-host coverage, independent TCP multiplayer, actual-client visual
  observation and all-B04 closure are not established by this finite stage.
- Publication, external review and merge/main verification remain parent-owned.

## Next task

Parent independent final evidence review and recoverable checkpoint handoff;
then the next registered B04 functional stage. The heavy JVM window is released.
