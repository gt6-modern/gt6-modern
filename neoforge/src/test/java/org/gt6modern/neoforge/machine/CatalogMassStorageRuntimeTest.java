// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;

class CatalogMassStorageRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void arbitraryComponentsAndSimulation() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, dirty::incrementAndGet, () -> true);

        ItemStack diamond = new ItemStack(Items.DIAMOND, 4);
        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("A"));

        var emptyTag = runtime.save(REGISTRIES);
        assertEquals(0, dirty.get());
        assertEquals(ItemStack.EMPTY, runtime.insert(diamond, true));
        assertEquals(emptyTag, runtime.save(REGISTRIES));
        assertEquals(0, dirty.get());
        assertEquals(ItemStack.EMPTY, runtime.insert(diamond, false));

        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("B"));
        assertFalse(runtime.filterStack().isEmpty());
        assertEquals(Component.literal("A"), runtime.filterStack().get(DataComponents.CUSTOM_NAME));

        assertEquals(1, runtime.insert(new ItemStack(Items.DIAMOND, 1), false).getCount());

        var filledTag = runtime.save(REGISTRIES);
        ItemStack simulated = runtime.extract(4, true);
        assertEquals(4, simulated.getCount());
        assertEquals(Component.literal("A"), simulated.get(DataComponents.CUSTOM_NAME));
        assertEquals(filledTag, runtime.save(REGISTRIES));

        assertEquals(4, runtime.extract(4, false).getCount());
        assertEquals(0, runtime.wholeCount());
        assertFalse(runtime.filterStack().isEmpty());
        assertEquals(0, runtime.mode());

        runtime.setMode(MassStorageState.MODE_RESET_FILTER);
        assertTrue(runtime.filterStack().isEmpty());
    }

@Test
void sidesAndSealed() {
    var runtime = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
    runtime.insert(new ItemStack(Items.STONE, 4), false);

    var down = runtime.itemHandler(net.minecraft.core.Direction.DOWN);
    var up = runtime.itemHandler(net.minecraft.core.Direction.UP);

    runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);
    assertEquals(1, down.insertItem(0, new ItemStack(Items.STONE, 1), false).getCount());
    assertEquals(0, up.insertItem(0, new ItemStack(Items.STONE, 1), false).getCount());
    assertEquals(5, runtime.wholeCount());

    runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_SEALED);
    assertTrue(down.extractItem(1, 1, false).isEmpty());
    assertEquals(1, up.insertItem(0, new ItemStack(Items.STONE, 1), false).getCount());
    assertEquals(0, runtime.normalize());

    assertTrue(down.getStackInSlot(0).isEmpty());
    assertEquals(5, down.getStackInSlot(1).getCount());

    assertThrows(IndexOutOfBoundsException.class, () -> down.getStackInSlot(-1));
    assertThrows(IndexOutOfBoundsException.class, () -> down.getStackInSlot(2));
}
    @Test
    public void materialFractionsPreserveUnits() {
        long u = org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE;
        org.gt6modern.core.material.MaterialId copper = org.gt6modern.core.material.MaterialId.gt6Modern("copper");
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        net.minecraft.world.item.ItemStack dust = org.gt6modern.neoforge.item.MaterialFormStacks.create(copper, "dust", 1);
        net.minecraft.world.item.ItemStack tiny = org.gt6modern.neoforge.item.MaterialFormStacks.create(copper, "dust_tiny", 1);
        net.minecraft.world.item.ItemStack small = org.gt6modern.neoforge.item.MaterialFormStacks.create(copper, "dust_small", 1);

        assertTrue(runtime.insert(dust, false).isEmpty());
        assertTrue(runtime.insert(tiny, false).isEmpty());
        assertEquals(1, runtime.wholeCount());
        assertEquals(u / 9, runtime.partialUnits());

        assertTrue(runtime.insert(small, false).isEmpty());
        assertEquals(u * 13 / 36, runtime.partialUnits());

        net.minecraft.world.item.ItemStack extracted = runtime.extract(1, false);
        assertEquals(1, extracted.getCount());
        assertTrue(net.minecraft.world.item.ItemStack.isSameItemSameComponents(dust, extracted));
        assertEquals(0, runtime.wholeCount());
        assertEquals(u * 13 / 36, runtime.partialUnits());

        net.minecraft.nbt.CompoundTag saved = runtime.save(REGISTRIES);
        CatalogMassStorageRuntime fresh = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        fresh.load(saved, REGISTRIES);
        assertEquals(saved, fresh.save(REGISTRIES));
        assertTrue(net.minecraft.world.item.ItemStack.isSameItemSameComponents(dust, fresh.filterStack()));

        net.minecraft.world.item.ItemStack before = fresh.filterStack().copy();
        long partialBefore = fresh.partialUnits();
        assertTrue(fresh.insert(tiny.copyWithCount(8), true).isEmpty());
        assertEquals(partialBefore, fresh.partialUnits());
        assertTrue(net.minecraft.world.item.ItemStack.isSameItemSameComponents(before, fresh.filterStack()));
    }
    @Test
    void outputSimulationAndOverflow() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, dirty::incrementAndGet, () -> true);
        runtime.setMode(MassStorageState.MODE_OVERFLOW);
        assertEquals(ItemStack.EMPTY, runtime.insert(new ItemStack(Items.STONE, 266), false));
        net.neoforged.neoforge.items.ItemStackHandler target = new net.neoforged.neoforge.items.ItemStackHandler(4);
        var before = runtime.save(REGISTRIES);
        int changes = dirty.get();
        assertEquals(256, runtime.outputDownward(target, true));
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(changes, dirty.get());
        for (int slot = 0; slot < 4; slot++) assertTrue(target.getStackInSlot(slot).isEmpty());
        assertEquals(256, runtime.outputDownward(target, false));
        assertEquals(10, runtime.wholeCount());
        int sum = 0;
        for (int slot = 0; slot < 4; slot++) {
            assertEquals(64, target.getStackInSlot(slot).getCount());
            sum += target.getStackInSlot(slot).getCount();
        }
        assertEquals(256, sum);
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_OVERFLOW);
        net.neoforged.neoforge.items.ItemStackHandler fresh = new net.neoforged.neoforge.items.ItemStackHandler(1);
        assertEquals(10, runtime.outputDownward(fresh, false));
        assertEquals(0, runtime.wholeCount());
        runtime.setMode(MassStorageState.MODE_SEALED);
        assertEquals(0, runtime.outputDownward(fresh, false));
    }
    @Test
    void malformedLoadIsAtomic() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogMassStorageRuntime rt = new CatalogMassStorageRuntime(10, dirty::incrementAndGet, () -> true);
        ItemStack diamond4 = new ItemStack(Items.DIAMOND, 4);
        rt.insert(diamond4, false);
        CompoundTag good = rt.save(REGISTRIES);

        int changes = dirty.get();
        CompoundTag schema2 = good.copy();
        schema2.putInt("schema", 2);
        CompoundTag whole267 = good.copy();
        whole267.putInt("whole", 267);
        CompoundTag partialInt = good.copy();
        partialInt.putInt("partial", 1);
        CompoundTag hasFilter2 = good.copy();
        hasFilter2.putByte("has_filter", (byte) 2);
        CompoundTag units1 = good.copy();
        units1.putLong("units", 1L);

        for (CompoundTag bad : java.util.List.of(schema2, whole267, partialInt, hasFilter2, units1)) {
            assertThrows(IllegalArgumentException.class, () -> rt.load(bad.copy(), REGISTRIES));
            assertEquals(good, rt.save(REGISTRIES));
            assertEquals(changes, dirty.get());
        }

    }

    @Test
    void unrepresentableIngotRemainderSurvivesPortable() {
        var u = org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE;
        CatalogMassStorageRuntime rt = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        var copper = org.gt6modern.core.material.MaterialId.gt6Modern("copper");
        ItemStack nugget = org.gt6modern.neoforge.item.MaterialFormStacks.create(copper, "nugget", 1);
        ItemStack chunk = org.gt6modern.neoforge.item.MaterialFormStacks.create(copper, "chunk_gt", 1);
        assertTrue(rt.insert(nugget.copy(), false).isEmpty());
        assertTrue(rt.insert(chunk.copy(), false).isEmpty());
        assertEquals(3, rt.wholeCount());
        assertEquals(u / 36, rt.partialUnits());
        CatalogMassStorageRuntime.Removal removal = rt.takeForRemoval(REGISTRIES);
        assertEquals(3, removal.drops().stream().mapToInt(ItemStack::getCount).sum());
        assertTrue(removal.drops().stream()
                .allMatch(s -> ItemStack.isSameItemSameComponents(s, nugget)));
        CompoundTag portable = removal.portableState();
        assertEquals(0, portable.getInt("whole"));
        assertEquals(u / 36, portable.getLong("partial"));
        assertTrue(portable.getBoolean("has_filter"));
        assertEquals(0, rt.wholeCount());
        assertEquals(0, rt.partialUnits());
        CatalogMassStorageRuntime.Removal empty = rt.takeForRemoval(REGISTRIES);
        assertTrue(empty.drops().isEmpty());
        assertEquals(0, empty.portableState().getLong("partial"));
        CatalogMassStorageRuntime fresh = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        fresh.load(portable, REGISTRIES);
        assertEquals(u / 36, fresh.partialUnits());
        assertTrue(fresh.insert(chunk.copyWithCount(3), false).isEmpty());
        assertEquals(7, fresh.wholeCount());
        assertEquals(0, fresh.partialUnits());
        assertEquals(7, fresh.extract(7, false).getCount());
    }
    @Test
    void sealedWholeContentsRoundTrip() {
        var rt = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        assertEquals(ItemStack.EMPTY, rt.insert(new ItemStack(Items.STONE, 5), false));
        rt.setMode(MassStorageState.MODE_SEALED);
        var removal = rt.takeForRemoval(REGISTRIES);
        assertTrue(removal.drops().isEmpty());
        var tag = removal.portableState();
        assertEquals(5L, tag.getLong("whole"));
        assertEquals(MassStorageState.MODE_SEALED, tag.getInt("mode"));
        assertEquals(0L, rt.wholeCount());
        var second = rt.takeForRemoval(REGISTRIES);
        assertTrue(second.drops().isEmpty());
        assertEquals(0L, second.portableState().getLong("whole"));

        var fresh = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        fresh.load(tag, REGISTRIES);
        assertEquals(5L, fresh.wholeCount());
        fresh.setMode(MassStorageState.MODE_SEALED);
        assertEquals(ItemStack.EMPTY, fresh.extract(5, false));
        fresh.setMode(0);
        assertEquals(5L, fresh.extract(5, false).getCount());
    }

    @Test
    void representableDustRemainderDropsExactly() {
        var u = MaterialAmount.UNITS_PER_WHOLE;
        var copper = MaterialId.gt6Modern("copper");
        var rt = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        var dust = MaterialFormStacks.create(copper, "dust", 1);
        var tiny = MaterialFormStacks.create(copper, "dust_tiny", 1);
        assertEquals(ItemStack.EMPTY, rt.insert(dust, false));
        assertEquals(ItemStack.EMPTY, rt.insert(tiny, false));
        var removal = rt.takeForRemoval(REGISTRIES);
        long total = 0L;
        for (var drop : removal.drops()) {
            total += (long) drop.getCount() * MassStorageForms.describe(drop).orElseThrow().units();
        }
        assertEquals(u + u / 9, total);
        var tag = removal.portableState();
        assertEquals(0L, tag.getLong("partial"));
        assertEquals(0L, tag.getLong("whole"));
        assertEquals(false, tag.getBoolean("has_filter"));
        assertEquals(0L, rt.wholeCount());
        assertEquals(0L, rt.partialUnits());

        var fresh = new CatalogMassStorageRuntime(10, () -> {}, () -> true);
        fresh.load(tag, REGISTRIES);
        assertEquals(0L, fresh.wholeCount());
        assertEquals(0L, fresh.partialUnits());
    }
    @Test
    public void insertEmitsOverflowImmediatelyWithoutAutomaticDrain() {
        AtomicInteger lookups = new AtomicInteger();
        net.neoforged.neoforge.items.ItemStackHandler target =
                new net.neoforged.neoforge.items.ItemStackHandler(4);
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(
                10, () -> {}, () -> true, () -> {
                    lookups.incrementAndGet();
                    return target;
                });
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_OVERFLOW);
        var before = runtime.save(REGISTRIES);
        ItemStack stone = new ItemStack(Items.STONE, 266);

        assertEquals(ItemStack.EMPTY, runtime.insert(stone, true));
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(0, lookups.get());
        for (int i = 0; i < target.getSlots(); i++) {
            assertTrue(target.getStackInSlot(i).isEmpty());
        }

        assertEquals(ItemStack.EMPTY, runtime.insert(stone, false));
        assertEquals(1, lookups.get());
        assertEquals(10, runtime.wholeCount());
        for (int i = 0; i < target.getSlots(); i++) {
            assertEquals(64, target.getStackInSlot(i).getCount());
        }
        assertEquals(MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_OVERFLOW,
                runtime.mode());
    }
}
