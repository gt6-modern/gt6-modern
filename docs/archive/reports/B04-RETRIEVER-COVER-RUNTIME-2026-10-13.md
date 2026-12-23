# B04 Retriever1031 finite-runtime candidate

## Boundary and current evidence

This is an isolated source candidate in the existing B04 package. It consumes the
reviewed seven-file preparation `d01845662f467f702b40d90be424291c6c9abd61`,
cherry-picked as `33afe91e` onto Robot Arm
`89b40ffacbc0f970565cee08b3dd5d0b5e399cee`. It is not natural-acquisition closure,
a release candidate, or completion of B04.

The runtime window was read from fixed remote CLAIMS `71eb4814b061b3aa753ff927bfc3f629340fd915`,
blob `55c09cdd7027eeece0c697094780e2184f87c120`. The two additional destruction-guard
paths were read at `7cfae5578c99bb340bb2b31de993693da23b3807`, blob
`0cd3008f0cd08427ceb89c1e1eb69691fd7443c2`. The secondary-use dispatch path was read at `ab6b88367d4cc5f1007bb4b0d353262116ab852f`,
blob `c1d1a23be4b43e60561263bb1c8164e318f0a47b`. The initial source window did not modify generated outputs. Later official generation was
reserved at `35aa2fdee35979b673562e965aeb73bfa431e3c5`; final ledger appendices at
`defd88ed6caf92a97de47ed25e39858959e9297e`. No CLAIMS, active Robot tree, recipe
registration, provider tag or remote branch was modified by this stage.

Final executable evidence is bound to `9c38b10dd7d468c416f98057cfffc8f3c546c895`,
tree `adc0ebcaedb800a328586f26213ed7c250c2bdf8`. Java/build **4,761 PASS**;
Retriever **14/14 automatic native PASS**; same-world three independent JVM
**A/B/C PASS**. Default full native completed **1,314 total / 1,306 PASS / 8 FAIL**
on retained environment preconditions; it is not all green. Independent TCP is
**NOT_RUN**. Initial source-checkpoint NOT_RUN records below are historical,
not the final execution status. Final documentation follows the tested source.

## Source semantics

Pinned legacy GregTech6: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `gregapi/cover/covers/CoverRetrieverItem.java:49–78`: only ticking item pipes;
  host-wide stop, global signed `SERVER_TIME % 20 == 15`, nonzero pending resume,
  capacity entrance, pending consumed before scan, direct external inventory to
  covered neighbor, one successful1–64 slot pair, charge the traversed prefix.
- Same file `:93–149`: screwdriver1000, soft hammer10000, magnifier1, first sample
  only, soft hammer preserves inversion, no sample allows all in either mode,
  optional NBT ignored, both ordinary insertion/extraction intercepted on its face.
- `ITileEntityItemPipe.java:75–104`: inbound capacity-eligible scan, each pipe's
  own step included, compatible directional connections, shortest accumulated cost.
- `MultiTileEntityPipeItem.java:272–273`: `canAcceptItemsFrom` is connected-only;
  emit with null sender has no received-from exclusion. Pipe inventory direction
  masks, empty-slot admission and settling delay are not retrieval predicates.
- `CoverFilterItem.java:129–137`: ItemFilter1023 prevents pipe-to-pipe connection,
  not external inventory connection. Catalog inventory arms therefore cannot be
  replaced with the generic pipe-link access-policy boolean during source scan.
- `ST.java:455–479,613–629,702+`: sided slot order, first successful pair, minimum1,
  maximum64, item maximum/target total bounds and physical world target fallback.
- `TileEntityBase06Covers.java:145–151`: inherited paid crowbar removal10000.

## Implementation ownership

Core owns `RetrieverCoverState`: exact1031 schema, canonical signed pending fields,
old generic-state migration, immutable sample identity/inversion/pending changes
and minimal visual validation. The old configuration (`inverted`, `outward`) and
three generic state values remain preserved during migration, including numeric
spellings accepted by the old generic parser such as `+15` and `07`. The unconsumed
legacy slot value does not acquire Robot Arm semantics. Only explicit source
resume changes pending to1; blocked attempts keep it, entered attempts consume it.

NeoForge owns registry-aware ghost serialization, actual tools/permissions,
pre-tick entrypoints, network/physical ownership, texture consumption and saves.
`RetrieverPipeNetwork` scans loaded current owners without forcing chunks. Brass
and catalog networks stay independent. Every real move checks the already visited
prefix and charges that prefix only after positive acceptance. Pipe inventories
are never used as retrieval sources or intermediate storage.

The existing `RobotArmCoverHosts.adjacent` is reused only with `designated=false`:
its finite ordinary physical endpoints retain real sided order and ownership sets
(including both loaded chest halves). It does not select Robot raw slots. The
underlying Conveyor owned-source rollback and first-pair transfer remain unchanged.
Endpoint sets must be disjoint and current. Unknown capabilities, relay/part getters
and unknown block entities are not queried or treated as air. The same-package
Conveyor world target retains its existing rail/ejection/fire/lava/void boundaries.

`FilterItemIdentities.metadataOnly` shares the reviewed Filter-block carrier and
variant extraction and skips optional component serialization. The ordinary Filter
`of` path retains optional-data behavior unchanged. No sample requires only a valid
nonempty stack; configured samples compare carrier+variant. Actual transferred
stacks retain their components. Historical registry-only Filter Cover1023 behavior
is unchanged.

Placement and configuration use the actual block interaction path with server
identity, reach, build/interaction/item permissions, current owner and sufficient
durability. Generic free empty-hand1031 inversion/removal is disabled. A narrow LOWEST
secondary-use event restores normal block dispatch for held tools/samples only on
a loaded current, non-opaque1031 pipe face; cancellation and explicit DENY survive. Capture is a
non-consuming count-one ghost; existing samples are not overwritten. Installed
sample feedback comes from the server magnifier. The item tooltip contains only
static source guidance.

## Lossless save and network boundaries

New state has a schema and signed pending marker. Packet data contains only
`inverted=0|1`; extra fields, missing/invalid inversion and unexpected sample data
are rejected before either client visual/host-state half commits. Normal same-epoch
revision protection remains; a reconstructed client owner starts its own lifecycle.

A structurally valid but unparseable, unknown-item, non-faithful or identity-mismatched
raw sample stays verbatim in the installed1031 configuration. It never becomes the
empty/all-pass case. This Retriever does not transfer; magnifier explains the invalid
sample. An explicit paid soft hammer clears it, or a paid crowbar returns the cover.

For1031-related malformed/future envelopes, both pipe owners retain a copied whole
incoming BE tag. Detached-owner parsing precedes commit; opaque saves write back
the original data, including other covers and unknown fields. Tick, new and cached
item facades, cover tools, ordinary harvest/loot, pre-loot/direct explosions and
entity-destruction hooks reject while opaque. A valid complete replacement is
staged off-owner and atomically clears this condition. Normal chunk unload is not
blocked. Both existing pipe block classes inherit zero vanilla fire rates; source
inspection found no `ignitedByLava`/`setFlammable` registration, so no redundant
fire overrides were added. Arbitrary administrative world replacement is not an
automatic recoverable gameplay operation.

## Explicit modernization boundaries

- Legacy equal-cost iteration comes from HashMap and has no stable positional
  guarantee. This candidate orders cost ties by x/y/z, keeping all step costs and
  prefix charging. This is a deterministic tie choice, not a claimed legacy order.
- The trigger uses the server-global signed phase. Existing pipe transfer budgets
  continue to use their level-time20-tick windows. Retrieval shares those budgets
  rather than inventing a second counter or rebasing other transport behavior.
- Supported carrier/metadata equivalents remain the finite reviewed Filter-block
  mapping. Unknown optional display data is not discarded to make a sample work.
- Fail-closed opaque1031 persistence is a deliberate modern safety boundary. It
  preserves paid data without pretending to understand an unsupported schema.

## Presentation and provenance

Eight actual translation keys were added to `StarterTranslations`; official
language generation was initially pending; the final two official rounds are recorded below.
Generated catalogs were never hand-edited.
The item carries no invented empty-sample tooltip; installed raw samples never enter
visual packets.

Two pinned, unchanged16×16 CC0 sprites are consumed by the existing attachment
renderer on both axial faces. There is no source animation or `.mcmeta`:

- `retrieveritem/normal.png`: `c4b860dcc9d973fe0d457204d5e0e106e86e09e4c96d7758004d64a09ceff3bd`.
- `retrieveritem/inverted.png`: `6b6b96a216f6b914c0d21758314902fd5e6a24191f0d5398c694a8404722e1aa`.

`ASSET_PROVENANCE.md` adds only these two source/hash/license records. The existing
full-cover asset lock retains its113 entries and adds the exact two, expected115,
with renderer and static-image assertions. No aggregate migration ledger is changed.

## Authored verification and remaining gates

Focused core/platform tests cover strict old/new state, sample immutability and
round-trip rejection, metadata-only versus full Filter identity, first pair and
stack/slot bounds, partial acceptance restitution, free-interaction rejection,
resume persistence, minimal packet validation, static visual identity and bilingual
keys. Native world/lifecycle/restart methods are authored separately in the same
candidate and require the actual sole-JVM window before their assertions are evidence.
The three-process restart design uses persistent world records and process markers;
calling methods in one running JVM is not restart proof.

Required next validation: compile/focused tests, full Java tests/build, official
datagen with independent zero-write repetition, native two-network world/lifecycle
checks, real physical unload, independent A/B/C restart, resource/translation
packaging and final source-bound review. Any failure must be retained and reported;
no prep or Robot result counts as a pass of this code.

Circuit3 and natural LV piston12061 manufacture remain blocked, including their
motor/material parts and provider dependencies. The prep recipe/reset provider
remains unregistered. No seeded cover fixture is described as natural acquisition.
No B01/B02 content is manufactured, substituted or unlocked by this candidate.

The clone's pre-existing `Gt6Loot.java` CRLF normalization was reconciled to exact
HEAD bytes through a repository-local attribute override. That file has no source
or index diff and is not part of the candidate.

### Authored candidate inventory

The frozen candidate contains38 paths:20 existing files and18 new files, all within
the explicitly registered window. It adds21 JUnit methods (including focused
assertions added to four existing test classes), adjusts three existing generic
fixtures, and authors17 native methods:8 world,6 lifecycle and3 manual restart.
The seven-file preparation additionally contributes its prior6 JUnit methods.
All counts are authored method counts, never execution counts.

The restart opt-in is `-Dgt6modern.retrieverRestartTests=true`. The three manual
methods ending `restart_a_paid_original_fixture_and_save`,
`restart_b_verify_original_and_paid_reinstall`, and
`restart_c_verify_reinstalled_and_original_conservation` must run in three separate
normally stopped JVMs on one retained disposable world, with `save-all flush`
after every phase. Marker checks bind run identity, world and distinct process
UUID/PID; original external inventory payload and paid-cover/player records must
survive without reseeding. See the test class for exact command names and cleanup.

### Independent static findings and bounded repair

Independent review of initial `30309958` found three real boundaries to repair:

1. An empty/partial owner tag could be normalized through a detached empty owner,
   clear quarantine and discard the original paid-cover/unknown snapshot.
2. Unknown outer or pipe-envelope fields with otherwise valid known state could
   be silently removed by that same normalization.
3. Visual validation after the generic decoder missed unknown raw root/entry
   fields and non-compound list elements discarded by that decoder.

Recovery now requires the full typed pipe payload and attachment envelope (plus
catalog transport identity for that lane). An already opaque owner's empty/partial
input is a no-op preserving the original record. A reused paid owner instead
retains its prior complete save in a fail-closed state; a fresh ordinary empty
initialization remains legal. A fresh1031-bearing incomplete record remains opaque.

The bounded owner validator accepts actual vanilla/NeoForge metadata `id`, x/y/z,
`keepPacked`, `components`, `NeoForgeData`, and `neoforge:attachments`. Registered
component codecs and staged superclass attachments must round-trip faithfully;
unknown mod-level/pipe keys remain opaque. Supported Brass pipe schema1 migrates
to2, and valid old generic cover values retain their original representation.
Neither a whole-tag equality shortcut nor a blanket rejection of engine metadata
is used. Opaque saves clear only the live component projection before vanilla's
final post-save component encoder so it cannot overwrite the retained raw field.
This matters because `BlockEntity.saveWithoutMetadata` is final and merges its
component encoding after `saveAdditional` returns.

Raw visual envelopes are checked before decoding only when the incoming or current
received lifecycle contains1031. Unknown root/entry keys and malformed lists are
rejected without changing either revision or either state half. Explicit valid
empty removal and same-epoch stale replay retain their existing semantics. Other
cover-only lifecycles keep their existing protocol.

Existing lifecycle assertions now separately cover fresh/reused unknown outer and
pipe fields, empty/partial recovery refusal, standard engine metadata/components,
opaque component conservation and supported old schema migration. One additional
JUnit method covers raw visual-envelope rejection, legitimate empty removal and
same-epoch stale replay. The repaired candidate therefore authors22 new JUnit
methods and the same17 native methods; at that source-only checkpoint all were **NOT_RUN**.

A further superclass source check confirmed complete replacement must remove the
live owner's previous `NeoForgeData` keys and serialized NeoForge attachment keys:
its ordinary loader merges rather than clears them. After detached validation only,
replacement uses the public persistent-data and `removeData` APIs before installing
the new supported snapshot. Transient un-serialized attachments are untouched.
An omission flag is updated on every complete commit so an omitted empty superclass
compound is not accidentally re-emitted, while an explicitly present empty compound
and later nonempty plugin data remain valid. Native assertions cover standard
有→无→有 replacements, explicit empty data, and opaque-save→valid component recovery.
There is no existing serialized AttachmentType registration in this repository for
a real attachment-key-deletion fixture. That branch has public-API source review
only and its live registered-type deletion regression is **NOT_COVERED**; no test
registry or property-dependent production registration was invented.

Missing-required-field partial input is distinguished from a full set of required
keys containing a wrong type. The former cannot replace an existing paid snapshot;
the latter is a malformed complete incoming record and is retained whole. Engine
metadata id/coordinates/keepPacked is accepted under its actual engine lifecycle;
ordinary metadata reconstruction is not required to byte-round-trip through a
custom-only save. Opaque custom saving still preserves those raw incoming fields.


## Final validation and retained corrections

### Task
B04 — finite Retriever1031 inbound item-pipe consumer. Normal merge `2b484f2e`
includes Robot final `e6005aa0`; its production already existed at `89b40ffa`.

### Changed
Exact1031 runtime, paid tools/secondary-use routing, metadata sampling, strict
persistent/visual state and lossless opaque-owner conservation; two separate pipe
networks; static two-sprite consumer and eight translated messages. Final changes
relative to Robot e6005aa comprise54 paths (25 new,29 modified), including seven
preparation files,38 runtime paths, six official outputs and three final ledgers.

### Legacy references / behavior preserved
The exact symbols and pinned3703e403 references above remain the source contract.
Inbound scan uses current loaded world connection arms: native r2 proved vanilla
LevelChunk.onPlace reentrancy can leave a valid BE's cached state behind the world
state. Reading the already-loaded chunk is authoritative and does not force load.
The four-pipe off-route-prefix assertion remains intact and now passes both lanes.

### Intentional differences
Finite supported owner/transaction contracts, modern carrier+variant identity,
deterministic coordinate tie ordering for source-unspecified equal-cost scan ties,
and versioned modern persistence are the bounded differences described above.
Unknown/relay owners and commit-after-throw behavior are not supported promises.
Existing Filter block behavior is preserved; this does not change historical
ItemFilter1023 ID-only intent into a new generic matching contract.

### Validation
- Compile r1 at2b484f2e failed on two native packet static-type sites. f82643fd
  checks the actual BE packet type before the real stream-codec round trip; r2 PASS.
- Focused r1/r2 exposed respectively a113-vs115 table-count assertion and unsorted
  new Retriever rows in the exact asset lock.49835904/4b4392d5 corrected only those
  facts, preserving all old113 rows and both new SHA/byte/decode assertions.
  Focused r3 passed90 core (reused) and59 NeoForge (fresh).
- Full Java r1 at4b4392d5 had one failure: an internal diagnostic stack copy was
  hidden after removal, preventing the existing test from proving inventory
  conservation.0ce9d8d5 restores only that package-private copy read; both actual
  capability handlers remain unavailable-guarded. Diagnostic43 NeoForge tests and
  explicit `:localization-tools:test --rerun`3 tests passed fresh. Full r2 then
  passed4,761 on0ce9d8d5, without relabeling it as the final production head.
- Targeted native r1 at0ce9d8d5 crashed before a complete result: vanilla sequence
  `thenExecute` preserved its first assertion but continued to a null Probe.
  45781d50 adds assertion-safe await guards so original failures are reported.
  Native r2 was11 PASS/3 FAIL: real world-arm/cache mismatch, unsupported iron/ingot
  fixture, and incorrectly interpreting destroyBlock's action-handled return as
  actual removal.9c38b10d fixes loaded-state reading; uses real same-carrier
  copper/tin curved plates; tests actual owner/raw snapshot/no refund after break.
  Native r3 at9c38b10d passes all14 with exact official metadata and lime markers,
  normal stop exit0 and unchanged source. It is targeted evidence, not the full gate.
- Restart r1 A method passed, but driver marker readback failed after fixture cleanup
  unloaded its remote chunk. Preserve that A-only world; it is not an ABC result.
  Complete restart r2 uses a new retained world and three processes198/507/823,
  distinct process UUIDs, original paid player.dat and exact original payloads.
  Every phase has official metadata/lime, live persisted marker chain readback,
  save-all flush and normal exit0. B/C do not reseed. The driver temporarily loads
  only the existing marker chunk after PASS, then releases the ticket and saves.
  Both consumers had demonstrated a fresh stopped tick before snapshot; B/C verify
  prior covers and full inventory snapshots before mutation. This readback ticket
  is not evidence of consumer no-force-load, which has separate automatic tests.
- Official default formal gate on9c38b10d completes1,314 cases,1,306 PASS/8 required
  FAIL; all14 Retriever cases pass. No timeout/capture error/source mutation.
  Failures: two ordinary-fire-rule cases (doFireTick required true), two natural
  deposit seed cases (602214076000 required, actual0), three natural-terrain cases,
  and one tree-product case requiring an independent restart instead of same-JVM.
  No default rule/seed/assertion was changed and aggregate PASS is not claimed.
- Final `test build` r3 on9c38b10d passes4,761 with zero failure/error/skip:
  NeoForge2,295 fresh; core2,114, migration349 and localization3 UP-TO-DATE from
  their recorded executions.56 tasks:10 executed/46 up-to-date;7m37s. All22 newly
  authored runtime JUnit methods and six preparation methods are included.
- Official `:neoforge:runData :migration-tools:generateReviewedContent` ran twice
  onf82643fd;54f817fe commits exactly the six reserved outputs.51,677 resource
  SHA256 values and all six output hashes match between rounds; second run writes0,
  removes0. Canonical/Chinese message keys15,987→15,995. No recipe/tag/model/catalog
  count changes. Manifest payloadDigest is
  `1cf45776dead32a27a8a35c382a1a8ffbbe9c2fa756927905e5b189ad8fee3a2`.

### Documentation updated
This report and append-only LEGACY_MAPPING, DECISIONS and PARITY_MATRIX; asset
provenance records only the two exact CC0 source PNGs. Earlier reports stay intact.

### Risks / TODO
Registered AttachmentType deletion is **NOT_COVERED** by a live registered-type
fixture (public API/source review only). Unknown transactional handlers and
commit-after-throw are outside the finite contract. Independent TCP is **NOT_RUN**;
actual-client visual observation is waived, not fabricated. Prepared recipe provider
remains unregistered; circuit3/piston natural manufacture and acquisition are OPEN.
No whole-B04 completion, merged-main result or external review completion is claimed.

### Next task
Continue the owner's B04 plan after this checkpoint; no next consumer is implemented
by this task. Durable archive/official Library recovery verification is recorded
separately so its success is not claimed before the actual round trip.
