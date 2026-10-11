package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.gt6modern.core.machine.storage.MassStorageState;
import org.junit.jupiter.api.Test;

class CatalogMassStorageSchedulingTest {

    private static final Runnable NO_CHANGED = () -> {};

    private static ItemStack stone(int count) {
        return new ItemStack(Items.STONE, count);
    }

    private static int totalIn(ItemStackHandler handler) {
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
        }
        return total;
    }

    @Test
    void modeZeroSealedInactiveNeverResolve() {
        AtomicBoolean active = new AtomicBoolean(true);
        AtomicInteger queries = new AtomicInteger();
        Supplier<IItemHandler> supplier = () -> {
            queries.incrementAndGet();
            return null;
        };
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, NO_CHANGED, active::get, supplier);
        runtime.insert(stone(3), false);

        for (long t = 1; t <= 200; t++) {
            assertEquals(0, runtime.tick(t));
        }

        runtime.setMode(MassStorageState.MODE_SEALED | MassStorageState.MODE_AUTO_OUTPUT);
        runtime.tick(201);
        runtime.tick(300);

        active.set(false);
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);
        runtime.tick(301);
        runtime.tick(400);

        assertEquals(0, queries.get());

        active.set(true);
        runtime.tick(401);
        assertEquals(1, queries.get());
    }

    @Test
    void missingTargetAdvancesCadenceAndDirtyRetries() {
        AtomicInteger queries = new AtomicInteger();
        Supplier<IItemHandler> supplier = () -> {
            queries.incrementAndGet();
            return null;
        };
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, NO_CHANGED, () -> true, supplier);
        runtime.insert(stone(3), false);
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);

        runtime.tick(1);
        assertEquals(1, queries.get());
        for (long t = 2; t <= 99; t++) {
            assertEquals(0, runtime.tick(t));
        }
        assertEquals(1, queries.get());

        runtime.tick(100);
        assertEquals(2, queries.get());

        runtime.adjacentInventoryChanged(net.minecraft.core.Direction.DOWN);
        runtime.tick(101);
        assertEquals(3, queries.get());

        runtime.insert(stone(1), false);
        runtime.tick(102);
        assertEquals(4, queries.get());

        assertEquals(4, runtime.wholeCount());
    }

    @Test
    void emptyOrNoOverflowBudgetNeverResolve() {
        AtomicInteger queries = new AtomicInteger();
        Supplier<IItemHandler> supplier = () -> {
            queries.incrementAndGet();
            return null;
        };

        CatalogMassStorageRuntime empty = new CatalogMassStorageRuntime(10, NO_CHANGED, () -> true, supplier);
        empty.setMode(MassStorageState.MODE_AUTO_OUTPUT);
        assertEquals(0, empty.tick(1));
        assertEquals(0, empty.tick(100));
        assertEquals(0, queries.get());

        CatalogMassStorageRuntime full = new CatalogMassStorageRuntime(10, NO_CHANGED, () -> true, supplier);
        full.insert(stone(10), false);
        full.setMode(MassStorageState.MODE_OVERFLOW);
        assertEquals(0, full.tick(1));
        assertEquals(0, full.tick(100));
        assertEquals(0, queries.get());
    }

    @Test
    void acceptedTransferRetriesNextTick() {
        AtomicInteger queries = new AtomicInteger();
        ItemStackHandler destination = new ItemStackHandler(2);
        Supplier<IItemHandler> supplier = () -> {
            queries.incrementAndGet();
            return destination;
        };
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(1000, NO_CHANGED, () -> true, supplier);
        runtime.insert(stone(128), false);
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);

        assertEquals(64, runtime.tick(1));
        assertEquals(64, runtime.wholeCount());
        assertEquals(1, queries.get());

        assertEquals(64, runtime.tick(2));
        assertEquals(0, runtime.wholeCount());
        assertEquals(2, queries.get());

        assertEquals(0, runtime.tick(3));
        for (long t = 4; t <= 100; t++) {
            assertEquals(0, runtime.tick(t));
        }
        assertEquals(2, queries.get());

        assertEquals(128, totalIn(destination));
    }

    @Test
    void compatibleDirectTickSharesGate() {
        AtomicInteger queries = new AtomicInteger();
        Supplier<IItemHandler> supplier = () -> {
            queries.incrementAndGet();
            return null;
        };
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, NO_CHANGED, () -> true, supplier);
        runtime.insert(stone(3), false);
        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);

        assertEquals(0, runtime.tick(1, (IItemHandler) null));
        assertEquals(0, queries.get());

        assertEquals(0, runtime.tick(2));
        assertEquals(0, queries.get());

        assertEquals(0, runtime.tick(100));
        assertEquals(1, queries.get());

        AtomicInteger directQueries = new AtomicInteger();
        Supplier<IItemHandler> directSupplier = () -> {
            directQueries.incrementAndGet();
            return null;
        };
        CatalogMassStorageRuntime direct =
                new CatalogMassStorageRuntime(10, NO_CHANGED, () -> true, directSupplier);
        direct.insert(stone(1), false);
        direct.setMode(MassStorageState.MODE_AUTO_OUTPUT);
        ItemStackHandler destination = new ItemStackHandler(1);

        assertEquals(1, direct.tick(1, destination));
        assertEquals(0, directQueries.get());
        assertEquals(1, totalIn(destination));
    }
}
