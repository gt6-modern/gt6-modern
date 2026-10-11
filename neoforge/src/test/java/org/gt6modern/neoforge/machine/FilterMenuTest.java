// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

/** Client/snapshot contract; real-player authority is exercised by native GameTests. */
class FilterMenuTest {
    @Test
    void twoRegisteredMenuFamiliesUseTheExactSourceCoordinates() {
        FilterMenu grid = FilterMenu.new54(1, new Inventory(null));
        assertSame(Gt6Menus.FILTER.get(), grid.getType());
        assertEquals(90, grid.slots.size());
        assertEquals(54, grid.ghostCount());
        for (int i = 0; i < 54; i++) {
            assertEquals(8 + i % 9 * 18, grid.getSlot(i).x);
            assertEquals(18 + i / 9 * 18, grid.getSlot(i).y);
        }
        assertEquals(139, grid.getSlot(54).y);
        assertEquals(197, grid.getSlot(81).y);

        FilterMenu prefix = FilterMenu.prefix1(2, new Inventory(null));
        assertSame(Gt6Menus.FILTER_PREFIX.get(), prefix.getType());
        assertEquals(37, prefix.slots.size());
        assertEquals(80, prefix.getSlot(0).x);
        assertEquals(35, prefix.getSlot(0).y);
        assertEquals(84, prefix.getSlot(1).y);
        assertEquals(142, prefix.getSlot(28).y);
        assertTrue(prefix.prefixMenu());
        assertFalse(grid.prefixMenu());
    }

    @Test
    void everyGhostRefusesVanillaInsertionExtractionDragAndCollect() {
        for (FilterMenu menu : new FilterMenu[] {
            FilterMenu.new54(1, new Inventory(null)), FilterMenu.prefix1(2, new Inventory(null))}) {
            for (int i = 0; i < menu.ghostCount(); i++) {
                var slot = menu.getSlot(i);
                slot.set(new ItemStack(Items.DIAMOND));
                assertTrue(slot.isFake());
                assertFalse(slot.mayPlace(new ItemStack(Items.DIAMOND)));
                assertFalse(slot.mayPickup(null));
                assertFalse(menu.canDragTo(slot));
                assertFalse(menu.canTakeItemForPickAll(new ItemStack(Items.DIAMOND), slot));
                assertTrue(slot.remove(64).isEmpty());
                assertTrue(slot.safeTake(64, 64, null).isEmpty());
                assertEquals(64, slot.safeInsert(new ItemStack(Items.DIAMOND, 64)).getCount());
                assertEquals(1, slot.getItem().getCount());
                assertEquals(1, slot.getMaxStackSize());
            }
            var playerSlot = menu.getSlot(menu.ghostCount());
            assertFalse(playerSlot.isFake());
            assertTrue(playerSlot.mayPlace(new ItemStack(Items.DIAMOND)));
            assertTrue(playerSlot.mayPickup(null));
            assertTrue(menu.canDragTo(playerSlot));
            assertTrue(menu.canTakeItemForPickAll(new ItemStack(Items.DIAMOND), playerSlot));
        }
    }

    @Test
    void vanillaSlotAndDataSynchronizationPreservesComponents() {
        FilterMenu client = FilterMenu.new54(7, new Inventory(null));
        ItemStack display = new ItemStack(Items.DIAMOND);
        display.set(DataComponents.CUSTOM_NAME, Component.literal("sample"));
        CompoundTag payload = new CompoundTag();
        payload.putString("original", "preserved");
        CompoundTag marker = new CompoundTag();
        marker.putString("mode", "EXACT");
        payload.put(FilterMenu.DISPLAY_TAG, marker);
        display.set(DataComponents.CUSTOM_DATA, CustomData.of(payload));
        client.setItem(12, 3, display.copy());
        assertTrue(ItemStack.matches(display, client.getSlot(12).getItem()));
        assertEquals(3, client.getStateId());
        client.setData(0, 1);
        client.setData(1, Direction.UP.get3DDataValue());
        client.setData(2, Direction.UP.get3DDataValue());
        client.setData(3, FilterProfile.BOTH.ordinal());
        assertTrue(client.inverted());
        assertEquals(Direction.UP, client.front());
        assertEquals(Direction.UP, client.second());
        assertEquals(FilterProfile.BOTH, client.profile());
    }

    @Test
    void unownedClientActionsNeverGrantGhostStacks() {
        FilterMenu client = FilterMenu.new54(1, new Inventory(null));
        client.getSlot(0).set(new ItemStack(Items.DIAMOND));
        for (ClickType type : ClickType.values()) {
            for (int button : new int[] {0, 1, 2, 8, 40}) {
                client.clicked(0, button, type, null);
                assertTrue(client.getCarried().isEmpty());
                assertEquals(1, client.getSlot(0).getItem().getCount());
            }
        }
        assertTrue(client.quickMoveStack(null, 0).isEmpty());
        assertTrue(client.quickMoveStack(null, 54).isEmpty());
        assertTrue(client.quickMoveStack(null, Integer.MAX_VALUE).isEmpty());
        assertFalse(client.isGhostSlot(-1));
        assertFalse(client.isGhostSlot(54));
    }
}
