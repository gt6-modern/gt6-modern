// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalLegacyNbtPublicationTest {
    @Test void actualExplicitEmptyCompoundSurvivesAdapterAndIsNotAbsentAtMatching() {
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var adapter=new ItemStackRecipeAdapter();
        var present=new ItemStack(Items.STONE);
        present.set(DataComponents.CUSTOM_DATA,CustomData.of(new CompoundTag()));
        var withEmpty=adapter.toRecipeInput(present,registries).orElseThrow();
        assertTrue(withEmpty.components().containsKey(NamespacedId.parse("minecraft:custom_data")));
        assertTrue(adapter.toMinecraftOutput(withEmpty,registries).has(DataComponents.CUSTOM_DATA));
        var recipe=recipe("{}",adapter.toRecipeInput(new ItemStack(Items.APPLE),registries).orElseThrow());
        assertTrue(UniversalRecipeMatcher.match(recipe,List.of(withEmpty),List.of()).isPresent());
        var absent=adapter.toRecipeInput(new ItemStack(Items.STONE),registries).orElseThrow();
        assertTrue(UniversalRecipeMatcher.match(recipe,List.of(absent),List.of()).isEmpty());
    }
    @Test void javaDomainPublicationValidatesLegacyCompoundWithTheTypedCodec() {
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var adapter=new ItemStackRecipeAdapter();
        var output=adapter.toRecipeInput(new ItemStack(Items.APPLE),registries).orElseThrow();
        var manager=new UniversalProcessingRecipeManager(new ProcessingRecipeManager(),new FluidProcessingRecipeManager());
        manager.replace(List.of(recipe("{\"x\":1}",output)),registries);
        var previous=manager.index(registries);
        assertThrows(IllegalArgumentException.class,()->manager.replace(List.of(recipe("1",output)),registries));
        assertSame(previous,manager.index(registries));
    }
    private static UniversalProcessingRecipe recipe(String nbt,RecipeItemStack output) {
        var input=new RecipeItemSelector.Item(NamespacedId.parse("minecraft:stone"),Map.of(),Optional.of(nbt));
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/legacy_nbt_actual"),StarterRecipeMaps.MORTAR,
            List.of(new RecipeIngredient(input,1)),List.of(output),null,List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH,16),0,new RecipeFlags(false,false,true));
    }
}
