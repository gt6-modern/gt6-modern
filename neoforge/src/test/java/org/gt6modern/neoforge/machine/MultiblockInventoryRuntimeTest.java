// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.junit.jupiter.api.Test;

/** P12-E09 S5: one-way views, slot limits and persistence of the shared hatch inventory. */
class MultiblockInventoryRuntimeTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static MultiblockInventoryRuntime runtime() {
        return new MultiblockInventoryRuntime(() -> { });
    }

    @Test
    void inputViewInsertsButNeverExtracts() {
        MultiblockInventoryRuntime inv = runtime();
        assertTrue(inv.inputView().insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty());
        assertTrue(inv.inputView().extractItem(0, 4, false).isEmpty(),
                "automation must not drain the input bus");
        assertEquals(4, inv.getStackInSlot(0).getCount());
    }

    @Test
    void outputViewExtractsButNeverAcceptsInserts() {
        MultiblockInventoryRuntime inv = runtime();
        inv.setStackInSlot(MultiblockInventoryRuntime.OUTPUT_START, new ItemStack(Items.IRON_INGOT, 2));
        assertEquals(2, inv.outputView().extractItem(0, 16, false).getCount());
        assertFalse(inv.outputView().insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty(),
                "automation must not push into the output bus");
    }

    @Test
    void viewsAreBoundedToTheirRegion() {
        MultiblockInventoryRuntime inv = runtime();
        assertThrows(IndexOutOfBoundsException.class, () -> inv.inputView().getStackInSlot(4));
        assertThrows(IndexOutOfBoundsException.class, () -> inv.outputView().getStackInSlot(4));
    }

    @Test
    void inputsRejectNothingByKindButRejectOutputSlots() {
        MultiblockInventoryRuntime inv = runtime();
        assertTrue(inv.isItemValid(0, new ItemStack(Items.DIRT)));
        assertFalse(inv.isItemValid(MultiblockInventoryRuntime.OUTPUT_START, new ItemStack(Items.DIRT)));
    }

    @Test
    void saveAndLoadRoundTrips() {
        MultiblockInventoryRuntime original = runtime();
        original.inputView().insertItem(2, new ItemStack(Items.GOLD_INGOT, 5), false);

        CompoundTag saved = original.save(REGISTRIES);
        MultiblockInventoryRuntime restored = runtime();
        restored.load(saved, REGISTRIES);
        assertEquals(5, restored.getStackInSlot(2).getCount());
        assertTrue(restored.getStackInSlot(0).isEmpty());
    }

    @Test
    void corruptSchemaFailsClosed() {
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 42);
        assertThrows(IllegalArgumentException.class, () -> runtime().load(bad, REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> runtime().load(null, REGISTRIES));
    }
}
