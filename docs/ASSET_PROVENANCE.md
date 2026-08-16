# Asset provenance

Every non-code file derived from an external project must be recorded here
before it enters a GT6 Modern resource directory. A directory-level entry is
allowed only when every file in that directory shares the same source,
revision and license.

## Current inventory

No legacy or third-party assets are included. T024 generates project-original
model, blockstate, loot, tag and language JSON. T041 adds the same generated
resource types for the kinetic Crusher. Starter models temporarily
reference Minecraft's built-in textures; no texture or logo files are copied
into the project. T044's Crusher screen likewise references Minecraft's built-in
furnace container texture at runtime and adds no copied image asset.
T051's Bronze Steam Engine model references Minecraft's built-in copper-block
texture. T053's generated Steam Bucket model references Minecraft's built-in
bucket texture. Neither task copies a texture file or imports a legacy asset.
T060's four additional generated bucket models also reference Minecraft's
built-in bucket texture and import no legacy art.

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

## Reviewed external localization input (not bundled)

| Intended output | Source project and path | Source revision / verification | License | Decision |
|---|---|---|---|---|
| User-generated external resource pack `assets/gt6modern/lang/zh_cn.json` | TeamNED `gregtech6-chinese-translation`, `lang/oredict/zh_cn.lang` | tag `v6.14.21`, commit `f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`, SHA-256 `5c95621d5358fa8e0876ed3ef5138aea3676705da78ab1879fcba47e7833eee8` | CC BY-NC-SA 4.0; TeamNED credits Team Amamiya for the original file | T025/D011: source is accepted only as user-supplied migration input; neither it nor migrated values are bundled in the base mod |

The pinned GT6 license files are available under `legacy-reference/`:

- `LICENSE.assets` and `COPYING.assets`: CC0 1.0 default asset terms.
- `LICENSE.logos` and `COPYING.logos`: CC BY-NC 4.0 logo terms.
