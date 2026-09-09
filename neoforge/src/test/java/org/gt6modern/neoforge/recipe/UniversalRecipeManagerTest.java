// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class UniversalRecipeManagerTest {
    @Test
    void legacyAndUniversalCandidatesSharePriorityAndFailedReplacementIsAtomic() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var materialManager = new ProcessingRecipeManager();
        var fluidManager = new FluidProcessingRecipeManager();
        var legacy = StarterProcessingRecipes.IRON_ORE;
        materialManager.replace(List.of(legacy));
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(adapter.toMinecraftOutput(legacy.input()), registries).orElseThrow();
        var output = adapter.toRecipeInput(adapter.toMinecraftOutput(legacy.outputs().getFirst()), registries).orElseThrow();
        var universal = new UniversalProcessingRecipe(RecipeId.gt6Modern("zz/universal_iron"),
            StarterRecipeMaps.CRUSHER, List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), Map.of()), 1)),
            List.of(output), List.of(10000), List.of(), List.of(), 384,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0, RecipeFlags.LEGACY_DEFAULTS);
        var manager = new UniversalProcessingRecipeManager(materialManager, fluidManager);
        manager.replace(List.of(universal));
        assertEquals(legacy.id(), manager.index(registries).find(StarterRecipeMaps.CRUSHER,
            List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe().id());
        materialManager.replace(List.of());
        assertEquals(universal.id(), manager.index(registries).find(StarterRecipeMaps.CRUSHER,
            List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe().id());
        assertThrows(IllegalArgumentException.class, () -> manager.replace(List.of(universal, universal)));
        assertEquals(universal.id(), manager.index(registries).find(StarterRecipeMaps.CRUSHER,
            List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe().id());
    }
}
