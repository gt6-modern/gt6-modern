// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.junit.jupiter.api.Test;

class UniversalNativeWaterTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void decoderDefaultFluidCatalogAccessorReturnsTheSameImmutableCatalog() {
        assertSame(UniversalProcessingRecipeJson.defaultFluidCatalog(),
            UniversalProcessingRecipeJson.defaultFluidCatalog());
    }

    @Test void existingNativeWaterIdentitySurvivesJsonPublicationAndActualFluidStack() {
        // RM691 water is already represented by StarterFluids.WATER and the actual vanilla adapter.
        var recipe=recipe(StarterFluids.WATER);
        var decoded=UniversalProcessingRecipeJson.decode(ResourceLocation.parse(recipe.id().toString()),
            UniversalProcessingRecipeJson.encode(recipe,REGISTRIES),REGISTRIES);
        assertEquals(List.of(new FluidVolume(StarterFluids.WATER,250)),decoded.fluidInputs());
        var adapter=new FluidStackAdapter();
        assertEquals(decoded.fluidInputs().getFirst(),adapter.toCore(adapter.toPlatform(decoded.fluidInputs().getFirst())).orElseThrow());
        var normalized=UniversalProcessingRecipeManager.validateDomain(List.of(recipe),REGISTRIES);
        assertEquals(StarterFluids.WATER,normalized.getFirst().fluidInputs().getFirst().fluidId());
    }

    @Test void nativeWaterExceptionDoesNotAcceptArbitraryOrFlowingFluidIds() {
        for(String id:List.of("missingmod:unknown_fluid","minecraft:flowing_water","gt6modern:unknown_fluid")) {
            var recipe=recipe(FluidId.parse(id));
            assertThrows(IllegalArgumentException.class,()->UniversalProcessingRecipeJson.decode(
                ResourceLocation.parse(recipe.id().toString()),UniversalProcessingRecipeJson.encode(recipe,REGISTRIES),REGISTRIES));
        }
        var gt=recipe(StarterFluids.DISTILLED_WATER);
        assertEquals(gt.fluidInputs(),UniversalProcessingRecipeJson.decode(ResourceLocation.parse(gt.id().toString()),
            UniversalProcessingRecipeJson.encode(gt,REGISTRIES),REGISTRIES).fluidInputs());
    }
    private static UniversalProcessingRecipe recipe(FluidId input) {
        var paper=new RecipeItemStack(NamespacedId.parse("minecraft:paper"),1,Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty());
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("native_water_fixture"),RecipeMapId.gt6Modern("mixer"),
            List.of(),List.of(paper),List.of(10000),List.of(new FluidVolume(input,250)),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY,16),0,RecipeFlags.LEGACY_DEFAULTS);
    }
}
