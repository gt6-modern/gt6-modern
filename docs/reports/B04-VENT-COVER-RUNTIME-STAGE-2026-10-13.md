# B04 — Vent1022 finite runtime and execution evidence (2026-10-13)

## Task

B04 storage, transport and automation, retained T095+ cover behavior. This is
one finite consumer stage, not completion of B04 or all CoverVent hosts.
Registered window: main `5e83377f63433945f5581e0d980c95edb248c16a`, CLAIMS
blob `a98d00740f41b0d162a18f85ecbc5120e5101d3f`; 25 source/resource/report paths.
Candidate baseline is Retriever `0ce9d8d521f1a923331e2702debf049f6d2cc57a`,
with only the seven new source-preparation files from `c30e1b69` cherry-picked
as `40a2bb6d`. Existing Retriever opaque-state guards and the corrected
115-sprite lock are retained. The old preparation tree is not overlaid.

## Changed

- `VentCoverHosts` admits the independently named Bronze Fluid Pipe, catalog
  `FLUID_PIPE` definitions, and ordinary single-block `BASIC_PROCESSING` hosts
  with their existing processing runtime. The existing strict
  `supportsMachineControl()` predicate excludes multiblock controllers. No
  relay, fluid storage, steam boiler, Brass item pipe or arbitrary capability
  becomes a Vent host.
- `VentCoverRuntime` runs after host control refresh and before ordinary host
  work in the three existing ticking entry points. It resolves registered
  environmental gas, never an invented fluid/source or energy supplier.
- A private finite fill adapter revalidates current, loaded ownership and
  uses the owner's existing face handler, then its existing null-side handler
  only after zero acceptance. It exposes no new capability, transfer session,
  bypass storage accessor or generalized ANY-side port.
- Catalog Vent policy is transparent. Historical generic outward/inverted
  fields remain save-compatible but no longer fabricate Vent modes or block
  the covered face's fluid fill. Every non-crowbar action returns to ordinary
  host interaction. Only the real paid 10000-work crowbar removes the cover;
  empty-hand sneak does not remove it for free.
- The fixed opaque front/back and four thin side faces use three exact non-logo
  CC0 sprites. Both exact asset-list and inventory expectations become118.
  Four source translation keys are added to `StarterTranslations`; the later
  separately registered official generation window emits exactly six outputs.
- Authored unit/source/resource contracts and three native test classes cover
  the finite consumer and persistence boundaries; execution is itemized below.

Pure scheduling, gas identity and first-positive acceptance stay in core.
Loaded world reads, registered fluids, owned host dispatch, tools and rendering
stay in NeoForge. No Valve, Drain, generic fluid policy, recipe engine or
underlying storage contract is changed.

## Legacy references

Pinned `GregTech6/gregtech6` `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregapi/cover/covers/CoverVent.java:40–84`:
  ticking+fluid placement, pre-tick/server/stopped/global phase, native gas
  selection, 256000mB, opaque face and front/back/side art.
- `src/main/java/gregapi/util/WD.java:399–400`: collectible air is non-colliding
  and non-liquid; Galacticraft world-provider exclusion is separate.
- `src/main/java/gregapi/data/CS.java:677` and `gregapi/data/FL.java:828`:
  covered face then ANY, first positive actual fill stops, including partial.
- `src/main/java/gregapi/cover/covers/AbstractCoverAttachment.java:42`:
  inherited host tool forwarding.
- `src/main/java/gregapi/tileentity/base/TileEntityBase06Covers.java:145–151`:
  paid crowbar work10000 and cover return.
- `src/main/java/gregtech/items/MultiItemTechnological.java:81,93,161` and
  `src/main/java/gregapi/data/ANY.java:119`: existing1022 and the independently
  matching Iron-family eight-stick/one-rotor source-crafting contract.
- `LICENSE.assets`, `textures/blocks/machines/covers/vent/{front,back,sides}.png`:
  verified non-logo CC0 copies; full paths and digests are in asset provenance.

## Behavior preserved

The real global signed Java remainder is `serverTick % 360 == 30 + 60*side`
for faces0–5, never world time, local host age or floor-mod normalization.
Server pre-work and host-wide stopped state gate collection. Each due face
can offer256000mB of `air`, `netherair` or `enderair` in the three native
worlds. Actual partial positive fill is final; ANY cannot top it up.

World observation first proves that the neighboring chunk is already loaded.
Collision and fluid reads then use the existing bounded BlockGetter view;
unloaded target space is not treated as air and cannot load or retain chunks.
Eligibility is not restricted to blocks whose `isAir()` returns true.

Existing versioned host/attachment persistence carries installed1022 and actual
stored gas; no separate persistent cover clock or redundant gas store is added.

## Intentional differences

This is explicitly a bounded consumer implementation. Custom dimensions,
legacy biome priority and optional Galacticraft integration remain OPEN and
receive no default Overworld gas. Other legacy ticking-fluid hosts are outside
this finite stage.

The named Bronze lane historically accepts fluids recognized by its existing
adapter and does **not** enforce the catalog pipe's temperature/gas-tightness
rules. Vent neither fixes nor hides that pre-existing lane difference. Catalog
pipes retain `isAvailable`, channel admission and material/state constraints;
ordinary processing retains its current sided views and fluid input adapter.
No claim is made that these underlying contracts are newly completed here.

## Validation

Final tested source is `e8d8c9d947a3807473e06ff3ba35a32a6735ed7d`, tree
`0d8d0b2afc13b38b66b0c4b833e5f558e9c77326`. The later documentation-only
commit is not presented as a new execution. Normal merge `4456a4de` incorporates
Retriever final-docs `cab75cf3`; no old preparation tree was overlaid.

- Compile and focused contracts PASS at merged `4456a4de`: 95 tests
  (core76/platform19), zero failures/skips.
- Official `runData` plus `generateReviewedContent` ran independently twice:
  51,677 resources in both; complete sorted content manifests have identical
  SHA-256 `66caa993113fce3f11b22babb9974b929c3ee31fe66874eb1d3018ae26e227d3`.
  Canonical keys15,995→15,999; exactly four Vent keys and six approved generated
  files changed. Recipes/tags/models/catalog/count zero diff; provider remains
  unregistered. Round2 wrote zero resources. Generated commit `8978beec`.
- Full Java/build at `8978beec`: 4,778 PASS, zero failures/errors/skips;
  4,775 freshly executed and localization3 FROM-CACHE. Final `test build` at
  `e8d8c9d`: 4,778 PASS, NeoForge2,306 fresh and other2,472 UP-TO-DATE;
  56 tasks,10 executed/46 up-to-date. Fresh/cache distinctions are retained.
- Python QA:53 PASS, separately recorded, not Java/native tests.
- Targeted native r4 at `e8d8c9d`:8/8 PASS with exact unique source IDs,
  official structure metadata and terminal lime markers, normal stop/exit0,
  unchanged source. The prior r3 at `2196c36e` also passed8/8.
- Real three-process ABC at `2196c36ecdf80d52fb86956c13578b836769d46f`,
  tree `c30082a0e4bb454bc6901b65d253a011c7178e40`:3/3 PASS. PIDs199/515/831
  and distinct process UUIDs; original world, player.dat and environment-derived
  gas balances survive normal save/stop/restart. Later changes only repair the
  six-face test's chunk-ticket preparation; ABC is not relabeled as reexecuted
  on the later head. Embedded players do not prove independent TCP clients.
- Default formal r2 at `e8d8c9d`: **FAIL**, complete1,322 tests,1,314 PASS/8 FAIL,
  all8 Vent tests PASS. Unmodified repository gate, default60,000ms watchdog,
  no restart opt-ins, no timeout, source unchanged. Five retained natural-world
  cases require terrain/seed; one requires a distinct restart; two historical
  crate cases require doFireTick=true while the default harness disables it.
  These are retained actual failures, not waived green or omitted tests.

Historical failed runs remain evidence. Targeted r1 at `8978beec`:1 FAIL,
1 INVALID_OR_TIMEOUT,6 NOT_RUN (old invocation-marker configuration did not
capture the second test's official terminal marker). R2 at `2629ab5f`:6 PASS/
2 FAIL. Formal r1 at `2196c36e`:1,322 total/1,313 PASS/9 FAIL, including one
new six-face fixture failure as well as the eight retained environment cases.
No historical result is rewritten after inspecting a saved world.

Fixture corrections are source-reviewed and test-only: native owners crossing
chunk boundaries retain each actual owner/neighbor chunk with temporary
regionTicket2, with symmetric removal; empty Nether/End dimensions register
stable observers only after real survival paid installation. Observer privileges
are not used to prove tools or survival actions. The six-face ordinary fixture
also owns its entire footprint, independent of formal random structure position,
and restores original blocks before releasing tickets even on cleanup failure.
Physical eviction still proves chunk absence/old-owner removal, current loaded
identity and new natural ticks. No fixed idle or saved timestamp substitutes
for current ownership, entity visibility, entity-IO drainage and a fresh tick.

All three PNGs match pinned non-logo CC0 originals (16×16, fully opaque).
Exact sorted asset inventory and renderer/resource contracts enforce118 entries,
including precisely the new front/back/sides images. Client visual observation
and independent real TCP multiplayer remain NOT_RUN.

Registered additional windows: core generic-fixture correction at main
`266510d851adb6759dd234b3e6d2fc9fa63e639b`; official six generated paths and sole
JVM handoff at main `0a79d0594c2f62f542bd368256aec18cf88bcb69`; final three
shared append-only ledgers at main `3954972df171757847e0ace9d7999c8d4d2a9914`.

## Documentation updated

This report, the source-preparation follow-on note and asset provenance describe
the finite source contract. Final measured results are appended to
`LEGACY_MAPPING.md`, `DECISIONS.md` and `PARITY_MATRIX.md` without rewriting
inherited stages. Durable recovery includes real bundles, the unchanged original
shallow-boundary bytes, complete overlay/deleted manifests, exact hashes, raw
execution receipts, every failed/final native world and the original ABC chain.
Restoration does not require a live parent checkout or earlier Library version;
it does not invent history beyond the authentic declared shallow boundaries.

## Risks / TODO

- Source-crafting provider remains deliberately unregistered. Passing ingredient
  contract tests are not natural B02 stick/rotor manufacture or cover acquisition.
- Custom dimension/biome/Galacticraft behavior, other ticking-fluid host families,
  independent TCP multiplayer and client visual observation remain OPEN/NOT_RUN.
- Default full native remains FAIL on the eight listed environment preconditions.
- B04 remains ACTIVE; this finite stage is not whole-package completion, public
  review/publication, current-main integrated acceptance or permission to merge.

## Next task

Owner-coordinated final evidence review and persistent checkpoint verification.
Do not begin Valve, Drain or another package within this consumer scope.
