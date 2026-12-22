# B04 combined covers: source reconstruction after environment reset

## Identity and limits

This is a **new reconstruction from verified preserved inputs**, prepared on
2026-10-14. It is not a recovery of the lost local integration commit `d4eb8973`
or its recorded tree `0ae1d6ca`. No exact object for that integration or its
external combined drivers was found in the available source checkpoints.

The reconstruction remains source-only. Compilation, JUnit, GameTest, restart,
client, datagen, root test and root build on this new combined source are all
**NOT_RUN**. PR407 owns the serial JVM lane during this recovery. Static source
checks and archive/Git integrity checks do not imply an execution PASS.

## Verified inputs

| Input | Exact commit | Tree / use |
|---|---|---|
| Frozen Valve base | `4e5cabe12dfc2460e7b96e481d3a7dedbf846135` | `6561661eeea077a794189f7f6ed33cc42fab92a0` |
| Crafting source | `4f8426013e21fc0b7b772b9f8a663f7ec2d44aa1` | `1f071d63eaaa1f225b107c9684f5668b8bbdddeb` |
| Drain source | `79e02dc9fb80cff51a2b6324b0aa8d1c7fc75b1c` | `099d63ae9ed82b2674aa8ec4d8e4ab73207706c5` |
| Filter integration | `40f12a4a2fd01678c20186ff9f1ae51d22910e79` | Product paths from its real first-parent `10ad860f` diff |
| Chest correction | `81574da1aa8ed69f29ffcd8c51bbe84b974608bd` | `17fa05d47edcf543b2080970717e58b9b7dd668b` |
| Chest comparator source | `f09f98c29680eeb5ef5265c5050301bec486b8cc` | `57d7c26839effd40fd614edf4aa1e1f707884a21` |
| Chest accepted appendix | `f210ec75704651935ddbe1dfeca89ee66fa91436` | Report-only appendix; its complete tree equals actual published `0996afee22eb687e9fb95a7e1c5e57d226652891` at `1e6d9f8ab672ca0895bd872c5a24ea14108b3188` |
| Bookshelf source corrections | `5eaded55630ad4946b918d5959e0d1e279c06b6c` | Production/tests from real `40f12a4a` ancestor |
| Bookshelf accepted appendix | `59326f2675321cb370e12b2cf7434326a58aceec` | Report-only appendix; no wholesale PARITY replacement |

Crafting and Drain archives recover their full source trees and preserved Git
history through their original recorded shallow boundaries. Chest's two
incremental bundles were restored in dependency order using the real published
`fbdf526207a93554e12a5bd0cfb60dead1410a35` prerequisite and its real parents.
Missing objects were obtained using GitHub Git-data reads, reconstructed only
when the exact Git object SHA matched, and stored physically. Both bundle
verifications, all 13 documented Chest blob identities and full Git fsck passed.
There are no alternates and no invented parent commits or new shallow roots.
These archives preserve bounded history, not complete upstream history.

## Integration and conflict decisions

1. Start from the exact frozen Valve base in one ordinary checkout. Preserve its
   source and generated resource versions.
2. Apply the missing Filter code, tests, report and additive decision/parity
   entries from the genuine `40f12a4a^1` to `40f12a4a` diff. Keep later translation
   entries and add only the missing any-material key. Exclude stale coordination
   and project-rebaseline files. Generated Filter recipes remain deferred.
3. Forward-port actual Chest correction `81574da1`, comparator source `f09f98c2`
   and report appendix `f210ec75`. Preserve complete rejected-owner snapshots,
   cached-capability/menu/tool/payment denial, comparator suppression and output
   notifications, immediate restored-detector removal edges, and garbage-pool
   deposit-before-removal.
4. Resolve MachineBlock conflicts additively: **canHarvestBlock denies opaque
   Chest OR Bottle**, before the retained `isMaterialWrenchStorage` rule. Preserve
   both fire hooks, entity destruction, pre-loot/player/explosion guards, and the
   later barrel/box declared fire, wood-Chest150 and material/drawer0 branches.
5. Bring compact Bookshelf production/tests and corrected lifecycle/wrench
   fixtures from `5eaded55`, plus only `59326f26`'s accepted report appendix.
   Retain later paid-cover dispatch before book/tool selection, paid wrench use,
   and world-side cover retention. Crafting's paid crowbar recovery remains ahead
   of book selection after its merge.
6. Normally merge Drain `79e02dc9` and Crafting `4f842601`, preserving both real
   parents in each integration commit. Resolve tests to retain Vent/Valve/Drain
   ALLOW_ALL and Drain's unrelated `CoverRedstoneConductorIN` fixture. Retain the
   exact Crafting handler, Drain generic-interaction exclusion and NONE action,
   both provenance sections, and all finite environment/loading limitations.
7. Register the two prepared recipe providers and select the already imported
   real item textures for technological1001/1020. Extend the strict specialized
   cover asset lock from123 to129 with the six exact Crafting source hashes and
   renderer call; retain all prior123 declarations and add both item-model checks.

No existing generated file is changed by this recovery. The existing1001/1020
item models still point at their earlier placeholders until official generation;
new recipe output and Filter recipe refresh are likewise pending. The updated
asset/model contract therefore requires official generation before execution.
Do not hand-edit generated counts, digests, recipe output or resource models.

## What survived, and what remains unproven

- Verified source objects recover Valve, Drain, Crafting, Chest and the named
  Filter/Bookshelf inputs. Source recovery is distinct from execution evidence.
- The Chest correction and comparator archives contain their own historical
  failed/successful logs, XML, worlds and driver scripts. Their results remain
  attributed to the original exact heads in the preserved report appendices.
- Crafting's source archive explicitly excludes live configurations, worlds and
  runtime logs. Its Valve ancestry proves source recovery only. The later Valve
  4,806-result raw execution logs are not established as recovered by these
  archives, and are not represented as backed up or rerun here.
- Original combined `d4eb8973` and its external combined drivers remain unproven.
  Any historical Chest driver copies packaged with this checkpoint are labeled
  as original Chest drivers, not restored or validated combined drivers.
- The pinned legacy Git checkout, JDK/Gradle tooling and build caches remain
  separate prerequisites for future execution. No legacy source substitution or
  automatic test execution is part of source restore.

## Static verification and next gate

The scoped delta stays inside the existing111-path reservation recorded on
main `95d1b0b6152eee46556d0efc9c8e746d4d82c1f1`. No tracked deletion, source/build/
world symlink, generated-output replacement or new claim path is introduced.
Conflict diffs, resolution diffs, input archive checksums, exact head/tree receipts
and changed-path proof are retained beside the source checkpoint.

`git diff --check` passes. A non-JVM check verifies all129 modern locked PNG
SHA-256 values and exact129-file inventory. It does not rerun the legacy checkout
comparison, decode/client tests or JUnit. Independent semantic source review is
the next gate, followed by a durable private source-checkpoint roundtrip.

After the JVM is explicitly released: restore/verify the real legacy prerequisite,
complete focused compile/correction/policy tests, run two independent official
generation passes, inspect only authorized output changes, run combined test/build,
and serially execute affected native and still-unrun Valve/Drain/Crafting/restart
stages. Preserve original-head attribution and all failure evidence. Publication
and merging remain gated by current reviews, CI and repository dependencies.
B04 remains open.

## 2026-10-14 combined execution and native fixture correction

The reconstructed source advanced through the reviewed compile correction0b65c440
and two genuine official generation passes to317ed75b2113e1dbdfe7de57a94a0e52497368a0
(tree a1aba32d68b3b20793a64386069a2df205823a15). The two passes produced identical
51,718 generated product paths; only16 reserved generated paths changed. Fresh
focused tests on317 passed: core114 and NeoForge253, zero failures/errors/skips.
These results remain attributed to317 and are not rerun results for this correction.

Native attempt r1 failed on an external observation-prefix mismatch. After a
reviewed exact RCON-prefix correction and18 memory-only driver checks, r2 observed
27 passing official markers,23 failures, one crash-started unresolved case and four
unattempted cases. The23 comprise one Crafting assertion,14 Drain fixture-ticket
failures, seven Valve immediate-age candidates and one capacity assertion. The
cold-gas selection threw NoSuchElementException, shutting down the server. The
original JVM later exited, but acknowledged cleanup/stop acceptance failed and
is not relabeled successful. Logs, receipts, crash report and saved world are
preserved. A/B/C restart and full combined test/build remain NOT_RUN.

This correction changes only four native test holders and this report, under the
five-path extension recorded on main2d58c087b1715f3a147af552f9b31903555a6588:

- Crafting cancellation expects NeoForge21.1.230's actual FALSE block/item flags;
  production already preserves canceled events. Later real event-bus checks remain.
- Default Drain fixtures move1,024 blocks from the official structure footprint,
  retaining their own transient region tickets and strict no-persistent-ticket
  assertions. Vanilla itself persistently forces structure chunks; driver-only
  ticket removal would race native setup. Explicit remote fixtures are unchanged.
- Seven immediate Valve cases wait for current, visible, entity-ticking, stopped
  owners with actual local age greater than2. The dedicated age1/2/3 case stays
  unchanged. This addresses a supported readiness hypothesis; affected product
  behavior is not declared cleared before fresh execution.
- The long transfer test expects the real24B source to fill the real10B drum,
  leaving14B, and checks next non-full-tick stability. Production transfers in
  synchronous int-sized slices over long-owned amounts. Destination evidence now
  reads its saved long amount rather than an int-clamped FluidStack getter.
- Cold native exhaust remains an explicit FAIL when no genuine registered GAS
  below260K exists. The current42-gas catalog has minimum280K; cold registered
  liquids are not substitutes. A GameTest assertion replaces the uncaught
  selection exception so later cases can complete. No invented gas, skipped test
  or native cold-exhaust PASS is claimed. Pinned legacy declarations inspected do
  not establish a missing intrinsic cold gas; external compatibility fluids could
  differ. Core thermal tests do not replace native cold-exhaust evidence.

No production behavior, generated input/output, registry, resource or catalog is
changed here. The previous generation receipt remains immutable. Its exact
51,718 generated hashes may be carried forward only with an explicit five-path
fixture/report transition proof and refreshed annotation/source identities.
All execution on this corrected source is NOT_RUN. Fresh native assessment must
precede any decision to run A/B/C or full build. B04 remains open; this is neither
publication/merge approval nor complete native acceptance.

## 2026-10-14 Drain fixture correction after interrupted native r3

The r3 attempt belongs to parent `8a8311ca19d2a2d8314e4db1ea56cfee8100dda2`.
Preserved partial observations contain 38 passing markers and two Drain failures;
the 41st started case has no terminal result. This is interrupted evidence, not a
55-case completion. The original execution session was lost and its process state
remains UNKNOWN. No normal shutdown or terminal receipt is established. Existing
r3 logs, world snapshot and interruption receipts remain immutable; this appendix
does not replace or reinterpret them as a completed run.

Static diagnosis of the two failures:

- `native55-server.log:1044` reports `actual full versus short finite capacity`.
  The fixture expected Bronze plus vanilla lava to accept 900 mB. Bronze's tank
  policy calls `FluidStackAdapter.toCore`, which recognizes vanilla water and
  GT6-owned registered fluids, not vanilla lava. `ComponentFluidPipeTank` rejects
  this identity before calculating free capacity. The generic failure omitted the
  case index and actual value, so the runtime's first failing index is unproven.
  Preserve full water/lava cases and the 900 mB Bronze-water case. Replace only
  the short-lava host with actual catalog copper pipe 26103 (1200 mB, 1696 K),
  prefilled with 300 mB lava to leave 900 mB. NeoForge vanilla lava is 1300 K.
  Assert the original source remains and stored lava remains exactly 300 mB;
  this tests insufficient space without broadening shared fluid admission.
- `native55-server.log:1609` reports the nonvacuous natural-mob callback assertion.
  `setNoAi(true)` makes `Mob.isEffectiveAi` false, which prevents Slime/MagmaCube
  from entering `LivingEntity.travel`'s locally controlled movement path. Squid
  overrides travel and does not share that restriction. The fixture now clears
  both public goal selectors before first insertion, retaining normal physics and
  the existing top-position/downward-velocity setup. Native travel still calls
  `Entity.move`, which calls the actual block's `stepOn`; no callback is invoked
  manually and no yield, cadence or fluid-identity assertion is weakened.
  Existing server.properties also specifies peaceful, under which size-one Slime
  and MagmaCube can be discarded. That file is configuration evidence, not an
  observation of live difficulty at the failing tick. Require non-PEACEFUL at test
  entry and persistence against distance despawn. The next runner must explicitly
  use normal difficulty and a new independent world, not the interrupted r3 world.

Per-case capacity diagnostics now include index, host, fluid, capacity, stored,
actual simulation and expected amount. Mob diagnostics include type, tick/delta,
liveness and final per-species yields. All three species must still produce real
native top-callback receipts at signed global 20/5, exactly one unit at size one.

Only `B04DrainCoverWorldGameTests.java` and this existing report change within the
reserved B04 paths. No production, other test, generated output or driver changes
are included. Independent static review cleared the candidate and the root
reviewed its complete diff. Patch applicability and whitespace checks are static
checks only. Compilation, native rerun and other runtime validation on this new
source remain NOT_RUN. No JVM was launched for this correction. The previous
execution/generation evidence keeps its original exact-head attribution; B04
remains open and this correction does not establish native acceptance.

## 2026-10-14 Valve owned-ticket correction after isolated native55

The new independent isolated run belongs to parent
`f918595ea70abfb87f3f9cd197ed9ef6cbe4a6e4`, not this correction. All55 targeted
cases reached terminal official markers:53 PASS and2 FAIL. The failures are
`b04valve_actual_cold_gas_full_frost_hazmat_and_temperature_magnitude`
and `b04valve_physical_unload_retains_mask_no_catchup_and_stale_cache_closes`.
The receipt records normal server/launcher exit0, accepted cleanup, no forced
termination, and no remaining forced chunks in all three queried dimensions.
Resource observation found no OOM/GC/disk blocker. This is a completed targeted
FAIL, not a full default-native gate or independent TCP acceptance. Its logs,
source and runtime remain unchanged in the isolated execution evidence.

The Valve fixture at(993008,240,993008) sits exactly at a chunk corner. The
shared NativeFixture retains the owner and its neighbors, so its owned set
contains owner(62063,62063), west(62062,62063) and north(62063,62062), each with
its own distance2 region ticket. The previous eviction step removed only the
owner ticket. NeoForge21.1.230 DistanceManager assigns those tickets level31;
neighbor propagation holds the owner at level32/BLOCK_TICKING while either
adjacent ticket remains. This is a concrete fixture prerequisite defect, not
evidence of a production Valve teardown defect. The original combined failure
message did not separately record FULL-null and removed state; those terminal
booleans must not be invented from that message.

The correction releases all and only this fixture's owned ticket set before
waiting, then restores the same set before reload. The original1800tick budget,
FULL-null AND owner.isRemoved requirement,21tick stale-handler/no-force-load
checks, saved quantity/mask/paid-cover assertions and real disk reload remain.
Failure diagnostics now report separate FULLnull/removed booleans and the owned
chunk set. Existing cleanup still reacquires/loads its owned chunks, removes
fixture blocks, and releases its own tickets on either terminal outcome.

Only the Valve lifecycle holder and this report change. The cold-case failure,
production code, other fixture logic and all prior evidence remain untouched.
Independent static review cleared the three-change patch and root reviewed it.
No JVM was launched for this correction. Compilation, native rerun and other
runtime validation on the corrected child remain NOT_RUN. The failed parent
capture is preserved; this correction neither passes the55-case gate nor
explains PR401's separate clock failures. B04 remains open.


## 2026-10-14 Composed integration: official generation freeze

### Task
B04 — finalize the real final411/combined integration for unified acceptance.

### Changed
Resolved the eleven remaining generated-file conflicts using the officially
regenerated bytes. The finite generation window contains 41 exact derived paths
and the generated resource tree, excluding its cache. All non-derived source,
root-owned CLAIMS, legacy input bytes and raw Windows batch files are retained.
The machine catalog has 2,082 definitions, up from the first parent's 1,754:
328 added storage entries, no removed IDs, and six existing source-row expansions.
Storage increases from 408 to 736; the other 25 family totals are unchanged.
The six changed rows retain combined's already-reviewed material/hardness,
flammability or native-wood texture fields. No hand-written code changed during
this finalization; core remains domain/catalog logic and NeoForge owns platform
providers/resources.

### Legacy references
Pinned GregTech6 commit 3703e40308c8c030763fd6297dea8b210d2a77b1;
Loader_MultiTileEntities.java rows 132/133/138/140/141/145/146 and 181–184,
as preserved by the composed source's catalog generator and source-contract tests.

### Behavior preserved
The independently reviewed source conflict resolutions and both parent histories
are retained. No gameplay, fixture, catalog expectation or generation input was
changed to obtain the generated outputs.

### Intentional differences
None added by this finalization.

### Validation
Official generation completed all 13 steps with exit 0. Two complete output maps
of 51,740 files are byte-identical; the second runData wrote and removed zero
files. All eleven former placeholders are verified official output. Catalog and
reviewed-content verification, locale validation, machine UI extraction gate and
visual-family derivation check passed in that generation sequence. The final
step receipt SHA-256 is
83965ace6fdea12f8cbdf05fef800cad08995154bc19b9b3eb5ab64b63b876b8.
Before this report-only append, all 72,284 tracked file hashes matched the final
generation snapshot. Logical index entries stayed unchanged throughout generation;
index stat/cache bytes are not source content. This is generation evidence only.
Unified test/build, native full gates and independent TCP acceptance on the final
merge remain pending; no JVM was started by the finalization step.

### Documentation updated
Only this existing report receives this append. LEGACY_MAPPING, DECISIONS and
PARITY_MATRIX retain their previously reviewed composed resolutions.

### Risks / TODO
B04 remains open pending unified acceptance. Existing coldgas below 260 sample
coverage and B12 decision boundaries remain unchanged. Historical evidence above
retains its original source attribution and is not a pass for this merge.

### Next task
Run the already planned unified acceptance against the frozen real merge commit.
