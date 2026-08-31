// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.TreeSet;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

/** Proves which utility-map identities actually join the packaged D075 machine catalog. */
class RecipeMapUtilityIdentityBridgeTest {
    @Test
    void onlyFurnaceJoinsWhileUnderscoreVariantsDrift() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        assertEquals(
            new TreeSet<>(List.of("EU", "HU")),
            RecipeEnergyBinding.acceptedLegacyUnitCodes(catalog, StarterRecipeMaps.FURNACE)
        );
        assertTrue(RecipeEnergyBinding.acceptedLegacyUnitCodes(
            catalog, StarterRecipeMaps.PRESSURE_WASHER
        ).isEmpty());

        List<String> catalogIds = catalog.entries().stream()
            .map(entry -> entry.recipeMapId())
            .filter(id -> !id.isBlank())
            .distinct()
            .sorted()
            .toList();
        assertTrue(catalogIds.contains("gt6modern:recipe_map/pressurewasher"));
        assertTrue(catalogIds.contains("gt6modern:recipe_map/bumblequeens"));
        assertTrue(catalogIds.contains("gt6modern:recipe_map/furnace"));
        assertFalse(catalogIds.contains("gt6modern:recipe_map/pressure_washer"));
        assertFalse(catalogIds.contains("gt6modern:recipe_map/bumble_queens"));
    }
}
