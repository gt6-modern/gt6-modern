// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CatalogItemPipeState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

class B04ItemPipeProgressTest {

    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final BooleanSupplier NEVER_UNAVAILABLE = () -> false;
    private static final Runnable NO_CHANGE = () -> { };

    private static SideAttachmentComponent attachments(Runnable changed) {
        return new SideAttachmentComponent(Gt6Attachments.REGISTRY, changed);
    }

    private static CatalogItemPipeRuntime runtime(TransportCatalogEntry entry) {
        return new CatalogItemPipeRuntime(entry, attachments(NO_CHANGE), NO_CHANGE, NEVER_UNAVAILABLE);
    }

    private static CatalogItemPipeRuntime runtime(int legacyId) {
        return runtime(CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow());
    }

    private static ItemStack namedGold(String name, int count) {
        ItemStack stack = new ItemStack(Items.GOLD_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static CatalogItemPipeState.Snapshot snapshot(CatalogItemPipeRuntime runtime) {
        return runtime.state().snapshot();
    }

    // (1) all ITEM_PIPE definitions: fresh 0/rating, one charge 64/rating, fill, reject overflow
    @Test
    void allDefinitionsReportFreshPartialAndFullReadings() {
        long maximum = 0L;
        boolean sawAny = false;
        for (TransportCatalogEntry entry
            : CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE)) {
            sawAny = true;
            long capacityLong = entry.capacity();
            assertTrue(capacityLong > 0L, entry.id() + " capacity");
            int capacity = (int) capacityLong;
            maximum = Math.max(maximum, capacityLong * 64L);

            CatalogItemPipeRuntime runtime = runtime(entry);
            SensorReading fresh = runtime.progressReading(0L);
            assertEquals(0L, fresh.value(), entry.id().toString());
            assertEquals(capacityLong * 64L, fresh.max(), entry.id().toString());

            assertTrue(runtime.recordTransfer(10L), entry.id() + " first charge");
            SensorReading partial = runtime.progressReading(10L);
            assertEquals(64L, partial.value(), entry.id().toString());
            assertEquals(capacityLong * 64L, partial.max(), entry.id().toString());

            for (int i = 1; i < capacity; i++) {
                assertTrue(runtime.recordTransfer(10L), entry.id() + " charge " + i);
            }
            SensorReading full = runtime.progressReading(10L);
            assertEquals(capacityLong * 64L, full.value(), entry.id().toString());
            assertEquals(full.value(), full.max(), entry.id().toString());
            assertFalse(runtime.recordTransfer(10L), entry.id() + " overflow");
            assertEquals(full, runtime.progressReading(10L), entry.id().toString());
        }
        assertTrue(sawAny, "catalog must expose ITEM_PIPE definitions");
        assertEquals(2048L * 64L, maximum, "catalog maximum stack units");
    }

    // (2) inbound insert and external extraction never count
    @Test
    void inboundAndExternalMovementDoNotAdvanceProgress() {
        CatalogItemPipeRuntime runtime = runtime(25004);
        assertTrue(runtime.itemHandler(Direction.UP)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty());
        assertEquals(0L, runtime.progressReading(0L).value());
        assertTrue(runtime.itemHandler(Direction.UP)
            .insertItem(1, new ItemStack(Items.GOLD_INGOT, 64), false).isEmpty());
        assertEquals(0L, runtime.progressReading(0L).value());

        IItemHandler extractor = runtime.itemHandler(Direction.DOWN);
        assertFalse(extractor.extractItem(0, 1, false).isEmpty());
        assertEquals(0L, runtime.progressReading(0L).value());
        assertEquals(0L, snapshot(runtime).transfers());
    }

    // (3) charge + repeat reads keep NBT/state/callbacks; simulated insert/extract are inert
    @Test
    void repeatedReadingsAndSimulatedMovesPreserveStateCallbacksAndNbt() {
        AtomicInteger attachmentChanges = new AtomicInteger();
        AtomicInteger runtimeChanges = new AtomicInteger();
        TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault().byLegacyId(25004).orElseThrow();
        CatalogItemPipeRuntime runtime = new CatalogItemPipeRuntime(
            entry, attachments(attachmentChanges::incrementAndGet), runtimeChanges::incrementAndGet, NEVER_UNAVAILABLE);

        assertTrue(runtime.itemHandler(Direction.UP)
            .insertItem(0, namedGold("B04Node", 3), false).isEmpty());
        assertTrue(runtime.recordTransfer(10L));
        assertEquals(0, attachmentChanges.get(), "attachments inert");
        assertEquals(2, runtimeChanges.get(), "insert + charge");

        CompoundTag baseline = runtime.save(REGISTRIES);
        CatalogItemPipeState.Snapshot baselineSnapshot = snapshot(runtime);
        int baselineAttachmentChanges = attachmentChanges.get();
        int baselineRuntimeChanges = runtimeChanges.get();

        long[] times = {10L, 19L, 20L, 39L, 0L, -1L, -20L, -21L,
            Long.MAX_VALUE, Long.MIN_VALUE};
        for (long time : times) {
            SensorReading reading = runtime.progressReading(time);
            assertEquals((long) entry.capacity() * 64L, reading.max(), "time " + time);
            boolean inWindow10 = time == 10L || time == 19L || time == 0L;
            assertEquals(inWindow10 ? 64L : 0L, reading.value(), "time " + time);
        }
        assertEquals(baselineSnapshot, snapshot(runtime));
        assertEquals(baseline, runtime.save(REGISTRIES));
        assertEquals(baselineAttachmentChanges, attachmentChanges.get());
        assertEquals(baselineRuntimeChanges, runtimeChanges.get());

        assertTrue(runtime.itemHandler(Direction.UP)
            .insertItem(2, new ItemStack(Items.DIAMOND, 1), true).isEmpty());
        ItemStack simulatedExtract = runtime.itemHandler(Direction.UP).extractItem(0, 2, true);
        assertEquals(2, simulatedExtract.getCount());
        assertEquals(baseline, runtime.save(REGISTRIES));
        assertEquals(baselineSnapshot, snapshot(runtime));
        assertEquals(baselineAttachmentChanges, attachmentChanges.get());
        assertEquals(baselineRuntimeChanges, runtimeChanges.get());
        assertEquals(3, runtime.stackInSlot(0).getCount());
        assertTrue(runtime.stackInSlot(2).isEmpty());
    }

    // (4) adapter movement alone does not charge; explicit charge required
    @Test
    void adapterMovementRequiresExplicitBudgetCharge() {
        // Adapter unit accounting only; real graph routing is out of scope.
        CatalogItemPipeRuntime source = runtime(25004);
        CatalogItemPipeRuntime outlet = runtime(25004);
        assertTrue(source.itemHandler(Direction.UP)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty());
        assertTrue(source.itemHandler(Direction.UP)
            .insertItem(1, new ItemStack(Items.GOLD_INGOT, 64), false).isEmpty());
        ItemStackHandler sink = new ItemStackHandler(2);

        assertEquals(1, source.moveStackTo(0, outlet, Direction.NORTH, sink));
        assertEquals(1, sink.getStackInSlot(0).getCount());
        assertEquals(0L, source.progressReading(10L).value(), "movement alone");
        assertTrue(source.recordTransfer(10L));
        assertEquals(64L, source.progressReading(10L).value());

        assertEquals(64, source.moveStackTo(1, outlet, Direction.NORTH, sink));
        assertEquals(64, sink.getStackInSlot(1).getCount());
        assertEquals(64L, source.progressReading(10L).value(), "movement alone");
        assertTrue(source.recordTransfer(10L));
        assertEquals(128L, source.progressReading(10L).value());
        assertEquals(65, sink.getStackInSlot(0).getCount() + sink.getStackInSlot(1).getCount());
        assertTrue(source.stackInSlot(0).isEmpty());
        assertTrue(source.stackInSlot(1).isEmpty());
    }

    // (5) rejected and partial destination transfers
    @Test
    void rejectedAndPartialDestinationTransfersRespectCapacity() {
        CatalogItemPipeRuntime source = runtime(25004);
        CatalogItemPipeRuntime outlet = runtime(25004);

        assertTrue(source.itemHandler(Direction.UP)
            .insertItem(0, new ItemStack(Items.DIAMOND, 2), false).isEmpty());
        ItemStackHandler full = new ItemStackHandler(1);
        assertTrue(full.insertItem(0, new ItemStack(Items.DIAMOND, 64), false).isEmpty());
        assertEquals(0, source.moveStackTo(0, outlet, Direction.NORTH, full));
        assertEquals(2, source.stackInSlot(0).getCount());
        assertEquals(0L, source.progressReading(10L).value());

        ItemStackHandler partial = new ItemStackHandler(1);
        assertTrue(partial.insertItem(0, new ItemStack(Items.DIAMOND, 63), false).isEmpty());
        assertEquals(1, source.moveStackTo(0, outlet, Direction.NORTH, partial));
        assertEquals(1, source.stackInSlot(0).getCount());
        assertEquals(64, partial.getStackInSlot(0).getCount());
        assertEquals(0L, source.progressReading(10L).value(), "movement alone");
        assertTrue(source.recordTransfer(10L));
        assertEquals(64L, source.progressReading(10L).value());
    }

    // (6) lazy floorDiv windows over extreme times
    @Test
    void lazyFloorDivWindowsPreserveSnapshot() {
        CatalogItemPipeRuntime runtime = runtime(25002);

        assertTrue(runtime.recordTransfer(10L));
        assertEquals(64L, runtime.progressReading(10L).value());
        assertEquals(64L, runtime.progressReading(19L).value());
        CatalogItemPipeState.Snapshot saved = snapshot(runtime);
        assertEquals(0L, runtime.progressReading(20L).value());
        assertEquals(saved, snapshot(runtime));
        assertEquals(64L, runtime.progressReading(10L).value());

        assertTrue(runtime.recordTransfer(20L));
        assertEquals(0L, runtime.progressReading(10L).value());
        assertEquals(64L, runtime.progressReading(20L).value());
        assertEquals(64L, runtime.progressReading(39L).value());

        assertTrue(runtime.recordTransfer(-1L));
        assertEquals(64L, runtime.progressReading(-20L).value());
        assertEquals(0L, runtime.progressReading(-21L).value());

        assertTrue(runtime.recordTransfer(Long.MAX_VALUE));
        assertEquals(64L, runtime.progressReading(Long.MAX_VALUE).value());
        assertEquals(0L, runtime.progressReading(Long.MIN_VALUE).value());

        assertTrue(runtime.recordTransfer(Long.MIN_VALUE));
        assertEquals(64L, runtime.progressReading(Long.MIN_VALUE).value());
        assertEquals(Math.floorDiv(Long.MIN_VALUE, 20L), snapshot(runtime).counterWindow());
    }

    // (7) schema 1 roundtrip: named stack, masks, origin, raw counter, stable reads
    @Test
    void schema1RoundtripKeepsNamedStackMasksOriginAndCounter() {
        CatalogItemPipeRuntime runtime = runtime(25004);
        runtime.cycleSideConfiguration(Direction.NORTH);
        runtime.cycleSideConfiguration(Direction.EAST);
        runtime.cycleSideConfiguration(Direction.EAST);
        assertTrue(runtime.itemHandler(Direction.UP)
            .insertItem(3, namedGold("B04Roundtrip", 1), false).isEmpty());
        assertTrue(runtime.recordTransfer(10L));
        assertEquals(64L, runtime.progressReading(10L).value());

        CatalogItemPipeState.Snapshot before = snapshot(runtime);
        CompoundTag saved = runtime.save(REGISTRIES);
        assertEquals(1, saved.getInt("schema_version"));

        CatalogItemPipeRuntime restored = runtime(25004);
        restored.load(saved, REGISTRIES);
        assertEquals(before, snapshot(restored));
        assertEquals(before.counterWindow(), snapshot(restored).counterWindow());
        assertEquals(before.transfers(), snapshot(restored).transfers());
        assertEquals(before.disabledInputs(), snapshot(restored).disabledInputs());
        assertEquals(before.disabledOutputs(), snapshot(restored).disabledOutputs());
        assertEquals(before.receivedFrom(), snapshot(restored).receivedFrom());
        assertTrue(restored.stackInSlot(3).is(Items.GOLD_INGOT));
        assertEquals("B04Roundtrip",
            restored.stackInSlot(3).get(DataComponents.CUSTOM_NAME).getString());

        assertEquals(64L, restored.progressReading(10L).value());
        assertEquals(0L, restored.progressReading(20L).value());
        assertEquals(64L, restored.progressReading(10L).value());
        assertEquals(saved, restored.save(REGISTRIES));
        assertEquals(before, snapshot(restored));
    }
}
