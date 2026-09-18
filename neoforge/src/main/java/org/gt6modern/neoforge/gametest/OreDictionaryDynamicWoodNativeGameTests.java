// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual native callback for a live log tag member outside the old six-item list. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryDynamicWoodNativeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceCherryLogRewritesItsNerfedHandCraftingRecipe(GameTestHelper helper) {
        if (!Items.CHERRY_LOG.builtInRegistryHolder().is(net.minecraft.tags.ItemTags.LOGS)) {
            throw new GameTestAssertException("cherry log is not in the live source tag");
        }
        var input = CraftingInput.of(1, 1, List.of(new ItemStack(Items.CHERRY_LOG)));
        var holder = helper.getLevel().getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
            .orElseThrow(() -> new GameTestAssertException("cherry hand recipe is missing"));
        var result = holder.value().assemble(input, helper.getLevel().registryAccess());
        if (!holder.id().toString().equals(
                "gt6modern:oredict/wood/227/minecraft/cherry_log")
                || !result.is(Items.CHERRY_PLANKS) || result.getCount() != 2) {
            throw new GameTestAssertException("dynamic log callback resolved " + holder.id()
                + " as " + result.getCount() + "x" + result.getItem());
        }

        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var recipeInput = adapter.toRecipeInput(new ItemStack(Items.CHERRY_LOG), registries)
            .orElseThrow();
        var sawing = UniversalProcessingRecipeManager.instance().index(registries).find(
            RecipeMapId.gt6Modern("cutter"), List.of(recipeInput),
            List.of(new FluidVolume(FluidId.parse("minecraft:water"), 20)),
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow(() ->
                new GameTestAssertException(
                    "dynamic log callback did not publish its managed sawing routes"))
            .recipe();
        if (!sawing.id().value().toString().contains("/224/")
                || sawing.durationTicks() != 512
                || sawing.itemOutputs().size() != 3
                || !sawing.itemOutputs().getFirst().itemId().toString()
                    .equals("minecraft:cherry_planks")
                || sawing.itemOutputs().getFirst().itemCount() != 6) {
            throw new GameTestAssertException(
                "dynamic log managed sawing route changed: " + sawing.id());
        }
        helper.succeed();
    }
}
