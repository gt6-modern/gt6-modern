// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * Bumblelyzer menu slot limits (pinned legacy {@code 3703e403}): the legacy machine
 * batches up to {@code NBT_PARALLEL = 64} copies per run, so the GUI bee slot must keep
 * the full stack limit instead of capping it at one bee.
 */
class BumblelyzerMenuTest {

    private static BumblelyzerMenu menu(ItemStackHandler handler) {
        return new BumblelyzerMenu(0, new Inventory(null), handler,
            ContainerLevelAccess.NULL);
    }

    private static ItemStack bee() {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), BumbleSpeciesCatalog.all().get(0).id());
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), false);
        return stack;
    }

    private static ItemStack plate() {
        Item item = Gt6Items.catalogFormItems().get(net.minecraft.resources.ResourceLocation
            .fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "form_plate_tiny")).get();
        ItemStack stack = new ItemStack(item);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:paper");
        return stack;
    }

    @Test
    void beeSlotKeepsFullStackLimitForLegacyParallelBatching() {
        ItemStackHandler handler = new ItemStackHandler(BumblelyzerBlockEntity.SLOT_COUNT);
        BumblelyzerMenu menu = menu(handler);
        var beeSlot = menu.slots.get(BumblelyzerMenu.SLOT_BEE);

        assertTrue(beeSlot.mayPlace(bee()));
        assertTrue(beeSlot.getMaxStackSize() >= 64,
            "the slot no longer caps bees at one");
        ItemStack stack = bee();
        stack.setCount(64);
        assertEquals(64, beeSlot.getMaxStackSize(stack),
            "the effective limit is the bee item's max stack size for legacy 64x parallel");
        ItemStack leftover = beeSlot.safeInsert(stack);
        assertTrue(leftover.isEmpty(), "the GUI slot accepts a full 64-bee stack");
        assertEquals(64, beeSlot.getItem().getCount());
    }

    @Test
    void plateGateAndOutputOnlySlotAreUnchanged() {
        ItemStackHandler handler = new ItemStackHandler(BumblelyzerBlockEntity.SLOT_COUNT);
        BumblelyzerMenu menu = menu(handler);
        var plateSlot = menu.slots.get(BumblelyzerMenu.SLOT_PLATE);
        var outputSlot = menu.slots.get(BumblelyzerMenu.SLOT_OUTPUT);

        assertTrue(plateSlot.mayPlace(plate()));
        assertFalse(plateSlot.mayPlace(new ItemStack(Items.PAPER)),
            "vanilla paper is not the legacy tiny paper plate");
        assertFalse(plateSlot.mayPlace(new ItemStack(Items.COBBLESTONE)));
        assertFalse(outputSlot.mayPlace(bee()));
    }

    @Test
    void slotsAlignWithLegacyGuiBackground() {
        BumblelyzerMenu menu = menu(new ItemStackHandler(BumblelyzerBlockEntity.SLOT_COUNT));
        assertEquals(35, menu.slots.get(BumblelyzerMenu.SLOT_BEE).x);
        assertEquals(25, menu.slots.get(BumblelyzerMenu.SLOT_BEE).y);
        assertEquals(53, menu.slots.get(BumblelyzerMenu.SLOT_PLATE).x);
        assertEquals(25, menu.slots.get(BumblelyzerMenu.SLOT_PLATE).y);
        assertEquals(107, menu.slots.get(BumblelyzerMenu.SLOT_OUTPUT).x);
        assertEquals(25, menu.slots.get(BumblelyzerMenu.SLOT_OUTPUT).y);
        assertEquals(8, menu.slots.get(3).x);
        assertEquals(84, menu.slots.get(3).y);
        assertEquals(8, menu.slots.get(30).x);
        assertEquals(142, menu.slots.get(30).y);
    }
}
