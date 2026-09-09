# Material surface asset provenance

This inventory covers the shared smooth/molten material surfaces consumed by
machine-content models. It does not claim completion of the full H02 gallery.

All bundled assets below are unchanged, non-logo CC0 images from
`GregTech6/gregtech6` revision
`3703e40308c8c030763fd6297dea8b210d2a77b1`.
The source `LICENSE.assets` and `COPYING.assets` govern these images; no assets
covered by the separate logo license are included.

## Family surfaces

Source `TextureSet.java` block icon registrations resolve the family
`blocksolid`, `molten`, and their overlay images. Destination paths are
`assets/gt6modern/textures/block/material_family/<lowercase-family>/`.
Matching animation metadata is retained unchanged. The shared closure contains
only resources referenced by `CompleteMaterialAppearance.smooth` or `molten`.

## Copied block surfaces

Ten images under legacy `textures/blocks/iconsets/` map to lowercase images in
`assets/gt6modern/textures/block/legacy/standalone/iconsets/`: asphalt,
cfoam_hardened, concrete, mud, turf, and clay_blue/brown/red/white/yellow.
Bindings are specified by `BlockDiggable.java:59–65`, `BlockConcrete.java:52`,
`BlockCFoam.java:40`, and `BlockAsphalt.java:47`.

Seventeen source `textures/blocks/stones/gt.stone.<name>/SMOOTH.png` images map
to `assets/gt6modern/textures/block/legacy/stone_hosts/gt.stone.<name>/smooth.png`.
The names are granite.black, granite.red, basalt, marble, limestone, granite,
diorite, andesite, komatiite, greenschist, blueschist, kimberlite, quartzite,
prismarine.light, prismarine.dark, slate, and shale. Bindings are specified by
`BlockStones.java:199` and `Loader_Rocks.java:56–136`.

Minecraft surfaces are atlas references, not copied Minecraft images.
Face-specific quartz textures and copied-block tint/emission retain their
source-specific treatment. The technical ANY quartz and tungsten appearances
use the explicit source `stealLooks` targets from `ANY.java:131,133`; this
copies texture families and phase colors, not cached copied-block surfaces.

`MaterialSurfaceResourcesTest` enumerates the actual shared consumer closure:
185 PNG files and their 39 animation companions. The resulting path inventory
is validated against the resource classpath rather than inferred from family
counts.
