// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreVeinCatalogTest {
    private static final NamespacedId OVERWORLD = id("minecraft:overworld");
    private static final NamespacedId NETHER = id("minecraft:the_nether");
    private static final NamespacedId PLAINS = id("minecraft:plains");

    @Test
    void catalogRejectsDuplicatesAndUsesStableIdOrder() {
        OreVeinDefinition copper = definition("copper", true, 80, OVERWORLD);
        OreVeinDefinition iron = definition("iron", true, 120, OVERWORLD);

        OreVeinCatalog catalog = new OreVeinCatalog(List.of(iron, copper));

        assertEquals(List.of(copper, iron), catalog.definitions());
        assertThrows(
            IllegalArgumentException.class,
            () -> new OreVeinCatalog(List.of(copper, copper))
        );
    }

    @Test
    void standardHalfOpenWeightIntervalsHaveExactBoundaries() {
        OreVeinDefinition copper = definition("copper", true, 80, OVERWORLD);
        OreVeinDefinition iron = definition("iron", true, 120, OVERWORLD);
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(iron, copper));
        WorldgenLocation location = location(OVERWORLD);

        assertEquals(200, catalog.defaultSelectionWeight(location));
        assertEquals(copper, catalog.selectDefault(location, 0));
        assertEquals(copper, catalog.selectDefault(location, 79));
        assertEquals(iron, catalog.selectDefault(location, 80));
        assertEquals(iron, catalog.selectDefault(location, 199));
        assertThrows(IllegalArgumentException.class, () -> catalog.selectDefault(location, -1));
        assertThrows(IllegalArgumentException.class, () -> catalog.selectDefault(location, 200));
    }

    @Test
    void scopeAndDefaultEnabledStateFilterSelectionCandidates() {
        OreVeinDefinition copper = definition("copper", true, 80, OVERWORLD);
        OreVeinDefinition disabled = definition("custom", false, 500, OVERWORLD);
        OreVeinDefinition nether = definition("nether", true, 40, NETHER);
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(disabled, nether, copper));

        assertEquals(List.of(copper, disabled), catalog.matching(location(OVERWORLD)));
        assertEquals(List.of(copper), catalog.defaultEnabled(location(OVERWORLD)));
        assertEquals(List.of(nether), catalog.defaultEnabled(location(NETHER)));
        assertThrows(
            NoSuchElementException.class,
            () -> catalog.selectDefault(
                new WorldgenLocation(
                    id("minecraft:the_end"),
                    Set.of(),
                    PLAINS,
                    Set.of()
                ),
                0
            )
        );
    }

    private static OreVeinDefinition definition(
        String path,
        boolean enabled,
        int weight,
        NamespacedId dimension
    ) {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern(path),
            enabled,
            new OreVeinHeightRange(-64, 64),
            weight,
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
            WorldgenPlacementScope.dimensions(Set.of(dimension))
        );
    }

    private static WorldgenLocation location(NamespacedId dimension) {
        return new WorldgenLocation(dimension, Set.of(), PLAINS, Set.of());
    }

    private static NamespacedId id(String value) {
        return NamespacedId.parse(value);
    }
}
