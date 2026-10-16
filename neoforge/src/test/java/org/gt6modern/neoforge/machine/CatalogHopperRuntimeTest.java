// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import net.neoforged.neoforge.items.ItemStackHandler;

import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

class CatalogHopperRuntimeTest {

    private static RegistryAccess provider() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static ItemStack namedDiamond(int count) {
        ItemStack stack = new ItemStack(Items.DIAMOND, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("hopper-test"));
        CompoundTag custom = new CompoundTag();
        custom.putString("probe", "kept");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        return stack;
    }

    @Test
    void normalHandlerFlow() {
        AtomicReference<Direction> facing = new AtomicReference<>(Direction.NORTH);
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogHopperRuntime runtime =
                new CatalogHopperRuntime(false, 4, () -> {}, p -> true, facing::get, active::get);

        var north = runtime.itemHandler(Direction.NORTH);
        assertEquals(1, north.insertItem(0, new ItemStack(Items.DIAMOND, 1), false).getCount());

        facing.set(Direction.EAST);
        assertTrue(north.insertItem(0, new ItemStack(Items.DIAMOND, 1), true).isEmpty());

        ItemStack offer = namedDiamond(5);
        ItemStack simRemainder = runtime.itemHandler(Direction.NORTH).insertItem(0, offer, true);
        assertTrue(simRemainder.isEmpty());
        assertTrue(runtime.getItem(0).isEmpty());
        assertEquals(5, offer.getCount());

        ItemStack execRemainder = runtime.itemHandler(Direction.NORTH).insertItem(0, offer, false);
        assertTrue(execRemainder.isEmpty());
        assertEquals(5, runtime.getItem(0).getCount());
        assertEquals(5, offer.getCount());

        ItemStack capRead = north.getStackInSlot(0);
        capRead.setCount(1);
        assertEquals(5, runtime.getItem(0).getCount());

        ItemStack simExtract = runtime.itemHandler(Direction.NORTH).extractItem(0, 2, true);
        assertEquals(2, simExtract.getCount());
        assertTrue(simExtract.has(DataComponents.CUSTOM_NAME));
        assertTrue(simExtract.has(DataComponents.CUSTOM_DATA));
        assertEquals(5, runtime.getItem(0).getCount());

        ItemStack execExtract = runtime.itemHandler(Direction.NORTH).extractItem(0, 2, false);
        assertEquals(2, execExtract.getCount());
        assertEquals(3, runtime.getItem(0).getCount());
    }

    @Test
    void queueViewSlotBypassAndFailClosed() {
        AtomicReference<Direction> facing = new AtomicReference<>(Direction.NORTH);
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogHopperRuntime runtime =
                new CatalogHopperRuntime(true, 4, () -> {}, p -> true, facing::get, active::get);

        var north = runtime.itemHandler(Direction.NORTH);
        assertEquals(2, north.getSlots());
        assertEquals(1, north.insertItem(1, new ItemStack(Items.STONE, 1), false).getCount());
        assertTrue(north.insertItem(0, new ItemStack(Items.STONE, 2), false).isEmpty());
        assertEquals(2, runtime.getItem(0).getCount());

        runtime.setItem(3, new ItemStack(Items.IRON_INGOT, 3));
        assertTrue(north.extractItem(1, 1, false).isEmpty());

        var down = runtime.itemHandler(Direction.DOWN);
        ItemStack simDown = down.extractItem(1, 3, true);
        assertEquals(3, simDown.getCount());
        var internal = runtime.internalItemHandler();
        assertEquals(1, internal.extractItem(3, 1, false).getCount());
        assertTrue(internal.insertItem(3, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty());
        assertEquals(3, runtime.getItem(3).getCount());

        active.set(false);
        assertTrue(down.getStackInSlot(1).isEmpty());
        assertTrue(down.insertItem(1, new ItemStack(Items.IRON_INGOT, 1), false).getCount() == 1);
        assertTrue(down.extractItem(1, 1, false).isEmpty());
        assertEquals(3, runtime.getItem(3).getCount());
    }

    @Test
    void lowerModePreserveAndCorruptReject() {
        AtomicReference<Direction> facing = new AtomicReference<>(Direction.NORTH);
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogHopperRuntime runtime =
                new CatalogHopperRuntime(false, 4, () -> {}, p -> true, facing::get, active::get);

        runtime.setItem(0, new ItemStack(Items.DIAMOND, 64));
        runtime.setMode(3);
        assertEquals(3, runtime.policy().mode());
        assertEquals(63, runtime.getMaxStackSize());
        assertEquals(64, runtime.getItem(0).getCount());

        CompoundTag saved = runtime.save(provider());
        CatalogHopperRuntime loaded =
                new CatalogHopperRuntime(false, 4, () -> {}, p -> true, facing::get, active::get);
        loaded.load(saved.copy(), provider());
        assertEquals(3, loaded.policy().mode());
        assertEquals(64, loaded.getItem(0).getCount());

        CompoundTag bad = saved.copy();
        bad.putInt("mode", 65);

        CatalogHopperRuntime target =
                new CatalogHopperRuntime(false, 4, () -> {}, p -> true, facing::get, active::get);
        target.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        CompoundTag before = target.save(provider());
        assertThrows(IllegalArgumentException.class, () -> target.load(bad, provider()));
        assertEquals(before, target.save(provider()));
    }

    @Test
    void normalCompactionKeepsComponentIdentity() {
        CatalogHopperRuntime runtime = new CatalogHopperRuntime(false, 4, () -> {
        }, p -> true, () -> Direction.NORTH, () -> true);

        ItemStack a = namedDiamond(30);
        a.set(DataComponents.CUSTOM_NAME, Component.literal("A"));
        ItemStack b = namedDiamond(20);
        b.set(DataComponents.CUSTOM_NAME, Component.literal("B"));

        runtime.setItem(0, a);
        runtime.setItem(1, b);
        runtime.setItem(3, a.copyWithCount(40));

        runtime.setMode(3);
        runtime.compact();

        ItemStack slot0 = runtime.getItem(0);
        assertEquals(64, slot0.getCount());
        assertEquals(Component.literal("A"), slot0.get(DataComponents.CUSTOM_NAME));

        ItemStack slot1 = runtime.getItem(1);
        assertEquals(20, slot1.getCount());
        assertEquals(Component.literal("B"), slot1.get(DataComponents.CUSTOM_NAME));

        ItemStack slot2 = runtime.getItem(2);
        assertEquals(6, slot2.getCount());
        assertEquals(Component.literal("A"), slot2.get(DataComponents.CUSTOM_NAME));

        assertTrue(runtime.getItem(3).isEmpty());

        int total = 0;
        for (int i = 0; i < 4; i++) {
            total += runtime.getItem(i).getCount();
        }
        assertEquals(90, total);
    }

    @Test
    void queueCompactionPreservesOrderAndOverLimitCounts() {
        CatalogHopperRuntime runtime = new CatalogHopperRuntime(true, 4, () -> {
        }, p -> true, () -> Direction.NORTH, () -> true);

        ItemStack a = namedDiamond(1);
        a.set(DataComponents.CUSTOM_NAME, Component.literal("oldA"));
        ItemStack b = namedDiamond(1);
        b.set(DataComponents.CUSTOM_NAME, Component.literal("B"));

        runtime.setItem(2, a);
        runtime.setItem(0, b);

        runtime.compact();

        assertEquals(Component.literal("oldA"), runtime.getItem(3).get(DataComponents.CUSTOM_NAME));
        assertEquals(Component.literal("B"), runtime.getItem(2).get(DataComponents.CUSTOM_NAME));

        runtime.removeItem(3, 1);
        runtime.compact();

        assertEquals(Component.literal("B"), runtime.getItem(3).get(DataComponents.CUSTOM_NAME));
        assertTrue(runtime.getItem(2).isEmpty());

        CatalogHopperRuntime limited = new CatalogHopperRuntime(true, 4, () -> {
        }, p -> true, () -> Direction.NORTH, () -> true);
        limited.setItem(0, new ItemStack(Items.DIAMOND, 64));
        limited.setMode(8);
        limited.compact();

        assertEquals(0, limited.getItem(0).getCount());
        assertEquals(0, limited.getItem(1).getCount());
        assertEquals(0, limited.getItem(2).getCount());
        assertEquals(64, limited.getItem(3).getCount());

        int total = 0;
        for (int i = 0; i < 4; i++) {
            total += limited.getItem(i).getCount();
        }
        assertEquals(64, total);

        assertEquals(0, limited.itemHandler(Direction.UP).insertItem(0, new ItemStack(Items.DIAMOND, 1), false).getCount());
        assertEquals(1, limited.getItem(0).getCount());
        assertEquals(64, limited.getItem(3).getCount());
        assertEquals(65, limited.getItem(0).getCount() + limited.getItem(1).getCount() + limited.getItem(2).getCount() + limited.getItem(3).getCount());
    }

    @Test
    void minimumBatchIsPerDestinationSlot() {
        ItemStackHandler source = new ItemStackHandler(1);
        source.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 16));
        ItemStackHandler destination = new ItemStackHandler(2);
        destination.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 56));
        destination.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 56));
        assertEquals(0, HopperItemTransfer.moveAtLeast(source, 0, destination, 16, 16));
        assertEquals(16, source.getStackInSlot(0).getCount());
        destination.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 48));
        assertEquals(16, HopperItemTransfer.moveAtLeast(source, 0, destination, 16, 16));
        assertTrue(source.getStackInSlot(0).isEmpty());
        assertEquals(56, destination.getStackInSlot(0).getCount());
        assertEquals(64, destination.getStackInSlot(1).getCount());
    }

    @Test
    void rollbackRestoresOverLimitQueueSource() {
        ItemStackHandler destination = new ItemStackHandler(1);
        ItemStackHandler reserve = new ItemStackHandler(1);
        reserve.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 63));
        AtomicBoolean armed = new AtomicBoolean(false);
        CatalogHopperRuntime runtime = new CatalogHopperRuntime(true, 4, () -> {
            if (armed.compareAndSet(true, false)) {
                ItemStack rem = reserve.extractItem(0, 63, false);
                assertTrue(reserve.getStackInSlot(0).isEmpty());
                destination.insertItem(0, rem, false);
            }
        }, p -> true, () -> Direction.NORTH, () -> true);
        runtime.setItem(3, new ItemStack(Items.IRON_INGOT, 64));
        runtime.setMode(8);
        armed.set(true);
        assertEquals(1, HopperItemTransfer.moveAtLeast(runtime.internalItemHandler(), 3, destination, 1, 8));
        assertEquals(63, runtime.getItem(3).getCount());
        assertEquals(64, destination.getStackInSlot(0).getCount());
        assertTrue(reserve.getStackInSlot(0).isEmpty());
        assertEquals(127, runtime.getItem(3).getCount() + destination.getStackInSlot(0).getCount());
    }

    @Test
    void freshNormalIdleAndDirtyTriggerScheduling() {
        AtomicInteger calls = new AtomicInteger();
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogHopperRuntime h = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.UP, active::get);

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(0, calls.get());

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(1, calls.get());

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(1, calls.get());

        h.blockUpdated();
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(2, calls.get());

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(2, calls.get());

        h.adjacentInventoryChanged(Direction.UP);
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(3, calls.get());
    }

    @Test
    void queueCompactsUnderLockWhileNormalDoesNot() {
        AtomicInteger callbacks = new AtomicInteger();
        AtomicBoolean active = new AtomicBoolean(true);

        CatalogHopperRuntime queue = new CatalogHopperRuntime(true, 4, () -> {}, p -> true, () -> Direction.UP, active::get);
        queue.setItem(0, new ItemStack(Items.STONE, 7));
        assertEquals(21, queue.tick(true, false, () -> { callbacks.incrementAndGet(); return 0; }));
        assertEquals(0, callbacks.get());
        assertEquals(7, queue.getItem(3).getCount());
        assertTrue(queue.getItem(0).isEmpty());

        CatalogHopperRuntime normal = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.UP, active::get);
        normal.setItem(3, new ItemStack(Items.STONE, 7));
        assertEquals(0, normal.tick(true, false, () -> 0));
        assertEquals(7, normal.getItem(3).getCount());
        assertTrue(normal.getItem(0).isEmpty());
    }

    @Test
    void compactionDoesNotResetCooldownAndInactiveSkipKeepsFlag() {
        AtomicInteger calls = new AtomicInteger();
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogHopperRuntime h = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.UP, active::get);

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 3; }));
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 3; }));
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 3; }));
        assertEquals(0, calls.get());

        h.setItem(3, new ItemStack(Items.STONE, 7));
        assertEquals(7, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(1, calls.get());
        assertEquals(7, h.getItem(0).getCount());
        assertTrue(h.getItem(3).isEmpty());

        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(1, calls.get());

        h.blockUpdated();
        active.set(false);
        assertEquals(0, h.tick(false, false, () -> { calls.incrementAndGet(); return 0; }));
        assertEquals(1, calls.get());

        active.set(true);
        h.tick(false, false, () -> { calls.incrementAndGet(); return 0; });
        assertEquals(2, calls.get());
    }

@Test
void exportToNormalModeTransfersOrdinarySlotsWithExactBudgetAndPrefilled() {
    CatalogHopperRuntime runtime = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    runtime.setMode(8);
    runtime.setItem(0, new ItemStack(Items.STONE, 1));
    runtime.setItem(1, new ItemStack(Items.IRON_INGOT, 24));
    ItemStackHandler target = new ItemStackHandler(4);
    assertEquals(24, HopperItemTransfer.exportTo(runtime, target));
    assertEquals(1, runtime.getItem(0).getCount());
    assertEquals(Items.STONE, runtime.getItem(0).getItem());
    assertTrue(runtime.getItem(1).isEmpty());
    assertEquals(24, target.getStackInSlot(0).getCount());
    assertEquals(Items.IRON_INGOT, target.getStackInSlot(0).getItem());

    CatalogHopperRuntime exact = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    exact.setMode(8);
    exact.toggleExactMode();
    exact.setItem(0, new ItemStack(Items.IRON_INGOT, 24));
    ItemStackHandler exactTarget = new ItemStackHandler(4);
    assertEquals(8, HopperItemTransfer.exportTo(exact, exactTarget));
    assertEquals(8, exactTarget.getStackInSlot(0).getCount());
    assertEquals(16, exact.getItem(0).getCount());
}

@Test
void exportToQueueLastSlotAndRespectsDestinationLimits() {
    CatalogHopperRuntime queue = new CatalogHopperRuntime(true, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    queue.setMode(5);
    queue.setItem(0, new ItemStack(Items.STONE, 20));
    queue.setItem(3, new ItemStack(Items.DIAMOND, 7));
    ItemStackHandler queueTarget = new ItemStackHandler(4);
    assertEquals(5, HopperItemTransfer.exportTo(queue, queueTarget));
    assertEquals(20, queue.getItem(0).getCount());
    assertEquals(2, queue.getItem(3).getCount());

    CatalogHopperRuntime normal = new CatalogHopperRuntime(false, 2, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    normal.setMode(0);
    normal.setItem(0, new ItemStack(Items.STONE, 6));
    normal.setItem(1, new ItemStack(Items.DIAMOND, 9));
    ItemStackHandler partial = new ItemStackHandler(1);
    partial.setStackInSlot(0, new ItemStack(Items.DIAMOND, 55));
    assertEquals(9, HopperItemTransfer.exportTo(normal, partial));
    assertEquals(64, partial.getStackInSlot(0).getCount());
    assertEquals(Items.DIAMOND, partial.getStackInSlot(0).getItem());
    assertEquals(6, normal.getItem(0).getCount());
    assertTrue(normal.getItem(1).isEmpty());
}

@Test
void exportToQueueHopperRespectsDestinationTotalLimit() {
    net.minecraft.core.component.DataComponentPatch named = net.minecraft.core.component.DataComponentPatch.builder()
            .set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("named"))
            .build();

    // Subcase 1: queue mode 1, dest slot0 already holds 1 same-component STONE -> skip to slot1
    CatalogHopperRuntime queue = new CatalogHopperRuntime(true, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    queue.setMode(1);
    ItemStack namedSource = new ItemStack(Items.STONE, 2);
    namedSource.applyComponents(named);
    queue.setItem(3, namedSource);
    ItemStackHandler queueTarget = new ItemStackHandler(2);
    ItemStack existing = new ItemStack(Items.STONE, 1);
    existing.applyComponents(named);
    queueTarget.setStackInSlot(0, existing);
    assertEquals(1, HopperItemTransfer.exportTo(queue, queueTarget));
    assertEquals(1, queueTarget.getStackInSlot(0).getCount());
    assertEquals(1, queueTarget.getStackInSlot(1).getCount());
    assertEquals(1, queue.getItem(3).getCount());
    assertEquals(3, queueTarget.getStackInSlot(0).getCount() + queueTarget.getStackInSlot(1).getCount() + queue.getItem(3).getCount());

    // Subcase 2: queue mode 5, source 8 named STONE, dest slot0 holds 4 -> fill to 5 then rest in slot1
    CatalogHopperRuntime queue5 = new CatalogHopperRuntime(true, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    queue5.setMode(5);
    ItemStack namedSource8 = new ItemStack(Items.STONE, 8);
    namedSource8.applyComponents(named);
    queue5.setItem(3, namedSource8);
    ItemStackHandler queueTarget5 = new ItemStackHandler(2);
    ItemStack existing4 = new ItemStack(Items.STONE, 4);
    existing4.applyComponents(named);
    queueTarget5.setStackInSlot(0, existing4);
    assertEquals(5, HopperItemTransfer.exportTo(queue5, queueTarget5));
    assertEquals(5, queueTarget5.getStackInSlot(0).getCount());
    assertEquals(4, queueTarget5.getStackInSlot(1).getCount());
    assertEquals(3, queue5.getItem(3).getCount());
    assertEquals(12, queueTarget5.getStackInSlot(0).getCount() + queueTarget5.getStackInSlot(1).getCount() + queue5.getItem(3).getCount());

    // Subcase 3: ordinary mode 1 must NOT apply queue total cap
    CatalogHopperRuntime ordinary = new CatalogHopperRuntime(false, 4, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    ordinary.setMode(1);
    ordinary.setItem(0, new ItemStack(Items.STONE, 2));
    ItemStackHandler ordinaryTarget = new ItemStackHandler(2);
    ordinaryTarget.setStackInSlot(0, new ItemStack(Items.STONE, 1));
    assertEquals(2, HopperItemTransfer.exportTo(ordinary, ordinaryTarget));
    assertEquals(3, ordinaryTarget.getStackInSlot(0).getCount());
    assertEquals(Items.STONE, ordinaryTarget.getStackInSlot(0).getItem());
    assertTrue(ItemStack.isSameItemSameComponents(queue.getItem(3), queueTarget.getStackInSlot(0)));
    assertTrue(ItemStack.isSameItemSameComponents(queue.getItem(3), queueTarget.getStackInSlot(1)));
    assertTrue(ItemStack.isSameItemSameComponents(queue5.getItem(3), queueTarget5.getStackInSlot(0)));
    assertTrue(ItemStack.isSameItemSameComponents(queue5.getItem(3), queueTarget5.getStackInSlot(1)));
}

@Test
void compactionUsesSourcePerMoveCapUntilQueueFixedPoint() {
    ItemStack prototype = new ItemStack(Items.STONE);
    prototype.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("compact"));

    // Case A: source per-move cap 8 permits final last-slot total 16.
    CatalogHopperRuntime rtA = new CatalogHopperRuntime(true, 2, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    rtA.setItem(0, prototype.copyWithCount(8));
    rtA.setItem(1, prototype.copyWithCount(8));
    rtA.setMode(8);
    assertEquals(8, rtA.compact());
    assertTrue(rtA.getItem(0).isEmpty());
    assertEquals(16, rtA.getItem(1).getCount());
    assertTrue(ItemStack.isSameItemSameComponents(rtA.getItem(1), prototype.copyWithCount(16)));

    // Case B: cap = 1, slot0 has 64, slot1 has 1 -> moves 63 from slot0 into slot1, slot0 count 1, slot1 count 64.
    CatalogHopperRuntime rtB = new CatalogHopperRuntime(true, 2, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    rtB.setItem(0, prototype.copyWithCount(64));
    rtB.setItem(1, prototype.copyWithCount(1));
    rtB.setMode(1);
    assertEquals(63, rtB.compact());
    assertEquals(1, rtB.getItem(0).getCount());
    assertEquals(64, rtB.getItem(1).getCount());
    assertEquals(65, rtB.getItem(0).getCount() + rtB.getItem(1).getCount());
    assertTrue(ItemStack.isSameItemSameComponents(rtB.getItem(0), prototype.copyWithCount(1)));
    assertTrue(ItemStack.isSameItemSameComponents(rtB.getItem(1), prototype.copyWithCount(64)));

    // Case C: ordinary (false), cap = 40, slot0 has 39, slot1 has 39 -> moves 25 from slot1 into slot0.
    CatalogHopperRuntime rtC = new CatalogHopperRuntime(false, 2, () -> {}, p -> true, () -> Direction.DOWN, () -> true);
    rtC.setItem(0, prototype.copyWithCount(39));
    rtC.setItem(1, prototype.copyWithCount(39));
    rtC.setMode(40);
    assertEquals(25, rtC.compact());
    assertEquals(64, rtC.getItem(0).getCount());
    assertEquals(14, rtC.getItem(1).getCount());
    assertEquals(78, rtC.getItem(0).getCount() + rtC.getItem(1).getCount());
    assertTrue(ItemStack.isSameItemSameComponents(rtC.getItem(0), prototype.copyWithCount(64)));
    assertTrue(ItemStack.isSameItemSameComponents(rtC.getItem(1), prototype.copyWithCount(14)));

    // Ordinary mode: already >= threshold, compact() must be a no-op.
    assertEquals(0, rtC.compact());
}


    @Test void maximum36SlotsExplosionConsumesEmptyDrawsAndPoolsOnce() {
        for (boolean queue : new boolean[] {false, true}) {
            var runtime = new CatalogHopperRuntime(queue, 36, () -> {}, p -> true, () -> Direction.UP, () -> true);
            var pool = new EnderGarbageItemPool(); var actual = net.minecraft.util.RandomSource.create(145146);
            var expected = net.minecraft.util.RandomSource.create(145146); int pooled = 0, survived = 0;
            var survivors = new java.util.ArrayList<ItemStack>();
            for (int slot = 0; slot < 36; slot++) {
                int draw = expected.nextInt(3);
                if (slot % 3 == 1) continue;
                var stack = namedDiamond(slot + 1); stack.set(DataComponents.CUSTOM_NAME, Component.literal("slot-" + slot)); runtime.setItem(slot, stack);
                if (draw != 0) pooled += stack.getCount(); else { survived += stack.getCount(); survivors.add(stack); }
            }
            runtime.applyExplosionLoss(actual, pool); assertEquals(expected.nextLong(), actual.nextLong(), "empty slots must still consume RNG");
            int amount = 0; for (int slot = 0; slot < pool.getSlots(); slot++) amount += pool.getQuantityInSlot(slot); assertEquals(pooled, amount);
            var drops = runtime.takeContentsForRemoval(); assertEquals(survived, drops.stream().mapToInt(ItemStack::getCount).sum()); assertEquals(survivors.size(), drops.size());
            for (int i = 0; i < survivors.size(); i++) assertTrue(ItemStack.matches(survivors.get(i), drops.get(i)));
            var before = pool.save(new CompoundTag(), provider()); var replay = net.minecraft.util.RandomSource.create(77); var control = net.minecraft.util.RandomSource.create(77);
            runtime.applyExplosionLoss(replay, pool); assertEquals(control.nextLong(), replay.nextLong()); assertEquals(before, pool.save(new CompoundTag(), provider())); assertTrue(runtime.takeContentsForRemoval().isEmpty());
        }
    }

    @Test void maximum36SlotRoundTripRetainsComponentsAndLoweredModeOverflow() {
        for (boolean queue : new boolean[] {false, true}) {
            var runtime = new CatalogHopperRuntime(queue, 36, () -> {}, p -> true, () -> Direction.UP, () -> true);
            for (int slot = 0; slot < 36; slot++) { var stack = namedDiamond(64); stack.set(DataComponents.CUSTOM_NAME, Component.literal("saved-" + slot)); runtime.setItem(slot, stack); }
            runtime.setMode(7); if (!queue) runtime.toggleExactMode(); var saved = runtime.save(provider());
            var loaded = new CatalogHopperRuntime(queue, 36, () -> {}, p -> true, () -> Direction.UP, () -> true); loaded.load(saved, provider());
            assertEquals(saved, loaded.save(provider())); assertEquals(queue ? 2 : 36, loaded.itemHandler(Direction.NORTH).getSlots());
            for (int slot = 0; slot < 36; slot++) assertTrue(ItemStack.matches(runtime.getItem(slot), loaded.getItem(slot)));
        }
    }
}
