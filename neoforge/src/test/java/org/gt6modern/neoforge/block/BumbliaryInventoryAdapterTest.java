// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.junit.jupiter.api.Test;

/**
 * Robustness lock for the Bumbliary handler adapter: a stack the semantic model cannot
 * represent must never be read as a bee (or comb) and must survive write-back untouched.
 */
class BumbliaryInventoryAdapterTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    private static BumbleBee bee(int caste) {
        return new BumbleBee(0, caste, false, GENES);
    }

    @Test
    void foreignStacksAreNeitherReadAsBeesNorOverwrittenByWriteBack() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, new ItemStack(Items.STONE, 3));
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[0], new ItemStack(Items.STONE, 5));
        handler.setStackInSlot(BumbliaryInventory.COMB_SLOTS[0], new ItemStack(Items.STONE, 2));
        BumbleBee realDrone = bee(BumbleMeta.DRONE);
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[1],
            new BumbliaryInventoryAdapter(handler, new Random()).stack(realDrone, 2));

        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        BumbliaryInventory inv = adapter.read();

        assertNull(inv.royal(), "a foreign royal-slot item must not become a bee");
        assertNull(inv.droneSlots().get(0), "a foreign drone-slot item must not become a bee");
        assertNull(inv.combSlots().get(0), "a foreign comb-slot item must not become a comb");
        assertEquals(realDrone, inv.droneSlots().get(1).bee());

        // The model runs on (a drone is offered for the foreign slot) and writes back:
        // the foreign stacks must still be exactly what was put in the handler.
        inv.droneSlots().set(0, new BumbliaryInventory.BeeStack(realDrone, 1));
        adapter.write(inv);

        assertTrue(handler.getStackInSlot(BumbliaryInventory.SLOT_ROYAL).is(Items.STONE));
        assertEquals(3, handler.getStackInSlot(BumbliaryInventory.SLOT_ROYAL).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0]).is(Items.STONE));
        assertEquals(5, handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0]).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).is(Items.STONE));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).getCount());
        assertEquals(realDrone, new BumbliaryInventoryAdapter(handler, new Random()).read()
            .droneSlots().get(1).bee());
    }

    @Test
    void combSlotAcceptsCombAndRoundTrips() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        BumbliaryInventory inv = new BumbliaryInventory();
        inv.combSlots().set(0, new BumbliaryInventory.CombStack(BumbleComb.HONEY, 2));
        adapter.write(inv);
        assertTrue(handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0])
            .is(Gt6BumbleCombs.item(BumbleComb.HONEY)));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).getCount());
        assertEquals(BumbleComb.HONEY, adapter.read().combSlots().get(0).comb());
    }
}
