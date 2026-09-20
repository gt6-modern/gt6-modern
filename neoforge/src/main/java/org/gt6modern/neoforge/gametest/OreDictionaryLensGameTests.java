// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual publication check for the finite white-lens source registrations. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryLensGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void zirconiumLensPublishesAllFourSourceCallbacks(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var lens = adapter.toRecipeInput(MaterialFormStacks.create(
            MaterialId.gt6Modern("zirconium"), "lens", 1), registries).orElseThrow();
        var catalysts = List.of(
            "minecraft:stone",
            "gt6modern:standalone_multi_item_random_tools_6000",
            "gt6modern:standalone_multi_item_random_tools_6001",
            "gt6modern:standalone_multi_item_random_tools_6002");
        var outputs = List.of(
            "minecraft:chiseled_stone_bricks",
            "minecraft:chiseled_stone_bricks",
            "gt6modern:basalt_bricks",
            "gt6modern:basalt_bricks");
        for (int index = 0; index < catalysts.size(); index++) {
            var catalystItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(catalysts.get(index)));
            var catalyst = adapter.toRecipeInput(new ItemStack(catalystItem), registries)
                .orElseThrow();
            var match = UniversalProcessingRecipeManager.instance().index(registries).findManual(
                RecipeMapId.gt6Modern("laser_engraver"),
                List.of(catalyst, lens), List.of(), 16);
            if (match.isEmpty()) {
                throw new GameTestAssertException(
                    "white-lens source callback " + (75 + index) + " was not published");
            }
            var recipe = match.orElseThrow().recipe();
            if (!recipe.itemOutputs().getFirst().itemId().toString().equals(outputs.get(index))) {
                throw new GameTestAssertException(
                    "white-lens source callback " + (75 + index) + " output changed");
            }
        }
        helper.succeed();
    }
}
