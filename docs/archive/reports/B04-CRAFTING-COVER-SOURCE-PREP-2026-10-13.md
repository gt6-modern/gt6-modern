# B04 Crafting Cover1001 source preparation and runtime source continuation — 2026-10-13

## Initial preparation checkpoint (da07ed08114a250a2bf989cdd10b8d70927f0919)

### Task
B04 — Crafting Cover1001 source preparation (historical T090–T094 attachment boundary).

This is source preparation only, not integrated runtime, acquisition completion, native validation, or B04 completion. Base: `4e5cabe12dfc2460e7b96e481d3a7dedbf846135`. The parent provided the verified thirteen-path reservation from CLAIMS commit `e539e8067e60fe534f9868bfd421f0fbeb5be344`, full blob `889954e4d6becee2a41920bafffc97b3cf1082d5`; the local excerpt is not that full blob.

## Changed
- Core `CraftingCoverState` identifies only `gt6modern:cover_crafting` / item `standalone_multi_item_technological_1001`. It reads the existing mode without adding a schema or owning host validation. All old legal modes 0..15 display modulo six without rewriting persisted state; a requested cycle writes `(mode + 1) % 6`, preserving every other configuration/state field. Tool constants are chisel 100 and crowbar 10000; payment is not implemented here.
- Unregistered `CraftingCoverCraftingRecipeProvider` emits one isolated source recipe: vertical `C` / `Q`, vanilla crafting table above registered Blank1000, one Crafting Cover1001 output. It uses the existing source serializer and includes pinned recipe provenance. No iron-nugget stand-in or Blank manufacture recipe is introduced.
- Package-local `CraftingCoverTexture` maps only this identity's surface to `crafting/0` through `crafting/5`; it accepts existing visual fields without stripping them. Six source-original PNGs are added. Renderer/background/geometry wiring is not changed.
- Three test files cover catalog identity, every old legal mode, field preservation, cycle/wrap, source recipe structure, real serializer and registered stacks, bad ingredients/orientation, output independence, isolated provider output, texture selection and asset SHA-256.

## Legacy references
Pinned legacy commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, tree `a164302f62a326208fd2076de6fb7cdb0b4602ee`, inspected read-only.
- `src/main/java/gregapi/cover/covers/CoverCrafting.java`: six-design constructor use, `onCoverClickedRight` opens player-owned `ContainerWorkbench` with always-true `canInteractWith`; decorative, non-sealable, hides connector front.
- `src/main/java/gregapi/cover/covers/CoverTextureMulti.java`: `onToolClick` advances visual modulo texture count for chisel cost 100; surface uses modulo; attachment/holder use cover background; visuals saved.
- `src/main/java/gregtech/items/MultiItemTechnological.java:59–60,140`: Blank1000, Crafting1001 with six textures, vertical C/Q source recipe with `CR.DEF_REV`.
- `src/main/java/gregapi/tileentity/base/TileEntityBase06Covers.java:143–151` and `src/main/java/gregapi/tileentity/notick/TileEntityBase04Covers.java:171–185`: paid crowbar removal cost 10000.

## Behavior preserved
Exact identity and six-design progression, paid-tool source constants, vertical workbench/Blank recipe, one output, and legacy source art. Existing legal generic modes and unrelated fields remain intact. The existing versioned attachment envelope remains authoritative and unchanged.

## Intentional differences
No new runtime gameplay decision. The recipe selects the vanilla member of legacy `OD.craftingWorkBench` as explicitly scoped; optional-mod workbench aliases are not claimed. Modern generic modes 6..15 remain accepted and display modulo six for saved-state compatibility.

## Asset provenance
All six images come from pinned `src/main/resources/assets/gregtech/textures/blocks/machines/covers/crafting/`, copied byte-for-byte into `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/`. `LICENSE.assets` dedicates assets to CC0 1.0 unless otherwise stated; these are non-logo crafting-grid designs, visually inspected, not GregTech logo derivatives. `COPYING.assets` supplies the dedication. Each source/target is a distinct regular file, not a symlink or source hardlink. Images are 16×16. No item sprite is replaced: existing item1001 art remains available.

| Source and destination basename | SHA-256 (identical bytes) |
|---|---|
| `0.png` | `d403c86476790756560098c83ab374be268510434f88669f66b31e7cde22a59a` |
| `1.png` | `de6041061387bca2ce6ed8311b9d85991eb2ac26fa15680741c630896cb93f0e` |
| `2.png` | `68afeb0d8480a3ddb6d87c736aa3b318467ee0d948b05d1c90cb4018cd75ae71` |
| `3.png` | `2d922a270ed96eb7abc49eab430d97f17d6759dc70d9feddb80a8a59682b7930` |
| `4.png` | `60830229d1ef87c741441208aee6ed170c6f83a7b1157ebf0eca02000dc02610` |
| `5.png` | `aefb4d2a826f3014ed730b29c52c8232e9f275edb2d69aa43234cc14f16ef5dd` |

The shared asset provenance ledger is deliberately outside this reservation; this report holds provenance until integration.

## Validation
- Read-only API/source inspection against the frozen base: `AttachmentFields.require/with`, `SideAttachment.withState`, `AttachmentId.gt6Modern`, `NamespacedId`, catalog lookup/item identity, `CatalogAttachmentBehavior` existing legal ranges and default fields, `SourceCraftingRecipe.Serializer` and binding ingredient codec, existing provider `DataProvider.saveStable`/`PackOutput` and registered-stack test conventions.
- Non-JVM static checks: exact thirteen reserved new paths; source/target PNG equality, independent inodes, dimensions and SHA-256; no core Minecraft/NeoForge imports; provider remains unregistered in base; `git diff --check`.
- Authored Java tests, `./gradlew test`, `./gradlew build`, datagen, native/GameTests and client acceptance: **NOT RUN**, as required by the source-preparation/no-JVM reservation. Static checks are not compilation or runtime evidence.

## Documentation updated
This report only. `LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md`, CLAIMS and shared asset provenance remain unchanged. No generated resources were added.

## Risks / TODO
- Source preparation is unused until separate runtime/renderer/provider integration and tests are authorized. Existing runtime held-item opening and free-sneak removal gaps are not repaired here.
- Integration must use vanilla `CraftingMenu` with `stillValid=true`, independent player crafting grids, server-authoritative paid chisel/crowbar interaction, and existing legal host-side restrictions/passive access policies.
- Blank1000 production is a separate acquisition dependency; this recipe does not prove natural acquisition.
- Exact host preservation/reload/drop boundaries need separately scoped verification. Do not infer owner correctness from this mode helper.
- Current PR406/411 corrections must be incorporated before combined acceptance/publication.

## Next task
Parent review, then separately reserved Crafting Cover1001 runtime integration and validation. Not implemented here.


## Runtime source continuation — 2026-10-13

This section supersedes the initial checkpoint's pending runtime-source items. It remains **unexecuted source**, not a validated feature or B04 completion.

### Task
B04 — exact Crafting Cover1001 runtime source. Additional reservation: CLAIMS `a8c84011e28bff1e06077b9ef68162432a2b4f86` / blob `d31b2d2e881e47cc447daec9fe05b0f037f47c55` (19 paths). Root subsequently verified the two-block routing extension at CLAIMS `1b4c27aa84535bc1a52f36849ff9efc54ffe0f3a` / blob `87527d2f06b1b87e355eb772aceb3099134a1deb`.

### Changed
- `CraftingCoverInteractions` handles exact1001 before the generic held/empty/sneak fallback. Opening requires a real current owner, same world, permissions/build ability, actual hand stack, reach, matching hit position and legal host side. The server opens a fresh vanilla `CraftingMenu` with source `stillValid=true`. Its result/recipe/remainder/close behavior and per-player grid stay vanilla; host removal or later distance does not invalidate an already-open menu.
- A LOWEST right-click event only restores the ordinary block route for secondary-use on the exact installed1001. Cancellation and explicit block-use decisions are retained. It performs no gameplay mutation and does not enable arbitrary cover/item routes.
- Chisel work100 cycles six designs; crowbar work10000 removes and returns one exact item. Preparation failure/insufficient remaining durability does not charge or alter the cover. Empty/sneak use cannot take the generic free-removal branch. Drawer/Hopper special crowbar dispatch excludes only1001, allowing this same paid path while preserving other covers' handling.
- `CatalogAttachmentRuntime` no longer gives1001 a fake `OPEN_CRAFTING` tick action. `CatalogAttachmentBehavior.applyEvaluation` returns the exact original1001 attachment: historical signal/mode/slot, configuration and compatible numeric spellings are never rewritten during passive evaluation. Only the paid chisel path changes mode. Existing passive item/fluid/connection policy remains open.
- Renderer consumes six source surface designs over existing cover background/back/edges. `StarterItemModelProvider` maps only `MultiItemTechnological:1001` to the existing real1001 item sprite. Mass-storage renderer's existing front-cover occlusion predicate remains untouched; front1001 is supported rather than newly forbidden.
- Appended only the six source PNG provenance rows to `ASSET_PROVENANCE.md`.

### Behavior and host boundaries
The seven exercised host representatives are starter Brass item pipe, starter Bronze fluid pipe, catalog item pipe, catalog fluid pipe, a real MachineBlockEntity drawer, covered energy BatteryBox, and dedicated long-distance item-pipeline endpoint. Actual host-specific side restrictions remain authoritative (for example Hopper UP, drawer non-front). Pipeline has no owned local inventory: tests preserve endpoint covers/target state and separately retain the real remote chest. No new owner schema or persistence-recovery framework was added.

### Authored verification (all NOT RUN)
- Core: all legal modes0..15, compatible signed/zero-padded numeric strings, passive policy, no tick menu/action, exact identity/reference preservation, chisel-only mode update.
- Component: each legal mode in normal and alternate spelling, nondefault signal/slot/config, another cover, two fresh persistent reloads and visual projection.
- Owner unit/native cases: fresh-save-load-save-reload for Machine, Brass, Bronze, catalog item/fluid and covered energy; nonempty item/fluid/battery contents, another cover and old mode15/nondefault fields. Dedicated pipeline state retains stop/target; native lifecycle exercises actual fresh endpoint owners with remote chest contents.
- Native acquisition/menu cases: real vertical table/Blank1000 recipe and normal result-slot consumption; held, empty and sneak open; independent embedded-player grids; vanilla cake result and bucket remainders; returning unused component-bearing grid stacks on close; source menu lifetime after distance/host removal. Recipe-native case deliberately requires the pending provider/generated-data integration and is not runnable against this unregistered provider alone.
- Native lifecycle: seven actual registered owner routes and real packet codec projections; six paid design transitions; crowbar refund; exhausted/over-budget tools; actual Drawer and Hopper block dispatch; spectator/distance/wrong-hit/detached-stack/stale-owner denials; canceled/explicit-denied routing; supported mass front; passive ordinary ticks; two players competing for one refund.
- Opt-in three-process A/B/C restart fixture: original world and unique process/PID gates, local+remote nonempty drawer owners, historical mode/state/config and another cover, physical remote unload, actual player.dat, paid original tool/refund reuse. B/C must load original saved data and cannot reconstruct A's fixtures. Embedded connections are explicitly not TCP multiplayer evidence.

### Validation actually performed
Source/API inspection and `git diff --check`; exact scope/path verification; initial asset byte/hash/dimension checks remain applicable because the six PNGs are unchanged. No JVM, compilation, Java tests, datagen, native tests, process restart, or client acceptance was run. No new PR or push.

### Documentation updated
This report and the narrowly scoped asset provenance append. `LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` and provider registration/generated output are unchanged.

### Risks / TODO
- Source needs independent review, compilation and focused/full/native execution after the shared JVM slot becomes available. The restart test requires actual separate normal save/flush/stop processes to establish evidence.
- Register/generate the exact recipe in the separately coordinated integration phase. Blank1000 manufacturing remains an acquisition dependency and no natural acquisition proof is claimed.
- Generic MachineBlockEntity, CoveredEnergyBlockEntity and LongDistanceItemPipelineBlockEntity retain known malformed/future-payload catch-and-empty-resave gaps. This work adds no stricter decoding and preserves all previously legal records; those unrelated invalid/future-format gaps are not solved or hidden.
- Incorporate current PR406/411 corrections and Drain before combined acceptance. No whole-B04 or independent TCP multiplayer completion is claimed.

### Next task
Parent static review and separately coordinated combined integration/validation. No publication performed here.


## Static-review correction: paid recovery on retained forbidden faces

Root found that applying `canInstallAttachment` to every1001 action stranded an existing paid cover after bookshelf rotation or on a supported historical forbidden-face record. Pinned `TileEntityBase06Covers.java:143–151` handles paid crowbar recovery independently of new-placement restrictions.

- Split current-owner/world/permission/reach/actual-hand validation from new-placement/ordinary-use legality. Existing exact1001 crowbar recovery retains all authority/payment checks and may run on a currently forbidden installation face. Installation, opening and chisel handling keep the existing face restrictions.
- Secondary-use routing applies the same narrowly bounded recovery exception and still respects prior cancellation/explicit block denial.
- Added only the exact1001 crowbar escape before Bookshelf book-slot handling. The additional `BookshelfInteractions.java` reservation was confirmed by root at main `f796244a9aad2f24b0fb72f56ffa190a6cd0e25b`, CLAIMS blob `fd2b897d9e04d31f26f4da79a12177f7d61cb8b8`. Other bookshelf/cover routing is unchanged here; later combination must preserve PR406's independent bookshelf fixes.
- Authored actual gameMode tests for a normally installed bookshelf cover retained by real paid wrench rotation, and fresh-loaded historical Drawer-front/Hopper-side covers. Each tests insufficient99 versus exact100 crowbar wear, unchanged failed payment, one refund and continued refusal of new placement on that face.

Validation: source/API inspection and diff-check only. All new and prior Java/native tests remain **NOT RUN**; no JVM or publication.
