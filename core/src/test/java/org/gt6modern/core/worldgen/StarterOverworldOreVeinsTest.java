// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class StarterOverworldOreVeinsTest {
    @Test
    void starterCatalogKeepsReviewedLegacyStructureAndModernHeightCharacters() {
        List<OreVeinDefinition> definitions = StarterOverworldOreVeins.catalog()
            .definitions();

        assertEquals(
            List.of(
                OreVeinId.gt6Modern("starter/copper"),
                OreVeinId.gt6Modern("starter/gold"),
                OreVeinId.gt6Modern("starter/iron"),
                OreVeinId.gt6Modern("starter/tin")
            ),
            definitions.stream().map(OreVeinDefinition::id).toList()
        );
        assertDefinition(definitions.get(0), -48, -16, 80, 4, 24, StarterMaterials.COPPER_ID);
        assertDefinition(definitions.get(1), -40, -8, 5, 3, 16, StarterMaterials.GOLD_ID);
        assertDefinition(definitions.get(2), -32, 16, 120, 4, 24, StarterMaterials.IRON_ID);
        assertDefinition(definitions.get(3), -8, 64, 170, 5, 24, StarterMaterials.TIN_ID);
        assertEquals(3, StarterOverworldOreVeins.GRID_SPACING_CHUNKS);
        assertTrue(StarterOverworldOreVeins.catalog().isBiomeAgnostic());
    }

    @Test
    void starterCatalogMatchesOnlyTheOverworld() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        WorldgenLocation nether = location("minecraft:the_nether");

        assertEquals(4, catalog.defaultEnabled(overworld).size());
        assertTrue(catalog.defaultEnabled(nether).isEmpty());
    }

    @Test
    void fixedAuditSeedSelectsEveryStarterResourceAcrossTheDeterministicMap() {
        OreVeinCatalog catalog = StarterOverworldOreVeins.catalog();
        WorldgenLocation overworld = location("minecraft:overworld");
        Set<OreVeinId> selected = new HashSet<>();
        for (int regionX = -16; regionX < 16; regionX++) {
            for (int regionZ = -16; regionZ < 16; regionZ++) {
                OreVeinPlacementPlanner.plan(
                    602_214_076_000L,
                    NamespacedId.parse("minecraft:overworld"),
                    StarterOverworldOreVeins.CATALOG_ID,
                    new OreVeinRegion(regionX, regionZ),
                    catalog,
                    overworld,
                    StarterOverworldOreVeins.GRID_SPACING_CHUNKS,
                    0,
                    0
                ).ifPresent(placement -> selected.add(placement.definition().id()));
            }
        }

        assertEquals(
            Set.of(
                OreVeinId.gt6Modern("starter/copper"),
                OreVeinId.gt6Modern("starter/gold"),
                OreVeinId.gt6Modern("starter/iron"),
                OreVeinId.gt6Modern("starter/tin")
            ),
            selected
        );
    }

    private static void assertDefinition(
        OreVeinDefinition definition,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        org.gt6modern.core.material.MaterialId material
    ) {
        assertEquals(
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            definition.heightRange()
        );
        assertEquals(weight, definition.selectionWeight());
        assertEquals(density, definition.density());
        assertEquals(size, definition.horizontalSizeBlocks());
        assertEquals(16, definition.minimumDistanceFromSpawnBlocks());
        assertFalse(definition.indicatorRocks());
        assertEquals(Set.of(material), definition.materials().distinctMaterials());
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            Set.of(),
            NamespacedId.parse("minecraft:plains"),
            Set.of()
        );
    }
}
