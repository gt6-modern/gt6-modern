// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for the {@link OreVeinCatalog} guards the existing selection test does not
 * exercise: null rejection, result immutability, the biome-agnostic predicate and the
 * zero-default-weight path. */
class OreVeinCatalogGuardsTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse("minecraft:overworld");
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");

    private static OreVeinDefinition definition(String path, boolean enabled, int weight,
            WorldgenPlacementScope scope) {
        return new OreVeinDefinition(OreVeinId.gt6Modern(path), enabled,
                new OreVeinHeightRange(-64, 64), weight, 4, 24, 0, true,
                OreVeinMaterials.of(StarterMaterials.COPPER_ID, StarterMaterials.IRON_ID,
                        StarterMaterials.IRON_ID, StarterMaterials.COPPER_ID),
                scope);
    }

    private static WorldgenPlacementScope dimensionScope() {
        return WorldgenPlacementScope.dimensions(Set.of(OVERWORLD));
    }

    @Test
    void constructorRejectsNullCollectionAndNullElement() {
        assertThrows(NullPointerException.class, () -> new OreVeinCatalog(null));
        assertThrows(NullPointerException.class,
                () -> new OreVeinCatalog(java.util.Arrays.asList(
                        definition("copper", true, 80, dimensionScope()), null)));
    }

    @Test
    void definitionsAreUnmodifiable() {
        var catalog = new OreVeinCatalog(List.of(definition("copper", true, 80, dimensionScope())));
        assertThrows(UnsupportedOperationException.class, () -> catalog.definitions().clear());
    }

    @Test
    void isBiomeAgnosticRequiresEveryDefinitionToAvoidBiomes() {
        var agnostic = new OreVeinCatalog(List.of(definition("copper", true, 80, dimensionScope())));
        assertTrue(agnostic.isBiomeAgnostic());
        var biomeScoped = new WorldgenPlacementScope(Set.of(OVERWORLD), Set.of(), Set.of(PLAINS),
                Set.of(), Set.of(), Set.of());
        var mixed = new OreVeinCatalog(List.of(definition("copper", true, 80, dimensionScope()),
                definition("iron", true, 80, biomeScoped)));
        assertFalse(mixed.isBiomeAgnostic());
    }

    @Test
    void locationLookupsRejectNull() {
        var catalog = new OreVeinCatalog(List.of(definition("copper", true, 80, dimensionScope())));
        assertThrows(NullPointerException.class, () -> catalog.matching(null));
        assertThrows(NullPointerException.class, () -> catalog.defaultEnabled(null));
        assertThrows(NullPointerException.class, () -> catalog.defaultSelectionWeight(null));
    }

    @Test
    void catalogWithNoDefaultEnabledVeinHasZeroWeightAndNoSelection() {
        var catalog = new OreVeinCatalog(List.of(definition("copper", false, 80, dimensionScope())));
        var location = new WorldgenLocation(OVERWORLD, Set.of(), PLAINS, Set.of());
        assertEquals(0L, catalog.defaultSelectionWeight(location));
        assertThrows(NoSuchElementException.class, () -> catalog.selectDefault(location, 0));
    }
}
