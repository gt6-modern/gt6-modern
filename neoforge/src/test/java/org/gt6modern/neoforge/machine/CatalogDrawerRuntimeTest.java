// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.neoforged.neoforge.items.IItemHandler;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.junit.jupiter.api.Test;

class CatalogDrawerRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogDrawerRuntime runtime(AtomicInteger dirty) {
        return new CatalogDrawerRuntime(dirty::incrementAndGet, player -> true, () -> Direction.NORTH, () -> true);
    }

    private static CatalogDrawerRuntime runtime() {
        return runtime(new AtomicInteger());
    }

    @Test
    void all144SlotsSimulateThenExecute() {
        CatalogDrawerRuntime rt = new CatalogDrawerRuntime(() -> {}, p -> true, () -> Direction.NORTH, () -> true);
        ItemStack input = new ItemStack(Items.DIAMOND, 5);
        input.set(DataComponents.MAX_STACK_SIZE, 16);
        for (int i = 0; i < 144; i++) {
            ItemStack rem = rt.itemHandler().insertItem(i, input, true);
            assertTrue(rem.isEmpty());
            assertEquals(0, rt.getItem(i).getCount());
            assertEquals(5, input.getCount());
            rem = rt.itemHandler().insertItem(i, input, false);
            assertTrue(rem.isEmpty());
            assertEquals(5, rt.getItem(i).getCount());
            assertThrows(IllegalArgumentException.class, () -> rt.setItem(0, input.copyWithCount(17)));
        }
    }

    @Test
    void fourMenusShareOneBackingAndConserve() {
        CatalogDrawerRuntime rt = new CatalogDrawerRuntime(() -> {}, p -> true, () -> Direction.NORTH, () -> true);
        for (int c = 0; c < 4; c++) {
            rt.setItem(c * 36, new ItemStack(Items.DIAMOND, c + 1));
        }
        int moved = 0;
        for (int c = 0; c < 4; c++) {
            Inventory newInv = new Inventory(null);
            ChestMenu menu = rt.createMenu(1, newInv, c);
            IItemHandler view = rt.itemHandler(Direction.NORTH);
            assertEquals(c + 1, view.getStackInSlot(c * 36).getCount());
            assertEquals(4, menu.getRowCount());
            assertEquals(72, menu.slots.size());
            ItemStack res = menu.quickMoveStack(null, 0);
            assertEquals(c + 1, res.getCount());
            assertEquals(0, rt.getItem(c * 36).getCount());
            assertFalse(newInv.isEmpty());
            moved += res.getCount();
        }
        assertEquals(10, moved);
    }

    @Test
    void cachedSideReevaluatesModeFacingActive() {
        AtomicReference<Direction> facing = new AtomicReference<>(Direction.NORTH);
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogDrawerRuntime rt = new CatalogDrawerRuntime(() -> {}, p -> true, facing::get, active::get);
        IItemHandler east = rt.itemHandler(Direction.EAST);
        assertEquals(144, east.getSlots());
        active.set(true);
        rt.setSidedAccess(true);
        rt.setItem(0, new ItemStack(Items.DIAMOND, 3));
        rt.setItem(36, new ItemStack(Items.EMERALD, 4));
        assertEquals(3, east.getStackInSlot(0).getCount());
        facing.set(Direction.SOUTH);
        assertEquals(4, east.getStackInSlot(0).getCount());
        assertSame(east, rt.itemHandler(Direction.EAST));
        active.set(false);
        assertTrue(east.getStackInSlot(0).isEmpty());
        assertFalse(east.isItemValid(0, new ItemStack(Items.DIAMOND, 3)));
        for (IItemHandler h : List.of(east, rt.itemHandler(null))) {
            assertTrue(h.extractItem(0, 4, true).isEmpty());
            assertFalse(h.insertItem(0, new ItemStack(Items.DIAMOND, 3), true).isEmpty());
            assertTrue(h.extractItem(0, 4, false).isEmpty());
            assertFalse(h.insertItem(0, new ItemStack(Items.DIAMOND, 3), false).isEmpty());
        }
        assertEquals(3, rt.getItem(0).getCount());
        assertEquals(4, rt.getItem(36).getCount());
    }

    @Test
    void cachedSidesFollowAllSixFacingSourceRows() {
        int[][] rotations = {
            {0, 1, 2, 3, 4, 5}, {0, 1, 2, 3, 4, 5},
            {0, 1, 3, 5, 4, 2}, {0, 1, 5, 3, 2, 4},
            {0, 1, 2, 4, 3, 5}, {0, 1, 4, 2, 5, 3}
        };
        Direction[] directions = {Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST};
        AtomicReference<Direction> facing = new AtomicReference<>(Direction.NORTH);
        CatalogDrawerRuntime rt = new CatalogDrawerRuntime(() -> {}, p -> true, facing::get, () -> true);
        IItemHandler[] cached = new IItemHandler[directions.length];
        for (int side = 0; side < directions.length; side++) cached[side] = rt.itemHandler(directions[side]);
        for (int slot = 0; slot < 144; slot++) {
            ItemStack stack = new ItemStack(Items.DIAMOND);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("slot-" + slot));
            rt.setItem(slot, stack);
        }
        rt.setSidedAccess(true);
        for (int f = 0; f < directions.length; f++) {
            facing.set(directions[f]);
            for (int side = 0; side < directions.length; side++) {
                String context = directions[f] + "/" + directions[side];
                IItemHandler view = cached[side];
                assertSame(view, rt.itemHandler(directions[side]), context);
                int row = rotations[f][side];
                int slots = row == 3 || row == 5 ? 144 : 72;
                assertEquals(slots, view.getSlots(), context);
                for (int slot = 0; slot < slots; slot++) {
                    int global = switch (row) {
                        case 0 -> 72 + slot;
                        case 1, 3, 5 -> slot;
                        case 2 -> slot < 36 ? slot : slot + 36;
                        case 4 -> slot < 36 ? slot + 36 : slot + 72;
                        default -> throw new AssertionError(row);
                    };
                    assertEquals(Component.literal("slot-" + global),
                        view.getStackInSlot(slot).get(DataComponents.CUSTOM_NAME), context + " slot " + slot);
                }
            }
        }
    }

    @Test
    void explosionRollsEverySlotOnceAndDropsOnlyWholeSurvivors() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogDrawerRuntime rt = runtime(dirty);
        for (int slot = 0; slot < 144; slot++) {
            // Include empty slots: the source still rolls those positions.
            if (slot % 4 == 0) continue;
            ItemStack stack = new ItemStack(Items.DIAMOND, 5);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("slot-" + slot));
            rt.setItem(slot, stack);
        }
        RandomSource actual = RandomSource.create(4000185L);
        RandomSource expected = RandomSource.create(4000185L);
        boolean[] survives = new boolean[144];
        int survivingStacks = 0;
        for (int slot = 0; slot < 144; slot++) {
            survives[slot] = expected.nextInt(3) == 0 && slot % 4 != 0;
            if (survives[slot]) survivingStacks++;
        }
        assertTrue(survivingStacks > 0 && survivingStacks < 108);
        int dirtyBefore = dirty.get();
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        rt.applyExplosionLoss(actual, pool);
        assertEquals(dirtyBefore + 1, dirty.get());
        for (int slot = 0; slot < 144; slot++) {
            assertEquals(survives[slot] ? 5 : 0, rt.getItem(slot).getCount(), "slot " + slot);
            if (survives[slot]) assertEquals(Component.literal("slot-" + slot),
                rt.getItem(slot).get(DataComponents.CUSTOM_NAME));
        }
        assertEquals((108 - survivingStacks) * 5, java.util.stream.IntStream.range(0, pool.getSlots())
            .map(slot -> pool.getStackInSlot(slot).getCount()).sum());
        for (int slot = 0; slot < pool.getSlots(); slot++) {
            ItemStack trashed = pool.getStackInSlot(slot);
            int originalSlot = Integer.parseInt(trashed.get(DataComponents.CUSTOM_NAME).getString().substring(5));
            assertFalse(survives[originalSlot]);
            assertEquals(5, trashed.getCount());
        }
        var poolBeforeRepeat = pool.save(new net.minecraft.nbt.CompoundTag(), REGISTRIES);
        assertEquals(expected.nextLong(), actual.nextLong(), "one RNG roll for each source slot");
        rt.applyExplosionLoss(actual, pool);
        assertEquals(dirtyBefore + 1, dirty.get(), "second explosion callback must not trash again");
        assertEquals(poolBeforeRepeat, pool.save(new net.minecraft.nbt.CompoundTag(), REGISTRIES));
        assertEquals(expected.nextLong(), actual.nextLong(), "second explosion callback must not roll again");
        List<ItemStack> drops = rt.takeContentsForRemoval();
        assertEquals(survivingStacks, drops.size());
        assertEquals(survivingStacks * 5, drops.stream().mapToInt(ItemStack::getCount).sum());
        assertTrue(rt.takeContentsForRemoval().isEmpty());
        CatalogDrawerRuntime restored = runtime();
        restored.load(rt.save(REGISTRIES), REGISTRIES);
        assertTrue(restored.isEmpty());

        // Source clears a selected slot even when the existing pool cannot credit it.
        EnderGarbageItemPool saturated = new EnderGarbageItemPool();
        ItemStack saturationStack = new ItemStack(Items.EMERALD, 7);
        assertTrue(saturated.deposit(saturationStack, Integer.MAX_VALUE));
        CatalogDrawerRuntime saturationRuntime = runtime();
        saturationRuntime.setItem(0, saturationStack);
        long selectedSeed = 0;
        while (RandomSource.create(selectedSeed).nextInt(3) == 0) selectedSeed++;
        saturationRuntime.applyExplosionLoss(RandomSource.create(selectedSeed), saturated);
        assertTrue(saturationRuntime.isEmpty());
        assertEquals(Integer.MAX_VALUE, saturated.getQuantityInSlot(0));
    }

    @Test
    void modeAndRemoval() {
        AtomicInteger changed = new AtomicInteger();
        CatalogDrawerRuntime rt = new CatalogDrawerRuntime(changed::incrementAndGet, p -> true, () -> Direction.NORTH, () -> true);
        assertEquals(0, changed.get());
        rt.setSidedAccess(true);
        assertEquals(1, changed.get());
        rt.setSidedAccess(true);
        assertEquals(1, changed.get());
        rt.save(REGISTRIES);
        CatalogDrawerRuntime fresh = new CatalogDrawerRuntime(() -> {}, p -> true, () -> Direction.NORTH, () -> true);
        fresh.load(rt.save(REGISTRIES), REGISTRIES);
        assertTrue(fresh.isSidedAccess());
        rt.setItem(0, new ItemStack(Items.DIAMOND, 3));
        rt.setItem(143, new ItemStack(Items.EMERALD, 7));
        List<ItemStack> drained = rt.takeContentsForRemoval();
        int total = 0;
        for (ItemStack s : drained) {
            total += s.getCount();
        }
        assertEquals(10, total);
        List<ItemStack> again = rt.takeContentsForRemoval();
        assertTrue(again.isEmpty());
    }

    @Test
    void emptyRoundTrips() {
        CatalogDrawerRuntime original = runtime();
        CompoundTag tag = original.save(REGISTRIES);

        CatalogDrawerRuntime restored = runtime();
        restored.load(tag, REGISTRIES);
        assertTrue(restored.isEmpty());
        assertEquals(144, restored.getContainerSize());
    }

    @Test
    void sparseSlotsAndComponentsRoundTripToNewRuntime() {
        CatalogDrawerRuntime original = runtime();
        original.setItem(0, new ItemStack(Items.IRON_INGOT, 10));

        CompoundTag data = new CompoundTag();
        data.putString("payload", "roundtrip");
        ItemStack named = new ItemStack(Items.DIAMOND, 4);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Sparse"));
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        original.setItem(27, named);
        original.setItem(143, new ItemStack(Items.ENDER_PEARL, 7));

        CompoundTag tag = original.save(REGISTRIES);
        CatalogDrawerRuntime restored = runtime();
        restored.load(tag, REGISTRIES);

        assertEquals(10, restored.getItem(0).getCount());
        assertEquals(4, restored.getItem(27).getCount());
        assertEquals(Component.literal("Sparse"), restored.getItem(27).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), restored.getItem(27).get(DataComponents.CUSTOM_DATA));
        assertEquals(7, restored.getItem(143).getCount());
        assertEquals(ItemStack.EMPTY, restored.getItem(1));
    }

    @Test
    void corruptSchemaCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 42);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertThrows(IllegalArgumentException.class, () -> runtime.load(null, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void corruptSizeCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 1);
        bad.putInt("size", 9);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void nonCompoundElementListCannotCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogDrawerRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag stringList = new ListTag();
        stringList.add(StringTag.valueOf("boom"));
        bad.put("Items", stringList);

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void corruptSlotIndexCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 999);
        bad.getList("Items", Tag.TAG_COMPOUND).add(new ItemStack(Items.STONE, 1).save(REGISTRIES, entry));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void lateInvalidAfterValidPrefixCannotPartiallyCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogDrawerRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag items = bad.getList("Items", Tag.TAG_COMPOUND);
        items.add(entry(0, new ItemStack(Items.STONE, 1)));
        // Valid-prefix entry then an out-of-range slot to force late failure.
        CompoundTag lateBad = new CompoundTag();
        lateBad.putInt("Slot", 999);
        items.add(new ItemStack(Items.DIRT, 1).save(REGISTRIES, lateBad));

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(7, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertTrue(runtime.getItem(1).isEmpty());
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void duplicateSlotCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.STONE, 1)));
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.DIRT, 1)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void oversizedStackCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.IRON_INGOT, 65)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void invalidItemCannotPartiallyCommit() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 0);
        entry.putString("id", "gt6modern:not_a_registered_item");
        entry.putInt("count", 1);
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void takeContentsConservesStacksAndClears() {
        CatalogDrawerRuntime runtime = runtime();
        CompoundTag data = new CompoundTag();
        data.putInt("handoff", 7);
        ItemStack diamond = new ItemStack(Items.DIAMOND, 2);
        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("Handoff"));
        diamond.set(DataComponents.CUSTOM_DATA, CustomData.of(data));

        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        runtime.setItem(27, diamond);

        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(2, taken.size());
        assertEquals(5, taken.get(0).getCount());
        assertTrue(taken.get(0).is(Items.IRON_INGOT));
        assertEquals(2, taken.get(1).getCount());
        assertTrue(taken.get(1).is(Items.DIAMOND));
        assertEquals(Component.literal("Handoff"), taken.get(1).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), taken.get(1).get(DataComponents.CUSTOM_DATA));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void repeatedTakeContentsIsEmptyAndLaterSaveIsEmpty() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(5, new ItemStack(Items.GOLD_INGOT, 9));
        runtime.takeContentsForRemoval();

        List<ItemStack> second = runtime.takeContentsForRemoval();
        assertTrue(second.isEmpty());

        CatalogDrawerRuntime restored = runtime();
        restored.load(runtime.save(REGISTRIES), REGISTRIES);
        assertTrue(restored.isEmpty());
    }

    @Test
    void takeContentsTransfersOwnershipWithoutAliasingLiveInventory() {
        CatalogDrawerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(1, taken.size());
        assertEquals(3, taken.get(0).getCount());
        taken.get(0).setCount(1);
        assertTrue(runtime.isEmpty());
    }

    private static CompoundTag validTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("size", 144);
        tag.putBoolean("sided_access", false);
        tag.put("Items", new ListTag());
        return tag;
    }

    private static CompoundTag entry(int slot, ItemStack stack) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", slot);
        return (CompoundTag) stack.save(REGISTRIES, entry);
    }
}
