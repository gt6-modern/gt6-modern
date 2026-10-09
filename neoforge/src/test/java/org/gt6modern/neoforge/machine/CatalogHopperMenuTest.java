// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/**
 * Server-side contract tests for {@link CatalogHopperMenu}: menu-type mapping,
 * padding-slot inertness, live mode stack limits, and shift-click conservation
 * across shared runtimes and validity boundaries.
 */
class CatalogHopperMenuTest {

    private static CatalogHopperRuntime runtime(int slots) {
        return new CatalogHopperRuntime(false, slots, () -> { }, player -> true,
                () -> Direction.DOWN, () -> true);
    }

    private static int countInInventory(Inventory inv, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @Test
    void menuTypeMapsToGenericChestRowsAndRejectsOutOfRange() {
        assertSame(MenuType.GENERIC_9x1, CatalogHopperMenu.menuType(1));
        assertSame(MenuType.GENERIC_9x1, CatalogHopperMenu.menuType(9));
        assertSame(MenuType.GENERIC_9x2, CatalogHopperMenu.menuType(10));
        assertSame(MenuType.GENERIC_9x2, CatalogHopperMenu.menuType(18));
        assertSame(MenuType.GENERIC_9x3, CatalogHopperMenu.menuType(19));
        assertSame(MenuType.GENERIC_9x3, CatalogHopperMenu.menuType(27));
        assertSame(MenuType.GENERIC_9x4, CatalogHopperMenu.menuType(28));
        assertSame(MenuType.GENERIC_9x4, CatalogHopperMenu.menuType(36));
        assertThrows(IllegalArgumentException.class, () -> CatalogHopperMenu.menuType(0));
        assertThrows(IllegalArgumentException.class, () -> CatalogHopperMenu.menuType(37));
    }

    @Test
    void paddingSlotsInertAndRealSlotMaxStackFollowsLiveMode() {
        CatalogHopperRuntime rt = runtime(1);
        Inventory inv = new Inventory(null);
        CatalogHopperMenu menu = new CatalogHopperMenu(0, inv, rt);

        assertEquals(45, menu.slots.size());
        assertSame(rt, menu.getSlot(0).container);
        assertEquals(0, menu.getSlot(0).getSlotIndex());

        for (int i = 1; i < 9; i++) {
            var slot = menu.getSlot(i);
            assertFalse(slot.isActive(), "padding slot " + i + " must be inactive");
            assertFalse(slot.mayPlace(new ItemStack(Items.STONE)));
            assertFalse(slot.mayPickup(inv.player));
            assertEquals(0, slot.getMaxStackSize());
        }

        rt.setMode(7);
        assertEquals(63, menu.getSlot(0).getMaxStackSize());
        rt.setMode(0);
        assertEquals(64, menu.getSlot(0).getMaxStackSize());
        assertEquals(64, menu.getSlot(0).getMaxStackSize(new ItemStack(Items.STONE)));

        rt.setItem(0, new ItemStack(Items.STONE, 64));
        rt.setMode(7);
        assertEquals(64, rt.getItem(0).getCount());
        assertEquals(64, menu.getSlot(0).getItem().getCount());
    }

    @Test
    void quickMoveRespectsQueueModeAndPaddingAndRejectsBadIndices() {
        CatalogHopperRuntime rt = new CatalogHopperRuntime(true, 2, () -> { }, player -> true,
                () -> Direction.DOWN, () -> true);
        rt.setMode(3);
        Inventory inv = new Inventory(null);
        inv.setItem(0, new ItemStack(Items.STONE, 64));
        CatalogHopperMenu menu = new CatalogHopperMenu(0, inv, rt);

        // Hotbar index 0 -> menu index 36 for a 9-slot top section.
        assertEquals(36, 9 + 27);

        ItemStack result = menu.quickMoveStack(inv.player, 36);
        assertEquals(64, result.getCount());
        assertEquals(3, rt.getItem(0).getCount());
        assertEquals(0, rt.getItem(1).getCount());
        assertEquals(61, countInInventory(inv, Items.STONE));
        assertEquals(64, rt.getItem(0).getCount() + rt.getItem(1).getCount()
                + countInInventory(inv, Items.STONE));

        ItemStack secondResult = menu.quickMoveStack(inv.player, 36);
        assertEquals(61, secondResult.getCount());
        assertEquals(3, rt.getItem(0).getCount());
        assertEquals(3, rt.getItem(1).getCount());
        assertEquals(58, countInInventory(inv, Items.STONE));
        assertEquals(64, rt.getItem(0).getCount() + rt.getItem(1).getCount()
                + countInInventory(inv, Items.STONE));
        for (int i = 2; i < 9; i++) {
            assertTrue(menu.getSlot(i).getItem().isEmpty(), "padding slot " + i + " must stay empty");
        }

        assertTrue(menu.quickMoveStack(inv.player, 2).isEmpty());
        assertTrue(menu.quickMoveStack(inv.player, -1).isEmpty());
        assertTrue(menu.quickMoveStack(inv.player, 45).isEmpty());
    }

    @Test
    void sharedRuntimeConservesMovementAndInvalidMenuRejectsIncoming() {
        CatalogHopperRuntime rt = runtime(1);
        rt.setItem(0, new ItemStack(Items.DIAMOND, 11));

        Inventory invA = new Inventory(null);
        Inventory invB = new Inventory(null);
        CatalogHopperMenu menuA = new CatalogHopperMenu(1, invA, rt);
        CatalogHopperMenu menuB = new CatalogHopperMenu(2, invB, rt);

        menuA.quickMoveStack(invA.player, 0);
        assertTrue(rt.getItem(0).isEmpty());
        assertEquals(11, countInInventory(invA, Items.DIAMOND));
        assertEquals(0, countInInventory(invB, Items.DIAMOND));

        assertTrue(menuB.quickMoveStack(invB.player, 0).isEmpty());
        assertEquals(11, countInInventory(invA, Items.DIAMOND));
        assertEquals(0, countInInventory(invB, Items.DIAMOND));

        AtomicBoolean valid = new AtomicBoolean(false);
        CatalogHopperRuntime invalidRt = new CatalogHopperRuntime(false, 1, () -> { }, p -> valid.get(),
                () -> Direction.DOWN, () -> true);
        Inventory invC = new Inventory(null);
        invC.setItem(0, new ItemStack(Items.STONE, 32));
        CatalogHopperMenu invalidMenu = new CatalogHopperMenu(3, invC, invalidRt);

        assertTrue(invalidMenu.quickMoveStack(invC.player, 36).isEmpty());
        assertEquals(32, invC.getItem(0).getCount());
        assertEquals(0, countInInventory(invC, Items.STONE) - 32);
    }
}
