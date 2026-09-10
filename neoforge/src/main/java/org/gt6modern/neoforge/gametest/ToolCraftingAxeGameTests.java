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
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingAxeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualHandAxeMatchesUnionAndChargesRawHundredOnCopy(GameTestHelper helper) {
        ItemStack axe = axe(5_000);
        require(ToolCraftingStateAdapter.matchesCraftingTool(axe, "craftingToolSawAxe")
            && ToolCraftingStateAdapter.matchesCraftingTool(axe, "craftingToolAxe")
            && !ToolCraftingStateAdapter.matchesCraftingTool(axe, "craftingToolSaw"), "actual axe lost source union membership or gained saw identity");
        var result = ToolCraftingStateAdapter.prepareCraftingRemainder(axe, RandomSource.create(42));
        require(result.isPresent() && ToolItemStateAdapter.read(result.get()).orElseThrow().damage() == 5_100,
            "axe container craft did not charge source raw100");
        require(ToolItemStateAdapter.read(axe).orElseThrow().damage() == 5_000, "axe preparation mutated live tool");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void actualFinalAxeCraftReturnsItsTwentySixNinthsHeadAsScrap(GameTestHelper helper) {
        ItemStack axe = axe(99_900);
        var result = ToolCraftingStateAdapter.prepareCraftingRemainder(axe, RandomSource.create(42));
        // OP243 3U-U9=26/9U; ToolStats187 bound=1+floor(4*26/9)=12.
        int expected = 1 + RandomSource.create(42).nextInt(12);
        require(result.isPresent() && BuiltInRegistries.ITEM.getKey(result.get().getItem()).toString().equals("gt6modern:form_scrap_gt")
            && result.get().getCount() == expected && "gt6modern:steel".equals(result.get().get(Gt6DataComponents.MATERIAL_ID.get())),
            "final axe craft lost source head material or its exact scrap distribution");
        require(ToolItemStateAdapter.read(axe).orElseThrow().damage() == 99_900, "final axe preparation mutated live tool");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void exhaustedAxeCannotMatchOrConsumeUnionCraft(GameTestHelper helper) {
        ItemStack axe = axe(100_000);
        var random = RandomSource.create(42);
        require(!ToolCraftingStateAdapter.matchesCraftingTool(axe, "craftingToolSawAxe")
            && ToolCraftingStateAdapter.prepareCraftingRemainder(axe, random).isEmpty(), "exhausted axe participated in crafting");
        require(random.nextLong() == RandomSource.create(42).nextLong()
            && ToolItemStateAdapter.read(axe).orElseThrow().damage() == 100_000, "failed axe craft consumed random or live state");
        helper.succeed();
    }
    private static ItemStack axe(long damage) {
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_axe")));
        ToolItemStateAdapter.write(result, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, damage, 0, 0, 0, "default"));
        return result;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
