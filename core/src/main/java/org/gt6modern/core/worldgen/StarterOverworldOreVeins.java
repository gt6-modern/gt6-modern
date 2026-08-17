// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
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
        starterVein("tin", -8, 64, 170, 5, 24, StarterMaterials.TIN_ID)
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
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("starter/" + path),
            true,
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            weight,
            density,
            size,
            16,
            false,
            OreVeinMaterials.of(material, material, material, material),
            OVERWORLD
        );
    }
}
