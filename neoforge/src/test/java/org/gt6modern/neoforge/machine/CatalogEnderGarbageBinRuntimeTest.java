// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class CatalogEnderGarbageBinRuntimeTest {
    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
    private static ItemStack named(String name, int count) {
        ItemStack stack = new ItemStack(Items.DIAMOND, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    private static CatalogEnderGarbageBinRuntime runtime(EnderGarbageItemPool pool) {
        return new CatalogEnderGarbageBinRuntime(() -> { }, p -> true, () -> true, () -> false, () -> pool);
    }

    @Test void allSidesAcceptDuringRedstoneButNeverAutomateExtraction() {
        var pool = new EnderGarbageItemPool();
        var bin = new CatalogEnderGarbageBinRuntime(() -> { }, p -> true, () -> true, () -> true, () -> pool);
        assertEquals(9, bin.getContainerSize());
        for (Direction side : Direction.values()) {
            var handler = bin.itemHandler(side);
            int slot = side.ordinal();
            ItemStack offer = named(side.name(), 3);
            assertTrue(handler.insertItem(slot, offer, true).isEmpty());
            assertTrue(bin.getItem(slot).isEmpty());
            assertTrue(handler.insertItem(slot, offer, false).isEmpty());
            assertEquals(3, offer.getCount());
            handler.getStackInSlot(slot).setCount(1);
            assertEquals(3, bin.getItem(slot).getCount());
            assertTrue(handler.extractItem(slot, 3, false).isEmpty());
            assertTrue(handler.extractItem(slot, 3, true).isEmpty());
        }
        bin.neighborChanged();
        assertEquals(0, bin.tick(50));
        assertEquals(0, pool.getSlots());
        assertEquals(3, bin.removeItem(0, 3).getCount(), "GUI extraction remains legal");
    }

    @Test void partialInsertionPreservesFullIdentityAndNoAliases() {
        var bin = runtime(new EnderGarbageItemPool());
        ItemStack input = named("A", 60);
        bin.setItem(0, input);
        input.setCount(1);
        assertEquals(60, bin.getItem(0).getCount());
        var handler = bin.itemHandler();
        assertEquals(6, handler.insertItem(0, named("A", 10), true).getCount());
        assertEquals(60, bin.getItem(0).getCount());
        assertEquals(6, handler.insertItem(0, named("A", 10), false).getCount());
        assertEquals(64, bin.getItem(0).getCount());
        assertEquals(3, handler.insertItem(0, named("B", 3), false).getCount());
        assertEquals(1, handler.insertItem(-1, named("A", 1), false).getCount());
        assertEquals(1, handler.insertItem(9, named("A", 1), false).getCount());
        assertFalse(handler.isItemValid(9, input));
        assertTrue(handler.getStackInSlot(-1).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> bin.setItem(0, new ItemStack(Items.STONE, 65)));
        assertThrows(IndexOutOfBoundsException.class, () -> bin.setItem(9, input));
    }

    @Test void exactTimerNeighborAndPausedTriggerAreIndependentOfInventoryChanges() {
        var pool = new EnderGarbageItemPool();
        AtomicBoolean locked = new AtomicBoolean();
        AtomicInteger poolReads = new AtomicInteger();
        var bin = new CatalogEnderGarbageBinRuntime(() -> { }, p -> true, () -> true, locked::get,
            () -> { poolReads.incrementAndGet(); return pool; });
        assertEquals(0, bin.tick(50));
        assertEquals(0, poolReads.get(), "empty tick must not allocate pool");
        bin.setItem(0, named("A", 3));
        assertEquals(0, bin.tick(49));
        assertEquals(3, bin.tick(50));
        assertTrue(bin.isEmpty());
        bin.setItem(1, named("B", 7));
        assertEquals(0, bin.tick(51));
        bin.neighborChanged();
        locked.set(true);
        assertEquals(0, bin.tick(52));
        locked.set(false);
        assertEquals(0, bin.tick(53), "consumed paused block-update flag is not retained");
        bin.neighborChanged();
        assertEquals(7, bin.tick(54));
        assertEquals(2, pool.getSlots());
        assertEquals(3, pool.getQuantityInSlot(0));
        assertEquals(7, pool.getQuantityInSlot(1));
    }

    @Test void blacklistAndSaturatedPoolStillClearAllSlots() {
        var pool = new EnderGarbageItemPool();
        ItemStack fixture = named("saturated", 64);
        pool.deposit(fixture, Integer.MAX_VALUE);
        var bin = runtime(pool);
        bin.setItem(0, fixture);
        var blocked = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/storage_item/32710"));
        assertNotEquals(Items.AIR, blocked);
        bin.setItem(1, new ItemStack(blocked));
        assertEquals(65, bin.tick(50));
        assertTrue(bin.isEmpty());
        assertEquals(1, pool.getSlots());
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
    }

    @Test void inactiveFacadeAndInvalidMenuCannotTouchPoolOrContents() {
        AtomicBoolean active = new AtomicBoolean(true);
        var pool = new EnderGarbageItemPool();
        var bin = new CatalogEnderGarbageBinRuntime(() -> { }, p -> true, active::get, () -> false, () -> pool);
        var held = bin.itemHandler();
        bin.setItem(0, named("retained", 4));
        active.set(false);
        assertFalse(bin.stillValid(null));
        assertTrue(held.getStackInSlot(0).isEmpty());
        assertEquals(2, held.insertItem(0, named("retained", 2), false).getCount());
        assertEquals(0, bin.tick(50));
        assertEquals(4, bin.getItem(0).getCount());
        assertEquals(0, pool.getSlots());
        active.set(true);
        assertEquals(4, bin.tick(150));
    }

    @Test void versionedReloadPreservesSlotsAndMalformedLoadIsAtomic() {
        var pool = new EnderGarbageItemPool();
        var bin = runtime(pool);
        bin.setItem(8, named("saved", 11));
        CompoundTag saved = bin.save(registries());
        var restored = runtime(pool);
        restored.load(saved, registries());
        assertEquals(saved, restored.save(registries()));
        assertEquals(0, pool.getSlots());
        CompoundTag invalid = saved.copy();
        invalid.putInt("version", 2);
        assertThrows(IllegalArgumentException.class, () -> restored.load(invalid, registries()));
        CompoundTag duplicate = saved.copy();
        ListTag entries = duplicate.getList("items", 10);
        entries.add(entries.getCompound(0).copy());
        assertThrows(IllegalArgumentException.class, () -> restored.load(duplicate, registries()));
        CompoundTag outOfBounds = saved.copy();
        outOfBounds.getList("items", 10).getCompound(0).putInt("slot", 9);
        assertThrows(IllegalArgumentException.class, () -> restored.load(outOfBounds, registries()));
        assertEquals(saved, restored.save(registries()));
    }
    @Test void ordinaryRemovalVoidsPendingInventoryAndCannotRunTwice() {
        var pool = new EnderGarbageItemPool();
        var bin = runtime(pool);
        bin.setItem(0, named("unprocessed", 9));
        var stale = bin.itemHandler();
        bin.removeWithoutRecovery();
        bin.removeWithoutRecovery();
        assertEquals(0, pool.getSlots());
        assertTrue(bin.isEmpty());
        assertEquals(2, stale.insertItem(0, named("unprocessed", 2), false).getCount());
        assertFalse(bin.stillValid(null));
        assertEquals(0, bin.tick(50));
    }

    @Test void explosionRecoversOnlySelectedSlotsOnceAndVoidsTheRest() {
        var pool = new EnderGarbageItemPool();
        var bin = runtime(pool);
        for (int slot = 0; slot < 9; slot++) bin.setItem(slot, named("explosion", 1));
        AtomicInteger dice = new AtomicInteger();
        bin.onExploded(() -> dice.getAndIncrement() % 3);
        assertEquals(9, dice.get());
        assertTrue(bin.isEmpty());
        assertEquals(6, pool.getQuantityInSlot(0));
        bin.onExploded(() -> { fail("duplicate explosion rolled again"); return 1; });
        bin.removeWithoutRecovery();
        assertEquals(6, pool.getQuantityInSlot(0));
    }

}
