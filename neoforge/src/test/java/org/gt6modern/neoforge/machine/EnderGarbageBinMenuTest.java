// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class EnderGarbageBinMenuTest {
    private static CatalogEnderGarbageBinRuntime runtime() {
        return new CatalogEnderGarbageBinRuntime(() -> { }, p -> true, () -> true, () -> true, EnderGarbageItemPool::new);
    }
    private static int count(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(Items.DIAMOND)) count += inventory.getItem(slot).getCount();
        }
        return count;
    }
    @Test void exactSourceGridAndPlayerSlotCoordinates() {
        var bin = runtime();
        var menu = new EnderGarbageBinMenu(1, new Inventory(null), bin);
        assertEquals(45, menu.slots.size());
        for (int i = 0; i < 9; i++) {
            assertSame(bin, menu.getSlot(i).container);
            assertEquals(i, menu.getSlot(i).getSlotIndex());
            assertEquals(62 + i % 3 * 18, menu.getSlot(i).x);
            assertEquals(17 + i / 3 * 18, menu.getSlot(i).y);
            assertTrue(menu.getSlot(i).mayPickup(null));
        }
        assertEquals(84, menu.getSlot(9).y);
        assertEquals(142, menu.getSlot(36).y);
    }
    @Test void shiftClickBothDirectionsHasNoDuplicationAcrossTwoMenus() {
        var bin = runtime();
        Inventory a = new Inventory(null), b = new Inventory(null);
        var first = new EnderGarbageBinMenu(1, a, bin);
        var second = new EnderGarbageBinMenu(2, b, bin);
        a.setItem(0, new ItemStack(Items.DIAMOND, 21));
        assertEquals(21, first.quickMoveStack(null, 36).getCount());
        assertEquals(0, count(a));
        assertEquals(21, bin.getItem(0).getCount());
        assertEquals(21, second.quickMoveStack(null, 0).getCount());
        assertTrue(first.quickMoveStack(null, 0).isEmpty());
        assertTrue(bin.isEmpty());
        assertEquals(21, count(b));
    }
    @Test void fullInventoriesAndInvalidIndicesDoNotConsume() {
        var bin = runtime();
        Inventory player = new Inventory(null);
        for (int i = 0; i < 36; i++) player.setItem(i, new ItemStack(Items.STONE, 64));
        bin.setItem(0, new ItemStack(Items.DIAMOND, 7));
        var menu = new EnderGarbageBinMenu(1, player, bin);
        assertTrue(menu.quickMoveStack(null, 0).isEmpty());
        assertEquals(7, bin.getItem(0).getCount());
        for (int i = 1; i < 9; i++) bin.setItem(i, new ItemStack(Items.STONE, 64));
        assertTrue(menu.quickMoveStack(null, 36).isEmpty());
        assertEquals(64, player.getItem(0).getCount());
        assertTrue(menu.quickMoveStack(null, -1).isEmpty());
        assertTrue(menu.quickMoveStack(null, 45).isEmpty());
    }
    @Test void invalidatedHostRejectsAllClickPathsAndPreservesCursor() {
        AtomicBoolean valid = new AtomicBoolean(true);
        var bin = new CatalogEnderGarbageBinRuntime(() -> { }, p -> valid.get(), valid::get, () -> true, EnderGarbageItemPool::new);
        var menu = new EnderGarbageBinMenu(1, new Inventory(null), bin);
        bin.setItem(0, new ItemStack(Items.DIAMOND, 3));
        menu.setCarried(new ItemStack(Items.STONE, 2));
        valid.set(false);
        assertFalse(menu.stillValid(null));
        for (ClickType type : ClickType.values()) menu.clicked(0, 0, type, null);
        assertTrue(menu.quickMoveStack(null, 0).isEmpty());
        assertEquals(3, bin.getItem(0).getCount());
        assertEquals(2, menu.getCarried().getCount());
    }
}
