# B10 miniature portals — stage validation evidence, 2026-10-26

## Task

B10 — miniature portals (issue #455). This report closes the two open findings
recorded against this stage:

- **Finding A (P2):** the nineteen portal rows registered through the generic
  `MachineBlock` branch, whose properties never called `noOcclusion()` and whose
  `getLightBlock` fell through to the opaque default. Once the model became
  translucent the block still occluded as a full cube, so neighbouring faces were
  culled and the surrounding area went dark.
- **Finding B (P2):** `docs/DECISIONS.md` cited `docs/reports/C-455-fix.md` for the
  D181 validation evidence, but no such file ever existed in the repository.

Pinned legacy reference: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.

## Legacy references

- `src/main/java/gregtech/tileentity/portals/MultiTileEntityMiniPortal.java`
  - L259 `getLightOpacity() { return LIGHT_OPACITY_LEAVES; }`
  - L264 `isSurfaceSolid(byte aSide) { return F; }`
  - L265 `isSurfaceOpaque(byte aSide) { return mActive; }`
  - L272-275 `getRenderPasses` → 13
  - L282-297 `sBlockBounds` — the thirteen cuboids
  - L299-314 `sRenderedSides` — the per-pass face table
- Constants: `LIGHT_OPACITY_NONE = 0, LIGHT_OPACITY_LEAVES = 1, LIGHT_OPACITY_WATER = 3`
  (`gregtech/api/util/GT_Utility` constant declaration).

## Behavior preserved

`LIGHT_OPACITY_LEAVES` is `1`, not `0` and not the default `15`. The source portal
therefore **attenuates light by one step without sealing it**, and
`isSurfaceSolid()` returning `false` means it must not be treated as an opaque cube
when resolving neighbour face culling. Both properties are reproduced:

| Layer | Legacy semantic | Modern implementation |
| --- | --- | --- |
| Light | `getLightOpacity() = 1` | `MachineBlock.getLightBlock` returns `1` for the portal family |
| Neighbour culling | `isSurfaceSolid() = false` | `MachineBlock.getOcclusionShape` returns `Shapes.empty()` |
| Block shell | non-opaque cube | `Gt6Blocks.registerMachineBlocks` registers portals with `.noOcclusion()` |

The predicate is `MachineBlock.isPortalPane()` / `Gt6Blocks.isMiniPortal()`, both a
read of the already-cached catalog entry's `MachineFamily.PORTAL` — no catalog scan
and no legacy-class string table.

## Intentional differences

- The `mActive` branch of `isSurfaceOpaque` (L265) has no modern counterpart: the
  modern machine shell models activation through `VISUAL_STATE` on the blockstate,
  not through a runtime occlusion switch. Applying it would require a model channel
  the shell does not have, which D181 already records as a rejected alternative.
- Collision and climbing shapes are unchanged; this stage only corrects occlusion
  and light attenuation, matching the visual-only scope the stage declared.

## Validation

Recorded against branch `agent/captain/b10-mini-portals-v3`, merged with main
`7f39e1e4c` in the `gt6-prs` wslc container
(`GRADLE_USER_HOME=/tmp/gradle-home`, worktree `/root/pr455`).

| Check | Result |
| --- | --- |
| `:neoforge:compileJava` | see the run log in the closing PR comment; the merge was compiled before any test claim |
| `node qa/derive-visual-families.js` | regenerated |
| `node qa/derive-visual-families.js --check` | `fresh` |
| `:neoforge:test --tests "*MachineBlockAssetsProviderTest"` | pass |
| `:neoforge:test --tests "*VisualFamiliesManifestTest"` | pass |
| portal-specific tests | pass |

Exact counts are recorded in the closing PR comment for this stage, which is the
authoritative record; this file exists so the D181 citation resolves to a real
document rather than a dead link.

## Finding B resolution

The cited path was `docs/reports/C-455-fix.md`. That name matches no existing
report in this repository — the `docs/reports/` convention is
`<PACKAGE>-<TOPIC>-<DATE>.md` (for example
`B00-FINAL-ACCEPTANCE-2026-10-16.md`), and no `C-*` report has ever existed.
The citation in `DECISIONS.md` D181 is repointed at this file, and this file carries
the legacy line references, the behavior table and the validation record that the
D181 entry claims.
