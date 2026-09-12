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
public final class ToolCraftingKnifeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualKnifeMatchesOnlyKnifeAndReturnsRawHundredCopy(GameTestHelper helper) {
        ItemStack knife = knife(5_000);
        require(ToolCraftingStateAdapter.matchesCraftingTool(knife, "craftingToolKnife")
            && !ToolCraftingStateAdapter.matchesCraftingTool(knife, "craftingToolSaw"),
            "actual knife lost its fixed crafting identity or gained another tool identity");
        ItemStack remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(knife, RandomSource.create(42)).orElseThrow();
        require(ToolItemStateAdapter.read(remainder).orElseThrow().damage() == 5_100,
            "knife container craft did not charge source raw100");
        require(ToolItemStateAdapter.read(knife).orElseThrow().damage() == 5_000,
            "knife remainder preparation mutated the live tool");
        helper.succeed();
    }

    private static ItemStack knife(long damage) {
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_knife")));
        ToolItemStateAdapter.write(result, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, damage, 0, 0, 0, "default"));
        return result;
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
