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
public final class ToolCraftingBreakGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void handSawFinalCraftRetainsItsSourceSeventeenNinthsHeadAsScraps(GameTestHelper helper) {
        // OP232 toolHeadSaw=2U-U9; ToolStats bound=1+floor(4*17/9)=8.
        brokenRemainder(helper, "saw", 8, 99_900);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void hammerFinalCraftReturnsItsSixUnitHeadAsSourceScraps(GameTestHelper helper) {
        brokenRemainder(helper, "hardhammer", 25);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void fileFinalCraftReturnsItsOneAndAHalfUnitHeadAsSourceScraps(GameTestHelper helper) {
        brokenRemainder(helper, "file", 7);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void wirecutterFinalCraftReturnsItsFourUnitBodyAsSourceScraps(GameTestHelper helper) {
        brokenRemainder(helper, "wirecutter", 17);
    }
    private static void brokenRemainder(GameTestHelper helper, String form, int sourceRandomBound) {
        brokenRemainder(helper, form, sourceRandomBound, 99_600);
    }
    private static void brokenRemainder(GameTestHelper helper, String form, int sourceRandomBound, long wear) {
        ItemStack input = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_" + form)));
        var steel = MaterialId.gt6Modern("steel");
        var state = new ToolItemState(1, steel, MaterialId.gt6Modern("spruce"),
            100_000, wear, 0, 0, 0, "default");
        ToolItemStateAdapter.write(input, state);
        // ToolStats.getBrokenItem: 1+nextInt(1+4*headAmount/U), with source
        // head amounts 6U / 3U2 / 4U; not the modern implementation's lookup.
        int expected = 1 + RandomSource.create(42).nextInt(sourceRandomBound);
        var result = ToolCraftingStateAdapter.prepareCraftingRemainder(input, RandomSource.create(42));
        if (result.isEmpty() || !BuiltInRegistries.ITEM.getKey(result.get().getItem())
            .equals(ResourceLocation.parse("gt6modern:form_scrap_gt"))
            || result.get().getCount() != expected
            || !steel.toString().equals(result.get().get(Gt6DataComponents.MATERIAL_ID.get()))) {
            throw new GameTestAssertException("final craft refused or lost the source material scrap remainder");
        }
        if (!ToolItemStateAdapter.read(input).filter(state::equals).isPresent()) {
            throw new GameTestAssertException("final craft preparation changed the live input");
        }
        helper.succeed();
    }
}
