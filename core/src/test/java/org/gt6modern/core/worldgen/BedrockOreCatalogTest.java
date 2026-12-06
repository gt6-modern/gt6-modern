// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link BedrockOreCatalog}: legacy registration order is observable behaviour,
 * duplicate ids are rejected, and the per-chunk roll draws only for enabled, matching definitions. */
class BedrockOreCatalogTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse("minecraft:overworld");
    private static final NamespacedId NETHER = NamespacedId.parse("minecraft:the_nether");
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");

    private static BedrockOreDefinition definition(String id, boolean enabled, int probability,
            WorldgenPlacementScope scope) {
        return new BedrockOreDefinition(NamespacedId.parse(id), enabled, probability,
                new MaterialId(NamespacedId.parse("gt6modern:iron")), false,
                BedrockOreDefinition.IndicatorFlower.none(), scope);
    }

    private static WorldgenPlacementScope overworldOnly() {
        return WorldgenPlacementScope.dimensions(Set.of(OVERWORLD));
    }

    private static WorldgenLocation location(NamespacedId dimension) {
        return new WorldgenLocation(dimension, Set.of(), PLAINS, Set.of());
    }

    @Test
    void keepsRegistrationOrderAndIsImmutable() {
        var first = definition("gt6modern:first", true, 5, overworldOnly());
        var second = definition("gt6modern:second", true, 7, overworldOnly());
        BedrockOreCatalog catalog = new BedrockOreCatalog(List.of(first, second));
        assertEquals(List.of(first, second), catalog.definitions());
        assertThrows(UnsupportedOperationException.class, () -> catalog.definitions().clear());
    }

    @Test
    void rejectsDuplicateIdsAndNullElements() {
        var duplicate = definition("gt6modern:same", true, 5, overworldOnly());
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new BedrockOreCatalog(List.of(duplicate, duplicate)));
        assertTrue(failure.getMessage().contains("Duplicate bedrock-ore ID"), failure.getMessage());

        var nullElement = new ArrayList<BedrockOreDefinition>();
        nullElement.add(null);
        assertThrows(NullPointerException.class, () -> new BedrockOreCatalog(nullElement));
    }

    @Test
    void biomeAgnosticOnlyWhenNoBiomeSelectorIsDeclared() {
        assertTrue(new BedrockOreCatalog(List.of(
                definition("gt6modern:first", true, 5, overworldOnly()))).isBiomeAgnostic());
        var withBiome = new WorldgenPlacementScope(Set.of(OVERWORLD), Set.of(), Set.of(PLAINS),
                Set.of(), Set.of(), Set.of());
        assertFalse(new BedrockOreCatalog(List.of(
                definition("gt6modern:first", true, 5, withBiome))).isBiomeAgnostic());
    }

    @Test
    void rollDrawsOnlyForEnabledMatchingDefinitions() {
        var enabled = definition("gt6modern:enabled", true, 5, overworldOnly());
        var disabled = definition("gt6modern:disabled", false, 5, overworldOnly());
        var otherDimension = definition("gt6modern:nether", true, 7,
                WorldgenPlacementScope.dimensions(Set.of(NETHER)));
        BedrockOreCatalog catalog = new BedrockOreCatalog(List.of(enabled, disabled, otherDimension));

        List<Integer> bounds = new ArrayList<>();
        var winners = catalog.roll(location(OVERWORLD), bound -> {
            bounds.add(bound);
            return 0;
        });
        assertEquals(List.of(enabled), winners);
        assertEquals(List.of(5), bounds, "only the enabled, matching definition draws");
    }

    @Test
    void rollCanReturnSeveralWinnersInRegistrationOrder() {
        var first = definition("gt6modern:first", true, 3, overworldOnly());
        var second = definition("gt6modern:second", true, 4, overworldOnly());
        BedrockOreCatalog catalog = new BedrockOreCatalog(List.of(first, second));

        List<Integer> bounds = new ArrayList<>();
        var winners = catalog.roll(location(OVERWORLD), bound -> {
            bounds.add(bound);
            return 0;
        });
        assertEquals(List.of(first, second), winners);
        assertEquals(List.of(3, 4), bounds);

        var losers = catalog.roll(location(OVERWORLD), bound -> 1);
        assertTrue(losers.isEmpty(), "a non-zero draw loses");
    }
}
