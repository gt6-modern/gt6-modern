// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;

/** First playable Overworld catalog, constrained to the currently migrated metals. */
public final class StarterOverworldOreVeins {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:starter_overworld"
    );
    public static final int GRID_SPACING_CHUNKS = 3;
    private static final WorldgenPlacementScope OVERWORLD =
        WorldgenPlacementScope.dimensions(Set.of(NamespacedId.parse("minecraft:overworld")));
    private static final OreVeinCatalog CATALOG = new OreVeinCatalog(List.of(
        starterVein("copper", -48, -16, 80, 4, 24, StarterMaterials.COPPER_ID),
        starterVein("gold", -40, -8, 5, 3, 16, StarterMaterials.GOLD_ID),
        starterVein("iron", -32, 16, 120, 4, 24, StarterMaterials.IRON_ID),
        starterVein("tin", -8, 64, 170, 5, 24, StarterMaterials.TIN_ID),
        // T127G W-A1 large-vein slice (D088). Legacy Loader_Worldgen.java:
        // L886 ore.large.lignite  (T, T, 50, 130, 160, 8, 32,
        //     Lignite, Lignite, Lignite, Coal)
        // L887 ore.large.coal     (T, T, 50,  80,  80, 6, 32,
        //     Coal, Coal, Coal, Lignite)
        // L890 ore.large.bauxite  (T, T, 50,  90,  80, 4, 24,
        //     OREMATS.Bauxite x3, OREMATS.Ilmenite)
        // Weight/density/size are the legacy values verbatim; heights are per-vein
        // 1.21.1 signed-Y remaps (all shallow-band, at or above the deepslate
        // boundary) recorded in D088. Roles keep the legacy top/bottom/between/
        // spread assignment; unlike the four metal surrogates above, these carry
        // the real legacy role materials.
        legacyVein(
            "lignite", 0, 96, 160, 8, 32,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.COAL_ID
        ),
        legacyVein(
            "coal", 0, 48, 80, 6, 32,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.LIGNITE_ID
        ),
        legacyVein(
            "bauxite", 0, 64, 80, 4, 24,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.ILMENITE_ID
        )
    ));

    private StarterOverworldOreVeins() {
    }

    public static OreVeinCatalog catalog() {
        return CATALOG;
    }

    private static OreVeinDefinition starterVein(
        String path,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        MaterialId material
    ) {
        return legacyVein(
            path,
            minimumBaseY,
            maximumLayerYExclusive,
            weight,
            density,
            size,
            material,
            material,
            material,
            material
        );
    }

    private static OreVeinDefinition legacyVein(
        String path,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        MaterialId top,
        MaterialId bottom,
        MaterialId between,
        MaterialId spread
    ) {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("starter/" + path),
            true,
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            weight,
            density,
            size,
            16,
            false,
            OreVeinMaterials.of(top, bottom, between, spread),
            OVERWORLD
        );
    }
}
