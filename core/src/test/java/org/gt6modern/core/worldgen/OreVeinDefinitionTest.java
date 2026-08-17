// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreVeinDefinitionTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse("minecraft:overworld");

    @Test
    void signedHeightRangeSupportsModernNegativeDepth() {
        OreVeinHeightRange range = new OreVeinHeightRange(-64, 32);

        assertEquals(-64, range.minimumBaseYInclusive());
        assertEquals(-65, range.minimumGeneratedYInclusive());
        assertEquals(32, range.maximumLayerYExclusive());
        assertEquals(27, range.baseYUpperBoundExclusive());
        assertTrue(range.containsGeneratedLayerY(-65));
        assertTrue(range.containsGeneratedLayerY(31));
        assertFalse(range.containsGeneratedLayerY(-66));
        assertFalse(range.containsGeneratedLayerY(32));
    }

    @Test
    void heightRangeRejectsAWindowTooShortForAllLegacyLayers() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new OreVeinHeightRange(-64, -59)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new OreVeinHeightRange(Integer.MIN_VALUE, 0)
        );
    }

    @Test
    void materialRolesRetainAssociatedMineralsAndAllowAnAbsentPass() {
        OreVeinMaterials materials = new OreVeinMaterials(
            Optional.of(StarterMaterials.COPPER_ID),
            Optional.of(StarterMaterials.IRON_ID),
            Optional.empty(),
            Optional.of(StarterMaterials.TIN_ID)
        );

        assertEquals(
            Set.of(
                StarterMaterials.COPPER_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.TIN_ID
            ),
            materials.distinctMaterials()
        );
        assertTrue(materials.between().isEmpty());
        assertThrows(
            IllegalArgumentException.class,
            () -> new OreVeinMaterials(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty()
            )
        );
    }

    @Test
    void definitionPreservesLargeVeinParameters() {
        OreVeinDefinition definition = validDefinition();

        assertEquals("gt6modern:copper", definition.id().toString());
        assertEquals(80, definition.selectionWeight());
        assertEquals(4, definition.density());
        assertEquals(24, definition.horizontalSizeBlocks());
        assertEquals(0, definition.minimumDistanceFromSpawnBlocks());
        assertTrue(definition.indicatorRocks());
        assertEquals(
            Set.of(StarterMaterials.COPPER_ID, StarterMaterials.IRON_ID),
            definition.materials().distinctMaterials()
        );
    }

    @Test
    void definitionRejectsInvalidNumericSemantics() {
        OreVeinDefinition valid = validDefinition();

        assertThrows(IllegalArgumentException.class, () -> copy(valid, 0, 4, 24, 0));
        assertThrows(IllegalArgumentException.class, () -> copy(valid, 80, 0, 24, 0));
        assertThrows(IllegalArgumentException.class, () -> copy(valid, 80, 4, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> copy(valid, 80, 4, 24, -1));
    }

    private static OreVeinDefinition validDefinition() {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("copper"),
            true,
            new OreVeinHeightRange(-48, 32),
            80,
            4,
            24,
            0,
            true,
            OreVeinMaterials.of(
                StarterMaterials.COPPER_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.COPPER_ID
            ),
            WorldgenPlacementScope.dimensions(Set.of(OVERWORLD))
        );
    }

    private static OreVeinDefinition copy(
        OreVeinDefinition source,
        int weight,
        int density,
        int size,
        int distance
    ) {
        return new OreVeinDefinition(
            source.id(),
            source.enabledByDefault(),
            source.heightRange(),
            weight,
            density,
            size,
            distance,
            source.indicatorRocks(),
            source.materials(),
            source.placementScope()
        );
    }
}
