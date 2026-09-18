// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MachineDrivenRecipeTest {
    private static final RecipeMapId MIXER=RecipeMapId.gt6Modern("mixer");
    private static final RecipeItemStack INPUT=stack("minecraft:stick");

    @Test void actualRuAndEuMixerConfigurationsPlanOneRegistrationWithOwnEfficiency() {
        // Loader_MultiTileEntities1392 RU Mixer20181, 1504 EU Mixer20351 with 5000 efficiency.
        // The stick/paper values isolate the shared machine contract, not a new source-domain recipe.
        var recipe=recipe();
        for(int machineId:List.of(20181,20351)) {
            var config=BasicProcessingConfig.fromCatalog(MachineCatalog.loadDefault().getByLegacyId(machineId).getFirst());
            assertEquals(1,UniversalProcessingPlanner.maximumBatchMachineDriven(config,recipe,List.of(INPUT),List.of()));
            var plan=UniversalProcessingPlanner.planMachineDriven(config,recipe,List.of(INPUT),List.of(),1,bound->0).orElseThrow();
            assertEquals(recipe.id(),plan.work().recipeId());
            assertEquals(16,plan.work().energyUnitsPerTick());
            assertEquals(machineId==20181?16:32,plan.work().durationTicks());
        }
        var eu=BasicProcessingConfig.fromCatalog(MachineCatalog.loadDefault().getByLegacyId(20351).getFirst());
        assertEquals(0,UniversalProcessingPlanner.maximumBatch(eu,recipe,List.of(INPUT),List.of()));
        assertEquals(0,UniversalProcessingPlanner.maximumBatchMachineDriven(eu,recipe,List.of(),List.of()));
    }
    private static UniversalProcessingRecipe recipe() {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/machine_driven_fixture"),MIXER,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(INPUT.itemId(),Map.of()),1)),
            List.of(stack("minecraft:paper")),List.of(10000),List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION,16),0,RecipeFlags.LEGACY_DEFAULTS,2);
    }
    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id),1,Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty());
    }
}
