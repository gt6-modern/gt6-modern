// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class MechanicalSafeMenuTest {
    @Test void sourceGridUsesFifteenSlotsAndTheOrdinaryThirtySixPlayerSlots() {
        var runtime = new CatalogMechanicalSafeRuntime(() -> {}, player -> true);
        var menu = new MechanicalSafeMenu(null, 1, new Inventory(null), runtime);
        assertEquals(51, menu.slots.size());
        for (int slot = 0; slot < 15; slot++) {
            assertSame(runtime, menu.getSlot(slot).container);
            assertEquals(slot, menu.getSlot(slot).getSlotIndex());
            assertEquals(44 + slot % 5 * 18, menu.getSlot(slot).x);
            assertEquals(17 + slot / 5 * 18, menu.getSlot(slot).y);
        }
        assertEquals(84, menu.getSlot(15).y);
        assertEquals(142, menu.getSlot(42).y);
    }

    @Test void absentViewerCannotUseAnyMenuMutationPath() {
        var runtime = new CatalogMechanicalSafeRuntime(() -> {}, player -> true);
        runtime.setItem(0, new ItemStack(Items.DIAMOND, 19));
        var menu = new MechanicalSafeMenu(null, 1, new Inventory(null), runtime);
        menu.setCarried(new ItemStack(Items.EMERALD, 7));
        for (ClickType click : ClickType.values()) menu.clicked(0, 0, click, null);
        assertFalse(menu.stillValid(null));
        assertTrue(menu.quickMoveStack(null, 0).isEmpty());
        assertEquals(19, runtime.getItem(0).getCount());
        assertEquals(7, menu.getCarried().getCount());
    }
}
