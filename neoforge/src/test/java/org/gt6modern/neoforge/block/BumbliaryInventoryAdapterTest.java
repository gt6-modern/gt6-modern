// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.junit.jupiter.api.Test;

/**
 * Robustness lock for the Bumbliary handler adapter: a stack the semantic model cannot
 * represent must never be read as a bee (or comb), must survive write-back untouched, and
 * must not swallow the model entries the logic places around it.
 */
class BumbliaryInventoryAdapterTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    private static BumbleBee bee(int caste) {
        return new BumbleBee(0, caste, false, GENES);
    }

    @Test
    void foreignStacksSurviveAndModelEntriesRelocateAroundThem() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        BumbleBee realDrone = bee(BumbleMeta.DRONE);
        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, new ItemStack(Items.STONE, 3));
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[0], new ItemStack(Items.STONE, 5));
        handler.setStackInSlot(BumbliaryInventory.COMB_SLOTS[0], new ItemStack(Items.STONE, 2));
        handler.setStackInSlot(BumbliaryInventory.DRONE_SLOTS[1],
            adapter.stack(realDrone, 2));

        BumbliaryInventory inv = adapter.read();
        assertNull(inv.royal(), "a foreign royal-slot item must not become a bee");
        assertNull(inv.droneSlots().get(0), "a foreign drone-slot item must not become a bee");
        assertNull(inv.combSlots().get(0), "a foreign comb-slot item must not become a comb");
        assertEquals(realDrone, inv.droneSlots().get(1).bee());
        assertEquals(2, inv.droneSlots().get(1).count());

        // The model believes the foreign slot's index is free (it read as null) and puts
        // a new drone and comb there. Write-back must relocate them into the free slots of
        // their group and leave the foreign stacks exactly as they were.
        inv.droneSlots().set(0, new BumbliaryInventory.BeeStack(realDrone, 1));
        inv.combSlots().set(0, new BumbliaryInventory.CombStack(BumbleComb.HONEY, 2));
        assertEquals(List.of(), adapter.write(inv));

        assertTrue(handler.getStackInSlot(BumbliaryInventory.SLOT_ROYAL).is(Items.STONE));
        assertEquals(3, handler.getStackInSlot(BumbliaryInventory.SLOT_ROYAL).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0]).is(Items.STONE));
        assertEquals(5, handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0]).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).is(Items.STONE));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).getCount());

        // Relocated entries: one drone stack of 1 then 2 in the next free drone slots,
        // and the comb in the next free comb slot (nothing was dropped).
        assertTrue(handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[1])
            .is(Gt6BumbleItems.DRONE.get()));
        assertEquals(1, handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[1]).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[2])
            .is(Gt6BumbleItems.DRONE.get()));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[2]).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[1])
            .is(Gt6BumbleCombs.item(BumbleComb.HONEY)));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[1]).getCount());
        assertEquals(BumbleComb.HONEY, adapter.read().combSlots().get(1).comb());
    }

    @Test
    void overflowIsReturnedWhenEverySlotOfTheGroupIsForeign() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, new ItemStack(Items.STONE, 1));
        for (int slot : BumbliaryInventory.DRONE_SLOTS) {
            handler.setStackInSlot(slot, new ItemStack(Items.DIRT, 1));
        }
        BumbliaryInventory inv = new BumbliaryInventory();
        inv.setRoyal(bee(BumbleMeta.QUEEN));
        inv.droneSlots().set(0, new BumbliaryInventory.BeeStack(bee(BumbleMeta.DRONE), 4));

        List<ItemStack> overflow = adapter.write(inv);
        assertEquals(2, overflow.size(), "royal and drone have no free slot: both are returned");
        assertTrue(overflow.get(0).is(Gt6BumbleItems.QUEEN.get()));
        assertEquals(1, overflow.get(0).getCount());
        assertTrue(overflow.get(1).is(Gt6BumbleItems.DRONE.get()));
        assertEquals(4, overflow.get(1).getCount());
        assertTrue(handler.getStackInSlot(BumbliaryInventory.SLOT_ROYAL).is(Items.STONE));
        for (int slot : BumbliaryInventory.DRONE_SLOTS) {
            assertTrue(handler.getStackInSlot(slot).is(Items.DIRT),
                "a foreign drone slot stays untouched");
        }
    }

    @Test
    void dedicatedDroneFallsBackToAGeneralSlotWhenItsSlotIsForeign() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        handler.setStackInSlot(BumbliaryInventory.SLOT_DRONE, new ItemStack(Items.STONE, 2));
        BumbliaryInventory inv = new BumbliaryInventory();
        inv.dedicatedDrone().set(0, new BumbliaryInventory.BeeStack(bee(BumbleMeta.DRONE), 3));

        assertEquals(List.of(), adapter.write(inv));
        assertTrue(handler.getStackInSlot(BumbliaryInventory.SLOT_DRONE).is(Items.STONE));
        assertTrue(handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0])
            .is(Gt6BumbleItems.DRONE.get()));
        assertEquals(3, handler.getStackInSlot(BumbliaryInventory.DRONE_SLOTS[0]).getCount());
        BumbliaryInventory read = adapter.read();
        assertNull(read.dedicatedDrone().get(0));
        assertEquals(3, read.droneSlots().get(0).count());
    }

    @Test
    void combSlotAcceptsCombAndRoundTrips() {
        ItemStackHandler handler = new ItemStackHandler(BumbliaryInventory.SLOT_COUNT);
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(handler, new Random());
        BumbliaryInventory inv = new BumbliaryInventory();
        inv.combSlots().set(0, new BumbliaryInventory.CombStack(BumbleComb.HONEY, 2));
        assertEquals(List.of(), adapter.write(inv));
        assertTrue(handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0])
            .is(Gt6BumbleCombs.item(BumbleComb.HONEY)));
        assertEquals(2, handler.getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).getCount());
        assertEquals(BumbleComb.HONEY, adapter.read().combSlots().get(0).comb());
    }
}
