// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipePublicationTest {
    @Test
    void javaPublicationUsesTheSameTypedComponentsAndActualOutputStateAsResourceDecode() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var manager = new UniversalProcessingRecipeManager(new ProcessingRecipeManager(), new FluidProcessingRecipeManager());
        manager.replace(List.of(recipe("1.0")), registries);
        var liveSword = new ItemStack(Items.DIAMOND_SWORD);
        liveSword.set(DataComponents.DAMAGE, 1);
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(liveSword, registries).orElseThrow();
        var index = manager.index(registries);
        var match = index.find(StarterRecipeMaps.MORTAR, List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(match.isPresent(), "Typed INT canonicalization must turn valid 1.0 into live component 1");
        assertEquals(adapter.toRecipeInput(new ItemStack(Items.APPLE), registries).orElseThrow(),
            match.orElseThrow().recipe().itemOutputs().getFirst(), "Outputs derive effective defaults from the real item");
        assertThrows(IllegalArgumentException.class,
            () -> manager.replace(List.of(recipe("\"not a number\"")), registries));
        assertSame(index, manager.index(registries), "Invalid Java/domain components must not replace a good index");
    }
    private static UniversalProcessingRecipe recipe(String damage) {
        var output = new RecipeItemStack(NamespacedId.parse("minecraft:apple"), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/publication"), StarterRecipeMaps.MORTAR,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:diamond_sword"),
                Map.of(NamespacedId.parse("minecraft:damage"), damage)), 0)), List.of(output), null,
            List.of(), List.of(), 16, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
    }
}
