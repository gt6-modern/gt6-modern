# Asset provenance

Every non-code file derived from an external project must be recorded here
before it enters a GT6 Modern resource directory. A directory-level entry is
allowed only when every file in that directory shares the same source,
revision and license.

## Current inventory

No legacy or third-party assets are included. T024 generates project-original
model, blockstate, loot, tag and language JSON. Starter models temporarily
reference Minecraft's built-in textures; no texture or logo files are copied
into the project.

## Required record format

| Destination path | Source project and path | Source revision | License | Modification / attribution | Added by task |
|---|---|---|---|---|---|
| _No imported assets_ | — | — | — | Project-original resources do not require an upstream record | T002 |

## Import policy

1. Verify the exact source path and revision before copying a file.
2. Verify whether the file is covered by the upstream default asset license
   or by a path/file-specific exception.
3. Record the destination, origin, revision, license and modifications in the
   table above in the same change that adds the asset.
4. Preserve attribution and license notices required by the source license.
5. Do not infer an asset's license from the code license.
6. Treat any GregTech logo or derivative as CC BY-NC 4.0 and do not import it
   without an explicit project-owner decision.
7. Prefer project-original placeholder assets until provenance is reviewed.

The pinned GT6 license files are available under `legacy-reference/`:

- `LICENSE.assets` and `COPYING.assets`: CC0 1.0 default asset terms.
- `LICENSE.logos` and `COPYING.logos`: CC BY-NC 4.0 logo terms.
