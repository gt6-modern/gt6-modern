// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryProcessingDomainTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void sourceNetherBrickRegistrationReachesThePublishedCrusherIndex() {
        // LoaderItemData1305 -> stoneNetherBrick -> Loader_Recipes_OreDict88.
        // Missing the production domain registration must leave this actual lookup empty.
        OreDictionaryProcessingDomain.register();
        var manager = new UniversalProcessingRecipeManager(new ProcessingRecipeManager(), new FluidProcessingRecipeManager());
        manager.refreshTagDomains(REGISTRIES);
        var input = new ItemStackRecipeAdapter().toRecipeInput(new ItemStack(Items.NETHER_BRICKS), REGISTRIES).orElseThrow();
        var recipe = manager.index(REGISTRIES).findManual(RecipeMapId.gt6Modern("crusher"),
            List.of(input), List.of(), 16).orElseThrow().recipe();
        assertEquals(List.of(10000, 9000, 8000, 7000), recipe.outputChances());
        assertEquals(List.of(1L, 1L, 1L, 1L), recipe.itemOutputs().stream().map(stack -> stack.itemCount()).toList());
        assertTrue(recipe.itemOutputs().stream().allMatch(stack -> stack.itemId().equals(NamespacedId.parse("minecraft:nether_brick"))));
        assertTrue(recipe.flags().noNBTChecks());
    }

    @Test void bothSourceRockRegistrationsKeepTheirOwnMaterialOutputs() {
        // LoaderItemData1304/1306 are distinct actual block registrations, not one generic stone tag.
        var index = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(REGISTRIES));
        var adapter = new ItemStackRecipeAdapter();
        var netherrack = adapter.toRecipeInput(new ItemStack(Items.NETHERRACK), REGISTRIES).orElseThrow();
        var endstone = adapter.toRecipeInput(new ItemStack(Items.END_STONE), REGISTRIES).orElseThrow();
        var nether = index.findManual(RecipeMapId.gt6Modern("hammer"), List.of(netherrack), List.of(), 16).orElseThrow().recipe();
        var end = index.findManual(RecipeMapId.gt6Modern("hammer"), List.of(endstone), List.of(), 16).orElseThrow().recipe();
        assertEquals(4L, nether.itemOutputs().getFirst().itemCount());
        assertEquals(4L, end.itemOutputs().getFirst().itemCount());
        assertNotEquals(nether.itemOutputs().getFirst(), end.itemOutputs().getFirst());
        assertEquals(16, nether.durationTicks());
        assertEquals(16, end.durationTicks());
    }

    @Test void sourceCherryLogRegistrationPublishesItsCokeOvenCallback() {
        var index = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(
            REGISTRIES, tag -> tag == net.minecraft.tags.ItemTags.LOGS
                ? List.of(Items.CHERRY_LOG) : List.of()));
        var input = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.CHERRY_LOG), REGISTRIES).orElseThrow();
        var recipe = index.findManual(RecipeMapId.gt6Modern("coke_oven"),
            List.of(input), List.of(), 16).orElseThrow().recipe();
        assertEquals(3600, recipe.durationTicks());
        assertEquals(200, recipe.fluidOutputs().getFirst().amountMb());
        assertEquals(EnergyTypeId.gt6Modern("tu"), recipe.energy().energyType());
    }

    @Test void sourceOakPlankRegistrationPublishesItsRedstoneAssemblerCallback() {
        var index = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(
            REGISTRIES, tag -> tag == net.minecraft.tags.ItemTags.PLANKS
                ? List.of(Items.OAK_PLANKS) : List.of()));
        var adapter = new ItemStackRecipeAdapter();
        var plank = adapter.toRecipeInput(new ItemStack(Items.OAK_PLANKS, 8), REGISTRIES)
            .orElseThrow();
        var redstone = adapter.toRecipeInput(new ItemStack(Items.REDSTONE), REGISTRIES)
            .orElseThrow();
        var recipe = index.findManual(RecipeMapId.gt6Modern("assembler"),
            List.of(plank, redstone), List.of(), 16).orElseThrow().recipe();
        assertEquals(32, recipe.durationTicks());
        assertEquals(NamespacedId.parse("minecraft:note_block"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
    }

    @Test void sourceObsidianRegistrationPublishesItsHammerCallback() {
        var index = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(REGISTRIES));
        var input = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.OBSIDIAN), REGISTRIES).orElseThrow();
        var recipe = index.findManual(RecipeMapId.gt6Modern("hammer"),
            List.of(input), List.of(), 16).orElseThrow().recipe();
        assertEquals(64, recipe.durationTicks());
        assertEquals(8, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, recipe.energy().energyType());
    }
}
