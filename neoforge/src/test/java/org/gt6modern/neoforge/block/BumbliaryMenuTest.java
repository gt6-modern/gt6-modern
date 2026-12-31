// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.junit.jupiter.api.Test;

/**
 * Legacy GUI slot permissions of the Bumbliary menu (pinned legacy 3703e403:
 * MultiTileEntityBumbliary.java:333-421, Slot_Normal flags and Slot_Base.java:91-92).
 */
class BumbliaryMenuTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    private static BumbliaryMenu menu(ItemStackHandler handler, boolean scoop) {
        return new BumbliaryMenu(0, new Inventory(null), handler, scoop, ContainerLevelAccess.NULL);
    }

    private static ItemStack bee(int caste) {
        return new BumbliaryInventoryAdapter(new ItemStackHandler(BumbliaryInventory.SLOT_COUNT),
            new java.util.Random()).stack(new BumbleBee(0, caste, false, GENES), 1);
    }

    @Test
    void onlyRoyalAndDedicatedDroneSlotsAcceptGuiPlacement() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        for (BumbliaryMenu menu : new BumbliaryMenu[] {menu(handler, false), menu(handler, true)}) {
            assertTrue(menu.slots.get(BumbliaryInventory.SLOT_ROYAL)
                .mayPlace(bee(BumbleMeta.PRINCESS)));
            assertFalse(menu.slots.get(BumbliaryInventory.SLOT_ROYAL)
                .mayPlace(bee(BumbleMeta.DRONE)));
            assertTrue(menu.slots.get(BumbliaryInventory.SLOT_DRONE)
                .mayPlace(bee(BumbleMeta.DRONE)));
            assertFalse(menu.slots.get(BumbliaryInventory.SLOT_DRONE)
                .mayPlace(bee(BumbleMeta.PRINCESS)));
            for (int slot : BumbliaryInventory.DRONE_SLOTS) {
                assertFalse(menu.slots.get(slot).mayPlace(bee(BumbleMeta.DRONE)),
                    "legacy general drone slots have setCanPut(false): " + slot);
            }
            assertFalse(menu.slots.get(BumbliaryInventory.COMB_SLOTS[0]).mayPlace(
                new ItemStack(Gt6BumbleCombs.item(BumbleComb.HONEY))));
            assertFalse(menu.slots.get(BumbliaryInventory.DEAD_SLOTS[0])
                .mayPlace(bee(BumbleMeta.DEAD)));
        }
    }

    @Test
    void normalGuiCannotClickTakeCagedBeesButTakesProductSlots() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, bee(BumbleMeta.PRINCESS));
        handler.setStackInSlot(BumbliaryInventory.SLOT_DRONE, bee(BumbleMeta.DRONE));
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[0], bee(BumbleMeta.DRONE));
        handler.setStackInSlot(BumbliaryInventory.COMB_SLOTS[0],
            new ItemStack(Gt6BumbleCombs.item(BumbleComb.HONEY), 2));
        handler.setStackInSlot(BumbliaryInventory.DEAD_SLOTS[0], bee(BumbleMeta.DEAD));
        BumbliaryMenu normal = menu(handler, false);

        assertFalse(normal.slots.get(BumbliaryInventory.SLOT_ROYAL).mayPickup(null));
        assertFalse(normal.slots.get(BumbliaryInventory.SLOT_DRONE).mayPickup(null));
        assertFalse(normal.slots.get(BumbliaryInventory.DRONE_SLOTS[0]).mayPickup(null));
        assertTrue(normal.slots.get(BumbliaryInventory.COMB_SLOTS[0]).mayPickup(null));
        assertTrue(normal.slots.get(BumbliaryInventory.DEAD_SLOTS[0]).mayPickup(null));
    }

    @Test
    void scoopGuiTakesCagedBeesButNeverAQueen() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, bee(BumbleMeta.PRINCESS));
        handler.setStackInSlot(BumbliaryInventory.SLOT_DRONE, bee(BumbleMeta.DRONE));
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[0], bee(BumbleMeta.DRONE));
        BumbliaryMenu scoop = menu(handler, true);

        assertTrue(scoop.slots.get(BumbliaryInventory.SLOT_ROYAL).mayPickup(null));
        assertTrue(scoop.slots.get(BumbliaryInventory.SLOT_DRONE).mayPickup(null));
        assertTrue(scoop.slots.get(BumbliaryInventory.DRONE_SLOTS[0]).mayPickup(null));

        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, bee(BumbleMeta.QUEEN));
        assertFalse(scoop.slots.get(BumbliaryInventory.SLOT_ROYAL).mayPickup(null),
            "legacy canTakeOutOfSlotGUI refuses a living queen in the royal slot");
        assertFalse(menu(handler, false).slots.get(BumbliaryInventory.SLOT_ROYAL).mayPickup(null));
    }
}
