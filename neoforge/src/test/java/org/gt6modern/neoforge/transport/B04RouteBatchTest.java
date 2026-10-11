// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.BooleanSupplier;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

/**
 * Focused unit coverage for the batch-local source occupancy cursor primitive used by
 * the tick route batch. These drive the real production
 * {@link CatalogItemPipeRuntime.SourceCursor} against real runtime inventories and real
 * {@code moveStackTo} semantics. No route model or pretend count is simulated.
 */
class B04RouteBatchTest {

    private static final Runnable NO_CHANGE = () -> { };
    private static final BooleanSupplier NEVER_UNAVAILABLE = () -> false;

    private static CatalogItemPipeRuntime runtime(int legacyId) {
        return new CatalogItemPipeRuntime(
            org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault()
                .byLegacyId(legacyId).orElseThrow(),
            new SideAttachmentComponent(Gt6Attachments.REGISTRY, NO_CHANGE),
            NO_CHANGE,
            NEVER_UNAVAILABLE);
    }

    private static ItemStack named(String name, ItemStack base) {
        ItemStack stack = base.copy();
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ItemStack insertSingleton(CatalogItemPipeRuntime runtime, int slot, ItemStack stack) {
        ItemStack remainder = runtime.itemHandler(null).insertItem(slot, stack, false);
        assertTrue(remainder.isEmpty(), "insert into slot " + slot + " must accept the full stack");
        return runtime.stackInSlot(slot);
    }

    // Real 25904 runtime has exactly 2048 slots. Filling every slot with the same
    // identical unnamed iron singleton forces 2048 occupied entries; a single SourceCursor
    // scan plus drain must visit slots 0..2047 in order exactly once. Each slot is read
    // once at construction and once when advanced past, so exactly 2*2048 inspections
    // bound the batch, and moveStackTo alone must not charge the source budget.
    @Test
    void sourceCursorDrainsAllTwoThousandFortyEightOccupiedSlotsOnce() {
        CatalogItemPipeRuntime source = runtime(25904);
        assertEquals(2048, source.slots(), "25904 runtime must expose 2048 slots");

        for (int slot = 0; slot < 2048; slot++) {
            insertSingleton(source, slot, new ItemStack(Items.IRON_INGOT, 1));
        }

        long budgetBefore = source.state().remainingCapacity(0L);

        CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
        CatalogItemPipeRuntime.SourceCursor cursor = source.new SourceCursor(probe);
        assertEquals(2048, probe.sourceSlotInspections,
            "construction must scan every raw slot exactly once");
        assertFalse(cursor.isEmpty(), "2048 occupied slots must not be empty");

        ItemStackHandler sink = new ItemStackHandler(32);
        cursor.beginEndpoint();

        int moves = 0;
        int expected = 0;
        while (cursor.current() >= 0) {
            assertEquals(expected, cursor.current(), "cursor must visit occupied slots in ascending order");
            int moved = source.moveStackTo(cursor.current(), source, Direction.EAST, sink);
            assertEquals(1, moved, "singleton move from slot " + expected);
            cursor.moved();
            moves++;
            expected++;
            assertTrue(moves <= 2048, "cursor must not exceed 2048 moves");
        }

        assertEquals(2048, moves, "exactly one move per occupied slot");
        assertTrue(cursor.isEmpty(), "cursor must report empty after full drain");
        assertEquals(4096, probe.sourceSlotInspections,
            "each slot is read once at construction and once when advanced past (2N bounded)");
        assertEquals(budgetBefore, source.state().remainingCapacity(0L),
            "moveStackTo alone must never charge the source budget");

        int sinkTotal = 0;
        for (int slot = 0; slot < sink.getSlots(); slot++) {
            sinkTotal += sink.getStackInSlot(slot).getCount();
        }
        assertEquals(2048, sinkTotal, "sink must hold all 2048 singletons");
        for (int slot = 0; slot < 2048; slot++) {
            assertTrue(source.stackInSlot(slot).isEmpty(), "source slot " + slot + " must be emptied");
        }
    }

    // reject() is per-endpoint: it must not clear occupancy, and beginEndpoint() must
    // restart the scan at the first occupied slot so a later endpoint can still consume
    // slots the earlier endpoint rejected. Exact component identity must be preserved.
    @Test
    void rejectIsPerEndpointAndBeginEndpointResetsToFirstOccupied() {
        CatalogItemPipeRuntime source = runtime(25004);
        ItemStack namedA = insertSingleton(source, 0, named("ironA", new ItemStack(Items.IRON_INGOT, 1)));
        ItemStack goldB = insertSingleton(source, 1, new ItemStack(Items.GOLD_INGOT, 1));
        ItemStack namedC = insertSingleton(source, 2, named("ironC", new ItemStack(Items.IRON_INGOT, 1)));

        CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
        CatalogItemPipeRuntime.SourceCursor cursor = source.new SourceCursor(probe);
        cursor.beginEndpoint();

        assertEquals(0, cursor.current());

        ItemStackHandler goldSink = new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.is(Items.GOLD_INGOT);
            }
        };
        assertEquals(0, source.moveStackTo(0, source, Direction.EAST, goldSink),
            "gold-only sink must reject slot 0 iron");
        cursor.reject();
        assertEquals(1, cursor.current(), "reject advances for this endpoint only");
        assertFalse(cursor.isEmpty(), "rejected slots stay occupied for other endpoints");

        assertEquals(1, source.moveStackTo(cursor.current(), source, Direction.EAST, goldSink));
        assertEquals(Items.GOLD_INGOT, goldSink.getStackInSlot(0).getItem());
        cursor.moved();

        assertEquals(2, cursor.current(), "gold slot emptied, cursor advances to slot 2");
        assertEquals(0, source.moveStackTo(2, source, Direction.EAST, goldSink),
            "gold-only sink must reject slot 2 iron");
        cursor.reject();
        assertEquals(-1, cursor.current(), "all remaining occupied slots rejected for this endpoint");

        cursor.beginEndpoint();
        assertEquals(0, cursor.current(), "beginEndpoint must restart at first still-occupied slot");
        assertFalse(cursor.isEmpty());

        ItemStackHandler ironSink = new ItemStackHandler(2);
        assertEquals(1, source.moveStackTo(0, source, Direction.EAST, ironSink));
        cursor.moved();
        assertEquals(2, cursor.current(), "slot 0 emptied, next occupied is slot 2");
        assertEquals(1, source.moveStackTo(2, source, Direction.EAST, ironSink));
        cursor.moved();
        assertEquals(-1, cursor.current());
        assertTrue(cursor.isEmpty(), "both iron slots consumed");

        ItemStack sink0 = ironSink.getStackInSlot(0);
        ItemStack sink1 = ironSink.getStackInSlot(1);
        assertTrue(ItemStack.isSameItemSameComponents(sink0, namedA) || ItemStack.isSameItemSameComponents(sink1, namedA),
            "named ironA component must survive intact");
        assertTrue(ItemStack.isSameItemSameComponents(sink0, namedC) || ItemStack.isSameItemSameComponents(sink1, namedC),
            "named ironC component must survive intact");
        assertEquals(2, sink0.getCount() + sink1.getCount());
    }

    // A partial real move leaves the residual on the same slot and keeps that slot
    // current; only when the slot finally empties does the cursor advance. Conservation
    // across source+sink must hold and components must be identical.
    @Test
    void partialExecuteKeepsSameSlotCurrentUntilEmptied() {
        CatalogItemPipeRuntime source = runtime(25004);
        ItemStack original = named("partial", new ItemStack(Items.IRON_INGOT, 5));
        insertSingleton(source, 0, original);
        insertSingleton(source, 1, new ItemStack(Items.DIAMOND, 1));

        // Sink whose execute path stores at most 2 per call while simulation claims full
        // acceptance, forcing the source to expose genuine shortfall.
        IItemHandler sink = new IItemHandler() {
            private final ItemStackHandler delegate = new ItemStackHandler(8) {
                @Override
                public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    if (simulate) {
                        return remainderAfter(slot, stack);
                    }
                    int accepted = Math.min(2, stack.getCount());
                    return super.insertItem(slot, stack.copyWithCount(accepted), false).isEmpty()
                        ? stack.copyWithCount(stack.getCount() - accepted)
                        : stack;
                }

                private ItemStack remainderAfter(int slot, ItemStack stack) {
                    int room = getSlotLimit(slot) - getStackInSlot(slot).getCount();
                    int accepted = Math.min(room, stack.getCount());
                    return stack.copyWithCount(stack.getCount() - accepted);
                }
            };

            @Override
            public int getSlots() { return delegate.getSlots(); }

            @Override
            public ItemStack getStackInSlot(int slot) { return delegate.getStackInSlot(slot); }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return delegate.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return delegate.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) { return delegate.isItemValid(slot, stack); }
        };

        CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
        CatalogItemPipeRuntime.SourceCursor cursor = source.new SourceCursor(probe);
        cursor.beginEndpoint();
        assertEquals(0, cursor.current());

        assertEquals(2, source.moveStackTo(0, source, Direction.EAST, sink));
        cursor.moved();
        assertEquals(0, cursor.current(), "partial move must keep slot 0 current");
        assertEquals(3, source.stackInSlot(0).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(source.stackInSlot(0), original),
            "residual must retain identical components");

        assertEquals(2, source.moveStackTo(0, source, Direction.EAST, sink));
        cursor.moved();
        assertEquals(0, cursor.current(), "second partial move must keep slot 0 current");
        assertEquals(1, source.stackInSlot(0).getCount());

        assertEquals(1, source.moveStackTo(0, source, Direction.EAST, sink));
        cursor.moved();
        assertEquals(1, cursor.current(), "slot 0 emptied, cursor advances to slot 1");

        int movedTotal = 5;
        int sinkTotal = 0;
        for (int slot = 0; slot < sink.getSlots(); slot++) {
            sinkTotal += sink.getStackInSlot(slot).getCount();
        }
        assertEquals(5, sinkTotal, "all moved items must arrive in the sink");
        int sourceTotal = source.stackInSlot(0).getCount() + source.stackInSlot(1).getCount();
        assertEquals(1, sourceTotal, "only the untouched diamond remains on the source");
        assertEquals(6, sourceTotal + sinkTotal, "source+sink conservation");
        assertTrue(movedTotal == sinkTotal, "movedTotal must equal sinkTotal");
    }

    // A fully rejecting endpoint must advance through every occupied slot without
    // consuming or charging anything, leave occupancy intact, and beginEndpoint() must
    // then return to slot 0 again.
    @Test
    void allRejectsLeaveOccupancyIntactAndNoBudgetConsumed() {
        CatalogItemPipeRuntime source = runtime(25004);
        insertSingleton(source, 0, new ItemStack(Items.IRON_INGOT, 2));
        insertSingleton(source, 2, new ItemStack(Items.GOLD_INGOT, 3));
        insertSingleton(source, 3, new ItemStack(Items.DIAMOND, 1));

        ItemStackHandler full = new ItemStackHandler(1);
        full.setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));

        long budgetBefore = source.state().remainingCapacity(0L);
        int countBefore = totalCount(source);

        CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
        CatalogItemPipeRuntime.SourceCursor cursor = source.new SourceCursor(probe);
        cursor.beginEndpoint();

        assertEquals(0, cursor.current());
        while (cursor.current() >= 0) {
            assertEquals(0, source.moveStackTo(cursor.current(), source, Direction.EAST, full),
                "full sink must reject slot " + cursor.current());
            cursor.reject();
        }
        assertFalse(cursor.isEmpty(), "rejected slots must remain occupied");
        assertEquals(budgetBefore, source.state().remainingCapacity(0L),
            "rejections must not charge the budget");
        assertEquals(countBefore, totalCount(source), "rejections must not consume source items");

        cursor.beginEndpoint();
        assertEquals(0, cursor.current(), "beginEndpoint must restart at first occupied slot");
    }

    private static int totalCount(CatalogItemPipeRuntime runtime) {
        int total = 0;
        for (int slot = 0; slot < runtime.slots(); slot++) {
            total += runtime.stackInSlot(slot).getCount();
        }
        return total;
    }
}
