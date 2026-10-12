// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Supplied usable ToolsGT cylinder; this does not claim B02 tool manufacturing. */
class B04BendingCylinderCraftingTest {
    private static final String ROLE = "craftingToolBendingCylinder";

    @Test
    void canonicalCylinderAcceptsOnlyItsActualOrDefaultModeAndUsesOneHundredRawWear() {
        for (String mode : List.of("default", "bending_cylinder")) {
            ItemStack cylinder = cylinder(state(5_000, 0, mode, "steel"));
            cylinder.set(DataComponents.CUSTOM_NAME, Component.literal("Retained cylinder label"));
            assertTrue(ToolCraftingStateAdapter.matchesCraftingTool(cylinder, ROLE));
            for (String wrong : List.of("craftingToolHardHammer", "craftingToolWrench", "craftingToolBendingCylinderSmall")) {
                assertFalse(ToolCraftingStateAdapter.matchesCraftingTool(cylinder, wrong));
            }
            ItemStack remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(cylinder, RandomSource.create(1)).orElseThrow();
            assertEquals(1, remainder.getCount());
            assertEquals(cylinder.getItem(), remainder.getItem());
            assertEquals(state(5_100, 0, mode, "steel"), ToolItemStateAdapter.read(remainder).orElseThrow());
            assertEquals(cylinder.get(DataComponents.CUSTOM_NAME), remainder.get(DataComponents.CUSTOM_NAME));
            assertEquals(state(5_000, 0, mode, "steel"), ToolItemStateAdapter.read(cylinder).orElseThrow());
            assertEquals(1, cylinder.getCount());
        }
    }

    @Test
    void sixWholeUnitsReturnOneToTwentyFivePrimaryMaterialScrapsWhenBroken() {
        // Loader_Tools:145 gives 6U. ToolStats:187 gives 1 + nextInt(1 + 4*6).
        for (int seed = 0; seed < 100; seed++) {
            ItemStack cylinder = cylinder(state(99_950, 0, "default", "bronze"));
            ItemStack remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(cylinder, RandomSource.create(seed)).orElseThrow();
            assertEquals("gt6modern:form_scrap_gt", BuiltInRegistries.ITEM.getKey(remainder.getItem()).toString());
            assertEquals(1 + RandomSource.create(seed).nextInt(25), remainder.getCount());
            assertEquals("gt6modern:bronze", remainder.get(Gt6DataComponents.MATERIAL_ID.get()));
            assertTrue(remainder.getCount() >= 1 && remainder.getCount() <= 25);
            assertEquals(99_950, ToolItemStateAdapter.read(cylinder).orElseThrow().damage());
        }
    }

    @Test
    void absentBrokenElectricUnresolvedWrongFormAndForgedModeStatesRemainRejected() {
        ItemStack absent = raw("bending_cylinder");
        rejected(ItemStack.EMPTY);
        rejected(absent);
        rejected(cylinder(state(100_000, 0, "default", "steel")));
        rejected(cylinder(state(5_000, 10_000, "default", "steel")));
        rejected(cylinder(state(5_000, 0, "default", "not_a_material")));
        rejected(cylinder(state(5_000, 0, "wrench", "steel")));
        ItemStack unrelated = new ItemStack(Items.STICK);
        ToolItemStateAdapter.write(unrelated, state(5_000, 0, "bending_cylinder", "steel"));
        rejected(unrelated);
        ItemStack small = raw("bending_cylinder_small");
        ToolItemStateAdapter.write(small, state(5_000, 0, "default", "steel"));
        rejected(small);
        ItemStack forgedHammer = raw("hardhammer");
        ToolItemStateAdapter.write(forgedHammer, state(5_000, 0, "bending_cylinder", "steel"));
        rejected(forgedHammer);
    }

    private static void rejected(ItemStack stack) {
        assertFalse(ToolCraftingStateAdapter.matchesCraftingTool(stack, ROLE));
        assertTrue(ToolCraftingStateAdapter.prepareCraftingRemainder(stack, RandomSource.create(1)).isEmpty());
    }

    private static ItemStack raw(String form) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + form)));
        assertFalse(stack.isEmpty());
        return stack;
    }
    private static ItemStack cylinder(ToolItemState state) {
        ItemStack stack = raw("bending_cylinder");
        ToolItemStateAdapter.write(stack, state);
        return stack;
    }
    private static ToolItemState state(long damage, long capacity, String mode, String material) {
        return new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            100_000, damage, capacity, capacity, 0, mode);
    }
}
