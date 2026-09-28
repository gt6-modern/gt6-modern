// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class UniversalRecipeManagerTest {
    private static final org.gt6modern.core.registry.NamespacedId CUSTOM_DATA =
        org.gt6modern.core.registry.NamespacedId.parse("minecraft:custom_data");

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

    @Test
    void fluidRecipesKeepTheirItemOutputsInTheUniversalProjection() {
        // Codex review on PR #258 (2026-09-27, #1): BasicProcessingMachineRuntime consults the
        // universal index BEFORE the fluid index, so the projection of a FluidProcessingRecipe
        // must not drop its item byproducts (batch-009 drying/sluice_juice carries exactly one).
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var reviewed = org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes.all()
            .stream()
            .filter(recipe -> recipe.id().toString().equals("gt6modern:drying/sluice_juice"))
            .findFirst().orElseThrow();
        assertEquals(1, reviewed.itemOutputs().size(), "reviewed fluid row must carry its byproduct");
        var fluidManager = new FluidProcessingRecipeManager();
        fluidManager.replace(List.of(reviewed));
        var manager = new UniversalProcessingRecipeManager(new ProcessingRecipeManager(), fluidManager);
        var match = manager.index(registries).find(
            reviewed.recipeMapId(), reviewed.selector(), List.of(), reviewed.fluidInputs(),
            reviewed.requiredEnergy().energyType(), reviewed.requiredEnergy().unitsPerTick()
        ).orElseThrow();
        assertEquals(reviewed.id(), match.recipe().id());
        assertEquals(1, match.recipe().itemOutputs().size(),
            "universal projection must keep the fluid recipe's item byproduct");
        assertEquals(reviewed.fluidInputs(), match.recipe().fluidInputs());
    }

    @Test
    void publicationRetainsCanonicalSelectorsAndActualDefaultOutputComponents() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("b", 2);
        tag.putInt("a", 1);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.of(tag));
        var actual = new ItemStackRecipeAdapter().toRecipeInput(stack, registries).orElseThrow();
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/canonical_publication"),
            StarterRecipeMaps.MORTAR,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(
                actual.itemId(), Map.of(CUSTOM_DATA, "{\"b\":2,\"a\":1}")), 1)),
            List.of(new RecipeItemStack(
                org.gt6modern.core.registry.NamespacedId.parse("minecraft:apple"), 1,
                java.util.Set.of(), Map.of(), RecipeComponentPatch.EMPTY, java.util.Optional.empty())),
            List.of(10000), List.of(), List.of(), 1,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1), 0,
            RecipeFlags.LEGACY_DEFAULTS);
        var manager = new UniversalProcessingRecipeManager(
            new ProcessingRecipeManager(), new FluidProcessingRecipeManager());
        manager.replace(List.of(recipe));

        var published = manager.index(registries).find(StarterRecipeMaps.MORTAR,
            List.of(actual), List.of(), StarterEnergyTypes.KINETIC_PUSH, 1)
            .orElseThrow().recipe();
        assertEquals("{\"a\":1,\"b\":2}", ((RecipeItemSelector.Item)
            published.itemInputs().getFirst().selector()).components().get(CUSTOM_DATA));
        assertTrue(published.itemOutputs().getFirst().components().containsKey(
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:food")));
    }
}
