// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.tool.ToolActionCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class B02RollingPinCraftingTest {
    @Test void nativeRollingPinRetainsStateAndPaysFiftyWithoutMachineAction() {
        var input = pin(100, false, "rolling_pin");
        assertTrue(ToolCraftingStateAdapter.matchesCraftingTool(input, "craftingToolRollingPin"));
        assertFalse(ToolCraftingStateAdapter.matchesCraftingTool(input, "craftingToolFile"));
        var remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(input, RandomSource.create(1)).orElseThrow();
        var expected = input.copy();
        ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(input).orElseThrow().use(50, true).orElseThrow());
        assertTrue(ItemStack.matches(expected, remainder));
        assertEquals(100, ToolItemStateAdapter.read(input).orElseThrow().damage());
        assertTrue(ToolActionCatalog.actions("rolling_pin").isEmpty());
    }
    @Test void twoUnitsBreakIntoExactSeededOneToNineGoldScraps() {
        for (int seed=0; seed<32; seed++) {
            var input=pin(6350, false, "default");
            var remainder=ToolCraftingStateAdapter.prepareCraftingRemainder(input, RandomSource.create(seed)).orElseThrow();
            assertEquals("gt6modern:form_scrap_gt", BuiltInRegistries.ITEM.getKey(remainder.getItem()).toString());
            assertEquals("gt6modern:gold", remainder.get(Gt6DataComponents.MATERIAL_ID.get()));
            assertEquals(1+RandomSource.create(seed).nextInt(9), remainder.getCount());
            assertEquals(6350, ToolItemStateAdapter.read(input).orElseThrow().damage());
        }
    }
    @Test void unusableElectricOrForgedModesDoNotMatch() {
        for(var input:java.util.List.of(pin(6400,false,"default"),pin(0,true,"default"),pin(0,false,"file"),
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_rolling_pin"))))) {
            assertFalse(ToolCraftingStateAdapter.matchesCraftingTool(input,"craftingToolRollingPin"));
            assertTrue(ToolCraftingStateAdapter.prepareCraftingRemainder(input,RandomSource.create(1)).isEmpty());
        }
    }
    private static ItemStack pin(long damage, boolean electric, String mode) {
        var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_rolling_pin")));
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("gold"),MaterialId.gt6Modern("gold"),
            6400,damage,electric?1000:0,electric?1000:0,electric?32:0,mode));
        return stack;
    }
}
