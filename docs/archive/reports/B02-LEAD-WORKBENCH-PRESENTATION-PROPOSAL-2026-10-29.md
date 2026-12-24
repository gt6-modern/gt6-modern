# B02 Lead advanced crafting table presentation — proposal (2026-10-29)

**Status: proposal only. Nothing here is implementation permission.**

This document was originally appended to the CLAIMS board as PR #537. It lives here because the
board line it was attached to has since been superseded: `docs/COORDINATION/CLAIMS.md` now records
the Owner's later decision that the Lead workbench naming and colours are **deferred**, with #537
as `DEFERRED / NOT COMPLETE`. Keeping the proposal inside the board made #537 conflict with every
later board append and would have overwritten a newer Owner decision on merge, so the text was
re-homed unchanged and the board PR was closed.

Two corrections against today's `main` (the proposal body below is verbatim):

- the localization target it states as pending — `en_us`/`zh_cn` **16,054 -> 16,055** keys — has
  already landed on `main`; `en_us` is at 16,055, so no key bump remains for that part;
- the variant replay **2,068 -> 2,069** is still pending and is the only count in the document
  that would still move.

Any implementation needs its own claim window on the board, per `AGENTS.md`.

---
## B02 Lead advanced crafting table presentation proposal — 2026-10-29

Owner GPTdot; base verified main `6664d6f659dc0086c2bd7e4caad4b835af859178`.
Scope branch `agent/dot/b02-lead-presentation-scope`; proposed product branch
`agent/dot/b02-lead-presentation`. This commit changes CLAIMS only. The following
seventeen product/test/generated/audit paths are a proposal, NOT implementation
permission. All product work is NOT_RUN. Start only after shared-file coordination
is explicitly resolved and recorded, independent scope review/merge, and main
sync. Parent owns PR/review/merge and any authorized external coordination.

### Source contract and boundary

Asset gate: the existing machine-catalog.tsv target row is MIGRATED (legacy5000,
MultiTileEntityAdvancedCraftingTable), not DROP_PENDING/compatibility. Existing
PARITY_MATRIX B02 actual-supplier crafting/selection evidence describes its
shared runtime; no target Lead presentation completion is recorded there yet.
The narrow proposed parity entry must describe only what this stage proves.

Pinned source `3703e40308c8c030763fd6297dea8b210d2a77b1`:
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:136,186`
  registers Advanced Crafting Table5000+aID, with MT.Pb/aID0 selecting Lead.
  Existing modern `gt6modern:machine/tool_machine/5000181` maps legacy5000.
  Preserve this key; no suffix arithmetic, iron substitution or family expansion.
- `src/main/java/gregapi/tileentity/tools/MultiTileEntityAdvancedCraftingTable.java:659–678`
  selects bottom/top/front/back/side, multiplies only sColoreds by mRGBa and
  layers untinted sOverlays. No active-overlay model is introduced.
- `src/main/java/gregapi/data/MT.java:472` defines Lead RGB60,40,110.
  Reuse CompleteMaterialAppearance for Lead ARGB0xff3c286e rather than a new
  color registry/palette. ToolCraftingTableBlock is not MachineBlock: bind the
  exact target block/item directly instead of an ineffective MachineBlock filter.
- Resolve only this variant as `Advanced Crafting Table (Lead)` and
  `高级工作台（铅）`, via existing variant key
  `machine.gt6modern.variant.machine.tool_machine.5000181`. Use that same key
  for its crafting and storage menu titles. Charging5500182 remains unchanged.
- Retain modern stack64 versus source stack16 as deliberate existing-save
  compatibility already recorded by the acquisition stage. No recipe, inventory,
  side-rule, persistence-schema or B04 behavior changes. Catalog TSV's unexpanded
  material metadata remains unexpanded; the exact presentation override is not
  a claim of globally repaired catalog identities.

### Shared ownership: PENDING_COORDINATION

Rechecked #520 OPEN at `711a25321d65175a26dffaa4261af58e308a339f`, author
huangsijun17, branch agent/captain/b09-dungeon-safe-assets. Its actual provider
patch is materialChestClosedModel/chestCuboid/chestFace near377–443. This proposal
needs only the S7 model dispatch near224 and s7FacingJson near1077–1110, with an
exact5000181 condition. Those hunks are disjoint, but this does NOT establish
shared-file agreement. MachineBlockAssetsProvider reservation is explicitly
PENDING_COORDINATION; #520 ownership is retained. Do not write the provider or
any other product path until the agreement is recorded and scope is merged.

AGENTS51–55 requires agreement before shared-file implementation; CLAIMS4/6 and
the active plan's shared-entry rule retain existing owners and one writer at a
time. A narrow PR comment can record/request coordination; repository rules do
not prescribe a mandatory comment channel or authorize sending it. Parent must
handle any needed user authorization before contacting the author. No message
has been sent by this worker. Record the agreed serial writing/integration window
and exact hunks before changing this pending status; independent scope approval
alone must not be interpreted as agreement from #520's owner.

Do not touch #520's chest helpers, DungeonSafeAssetsProvider, Gt6DataGenerators,
safe resources/tests or visual-families-manifest. Gt6Client reservation is limited
to this target's color hooks, preserving all registrations; B10 localization and
B00 aggregate-document custody remain intact. Other owners/rows are unchanged.

### Exact seventeen proposed paths

1. `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
   Only5000181 Pb material override, removal of this one untracked ID, strict
   Chinese Advanced Crafting Table prefix, and directly affected comments.
2. `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
   PENDING_COORDINATION. Only S7 dispatch/target-aware facing helper: tintindex0
   on six colored base faces, untinted six overlay faces; target-only
   minecraft:block/block parent supplies standard inventory/hand transforms.
   Preserve charging5500182 and every unrelated model byte.
3. `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
   Only exact-target block/item color callback/listener wiring; tint0 returns
   existing Lead appearance, other tint indices return uncolored. Preserve all
   other registrations and the #535 screen hook.
4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolCraftingTableBlockEntity.java`
   Only menuProvider title selection for exact5000181, both storage and crafting;
   no inventory, tick, serialization, side, charging-table title or menu changes.
5. `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
   Exact English/Chinese target names and2068→2069 replayable variant counts;
   retain unresolved-variant and other existing assertions.
6. `neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java`
   Target model layering, six tint0 base faces, six untinted overlays, parent and
   unchanged charging/other model controls through actual provider output.
7. `neoforge/src/test/java/org/gt6modern/neoforge/client/LeadCraftingTablePresentationTest.java` (new)
   Actual block/item color registrations, exact target identity/stack64, names
   and both menu titles, non-target controls; independently runnable fixture.
8. `tools/migration/src/test/java/org/gt6modern/tools/migration/B02AdvancedCraftingTableAcquisitionSourceParityTest.java`
   Only source identity/name/tint contract additions; preserve acquisition tests.
9. `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/tool_machine/5000181.json`
   Only target base tint indices and standard parent above; original texture
   references, facing semantics and untinted overlay retained.
10. `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
    Only the one new target variant key/value.
11. `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
    Only the same target variant key with Chinese value.
12. `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
    Only canonical_keys/translated_keys +1; empty missing/extra arrays retained.
13. `migration/generated/community-translation-reconciliation.json`
    Only canonicalZhValuesAvailable +1; no remap/review/source ledger edits.
14. `migration/generated/localization-qa.json`
    Only en_us/zh_cn keyCount and canonicalKeyCount +1, en_ud canonicalKeyCount +1;
    retain en_ud keyCount3/incomplete status and all other report fields.
15. `migration/generated/reviewed-content-manifest.json`
    Only payloadDigest; translationKeyCount100 and other counts/provenance stay.
16. `docs/topics/ASSET_PROVENANCE.md`
    Only S7 target material/layer/display-transform clarification; existing CC0
    textures reused byte-for-byte, no new imports or broad visual audit claims.
17. `docs/PARITY_MATRIX.md`
    Only this table's exact identity/presentation evidence, retained64-vs16
    compatibility and remaining catalog/UI-observation limits; no aggregate rewrite.

CLAIMS is the sole scope-registration edit in addition to these future17 paths.
No Gt6Items/Gt6Blocks/Gt6DataGenerators, item model, blockstate, PNG, catalog TSV,
recipe, UI gate inventory, new rendering framework or other family expansion.

### Acceptance and generated-field limits

- Red tests for missing Lead identity/tint/menu title, then source-faithful minimal
  implementation. Verify actual callback registration, not merely a color helper.
  Preserve charging-table and existing color registrations as negative controls.
- Current base en/zh16054 keys becomes16055; variant2068 becomes2069. Official
  runData then generateReviewedContent twice: first pass permits exactly the
  seven generated files9–15 and only the fields above; second pass all generated
  payloads byte-identical (datagen cache bookkeeping excluded). All unrelated
  models and the existing31 acquisition recipe outputs stay byte-identical.
- Focused tests, full Java21 developer-cloud build/test, and bounded applicable
  existing advanced-table acquisition native checks preserve paid TAKE, actual
  acquired-table use and inventory/side behavior. No new native helper path is
  proposed; reuse existing tests, do not extend them outside this scope. No
  Actions, separate security review or waived #519 long-native rerun.
- Existing Xorg/Mesa/runVisualQaClient and JDK Robot support real observation:
  target horizontal facings, base/overlay appearance, inventory/hand transforms,
  English/Chinese item names and crafting/storage menu titles. Save screenshots
  in scratch with head/source binding; no installs or resource-publishing script.
  Report actual observed configurations, not all-variant visual completeness.
- Retain raw XML/native logs, source/head/tree binding, red failures and evidence
  checksum. Record actual test-method reachability for changed members. No process
  restart or whole-B02 completion claim follows from presentation or NBT checks.
