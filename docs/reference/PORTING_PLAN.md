# GT6 Modern — Codex Execution Plan

> **Current execution plan — 2026-10-03; numbering updated 2026-12-30 (D219):** use
> [PROJECT-DELIVERY-2026-10-03.md](../plans/PROJECT-DELIVERY-2026-10-03.md)
> for package boundaries, dependencies and acceptance: B00–B13 are fourteen
> base-content implementation packages (B11 vanilla cross-version compatibility
> and B12 gameplay-age reclassification are two-phase, research/decision first;
> B13 is integration and Phase 12 closure, formerly B11), B14 is mandatory
> compatibility (formerly optional B12, still runtime-soft), B15–B16 are
> material-colour/resource and audio closeout, and B19 is release hardening
> (formerly B13). B17–B18 are reserved. Old B11→B13, old B12→B14, old B13→B19.
> Owner update 2026-10-18: [MP01](../plans/PROJECT-DELIVERY-2026-10-03.md#mp01)
> independently owns all later real-multiplayer acceptance. Implementation
> package closure, including B04 and B13, does not wait on MP01; final release
> consumes its applicable candidate evidence. Server-authority/runtime correctness
> and existing unit/integration/GameTests remain implementation responsibilities.
> New claims belong only in the current board at the top of
> [CLAIMS.md](../coordination/CLAIMS.md). ACTIVE implementation packages have no
> repository-wide numeric cap; dependencies, accountable ownership, exact write
> scope and shared-file conflict constraints still apply. Preserve and reconcile
> existing in-flight ownership before new claims. The task descriptions below retain behavioral requirements and
> historical evidence; they do not authorize new T/P12 micro-slice claims.
> The old forty-package count, 32–50 sizing rule and 3/5/10-task batches are
> superseded. Historical status/count/date statements are not current progress.

## 0. Mission

Create a modern, maintainable GregTech 6 behavioral port for:

- Minecraft **1.21.1**
- **NeoForge**
- **Java 21**

Legacy baseline:

- Repository: `GregTech6/gregtech6`
- Commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`

The old source is a behavioral specification, not a modern compilation target.

## 1. Definition of success

The project succeeds when it progressively recreates GT6 gameplay semantics while remaining:

- dedicated-server safe;
- multiplayer/server authoritative;
- deterministic where required;
- testable without Minecraft for core logic;
- maintainable across future Minecraft versions;
- free of known item/fluid/energy duplication bugs;
- able to expand content through data/generation instead of endless hand duplication.

Full GT6 parity is a late milestone, not the first deliverable.

## 2. Non-goals for v0.x

Do **not** attempt these during early phases:

- direct GT6 1.7.10 save/world compatibility;
- every legacy cross-mod integration;
- every material and recipe before the engine is proven;
- perfect visual parity;
- recreation of the old `IIcon` renderer;
- recreation of old Forge/OreDictionary architecture;
- public API compatibility with every GT6 Java class;
- broad Mixins/coremods unless an unavoidable need is demonstrated;
- logo/branding migration.

## 3. Mandatory project strategy

Build one validated vertical slice at a time.

Bad sequence:

```text
port 14 MB of Java
→ fix 30,000 compiler errors
→ hope it eventually launches
```

Required sequence:

```text
modern skeleton
→ domain model
→ starter materials/forms
→ recipe engine
→ one complete machine
→ first playable processing/steam slice
→ fluids/energy
→ pipes
→ covers
→ worldgen
→ bulk content
→ compatibility
→ parity
```

---

# PHASE 0 — Reproducible modern foundation

## T000 — Modern workspace bootstrap

### Goal

Create a reproducible Minecraft 1.21.1 + NeoForge + Java 21 project with a strict pure-Java core boundary.

### Implement

- Gradle wrapper/project.
- `core` module:
  - Java 21;
  - JUnit;
  - no Minecraft/NeoForge dependencies.
- `neoforge` module:
  - Minecraft 1.21.1;
  - NeoForge;
  - depends on `core`;
  - minimal mod metadata and mod entry point.
- Pin exact versions selected for:
  - Java toolchain;
  - Gradle wrapper;
  - NeoForge/build plugin;
  - other build-critical plugins.
- Document them.

### Do NOT

- import legacy source;
- add GT6 items/blocks/materials;
- create machine code;
- add compatibility mods.

### Acceptance

- `./gradlew test` succeeds.
- `./gradlew build` succeeds.
- `core` has no `net.minecraft` or `net.neoforged` imports.
- `neoforge` resolves Minecraft 1.21.1.
- Minimal mod entry point compiles.
- Build versions are pinned/documented.

### Stop condition

Report and stop. Do not execute T001.

---

## T001 — Pin the legacy GT6 reference

### Goal

Make the exact GT6 source used for behavioral comparison reproducible.

### Implement

Preferred option:

```text
legacy-reference/
```

as a git submodule pinned to:

`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`

Alternative: a documented read-only sibling/reference checkout if project constraints make a submodule undesirable.

### Requirements

- Exclude legacy source from all modern source sets.
- Add `docs/guides/LEGACY_REFERENCE.md` documenting:
  - repository;
  - exact commit;
  - how to initialize/fetch it;
  - rule that it is read-only behavioral reference.

### Acceptance

- exact commit can be verified locally;
- modern `./gradlew build` does not compile legacy source;
- clean checkout instructions reproduce the reference.

---

## T002 — Licensing and provenance baseline

### Goal

Make future migration legally traceable.

### Implement

- License project-original GT6 Modern code under AGPL-3.0-or-later.
- Preserve the applicable GPL/LGPL texts and notices for the pinned GT6
  reference; upstream license texts remain in the read-only
  `legacy-reference/` submodule (D074: this repository bundles only the
  AGPL text as root `LICENSE`).
- Add `THIRD_PARTY_NOTICES.md`.
- Add an asset provenance table.
- Record:
  - GT6 Modern project-original code: AGPL-3.0-or-later;
  - upstream GT6 code: LGPL-3.0-or-later;
  - most upstream assets: CC0 1.0;
  - logo-bearing/derived logo assets: CC BY-NC 4.0.
- Add policy for source provenance in `LEGACY_MAPPING.md`.
- Use original/placeholder modern assets initially.

### Acceptance

- license/notice files exist;
- no untracked imported legacy asset exists;
- no GregTech logo asset is imported in this task.

---

## T003 — CI baseline

### Goal

Prevent Codex sessions from silently breaking the baseline.

### Implement

CI for:
- Java 21;
- `./gradlew test`;
- `./gradlew build`.

Optionally cache Gradle safely.

### Acceptance

- CI definition is committed;
- same commands pass locally;
- CI is green when run in the host repository.

---

## T004 — Core architecture guard

### Goal

Make the core/platform separation enforceable.

### Implement

A Gradle verification task or architecture test that fails if production `core` code imports:
- `net.minecraft.*`
- `net.neoforged.*`

Optionally extend later for compat APIs.

### Acceptance

- normal build passes;
- an intentionally introduced forbidden import makes the verification fail;
- remove the intentional violation before completion.

---

## T005 — Localization architecture baseline

### Goal

Make multilingual support an architectural invariant before GT6 content registration.

Simplified Chinese is a first-class validation target, but no code may assume a fixed list of languages.

### Read first

- `docs/architecture/LOCALIZATION.md`
- current official NeoForge/Minecraft localization/resource documentation
- legacy GT6 localization code only as needed to understand key semantics

### Implement

- finalize stable translation-key naming rules;
- establish `en_us` as canonical fallback/catalog;
- establish `zh_cn` as a first-class project locale;
- add minimal bootstrap locale resources;
- keep `core` completely language-neutral;
- add locale JSON validation to the build;
- document translation-only resource-pack support.

### Required properties

- different clients on one server may use different languages;
- Minecraft's normal language/resource system selects the language;
- client-facing translations are resolved on clients;
- arbitrary new locales require no gameplay-code change;
- translated strings are never persisted as identity;
- parameterized messages allow language-specific word order.

### Acceptance

- bootstrap `en_us` and `zh_cn` resources load;
- normal client language switching changes bootstrap text;
- dedicated server has no selected client locale dependency;
- a third test locale can be added as resources only;
- locale JSON validation is part of normal verification;
- `core` remains free of Minecraft `Component` and localized UI strings;
- `docs/architecture/LOCALIZATION.md` reflects final conventions.

### Stop condition

Report and stop. Do not execute T010.

---

# PHASE 1 — GT6 domain model, no Minecraft content explosion

## T010 — Stable domain identifiers and registries

### Inspect legacy

Search for identity/registration semantics around:
- `gregapi.data.MT`
- `gregapi.data.OP`
- `gregapi.data.TagData`
- related `gregapi.oredict` classes.

### Goal

Create stable domain identities without Minecraft types.

### Implement in `core`

Minimum types:
- `MaterialId`
- `MaterialFormId` / `OrePrefixId`
- small registry abstractions
- duplicate-ID validation
- deterministic iteration/order where observable

Use stable string/namespaced identity. Never persist ordinals.

### Acceptance

Unit tests prove:
- valid IDs register;
- duplicate IDs fail predictably;
- equality/hash behavior is stable;
- no Minecraft/NeoForge imports.

---

## T011 — Material property/tag model

### Goal

Represent GT6 material semantics independently of material quantity and item form.

### Inspect

At minimum:
- `src/main/java/gregapi/data/MT.java`
- `src/main/java/gregapi/data/TD.java`
- `src/main/java/gregapi/data/TagData.java`
- exact referenced helper types discovered from those files.

### Implement

Only properties needed by the first vertical slice.

Possible examples, only after legacy inspection:
- elemental/alloy categorization;
- melting/processing properties;
- flags/tags controlling allowed forms;
- color/visual metadata if semantically useful.

Avoid a one-to-one recreation of every legacy field.

### Acceptance

- tests for required starter material properties;
- invariants documented;
- legacy symbols mapped in `LEGACY_MAPPING.md`.

---

## T012 — Starter material set

### Goal

Prove the material model with a very small real GT6 subset.

### Initial target

Start with only materials required for the first processing chain, e.g.:
- Iron
- Copper
- Tin
- Bronze

Codex must verify exact legacy identities/properties before encoding them.

Add additional supporting materials only if required for acceptance.

### Do NOT

Import hundreds/thousands of materials.

### Acceptance

- starter materials register deterministically;
- required properties match inspected GT6 behavior;
- unit tests cover them.

---

## T013 — Ore/material form model

### Goal

Model GT6 material forms/prefixes independently of Minecraft Items.

### Inspect

At minimum:
- `src/main/java/gregapi/data/OP.java`
- related ore-dictionary/prefix classes discovered from source search.

### Initial forms

Only forms needed by the first vertical slice, potentially:
- ore
- crushed
- dust
- tiny/small dust as required
- ingot
- nugget

Do not add a form unless it is needed by the selected slice or the model requires it.

### Acceptance

- valid material/form combinations can be represented;
- invalid combinations are rejected/filtered according to explicit rules;
- tests cover starter combinations.

---

## T014 — Quantity and material/form stack semantics

### Goal

Represent amounts safely and precisely.

### Implement

Pure-core immutable/value-style representation for:
- material quantity;
- form stack quantity;
- conversion ratios when required.

Avoid floating-point for exact gameplay ratios.

### Acceptance

Tests cover:
- add/subtract;
- comparison;
- overflow/invalid amount behavior;
- exact conversion cases needed by starter processing.

---

# PHASE 2 — Modern Minecraft registration and generated resources

## T020 — Registration adapter and naming convention

### Goal

Connect domain IDs to modern Minecraft registry IDs.

### Implement in `neoforge`

- central registration layer;
- `DeferredRegister`-style modern registration;
- consistent namespace/path naming convention;
- adapters from starter domain material/forms to Minecraft entries.

### Do NOT

Generate every possible material/form yet.

### Acceptance

- game/server registry bootstrap succeeds;
- no duplicate registry IDs;
- IDs are stable and documented.

---

## T021 — Starter material-form Items

### Goal

Create actual Minecraft Items for the starter forms.

### Implement

Generate/register only combinations approved by core.

Examples may include:
- iron dust;
- copper dust;
- tin dust;
- bronze dust;
- bronze ingot;
- starter processed ore forms.

Prefer generated registration tables rather than hand-written repeated classes.

### Acceptance

- dedicated server loads;
- client loads;
- expected starter items exist;
- invalid combinations are absent.

---

## T022 — Starter block forms

### Goal

Introduce only block forms required for the vertical slice.

Potentially:
- ore block(s);
- machine casing/base block later if T04x requires it.

### Acceptance

- registered blocks/items load;
- loot/pick behavior required by the slice works;
- dedicated server safe.

---

## T022A — Creative mode tab categorization

### Goal

Give registered GT6 content categorized creative mode tabs (`CreativeModeTab`), preserving the legacy GT6 creative-tab organization semantics.

### Legacy reference

GT6 registers creative tabs per regular Multiitem group, per Prefix (on a per-MetaItem base) and for MultiTileEntities; see `Loader_MultiTileEntities` and the Multiitem creative-tab registrations in the pinned legacy source, and `legacy-reference/CHANGELOG.md` entries "Creative Tabs for the regular Multiitems", "Creative Tabs for MultiTileEntities" and "Creative Tabs for each Type of Prefix".

### Implement in `neoforge`

- `CreativeModeTab` registration via the central registration layer (T020);
- category structure derived from core domain identity (material/form groups, machine categories), not from display names;
- every normal, non-hidden registered item/block is placed in exactly one intended tab;
- legacy-hidden items/materials stay out of the tabs (no config to reveal them in v0.x);
- tab display names and icons use stable translation keys per `docs/architecture/LOCALIZATION.md`.

### Do NOT

- use localized text as catalog identity;
- add a search/empty-tab workaround for missing registrations.

### Acceptance

- client loads with all defined tabs visible;
- every registered non-hidden starter item/block appears in its intended tab;
- tab labels resolve in `en_us` and `zh_cn`;
- registration data (not client code) determines tab membership so future generated content (T122, T127B) is categorized by table update only.

---


## T023 — Tag architecture replacing OreDictionary semantics

### Goal

Map relevant GT6 OreDictionary-style interchangeability to modern tags.

### Implement

- namespaced material/form tag convention;
- tag generation;
- adapter from tag membership to core recipe identity.

### Acceptance

- starter equivalent items match via tags where intended;
- unrelated items do not match;
- tag data reload does not corrupt recipe identity.

---

## T024 — Data generation baseline

### Goal

Eliminate repetitive hand-authored resource files.

### Generate as applicable:
- translation catalog entries/coverage metadata according to `docs/architecture/LOCALIZATION.md`;
- item models;
- block models;
- blockstates;
- loot;
- tags;
- starter recipes/resources.

### Acceptance

- datagen task completes;
- generated output is deterministic;
- second generation produces no unexplained diff;
- client resource loading succeeds.

---

## T025 — Legacy/community localization migration pipeline

### Goal

Reuse established GT6 translation work without making the modern mod depend on the old `GregTech.lang` runtime system.

### Source discovery

Before implementation:

1. identify exact legacy `GregTech.lang` syntax/key semantics;
2. identify the exact Simplified Chinese community translation repository/file/revision selected as input;
3. pin its revision;
4. record attribution and license;
5. do not bundle third-party translations before provenance/license review.

### Implement

```text
legacy GregTech.lang
→ parse
→ normalize legacy keys
→ reviewed legacy→modern key mapping
→ emit assets/<modid>/lang/<locale>.json
→ emit deterministic migration report
```

Report:
- exact imports;
- remapped keys;
- duplicates;
- ambiguous keys;
- obsolete keys;
- modern keys lacking translation;
- legacy translations with no modern target.

### Important rule

The importer is a development/migration tool. The running mod uses Minecraft's standard language/resource-pack system.

### Acceptance

- representative GT6 legacy language input parses;
- generated modern JSON is valid;
- no input entry is silently lost;
- report is deterministic;
- modern `zh_cn` works through standard resources;
- client can switch language normally;
- license/provenance record exists.

---

# PHASE 3 — Recipe engine

## T030 — Pure-core recipe value model

### Goal

Represent enough GT6 processing semantics for the first real machine.

### Inspect

Choose the first legacy processing machine before finalizing fields. Inspect:
- its recipe map;
- its input/output matching;
- duration;
- energy/heat/etc. constraints;
- chance outputs if used.

### Implement only required concepts

Possible:
- material/form item inputs;
- fluid inputs;
- outputs;
- amount;
- duration;
- process constraint fields.

Do not create a universal mega-schema speculatively.

### Acceptance

- immutable or safely controlled recipe model;
- validation rejects malformed recipes;
- pure unit tests.

---

## T031 — Recipe matching/indexing

### Goal

Efficient, deterministic recipe lookup.

### Implement

- exact/material-form/tag-aware matching as required;
- amount checks;
- deterministic selection if multiple recipes could match;
- index strategy that does not scan every recipe every tick.

### Acceptance

Tests prove:
- correct recipe matches;
- insufficient amount fails;
- wrong form/material fails;
- equivalent tagged input matches when intended;
- ambiguous cases have deterministic behavior.

---

## T032 — Minecraft ingredient adapter

### Goal

Translate Minecraft storage stacks to/from core recipe identity.

### Implement in `neoforge`

- `ItemStack` -> material/form/tag match representation;
- core output -> Minecraft ItemStack;
- safe count/amount validation.

### Acceptance

- no Minecraft type leaks into `core`;
- adapter tests cover starter items and a deliberately invalid item.

---

## T033 — Data-driven recipe serialization/reload

### Goal

Allow modern data-pack/resource-driven recipes/config definitions where appropriate.

### Implement

Use a modern 1.21.1 serialization approach suitable for NeoForge/Minecraft:
- codec/serializer layer;
- validation;
- reload behavior.

Keep serialization outside core or behind plain-data DTO adapters.

### Acceptance

- valid starter recipe loads;
- invalid recipe reports a useful failure;
- reload reproduces same recipe semantics;
- unit/integration tests cover round-trip where practical.

---

## T034 — First starter processing recipes

### Goal

Encode the smallest real chain needed for the first machine.

### Rule

Every recipe must cite its legacy source/provenance in mapping/docs.

### Acceptance

- recipe ratios/durations/constraints match inspected GT6 semantics or have an explicit decision;
- tests exercise the complete starter chain at core level.

---

# PHASE 4 — First complete processing machine

## T040 — Pure-core processing state machine

### Goal

Model a single machine's processing lifecycle without Minecraft.

### State should cover only what is required

For example:
- idle;
- recipe selected;
- processing/progress;
- blocked output;
- completion.

### Critical invariants

- never consume inputs twice;
- never create outputs twice;
- blocked output behavior is explicit;
- interrupted/reloaded state is well-defined.

### Acceptance

Deterministic tests cover:
- start;
- progress;
- finish;
- insufficient input;
- output blocked;
- state snapshot/recovery.

---

## T041 — First machine Block + BlockEntity shell

### Goal

Give the first processing state machine a world presence.

### Requirements

- modern Block/BlockEntity registration;
- server tick owns gameplay;
- client never authoritatively completes recipes;
- no GUI yet unless needed for debugging.

### Acceptance

- place/break works;
- dedicated server boots and ticks it;
- no client-only class is loaded on server.

---

## T042 — Inventory/storage adapter

### Goal

Connect the first machine to item storage.

### Requirements

- explicit input/output slot rules;
- safe insertion/extraction;
- core processing sees a semantic snapshot;
- applying a core transition is atomic enough to prevent duplication.

### Acceptance

Tests/integration prove:
- valid insertion;
- invalid insertion rejection;
- output extraction;
- processing cannot dupe through insertion/extraction timing.

---

## T043 — Implement the first real GT6 processor

### Selection rule

Codex must inspect GT6 and select a **simple, progression-relevant processor** compatible with the current starter chain.

Do not invent GT6 behavior from memory.

Before implementing, write down:
- exact legacy class;
- exact recipe map;
- inputs/outputs;
- process duration;
- power/heat behavior;
- edge cases.

If the selected legacy machine fundamentally requires steam/energy first, implement only an unpowered test harness here and defer power to T05x.

### Acceptance

- end-to-end input → progress → output works;
- semantics are mapped to exact legacy references;
- tests verify the selected recipes.

---

## T044 — Persistence, synchronization and minimal UI

### Goal

Make the machine robust across real gameplay lifecycle.

### Implement

- versioned persistent state;
- save/reload;
- only necessary server→client synchronization;
- modern menu/screen for essential slots/progress if required.

### Acceptance

- save world halfway through recipe;
- restart/reload;
- processing resumes according to documented rule;
- no duplicate/lost input/output;
- two-player interaction does not allow client-authoritative mutation;
- dedicated server passes.

---

# PHASE 5 — First powered progression / steam slice

## T050 — Modern fluid abstraction and water/steam subset

### Goal

Support only the fluids required by the first GT6 power/progression slice.

### Requirements

- core semantic fluid identity if needed;
- NeoForge/Minecraft fluid/storage adapter;
- versionable tank state;
- explicit units/conversions.

### Acceptance

- insert/extract bounded amount;
- save/reload tank;
- no fluid duplication;
- dedicated server safe.

---

## T051 — First steam-powered behavior

### Goal

Connect one real machine to GT6-appropriate steam behavior after legacy inspection.

### Acceptance

- exact consumption/production rules documented;
- machine cannot run without required steam/conditions;
- loss/conversion behavior tested.

---

## T052 — Energy/physics vocabulary and invariants

### Goal

Document GT6's relevant energy/heat/rotation concepts before implementing many generators/motors.

### Deliverable

`docs/architecture/ENERGY_MODEL.md` with, for every concept needed soon:
- legacy symbols;
- semantic meaning;
- unit/amount representation;
- transfer direction;
- loss/conversion rules;
- packet/capacity constraints if any;
- known machine users.

### Acceptance

- every claim points to inspected legacy symbols;
- no premature "everything is Forge Energy" simplification.

---

## T053 — Implement first required GT6 energy family

### Goal

Implement only the energy family needed next.

Examples could include HU/RU/KU/EU depending on the actual inspected progression.

### Acceptance

Core tests cover:
- conservation/loss;
- capacity;
- conversion;
- invalid direction/amount;
- deterministic machine interaction.

Platform adapter passes dedicated-server test.

---

# PHASE 6 — Fluid/process expansion

## T060 — Fluid material definitions

Add only the next batch of GT6 fluids required by real recipes.

### Acceptance

- stable IDs;
- provenance;
- tags/properties;
- no content explosion.

## T061 — Tank/transfer production hardening

Cover:
- multiple tanks where needed;
- sided rules;
- chunk/save lifecycle;
- transfer transactions/rollback behavior where relevant.

## T062 — Fluid recipes

Expand recipe engine only for actual GT6 fluid processing cases.

---

# PHASE 7 — Persistence, Data Components and networking hardening

## T070 — Persistent schema versioning

Define migration hooks for modern machine/item state.

Do not implement 1.7.10 world conversion.

## T071 — Item state via modern Data Components where appropriate

Use Data Components only when an ItemStack genuinely owns state.

Do not move block/machine world state into item components unnecessarily.

## T072 — Custom payload networking

Use modern 1.21.1 NeoForge networking.

Requirements:
- server authority;
- validated client requests;
- minimal payloads;
- no per-tick spam for unchanged UI data.

## T073 — Multiplayer abuse/duplication tests

Exercise:
- rapid clicks;
- closing UI mid-transaction;
- chunk unload;
- disconnect;
- two players accessing the same machine.

---

# PHASE 8 — Pipes and transport networks

Do not start this phase until the first vertical slice is stable.

## T080 — Pure transport graph model

No Minecraft world code, no rendering.

Implement:
- node identity;
- edge/connectivity;
- component membership;
- incremental topology changes;
- deterministic graph tests.

## T081 — Chunk/world lifecycle adapter

Map placed transport blocks to graph nodes.

Test:
- place;
- remove;
- neighbor change;
- chunk load;
- chunk unload;
- world reload.

No full-world scan.

## T082 — First transport type

Choose the first type based on progression needs, preferably the simplest required network.

Implement logic before visuals.

## T083 — Capacity/flow semantics

Port actual GT6 transfer constraints.

Tests must prove bounded transfer and no duplication.

## T084 — Additional transport families

One task per energy/item/fluid family. Do not combine all networks into one giant task.

## T085 — Transport connection rendering

Only after graph and transfer behavior are stable.

---

# PHASE 9 — Covers / side attachments

## T090 — Generic side-attachment model

Pure semantic model first:
- six sides;
- attachment identity;
- configuration/state;
- interaction hooks.

## T091 — Persistence/sync

Version state and synchronize only needed fields.

## T092 — First simple real GT6 cover

Choose one simple cover from legacy source.

Verify exact behavior.

## T093 — Resource filter cover batch

Migrate the legacy Item Filter and Fluid Filter as one coherent batch:
- pure resource-identity whitelist/blacklist semantics;
- real sided item/fluid capability enforcement;
- server-authoritative sample configuration;
- persistence, minimal visual sync and graphical evidence;
- no item/fluid loss or duplication when a resource is rejected.

## T094 — Cover Controller and Shutter batch

Migrate the legacy Cover Controller and Shutter Cover as one coherent control batch:
- a host-wide, persisted `stopped` state derived from directional redstone input;
- the exact default/inverted controller truth table and deterministic six-side order;
- normal/inverted Shutter connection, item and fluid interception;
- existing Item/Fluid Filters also reject movement while their host is stopped;
- server-authoritative updates, minimal visual sync and graphical evidence;
- no item/fluid loss or duplication while a Shutter changes state.

The legacy controller's cross-face click/tool proxy is not part of this batch;
normal direct face interaction remains available and the proxy can be revisited
with the GT6 tool system.

## T095+ — Remaining cover batches

Migrate covers in small coherent groups, with tests/provenance.

---

# PHASE 10 — World generation

## T100 — Ore-vein semantic model

Extract GT6 vein semantics from legacy worldgen:
- materials;
- weights;
- size;
- height/depth;
- dimensions/biomes;
- associated minerals.

Do not copy 1.7.10 worldgen implementation.

## T101 — Modern 1.21.1 worldgen adapter

Implement using current Minecraft/NeoForge worldgen mechanisms.

Implemented boundary: a registered `gt6modern:large_ore_vein` feature resolves
a stable catalog ID, adapts registry-backed dimension/biome keys and tags,
plans order-independent region identities, clips every write to the current
chunk and replaces only approved host tags. Grid spacing is a codec-validated
1-64 chunk setting whose default three-chunk baseline mirrors legacy scheduling
but remains tunable by T102 evidence. Ore resolution is host-aware and accepts
only GT6 Modern-owned normal/deepslate identities; missing variants fail closed
instead of falling back to vanilla blocks. No configured feature, placed
feature or biome modifier is enabled until T103 supplies reviewed content.

## T102 — Determinism and distribution tests

For fixed seeds/config:
- deterministic generation;
- expected constraints;
- no pathological chunk-time behavior;
- an unmodified vanilla copper/iron/gold baseline followed by a separate GT6
  replacement-mode report by block ID, signed-Y band and relevant biome, with
  machine-readable JSON/CSV output;
- replacement-mode proof that newly generated Overworld test bounds contain
  zero vanilla Copper Ore, Deepslate Copper Ore, Iron Ore, Deepslate Iron Ore,
  Gold Ore or Deepslate Gold Ore blocks;
- repeatable horizontal/vertical distribution evidence suitable for owner
  review and later real-play tuning;
- read-only Amulet inspection of a disposable world copy when a compatible,
  properly licensed version is available, while independent automated counts
  remain authoritative and no editor save operation is allowed.

Implemented boundary under D056: pure core owns an order-independent bounded
observation accumulator, signed 32-block Y bands, stable count buckets,
candidate-vein identities, SHA-256 and mode invariants. An opt-in NeoForge
dedicated-server scanner generates/scans fixed chunks and writes JSON plus
counts/timing CSV without registering anything in normal launches.
`qa/run-worldgen-audit.sh` creates two fresh vanilla worlds for seed
`602214076000`, chunks X/Z 64-76, validates bounded baseline drift and records
both exact digests. Reversed-chunk calibration must give exact GT6 planner
digest/count/vein equality. The replacement-mode gate is implemented now, but
its real execution remains a T103 activation acceptance command because T102
may not register T103's Gold/deepslate blocks, catalog or biome modifiers.
Amulet remains optional and was not executed in this task.

## T103 — Starter GT6 vein set

Migrate a small real Overworld batch and verify in-game. Register the required
GT6 Modern normal/deepslate Copper, Iron, Gold and Tin ore families before any
activation. In one atomic data change, enable the reviewed GT6 placed feature
and remove vanilla `ore_iron_upper`, `ore_iron_middle`, `ore_iron_small`,
`ore_gold_extra`, `ore_gold`, `ore_gold_lower`, `ore_copper` and
`ore_copper_large` from the Overworld underground-ores step. Replace only
vanilla stone/deepslate ore-replaceable hosts, never fall back to vanilla ore
blocks and leave Nether Gold generation untouched. Verify GT6 processing,
absence of a resource-generation gap, unchanged vanilla registrations for old
world/command compatibility, and Amulet/resource-pack visibility on a copied
world. Execute the T102 scanner twice in `gt6_replacement` mode and require
exact matching GT6 digests, non-empty GT6 ore/vein evidence and zero vanilla
Overworld Copper/Iron/Gold target blocks before activation is accepted.

Implemented boundary under D057: all eight GT6-owned normal/deepslate block
families are registered, Gold has complete starter forms and a reviewed
Crusher recipe, and `gt6modern:starter_overworld` activates four direct-metal
surrogate veins on a three-chunk grid. The eight vanilla placed features are
removed. Minecraft's separate noise-router copper/iron veins are neutralized
at `raw_generation`, including their raw-metal blocks, because they cannot be
removed by a biome feature modifier. The GT6 feature runs after other vanilla
decoration, clips writes to the current chunk and still replaces only the two
approved host tags. Seed `602214076000`, chunks 64-76 in both axes, passed two
fresh replacement runs with the identical digest
`8e6f8f140aa950a3e18064d6678299b2a832c1bfeef31217e45cfef4853a9850`,
70,691 GT6 blocks, 25 vein identities and zero tracked vanilla ore/raw blocks.
Automated resource visibility passed; Amulet UI inspection remains deferred by
the owner and does not weaken the authoritative gate.

---

# PHASE 11 — Rendering and UI expansion

## T110 — Static material texture system

Reinterpret useful GT6 texture-set semantics using modern models/resources.

Do not port `IIcon` implementation.

Implemented boundary under D058: the five starter materials map to the reviewed
legacy `METALLIC`, `COPPER` and `SHINY` shape families, while their canonical
solid colors continue to come from the pure-core material catalog. Datagen emits
29 layered material-form item models and eight host-aware ore models. The exact
39 non-logo CC0 template PNGs are copied from pinned revision `3703e403`; every
source/destination SHA-256 matches. NeoForge resource JSON replaces runtime
icon registration, texture passes and client color handlers. Unit/resource
tests, two deterministic datagen runs, full build and isolated graphical-client
captures are the acceptance boundary. Machine facing/state visuals remain T111.

## T111 — Machine facing/state visuals

Use blockstates/models/model data where possible.

Implemented boundary under D059: the Crusher and Bronze Steam Engine each own
one horizontal facing property and one three-value presentation property, for
12 valid blockstates per machine. The server derives those presentation values
from the existing core/BlockEntity truth (`IDLE`/`PROCESSING`/`OUTPUT_BLOCKED`
and stopped/ready/KU-offered); clients never select them. Six generated layered
models use 42 exact non-logo CC0 GT6 machine resources. State transitions send
normal block updates only when the value changes, with no new payload, copied
NBT field, client tick or BlockEntity renderer. Unit/resource tests, two
identical datagen digests, full build, an Optimized FPS client join, RCON state
assertions and screenshots 16–18 form the acceptance boundary. At the T111
gate, piston motion, 32 stored-energy bands and other geometry animation were
deferred for the T112 necessity audit.

## T112 — Dynamic visuals only where necessary

Add custom rendering only after documenting why static/resource-driven methods are insufficient.

Implemented boundary under D060: the Crusher remains entirely resource driven,
including its existing `.mcmeta` animation. The Steam Engine alone receives a
small BlockEntity renderer for the genuinely continuous 32-band stored-KU
color scale. Encoding that scale beside four facings and three semantic states
would expand one machine to 384 blockstate variants and force block/chunk model
updates as energy crosses bands. Instead, the server synchronizes one bounded
integer in the standard BlockEntity update tag, and only when the band changes;
the client renders one 6×6 front `engine` layer over the static `engine_hull`.
No custom payload, client authority, per-tick traffic or moving geometry is
added. Inspection of pinned `MultiTileEntityEngineSteam` showed `mPiston` is
synchronized and affects KU sign, but the active legacy bounds/texture render
path never reads it, so piston motion would invent rather than preserve visible
behavior. Boundary/unit tests, full build, deterministic datagen and screenshot
19 on the Optimized FPS client form the acceptance boundary.

## T113 — UI component library

Extract reusable widgets only after multiple real machine UIs prove the need.

Completed as an explicit no-extraction gate under D061. The current modern code
contains two reviewed container screens: `CrusherScreen` presents a furnace-like
two-slot process with progress and energy, while `ToolCraftingTableScreen`
presents a variable source/storage slot grid without those widgets. Their only
overlap is Minecraft's container-screen lifecycle, so they do not prove a stable
GT6 widget contract and T113 still adds no runtime base screen, widget hierarchy
or copied legacy GUI framework. `verifyMachineUiExtractionGate` keeps that exact
inventory machine checked and requires another deliberate review when it
changes. Existing menu/state tests and the full build remain the acceptance
boundary.

---

# PHASE 12 — Bulk content migration tooling

This phase is essential for scale.

The Owner-approved 2026-10-03 execution plan is
`docs/plans/PROJECT-DELIVERY-2026-10-03.md` (numbering updated 2026-12-30, D219).
B00–B13 own the remaining base content and the T129 exit gate (B13 is the
former B11 integration package); B14, B15, B16 and B19 own mandatory
compatibility, material-colour/resource closeout, audio closeout and release
hardening respectively. T120–T127D retain their historical completion
boundaries, subject to checking that the claimed behavior still exists on the
current main branch. Previously merged work is inherited, not reimplemented
merely because package IDs changed.

`PHASE12-capability-packages.md`, `SURVIVAL-M1-2026-09-08.md` and
`TEN-TASKS-2026-09-08.md` are historical plans. Their forty-package denominator,
32–50 sizing restriction and earlier parallel batches no longer govern new
claims. Use the current CLAIMS board; there is no repository-wide numeric cap
on ACTIVE implementation packages. Verify dependencies, preserve existing
in-flight owners and declare exact write scope with overlapping work reconciled
before opening a new claim. Source files, ledger keys, audit slices and
sub-agent roles are internal checkpoints, not additional project tasks.

## T120 — Legacy content inventory generator

Create tooling/scripts that inventory legacy:
- materials;
- prefixes/forms;
- recipes;
- machines;
- fluids;
- covers;
- worldgen definitions.

Output a machine-readable report and provenance map.

Do not automatically trust generated output; validate.

Implemented under D062/D068 as the independent Java 21 `migration-tools`
module. The first seven-category snapshot contained 5,886 candidates, but the
full-surface audit showed that it omitted standalone items, blocks, registered
MultiTile variants, entities, energy/transport types and assets. D070 then
made Java scanning comment-aware and replaced the material regex with real
field-declaration parsing, removing commented drafts while adding computed and
symbolic identities. T127B additionally found 67 live meta-tool and 24 armour
registrations that were not represented by class/`addItem` scanning. Schema 2
now contains 29,119 deterministic candidates
across 13 categories, plus a stable provenance map and summary. Raw discovery
still starts `UNREVIEWED`; reviewed resolution files remain separate.
Source-relative paths, one-based lines, whole-file SHA-256 and bounded evidence
make each row auditable. Cross-category sentinels, duplicate-key/source
validation, unit tests and exact tracked-output regeneration are wired into
`check`.

## T121 — Material migration generator

Generate modern definitions from reviewed mappings.

Batch size: roughly 20–50 materials per task/review.

Completed under D063. `ReviewedContentGenerator` accepts only a checked-in
`APPROVED_FOR_GENERATION` batch whose source keys exist in the T120 inventory
at the pinned legacy commit. It validates IDs, elemental/thermal/color data,
capability tags and texture-family choices before emitting pure-core material
definitions. It reads sorted batch files, enforces 20–50 entries per file and
checks global collisions before accumulating them, so later batches cannot
overwrite earlier ones. The first reviewed batch contains 20 elemental metals.

## T122 — Form/item generation expansion

Only produce valid combinations according to core rules.

Completed for the first batch. The reviewed capability tags permit exactly
five forms per material: dust, small dust, tiny dust, ingot and nugget. The
generated report and runtime registration plan agree on 100 unique variants;
ore, crushed and other unsupported combinations are not inferred.

## T123 — Recipe migration generator

Transform reviewed legacy definitions into modern data/core definitions.

Batch and test.

Completed as a reviewed-source generator boundary. The four already accepted
Copper/Gold/Iron/Tin Crusher recipes now come from the reviewed batch and
generate the same immutable core definitions and data JSON as before. No new
gameplay recipe was inferred for the 20 metals; later recipes require their own
reviewed mappings and real machine consumers.

## T124 — Translation-key/content catalog generator

Generate deterministic translation keys for bulk migrated materials, forms, items, blocks, machines, covers and relevant worldgen entries.

Do not overwrite human translations blindly.

### Acceptance

- content additions create deterministic new keys;
- removals/renames create stale-key reports;
- existing human `zh_cn` values are preserved;
- key collisions fail validation.

Completed under D064. The first batch emits 100 stable item keys, a complete
content catalog and missing/stale/collision reports. Existing human `zh_cn`
values win over regenerated defaults. After datagen, `en_us` and `zh_cn` each
contain 190 keys and the batch diff has no missing, stale or collision entry.

## T125 — Community translation reconciliation

Re-run legacy/community translation imports against the bulk modern catalog.

Produce exact matches, reviewed remaps, a manual-review queue, missing translations, stale legacy entries and a terminology consistency report.

Do not silently machine-translate unresolved strings into the canonical repository.

Completed for batch 001 as a license-safe reconciliation report: 100 reviewed
legacy-key remaps are recorded without copying values from the separately
licensed community source. Exact matches, manual review, missing values and
stale targets remain explicit arrays rather than silent fallbacks.

## T126 — Localization QA and contribution workflow

Implement:
- translator contribution guide;
- locale completeness reports;
- placeholder/argument compatibility checks;
- missing/stale key checks;
- translation-only resource-pack instructions;
- optional translation-platform import/export if the project later chooses one.

Verify at least `en_us`, `zh_cn`, and one additional structurally different locale when available.

Completed under D064. `localization-qa.json` checks UTF-8, full canonical
parity, placeholders and batch missing/stale keys for `en_us` and `zh_cn`, and
records the deliberately partial upside-down-English `en_ud` resource-only
test locale as the third structural lane. `docs/guides/TRANSLATING.md` defines the
contribution and translation-only resource-pack workflow.

## T127A — Complete material catalog

Resolve every T120 material candidate into one canonical semantic identity.
Migrate every GT6-owned material and its gameplay properties. Aliases must map
to a canonical identity; compatibility-only foreign identities must be marked
for Phase 13; obsolete or impossible identities require an explicit decision.

Batch 001's 20 metals are a completed pipeline trial, not completion of T127A.

Completed under D070. The comment-aware declaration parser removes commented
drafts and discovers numeric, symbolic, computed-name and 266 generated
synthetic-element identities. The deterministic catalog resolves all 1,497
live declarations (1,373 `MIGRATED`, 124 `PHASE_13_COMPAT`), 160 aliases and
382 factory profiles with zero unmapped or ambiguous identities. Pure-core TSV
resources expose the exact factory arguments, chained property expressions and
helper profiles without registering forms. T127B remains responsible for
capability-derived item/block/form registration and obtainability.

## T127B — Complete forms, items and blocks

Migrate every valid material/form combination plus all GT6-owned standalone
items, tools, armour, components, blocks and storage forms. Form availability
must follow reviewed material capabilities rather than a Cartesian product.
Every registered object needs an obtainability classification, model, tags,
localization and item-state ownership audit.

Completed under D071, with the narrow T127G-W-F1/D094 and
T127G-W-I3b/D102 extensions. Exact pinned
`OP` conditions, material factory/property capabilities and force/disable lists
produce 78,655 variants; two reviewed worldgen call-site additions bring the
current total to 78,657 across 326 active forms without a Cartesian registry
expansion. One component-backed
container per form preserves the legacy prefix-container model; 119 placeable
forms persist material through a versioned BlockEntity. The complete standalone
surface registers 1,397 items (including 67 tools and 24 armour pieces) and 101
blocks. Datagen and exhaustive tests cover model, tags, `en_us`/`zh_cn`,
obtainability and all 1,975 runtime item-state declarations. Entries whose
fluid, transport, recipe or world behavior belongs to T127C-G remain visibly
partial in the semantic ledger rather than receiving a false terminal claim.

## T127C — Complete fluid catalog

Migrate every GT6-owned liquid, gas, plasma and container identity used by the
base progression. Resolve aliases and preserve temperature/state/container
semantics. Fluid/item conversions must be conservation tested.

Completed under D072. A deterministic generator resolves 681 GT6-owned runtime
fluids (637 liquids, 42 gases and 2 plasmas), all 453 legacy `FL` alias
candidates and 152 fixed `MultiItemBottles` containers from the pinned source.
Pure core owns phase, amount-per-material-unit, temperature, density, viscosity,
luminosity, tags, provenance and exact all-or-nothing container conversions.
NeoForge registers the complete fluid/type/bucket surface, phase tags, bilingual
keys and reversible item capabilities for both full bottles and empty glass
bottles. Exhaustive tests prove every fixed-container fill/drain round trip and
quantity conservation. The semantic ledger now has 2,402 terminal, 1,290
partial and 25,427 unreviewed entries; Phase 12 therefore remains open.

## T127D — Energy, transport and covers required by the complete machine set

Implement the remaining RU, HU and EU families without collapsing them into
Forge Energy. Complete axles, wires/cables and other GT6-owned transport
families, then complete all covers and side attachments used by base machines.
T095+ remains demand-ordered: these systems are added in reviewable batches
when their first real machine needs them, but none required by the complete
machine catalog may remain missing at the Phase 12 exit gate.

Completed on 2026-08-18 under D073. The deterministic pinned-source catalog
contains four distinct native packet families, 1,096 expanded transport
definitions and 83 attachment definitions. Every transport has a stable
Block/BlockItem/BlockEntity plus generated world resources; every attachment
has an explicit runtime role and host contract. Source entries whose remaining
behavior is the machine itself stay `PARTIALLY_MIGRATED` for T127E, while nine
Flux-only adapters are explicitly Phase 13 compatibility. Phase 12 remains
open until T127E-T129 close machines, recipes, world content and presentation.
Final evidence is recorded in
`docs/archive/reports/T127D_ENERGY_TRANSPORT_COVERS_REPORT_2026-08-18.zh_CN.md`.

## T127E — Complete machine and multiblock catalog

Migrate every GT6-owned machine, generator, storage device and multiblock with
its actual inventories, tanks, energy interfaces, processing state, GUI,
persistence, networking and server authority. Shared UI abstractions are
extracted only from demonstrated consumers. Each machine family receives
loss/duplication, save/reload and chunk lifecycle tests before expansion.

## T127F — Complete recipes and progression

Migrate the complete base GT6 crafting and machine-processing graph after its
consumers exist. Preserve reviewed ratios, durations, by-products, selector and
energy constraints. Validate reachability from a new survival world, detect
cycles/dead ends and prove that every non-creative-only content item has an
obtainable path.

## T127G — Complete world and gameplay content

Migrate the remaining ores, vein definitions, rocks, plants, trees, loot and
other GT6-owned world content needed by base progression. Rework height and
host rules for Minecraft 1.21.1 explicitly; do not mechanically shift legacy Y.
Run fixed-seed abundance and determinism tests after every worldgen batch.

The T100–T103 implementation is only the proven first lane: four of 41 legacy
large-vein registrations and eight owned Copper/Iron/Gold/Tin host blocks. The
closure audit must also resolve the 77 small-ore, 48 bedrock-ore and 35
vanilla-style ore registrations, plus fluid springs, stone layers, rocks, pits,
hives, trees/plants, logs, rivers/swamps/oceans and other GT6-owned generation.
Registrations that exist solely for an optional foreign dimension belong to
`PHASE_13_COMPAT`; Overworld, Nether, End and GT6-owned base progression may
not be deferred that way.

## T127H — Complete assets and localization

Provide provenance-audited non-logo assets, models, blockstates, animations,
sounds and complete `en_us`/`zh_cn` coverage for every migrated content entry.
Representative graphical screenshots are required for each visual family, and
automated resource checks must cover the complete registry.

## T128 — Semantic inventory closure

Produce a deterministic de-duplicated coverage ledger for all 29,119 T120
candidates. Every candidate must resolve to exactly one of:

- `MIGRATED` — implemented and linked to tests;
- `CANONICAL_ALIAS` — mapped to a migrated canonical identity;
- `MODERN_REPLACEMENT` — obsolete platform representation replaced by cited
  modern behavior;
- `PHASE_13_COMPAT` — solely an optional external-mod integration, with no
  missing GT6 base content;
- `INTENTIONAL_DROP` — deliberately excluded with a decision and rationale.

`UNREVIEWED`, `DROP_PENDING`, missing source keys and undocumented many-to-one
mappings fail the gate. Candidate counts are never used as content-completion
percentages.

The fail-closed ledger infrastructure is implemented under D069. Normal
`check` verifies that the tracked ledger exactly matches the inventory and
reviewed resolution batches without claiming completeness. The separate
`verifyPhase12Coverage` task is the T129 exit gate. Its current honest baseline
after T127D is 2,520 terminal entries, 1,344 partial entries and 25,255
`UNREVIEWED` entries. Material/form/fluid plus shared energy/transport/cover
closure is visible but does not count as Phase 12 completion.

The historical `main` snapshot at the 2026-08-31 capability rebaseline was 4,180
terminal, 2,999 partially migrated, 21,940 unreviewed and 24,939 pending out of
29,119 entries. Assets (20,139) and recipes (3,169) account for 93.5% of the
pending surface in that snapshot. These were evidence rows, not 24,939 tasks.
Current closure belongs to the corresponding B packages, with global aggregate
generation temporarily owned by B00 and explicitly handed over to B13. Use the
current plan and main evidence for today's counts. A resolution-only
micro-batch may not replace missing behavior.

## T129 — Phase 12 full-content exit gate

Phase 12 is complete only when:

- all GT6-owned materials, valid forms, items, blocks, fluids, machines,
  multiblocks, recipes, energy/transport systems, covers and world content are
  migrated or explicitly resolved by T128;
- the base progression is obtainable and machine-consumable end to end;
- all registry, assets, localization and provenance inventories have zero gap;
- deterministic unit/integration/GameTests, clean build, dedicated server,
  save/chunk tests and applicable graphical client validation pass;
- the exact tested JAR and coverage-ledger digest are recorded;
- broad GT6 parity is no longer `NOT_STARTED` in `PARITY_MATRIX.md`.

Real-multiplayer acceptance formerly listed here is owned and tracked independently
by MP01 under the 2026-10-18 Owner decision. B13/T129 integration delivery may
close without MP01 completion; that does not assert multiplayer acceptance or
release readiness. The final overall/release evidence must include applicable
MP01 results. Neither MP01 activation nor B13 closure waits on the other.

The former first T127 batch therefore proves only the migration pipeline.
Phase 13 must not begin before the B13/T129 integration requirements above pass.

---

# PHASE 13 — Optional compatibility

> Delivery note (2026-12-30, D219): the compatibility package is now **B14**
> (formerly B12) and is a **mandatory** delivery package. "Optional" in this
> historical phase title means runtime-soft integration only; the fixed B14
> compatibility set belongs to the release denominator and additions require a
> plan change.

## T130 — Recipe viewer integration

Choose EMI/JEI based on project requirements at that time.

Keep integration optional and isolated.

## T131 — Jade-style inspection integration

Expose machine/pipe information without making Jade a hard dependency.

## T132 — Storage/network mod integration

AE2 or other integrations only after base material/recipe/transport APIs are stable.

## T133+ — Additional compat

Historical per-mod breakdown, now owned by B14 (formerly B12). Record the fixed
B14 compatibility set and its mandatory-package boundary; integrations remain
runtime-soft (present and absent both validated); do not create additional
project claims per mod.

---

# PHASE 14 — Parity and release hardening

## T140 — Automated parity inventory

Generate a report comparing:
- known legacy content inventory;
- migrated content;
- intentional differences;
- unsupported/pending features.

## T141 — Save/chunk torture tests

Repeated:
- save/reload;
- chunk unload;
- server restart;
- machine processing;
- pipes transferring;
- cover interactions.

## T142 — Multiplayer soak tests

Focus on concurrency/duplication. Execution and evidence belong to the single
independent [MP01 task](../plans/PROJECT-DELIVERY-2026-10-03.md#mp01), together with
all real multiplayer smoke/concurrent-session acceptance. This retained T ID
is a coverage reference, not a second claim or implementation-package gate.

## T143 — Performance profiling

Profile:
- server tick;
- large factories;
- pipe topology changes;
- recipe lookup;
- worldgen.

Optimize measured bottlenecks only.

## T144 — Feature parity review

Every missing legacy subsystem must be either:
- migrated;
- explicitly deferred;
- intentionally changed with a decision.

## T145 — 1.0 release gate

Required:
- clean build/test;
- dedicated server load;
- applicable release-candidate MP01 multiplayer smoke/concurrency/soak evidence;
- no known critical dupe;
- versioned saves;
- documented licenses/provenance;
- parity matrix reviewed;
- migration differences documented;
- reproducible release build.

---

# 4. Milestones

## M0 — Bootable multilingual skeleton
T000–T005 complete.

Required by M0:
- Java 21 / NeoForge / Minecraft 1.21.1 boots;
- core boundary is enforced;
- standard client locale switching works;
- `en_us` + `zh_cn` bootstrap resources exist;
- arbitrary additional locale packs require no gameplay-code changes.

## M1 — Materials exist in modern Minecraft
T010–T025 complete for starter subset, including the first legacy/community localization migration pipeline.

## M2 — Recipes work independently and in Minecraft
T030–T034 complete.

## M3 — First playable GT6 vertical slice / Alpha
T040–T053 sufficient for:
- a real material processing chain;
- at least one real GT6 machine;
- persistent server-side operation;
- first steam/energy progression required by that chain.

This is the **first meaningful public Alpha target**.

## M4 — Transfer infrastructure
Fluids + first robust transport network.

## M5 — World interaction
Covers + worldgen + stronger visuals.

## M6 — Scaled content
Generators + large material/recipe/machine batches + first compat.

## M7 — Broad parity
Most intended GT6 systems present, tested and documented.

## 1.0
Release gates T140–T145 satisfied.

---

# 5. Task sizing rule for Codex

The delivery package is the unit of ownership and completion. Use the current
package boundaries (B00–B13, B14, B15, B16, B19; B17–B18 reserved) in
`docs/plans/PROJECT-DELIVERY-2026-10-03.md`; B00–B13 are the fourteen base
packages. MP01 is the explicitly Owner-approved independent later multiplayer
acceptance task in the same current board. There is no 32–50 package-count
requirement. Each package
has one accountable owner in the current CLAIMS board, a defined dependency
boundary and full runtime/presentation acceptance criteria. ACTIVE implementation
packages have no repository-wide numeric cap; dependencies and exact write-scope
and shared-file conflict constraints still apply. Existing in-flight claims
retain their owners while being mapped and reconciled; rebaselining is not a takeover.

Keep the logic, platform wiring, recipes, networking, UI, assets/localization,
persistence and tests required for one working capability in that package.
Their coexistence is not a reason to create separate project tasks. Shared
contracts and shared-file writes must have an agreed owner and integration
order before dependent implementation proceeds.

Use reviewable functional-stage PRs when a package is too large for one review.
Each stage must have a real behavior boundary, identify its remaining package
scope and pass the applicable checks and independent review. It does not create
a second claim or mark the whole package complete. The package closes only
after its full acceptance boundary has been independently reviewed, merged
and verified on main. Do not force an entire package into one oversized PR.

Do not create project tasks solely for a file, ledger key range, audit batch,
test-only slice, agent role or an even division of work. The specifically approved
MP01 boundary is defined by the active plan; it does not authorize other test-only
microtasks. Necessary supporting
checks and fixes stay with the responsible package. If a genuinely separate
delivery boundary is discovered, update the current plan and old-to-new mapping
before claiming it; do not revive historical T/P12 micro-slices.

---

# 6. Review checklist after every Codex task

Before moving to the next task, the human reviewer should check:

1. Did Codex implement only the requested task?
2. Did `core` remain Minecraft-free?
3. Did it inspect exact legacy source rather than guessing?
4. Are gameplay differences documented?
5. Are tests meaningful rather than only compile tests?
6. Did build/test pass?
7. Is server authority preserved?
8. Is there any obvious dupe/loss path?
9. Did it introduce hard-coded player-visible strings or language-dependent IDs?
10. Do new player-visible strings have translation keys and `en_us` coverage?
11. Did it introduce future-system abstractions prematurely?
12. Does the next claim use a defined current delivery package without fragmenting its required behavior?

If any answer is bad, fix the current task before advancing.

---

# 7. Historical bootstrap sequence

The following records the original project bootstrap order. It is not a
current claim queue; do not restart these sessions or claim T IDs. Use the
current package set (B00–B16, B19) and the current CLAIMS board for remaining
work, inheriting verified existing implementation.

1. `T000` modern workspace
2. `T001` legacy reference
3. `T002` license/provenance
4. `T003` CI
5. `T004` core guard
6. `T005` localization architecture
7. `T010` IDs/registries
8. `T011` material property model
9. `T012` starter materials
10. `T013` form/prefix model
11. `T014` amount/stack semantics

The original sequence then continued to T020–T025 before machines. Current
execution follows the delivery plan's dependencies instead of replaying this
historical sequence.

---

# 8. Important instruction to the project owner

Codex should be treated as an implementation agent, not as the project's long-term architectural memory.

Keep the architecture and decisions in the repository:
- `AGENTS.md`
- `docs/reference/PORTING_PLAN.md`
- `docs/architecture/ARCHITECTURE.md`
- `docs/reference/DECISIONS.md`
- `docs/reference/LEGACY_MAPPING.md`
- `docs/reference/PARITY_MATRIX.md`

That lets a fresh Codex session continue from repository truth instead of relying on chat history.
