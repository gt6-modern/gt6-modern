// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingSawAxeGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualHandSawMatchesSourceSawAxeAliasWithoutChangingContainerCost(GameTestHelper helper) {
        ItemStack saw = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_saw")));
        ToolItemStateAdapter.write(saw, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        // LoaderOreDictReRegistrations646: craftingToolSaw -> craftingToolSawAxe.
        if (!ToolCraftingStateAdapter.matchesCraftingTool(saw, "craftingToolSawAxe")
            || ToolCraftingStateAdapter.matchesCraftingTool(saw, "craftingToolAxe")) {
            throw new GameTestAssertException("actual hand saw did not preserve the source union alias without gaining axe identity");
        }
        ItemStack result = ToolCraftingStateAdapter.prepareCraftingRemainder(saw, RandomSource.create(7)).orElseThrow();
        if (ToolItemStateAdapter.read(result).orElseThrow().damage() != 5_100
            || ToolItemStateAdapter.read(saw).orElseThrow().damage() != 5_000) {
            throw new GameTestAssertException("sawaxe alias changed the saw raw100 copy-only crafting remainder");
        }
        helper.succeed();
    }
}
