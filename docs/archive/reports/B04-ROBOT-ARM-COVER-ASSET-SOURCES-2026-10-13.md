# B04 Robot Arm Cover asset sources

Pinned origin: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.

All four files come from
`src/main/resources/assets/gregtech/textures/blocks/machines/covers/robotarm/`.
They are copied byte-for-byte into
`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/`.

The pinned root `LICENSE.assets` dedicates assets to CC0 1.0 unless otherwise
stated; `COPYING.assets` carries that dedication. These are non-logo directional
Robot Arm cover sprites, with no logo or per-file license exception. No GregTech
logo asset is imported. Java implementation is AGPL-3.0-or-later; pinned source
behavioral reference is LGPL-3.0-or-later.

| File | SHA-256 |
| --- | --- |
| `in.png` | `9e41ccc13c149f3f82ca52d3b41bcfcfcb831fdbb5665601ccab837e4b61566e` |
| `out.png` | `b4f0125e39d28a71e5f9d2b16c2abf9fe257c9a4cbf91b5737c0a91ddf91a648` |
| `in.png.mcmeta` | `920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891` |
| `out.png.mcmeta` | `920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891` |

Both PNGs are16×64 RGBA: four vertically stacked16×16 animation frames.
Both metadata files specify `animation.frametime: 2`, preserving the pinned
implicit sequential frame list. The two logical textures are
`gt6modern:block/legacy/cover/robotarm/in` and
`gt6modern:block/legacy/cover/robotarm/out`, with opposite front/back selection.
The resolver is not connected to the renderer in this preparation stage.

Byte comparison, SHA-256, image dimensions/mode and metadata were inspected with
Python; the prepared Java resource contract is **NOT_RUN**. No client visual,
atlas loading or runtime animation observation is claimed. Existing shared
asset-provenance documentation is deliberately untouched pending integration.
