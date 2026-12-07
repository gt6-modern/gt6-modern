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

/** Direct coverage for the parts of {@link BedrockOreCatalog} that the existing
 * {@code OverworldBedrockOresTest} does not reach: defensive immutability, null rejection, the
 * biome-agnostic flag, and exactly which definitions draw during a roll. */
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

    private static WorldgenLocation overworld() {
        return new WorldgenLocation(OVERWORLD, Set.of(), PLAINS, Set.of());
    }

    @Test
    void definitionsAreDefensivelyCopiedNotJustWrapped() {
        var mutable = new ArrayList<BedrockOreDefinition>();
        var first = definition("gt6modern:first", true, 5, overworldOnly());
        var second = definition("gt6modern:second", true, 7, overworldOnly());
        mutable.add(first);
        mutable.add(second);
        BedrockOreCatalog catalog = new BedrockOreCatalog(mutable);
        mutable.clear();
        mutable.add(definition("gt6modern:late", true, 9, overworldOnly()));
        assertEquals(List.of(first, second), catalog.definitions(),
            "the catalog must copy the caller list, not retain a view of it");
        assertThrows(UnsupportedOperationException.class, () -> catalog.definitions().clear());
    }

    @Test
    void rejectsNullElements() {
        var withNull = new ArrayList<BedrockOreDefinition>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> new BedrockOreCatalog(withNull));
    }

    @Test
    void biomeAgnosticOnlyWhenEveryDefinitionIsAgnostic() {
        var agnostic = definition("gt6modern:agnostic", true, 5, overworldOnly());
        var withBiome = new WorldgenPlacementScope(Set.of(OVERWORLD), Set.of(), Set.of(PLAINS),
                Set.of(), Set.of(), Set.of());
        var biomeSpecific = definition("gt6modern:biome", true, 7, withBiome);

        assertTrue(new BedrockOreCatalog(List.of(agnostic)).isBiomeAgnostic());
        assertFalse(new BedrockOreCatalog(List.of(biomeSpecific)).isBiomeAgnostic());
        assertFalse(new BedrockOreCatalog(List.of(agnostic, biomeSpecific)).isBiomeAgnostic(),
            "one biome selector anywhere makes the catalog not agnostic");
        assertFalse(new BedrockOreCatalog(List.of(biomeSpecific, agnostic)).isBiomeAgnostic(),
            "the predicate must be all-match, not first-element or any-match");
        assertTrue(new BedrockOreCatalog(List.of(agnostic,
                definition("gt6modern:agnostic2", true, 9, overworldOnly()))).isBiomeAgnostic());
    }

    @Test
    void rollDrawsOnlyForEnabledMatchingDefinitions() {
        var enabled = definition("gt6modern:enabled", true, 5, overworldOnly());
        var disabled = definition("gt6modern:disabled", false, 5, overworldOnly());
        var otherDimension = definition("gt6modern:nether", true, 7,
                WorldgenPlacementScope.dimensions(Set.of(NETHER)));
        BedrockOreCatalog catalog = new BedrockOreCatalog(List.of(enabled, disabled, otherDimension));

        List<Integer> bounds = new ArrayList<>();
        var winners = catalog.roll(overworld(), bound -> {
            bounds.add(bound);
            return 0;
        });
        assertEquals(List.of(enabled), winners);
        assertEquals(List.of(5), bounds, "only the enabled, matching definition draws");

        assertTrue(catalog.roll(overworld(), bound -> 1).isEmpty(), "a non-zero draw loses");
    }
}
