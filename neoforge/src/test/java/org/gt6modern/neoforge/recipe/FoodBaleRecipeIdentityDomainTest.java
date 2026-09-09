// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.junit.jupiter.api.Test;

class FoodBaleRecipeIdentityDomainTest {
    @Test
    void actualBaleVariantGetsOnlyItsOwnSourceRegistrationAndFermentationSpeed() {
        // Crops88 and122 are different tags for the SAME block item; tagging the whole item
        // with every variety wrongly lets fresh grass use the rotten bale's faster recipe.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var registrations = FoodProcessingDomain.sourceRegistrations(registries);
        var index = new UniversalRecipeIndex(FoodProcessingDomain.prepareFromRegistry(registries));
        var adapter = new ItemStackRecipeAdapter();
        for (int variant : new int[] {0, 3}) {
            var bale = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:bale_grass")));
            bale.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("variant", Integer.toString(variant))));
            var input = adapter.toRecipeInput(bale, registries).orElseThrow();
            String expectedName = variant == 0 ? "baleGrass" : variant == 3 ? "baleGrassRotten" : null;
            assertTrue(expectedName != null && registrations.stream().anyMatch(candidate ->
                candidate.itemId().equals(input.itemId()) && candidate.components().equals(input.components())
                    && candidate.tags().equals(java.util.Set.of(
                        org.gt6modern.core.recipe.rule.FoodCropRuleCatalog.tag(expectedName)))));
            var recipe = index.find(StarterRecipeMaps.FERMENTER, List.of(input),
                List.of(new FluidVolume(FluidId.parse("minecraft:water"), 1080)), StarterEnergyTypes.HEAT, 16)
                .orElseThrow().recipe();
            assertEquals(variant == 0 ? 256 : 64, recipe.durationTicks());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("ic2biomass"), 1080)), recipe.fluidOutputs());
            assertEquals("{\"variant\":\"" + variant + "\"}",
                ((org.gt6modern.core.recipe.RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector())
                    .components().get(org.gt6modern.core.registry.NamespacedId.parse("minecraft:block_state")));
        }
    }
}
