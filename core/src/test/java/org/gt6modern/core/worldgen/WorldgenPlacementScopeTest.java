// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class WorldgenPlacementScopeTest {
    private static final NamespacedId OVERWORLD = id("minecraft:overworld");
    private static final NamespacedId NETHER = id("minecraft:the_nether");
    private static final NamespacedId IS_OVERWORLD = id("minecraft:is_overworld");
    private static final NamespacedId PLAINS = id("minecraft:plains");
    private static final NamespacedId DESERT = id("minecraft:desert");
    private static final NamespacedId IS_VOID = id("gt6modern:is_void");

    @Test
    void directDimensionAndBiomeSelectorsMatchWithoutNumericIds() {
        WorldgenPlacementScope scope = new WorldgenPlacementScope(
            Set.of(OVERWORLD),
            Set.of(),
            Set.of(PLAINS),
            Set.of(),
            Set.of(),
            Set.of()
        );

        assertTrue(scope.matches(location(OVERWORLD, Set.of(), PLAINS, Set.of())));
        assertFalse(scope.matches(location(OVERWORLD, Set.of(), DESERT, Set.of())));
        assertFalse(scope.matches(location(NETHER, Set.of(), PLAINS, Set.of())));
        assertFalse(scope.isBiomeAgnostic());
    }

    @Test
    void tagsSupportModernDimensionFamiliesAndVoidBiomeExclusion() {
        WorldgenPlacementScope scope = new WorldgenPlacementScope(
            Set.of(),
            Set.of(IS_OVERWORLD),
            Set.of(),
            Set.of(),
            Set.of(),
            Set.of(IS_VOID)
        );

        assertTrue(scope.matches(location(
            OVERWORLD,
            Set.of(IS_OVERWORLD),
            PLAINS,
            Set.of()
        )));
        assertFalse(scope.matches(location(
            OVERWORLD,
            Set.of(IS_OVERWORLD),
            PLAINS,
            Set.of(IS_VOID)
        )));
        assertFalse(scope.isBiomeAgnostic());
    }

    @Test
    void selectorsAreDefensivelyCopiedAndRejectContradictions() {
        HashSet<NamespacedId> dimensions = new HashSet<>(Set.of(OVERWORLD));
        WorldgenPlacementScope scope = WorldgenPlacementScope.dimensions(dimensions);
        dimensions.clear();

        assertTrue(scope.matches(location(OVERWORLD, Set.of(), PLAINS, Set.of())));
        assertTrue(scope.isBiomeAgnostic());
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenPlacementScope.dimensions(Set.of())
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new WorldgenPlacementScope(
                Set.of(OVERWORLD),
                Set.of(),
                Set.of(PLAINS),
                Set.of(),
                Set.of(PLAINS),
                Set.of()
            )
        );
    }

    private static WorldgenLocation location(
        NamespacedId dimension,
        Set<NamespacedId> dimensionTags,
        NamespacedId biome,
        Set<NamespacedId> biomeTags
    ) {
        return new WorldgenLocation(dimension, dimensionTags, biome, biomeTags);
    }

    private static NamespacedId id(String value) {
        return NamespacedId.parse(value);
    }
}
