// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class BasicProcessingConfigTest {
    @Test
    void crusherCatalogRowNormalizesMapEnergyWindowAndParallelDuration() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals(StarterRecipeMaps.CRUSHER, config.recipeMapId());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, config.acceptedEnergyType());
        assertEquals(16, config.minimumInputUnits());
        assertEquals(32, config.recommendedInputUnits());
        assertEquals(64, config.maximumInputUnits());
        assertEquals(10_000, config.efficiencyBasisPoints());
        assertEquals(4, config.parallelLimit());
        assertTrue(config.parallelDuration());
        assertFalse(config.timeUnit());
    }

    @Test
    void zeroCatalogParallelUsesOneAndTimeUnitNeedsNoExternalPacket() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(22004).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals("gt6modern:autoclave", config.recipeMapId().toString());
        assertEquals("gt6modern:tu", config.acceptedEnergyType().toString());
        assertEquals(1, config.parallelLimit());
        assertFalse(config.parallelDuration());
        assertTrue(config.timeUnit());
    }

    @Test
    void steamCrackingCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20491).getFirst();

        assertEquals("gt6modern:steam_cracking",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }
}
