# B04 — Filter late-review follow-up

## Task

Address verified findings from the review submitted at 2026-10-12 13:45:27 UTC on already-merged PR #386. Independent follow-up draft; no merge requested. The candidate is integrated onto merged main `24d7f0aa0492564df32eb11ab60c79bbd010fc7c` (tree `1e49e90372e0d563255e8b57131daeb37ead4e85`). Later main `60fc439d28c687d1edfa1749b6cd3940d4a16475` only registers this follow-up’s locale-coverage scope. All Bin entries, six screens and eight bindings remain preserved.

## Findings and source adjudication

1. [Fluid components](https://github.com/gt6-modern/gt6-modern/pull/386#discussion_r4248709080): not adopted as a behavior change. Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/java/gregtech/tileentity/extenders/MultiTileEntityFilter.java:106–112` unwraps `FluidStack` to `Fluid` and compares only numeric fluid identity. Line265 creates `FL.display(tFluid.getFluid())`. Modern registry-ID-only matching preserves this source behavior. D172 and the original PR's component-exact contract apply to item rules; transfer conservation independently retains complete fluid components. Added explicit cross-component whitelist/blacklist and save/load coverage so this distinction is reviewable. No production runtime, core rule or persistence change.
2. [Detached aliases](https://github.com/gt6-modern/gt6-modern/pull/386#discussion_r4248709093): confirmed. `SideAttachmentInteractions.returnedCover` returns existing functional aliases, while recipes admitted only catalog1023/1024. A local ingredient union now admits both source-equivalent items per medium in the four Filter recipes and two resets. Fresh canonical results, counts, provenance, tools and source layouts are unchanged. No global alias/registration migration.
3. [Prefix localization](https://github.com/gt6-modern/gt6-modern/pull/386#discussion_r4248709099): confirmed. The screen now maps validated active prefix IDs to existing `form.gt6modern.<prefix>` translations with one new bilingual any-material argument. The semantic ID and matching logic are unchanged; resource-pack translations and language switching remain client-side.

## Legacy references

- `MultiTileEntityFilter.java:106–112,255–265`: fluid matching and duplicate sampling use fluid identity only.
- `MultiTileEntityFilterPrefix.java`: semantic prefix selection and display.
- `Loader_MultiTileEntities.java:1963–1967`: four Filter crafting patterns and cover inputs.
- `MultiItemTechnological.java:133–134,162–163`: cover resets and source cover crafting identities.

## Architecture and behavior

Core already models the correct source identity predicate and remains unchanged. NeoForge owns ingredient alternatives, client translation components and platform/native regression coverage. The versioned schema, current-host capability resolution, all directions, front bypass and no-chain policy remain unchanged. No new intentional gameplay difference.

## Validation

- Independent static review found no reportable P1/P2/P3 issue; this is not execution evidence.
- On the initial isolated65cac base, focused `:core:test --tests '*machine.filter*' :neoforge:test --tests '*Filter*'` passed in1m24s:11core and95NeoForge tests,22fresh XML, zero failures/errors/skips, normal exit0.
- After real first-parent fast-forward to merged24d7 main and a three-way application of only this candidate, the same106 tests passed freshly in1m12s with normal exit0. The only textual integration conflict was append-only parity documentation; both stages’ complete entries are retained. Subsequent native execution is recorded below.
- Two official `:neoforge:runData :migration-tools:generateReviewedContent` runs passed in1m02s and1m09s. A cold first HashCache wrote the existing resource set; byte comparison shows exactly12 tracked generated changes: six Filter recipes, two locale catalogs, Chinese coverage, and three reviewed-language accounting outputs. No unrelated recipe, model, translation or completion ledger changed.
- The second datagen actually executed and wrote0 files / removed0. All47,588 snapshotted files (47,509resources,40HashCache entries,39migration reports) were byte-identical. Reviewed generator digest is `c02fbc0003b77b08eb01b0c1fc82b05a7468975a405933c48028f51e41cb6184` in both runs. Both locale catalogs retain all15,246main keys and values, adding only `gui.gt6modern.filter.any_material` for15,247total. The six-screen/eight-binding gate is unmodified.
- The first targeted driver attempt is retained as INVALID with zero tests: it supplied `class.method` instead of the actual method-only registered name. The server started and stopped normally, forceload cleanup succeeded, and source hashes remained unchanged. Only external target names were corrected.
- The corrected 27-case targeted run completed with **26 PASS / 1 FAIL** and exact metadata/official result markers. All25 existing Filter cases, including natural acquisition, lifecycle and menus, passed; the new cross-component fluid contract case also passed. The sole failed new alias case requested a nonexistent `storage_item/30000` fixture before exercising any cover/recipe logic. Cleanup, stop and server process exit0 are verified; driver exit1 correctly records the failure.
- Fixture correction changes exactly one host literal to the verified dual-medium `gt6modern:machine/placeable/30002`. Simply correcting the original family to `placeable/30000` was considered but never applied:30000 is item-only and would correctly reject the fluid cover. The catalog and ExtenderRuntime profile identify30002 as inventory+fluid. All original detach, reset, crafting and conservation assertions remain. This is a test-fixture defect, not a production recipe failure. The corrected case passed in a separate targeted run through the complete player/menu path, with exact metadata, official lime marker, forceload cleanup, normal stop and process exit 0. Source hashes remained unchanged. Evidence is 26 passing cases from the preceding run plus this corrected passing case, not a single all-green 27-case run.
- Root `test build` passed in 11m 12s (driver 673.23s), exit 0, with unchanged source hashes. All 4,335 tests in 903 XML reports passed without errors or skips: core 2,024, NeoForge 1,980 and migration 328 executed (4,332 total); localization 3 were restored FROM-CACHE. Restored XML timestamps are not counted as new test execution. No formal full-native rerun has been started. Earlier formal baseline/candidate gaps remain recorded in their original stage reports; no complete native-suite comparison or whole-package claim is made here.

## Documentation updated

D172 clarifies the item-versus-fluid matching distinction and the local recipe/UI corrections; parity records this follow-up's own evidence separately. Existing legacy classifications remain valid.

## Risks / TODO

Draft Codex review pending. Targeted native evidence does not establish complete-suite native acceptance.

## Next task

Continue the already-active B04 package only through separately coordinated scope; this follow-up does not merge itself or close the package.
