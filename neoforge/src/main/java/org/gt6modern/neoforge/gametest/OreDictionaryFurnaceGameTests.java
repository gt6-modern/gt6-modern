// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Actual native-furnace consumers for Loader_Recipes_OreDict.java44-72. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryFurnaceGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceFurnaceCallbacksArePublishedOnInitialServerLoad(GameTestHelper helper) {
        requireStack(helper, MaterialFormStacks.create(MaterialId.gt6Modern("glass"), "dust", 1),
            new ItemStack(Items.GLASS_PANE));
        requireStack(helper, MaterialFormStacks.create(MaterialId.gt6Modern("stone"), "dust", 1),
            MaterialFormStacks.create(MaterialId.gt6Modern("stone"), "plate", 1));
        requireStack(helper, MaterialFormStacks.create(MaterialId.gt6Modern("concrete"), "block_dust", 1),
            new ItemStack(Items.STONE));
        requireStack(helper, MaterialFormStacks.create(MaterialId.gt6Modern("arcane_compound"), "dust_small", 1),
            MaterialFormStacks.create(MaterialId.gt6Modern("arcane_ashes"), "dust_small", 2));
        helper.succeed();
    }

    private static void requireStack(GameTestHelper helper, ItemStack input, ItemStack expected) {
        var level = helper.getLevel();
        var match = level.getRecipeManager().getRecipeFor(
            RecipeType.SMELTING, new SingleRecipeInput(input), level);
        if (match.isEmpty()) {
            throw new GameTestAssertException("Missing source furnace callback for " + input);
        }
        var actual = match.orElseThrow().value().assemble(
            new SingleRecipeInput(input), level.registryAccess());
        if (!ItemStack.isSameItemSameComponents(actual, expected) || actual.getCount() != expected.getCount()) {
            throw new GameTestAssertException(
                "Wrong source furnace output for " + input + ": " + actual + " != " + expected);
        }
    }
}
