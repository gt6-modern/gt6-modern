// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.junit.jupiter.api.Test;

class FilterInteractionsTest {
    @Test
    void sourceWorkUsesTheActualToolRatiosAndDoesNotInventToolState() {
        for (String action : List.of("screwdriver", "softhammer", "magnifyingglass", "wrench", "monkeywrench")) {
            ItemStack stack = tool(action);
            assertEquals("", FilterInteractions.action(stack));
            ToolItemState state = state("default", 0, "steel");
            ToolItemStateAdapter.write(stack, state);
            assertEquals(action, FilterInteractions.action(stack));
            long sourceWork = FilterInteractions.sourceWork(action);
            assertEquals(action.equals("screwdriver") ? 2000 : action.equals("magnifyingglass") ? 1 : 10000,
                sourceWork);
            var prepared = ToolItemStateAdapter.prepareUse(stack, action, sourceWork, RandomSource.create(1));
            assertTrue(prepared.isPresent());
            assertEquals(action.equals("screwdriver") ? 20 : action.equals("magnifyingglass") ? 1 : 100,
                prepared.get().damage());
            assertEquals(state, ToolItemStateAdapter.read(stack).orElseThrow(), "preparation must not commit wear");
        }
        assertThrows(IllegalArgumentException.class, () -> FilterInteractions.sourceWork("crowbar"));
    }

    @Test
    void forgedOrdinaryItemsModesBrokenAndUnresolvedToolsCannotPerformActions() {
        ItemStack forged = new ItemStack(Items.STICK);
        ToolItemStateAdapter.write(forged, state("screwdriver", 0, "steel"));
        assertEquals("", FilterInteractions.action(forged));
        ItemStack tool = tool("screwdriver");
        ToolItemStateAdapter.write(tool, state("wrench", 0, "steel"));
        assertEquals("", FilterInteractions.action(tool));
        ToolItemStateAdapter.write(tool, state("default", 1000000, "steel"));
        assertTrue(ToolItemStateAdapter.prepareUse(tool, "screwdriver", 2000, RandomSource.create(1)).isEmpty());
        ToolItemStateAdapter.write(tool, state("default", 0, "unresolved_filter_test_material"));
        assertTrue(ToolItemStateAdapter.prepareUse(tool, "screwdriver", 2000, RandomSource.create(1)).isEmpty());
    }

    @Test
    void facingAndModeMessagesStayTranslatableIncludingEqualAndVerticalSides() {
        assertEquals("gui.gt6modern.filter.blacklist",
            ((TranslatableContents) FilterInteractions.mode(true).getContents()).getKey());
        assertEquals("gui.gt6modern.filter.whitelist",
            ((TranslatableContents) FilterInteractions.mode(false).getContents()).getKey());
        for (Direction side : Direction.values()) {
            assertEquals("gui.gt6modern.filter.direction." + side.getName(),
                ((TranslatableContents) FilterInteractions.direction(side).getContents()).getKey());
            assertEquals("gui.gt6modern.filter.facings",
                ((TranslatableContents) FilterInteractions.facings(side, side).getContents()).getKey());
        }
    }

    private static ItemStack tool(String form) {
        form = switch (form) {
            case "magnifyingglass" -> "magnifying_glass";
            case "monkeywrench" -> "monkey_wrench";
            default -> form;
        };
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_" + form)));
        assertFalse(result.isEmpty(), "missing registered tool " + form);
        return result;
    }

    private static ToolItemState state(String mode, long damage, String material) {
        return new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            1000000, damage, 0, 0, 0, mode);
    }
}
