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
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingRemainderGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void handSawCraftingCostsOneHundredRawWearOnACopy(GameTestHelper helper) {
        ItemStack stack = tool("saw");
        var next = ToolCraftingStateAdapter.prepareCraftingRemainder(stack, RandomSource.create(42));
        if (next.isEmpty() || next.get().getCount() != 1
            || ToolItemStateAdapter.read(next.get()).orElseThrow().damage() != 5_100
            || ToolItemStateAdapter.read(stack).orElseThrow().damage() != 5_000) {
            throw new GameTestAssertException("real hand saw crafting did not apply source raw damage 100 on a copy");
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void handSawMatchesOnlyItsActualCraftingRole(GameTestHelper helper) {
        ItemStack saw = tool("saw");
        if (!ToolCraftingStateAdapter.matchesCraftingTool(saw, "craftingToolSaw")
            || ToolCraftingStateAdapter.matchesCraftingTool(saw, "craftingToolFile")) {
            throw new GameTestAssertException("real hand saw did not match its source craftingToolSaw role");
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void hammerCraftingCostsFourHundredRawWearOnACopy(GameTestHelper helper) { remainder(helper, "hardhammer"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void fileCraftingCostsFourHundredRawWearOnACopy(GameTestHelper helper) { remainder(helper, "file"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void wirecutterCraftingCostsFourHundredRawWearOnACopy(GameTestHelper helper) { remainder(helper, "wirecutter"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void fileMatchesItsSourceCraftingTagWithoutInventingHammerRole(GameTestHelper helper) {
        ItemStack file = tool("file");
        if (!ToolCraftingStateAdapter.matchesCraftingTool(file, "craftingToolFile")
            || ToolCraftingStateAdapter.matchesCraftingTool(file, "craftingToolHardHammer")) {
            throw new GameTestAssertException("real file did not match exactly its source crafting tool role");
        }
        helper.succeed();
    }
    private static ItemStack tool(String path) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_" + path)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        return stack;
    }
    private static void remainder(GameTestHelper helper, String path) {
        ItemStack stack = tool(path);
        var next = ToolCraftingStateAdapter.prepareCraftingRemainder(stack, RandomSource.create(42));
        if (next.isEmpty() || next.get().getCount() != 1
            || ToolItemStateAdapter.read(next.get()).orElseThrow().damage() != 5_400) {
            throw new GameTestAssertException("real crafting tool remainder did not apply source raw damage 400");
        }
        if (ToolItemStateAdapter.read(stack).orElseThrow().damage() != 5_000) {
            throw new GameTestAssertException("crafting remainder preparation damaged the live input tool");
        }
        helper.succeed();
    }
}
