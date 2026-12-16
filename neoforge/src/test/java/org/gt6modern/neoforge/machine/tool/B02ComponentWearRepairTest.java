// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

final class B02ComponentWearRepairTest {
    private static final RepairItemRecipe REPAIR = new RepairItemRecipe(CraftingBookCategory.EQUIPMENT);

    @Test
    void gtWearCannotBeDroppedByVanillaRepair() {
        var first = file();
        var second = file();
        wear(first, 5_000);
        wear(second, 6_000);
        assertFalse(first.isRepairable());
        assertFalse(second.isRepairable());
        var access = VanillaRegistries.createLookup();
        for (var input : List.of(pair(first, second), pair(first, file()), pair(file(), second))) {
            assertFalse(REPAIR.matches(input, null));
            assertTrue(REPAIR.assemble(input, access).isEmpty());
        }
        assertEquals(5_000, ToolItemStateAdapter.read(first).orElseThrow().damage());
        assertEquals(6_000, ToolItemStateAdapter.read(second).orElseThrow().damage());
    }

    @Test
    void vanillaAndStatelessCatalogItemsRetainTheirExistingRepairEligibility() {
        var vanilla = new ItemStack(Items.IRON_PICKAXE);
        vanilla.setDamageValue(180);
        var untyped = file();
        untyped.setDamageValue(180);
        var access = VanillaRegistries.createLookup();
        for (var stack : List.of(vanilla, untyped)) {
            var input = pair(stack, stack.copy());
            assertTrue(stack.isRepairable());
            assertTrue(REPAIR.matches(input, null));
            var result = REPAIR.assemble(input, access);
            assertTrue(result.is(stack.getItem()));
            assertEquals(1, result.getCount());
            assertTrue(result.getDamageValue() < stack.getDamageValue());
            assertTrue(ToolItemStateAdapter.read(result).isEmpty());
        }
    }

    private static CraftingInput pair(ItemStack first, ItemStack second) {
        return CraftingInput.of(2, 1, List.of(first, second));
    }

    private static ItemStack file() {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_file"));
        return new ItemStack(item);
    }

    private static void wear(ItemStack stack, long damage) {
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("iron"),
            MaterialId.gt6Modern("wood"), 25_600, damage, 0, 0, 0, "file"));
    }
}
