// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogRedstoneRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

/**
 * B04 progressmeter two-provider adapter checks. Uses the real registered
 * machine and transport catalog block entities and the real
 * {@link SensorProgressMeasurements} helper seam. No mocks, no invented world
 * fixture and no new production seams. This file is delivered unrun; only an
 * actual Gradle {@code neoforge unitTest} execution may claim PASS.
 */
class B04SensorProgressMeasurementsTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final List<String> MASS_IDS = List.of(
            "gt6modern:machine/storage_item/6000186",
            "gt6modern:machine/storage_item/6200187",
            "gt6modern:machine/storage_item/6998",
            "gt6modern:machine/storage_item/6996");

    private static MachineBlockEntity newHost(String id) {
        Supplier<Block> supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        if (supplier == null) {
            throw new AssertionError("no registered block for " + id);
        }
        Block block = supplier.get();
        if (!(block instanceof net.minecraft.world.level.block.EntityBlock entityBlock)) {
            throw new AssertionError("block is not an EntityBlock: " + id);
        }
        BlockEntity be = entityBlock.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new AssertionError("no machine block entity for " + id);
        }
        return machine;
    }

    private static ItemStack dust(MaterialId material) {
        return MaterialFormStacks.create(material, "dust", 1);
    }

    private static ItemStack tinyDust(MaterialId material) {
        return MaterialFormStacks.create(material, "dust_tiny", 1);
    }

    private static CatalogTransportBlockEntity newRedstoneWire(BlockPos pos) {
        TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault()
                .entries(TransportKind.REDSTONE_WIRE).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered redstone-wire transport entry"));
        Block block = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        return new CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static CatalogTransportBlockEntity newTransport(int legacyId, BlockPos pos) {
        TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
                .orElseThrow(() -> new AssertionError("no transport entry " + legacyId));
        Block block = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        return new CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static int firstNonRedstoneTransportLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries().stream()
                .filter(entry -> entry.kind() != TransportKind.REDSTONE_WIRE)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no non-redstone transport entry"))
                .legacyId();
    }

    // ------------------------------------------------------------------
    // Kind and argument validation
    // ------------------------------------------------------------------

    @Test
    void nullAndWrongKindAreRejectedByMeasureSource() {
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));
        assertThrows(IllegalArgumentException.class,
                () -> SensorProgressMeasurements.measureSource(null, machine));
        assertThrows(IllegalArgumentException.class, () -> SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.ITEMOMETER, machine));
        assertThrows(IllegalArgumentException.class, () -> SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.FLUIDOMETER, machine));
    }

    @Test
    void nullAndWrongKindAreRejectedByMeasure() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorProgressMeasurements.measure(null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> SensorProgressMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, null, BlockPos.ZERO, Direction.NORTH));
    }

    @Test
    void nullLevelAndNullSideYieldZero() {
        assertEquals(SensorReading.ZERO, SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, BlockPos.ZERO, Direction.NORTH));
        assertEquals(SensorReading.ZERO, SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, BlockPos.ZERO, null));
        assertEquals(SensorReading.ZERO, SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, null, Direction.NORTH));
    }

    @Test
    void nullSourceYieldsZero() {
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, null));
    }

    // ------------------------------------------------------------------
    // Unsupported providers
    // ------------------------------------------------------------------

    @Test
    void unsupportedOrdinaryChestWithItemsYieldsZero() {
        ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        chest.setItem(0, new ItemStack(Items.STONE, 64));
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, chest));
    }

    @Test
    void spawnerYieldsZero() {
        SpawnerBlockEntity spawner =
                new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, spawner));
    }

    @Test
    void realNonMassMachineYieldsZero() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
                .filter(CatalogChestRuntime::handles)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no chest-runtime machine in catalog"));

        MachineBlockEntity machine = newHost(entry.id().toString());
        assertNull(machine.massStorage(), "selected host must not own a mass-storage runtime");
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine));
    }

    @Test
    void realNonRedstoneTransportYieldsZero() {
        int legacyId = firstNonRedstoneTransportLegacyId();
        CatalogTransportBlockEntity transport = newTransport(legacyId, BlockPos.ZERO);
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, transport));
    }

    @Test
    void removedBlockEntitiesYieldZero() {
        for (String id : MASS_IDS) {
            MachineBlockEntity machine = newHost(id);
            machine.setRemoved();
            assertEquals(SensorReading.ZERO,
                    SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine),
                    "removed mass host must read zero for " + id);
        }

        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        wire.setRemoved();
        assertEquals(SensorReading.ZERO,
                SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
    }

    // ------------------------------------------------------------------
    // Provider: mass storage across all four registered classes
    // ------------------------------------------------------------------

    @Test
    void massStorageEmptyPositiveAndFullForAllFourClasses() {
        MaterialId copper = MaterialId.gt6Modern("copper");
        for (String id : MASS_IDS) {
            MachineBlockEntity machine = newHost(id);
            CatalogMassStorageRuntime runtime = machine.massStorage();
            if (runtime == null) {
                throw new AssertionError("mass host without runtime: " + id);
            }
            int capacity = runtime.capacity();

            SensorReading empty = SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine);
            assertEquals(0L, empty.value(), "empty whole count for " + id);
            assertEquals((long) capacity, empty.max(), "capacity max for " + id);

            assertTrue(runtime.insert(dust(copper), false).isEmpty(), "dust must insert for " + id);
            SensorReading positive = SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine);
            assertEquals(1L, positive.value(), "positive whole count for " + id);
            assertEquals((long) capacity, positive.max(), "capacity max for " + id);

            ItemStack bulk = dust(copper).copyWithCount(capacity);
            runtime.insert(bulk, false);
            SensorReading full = SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine);
            assertEquals((long) capacity, full.value(), "full whole count for " + id);
            assertEquals((long) capacity, full.max(), "full capacity max for " + id);
        }
    }

    @Test
    void fractionalTinyDustIsExcludedFromWholeCount() {
        MaterialId copper = MaterialId.gt6Modern("copper");
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));
        CatalogMassStorageRuntime runtime = machine.massStorage();

        assertTrue(runtime.insert(dust(copper), false).isEmpty(), "first whole dust must insert");
        assertTrue(runtime.insert(tinyDust(copper), false).isEmpty(), "tiny dust must insert");
        assertEquals(1, runtime.wholeCount(), "exactly one whole item");
        assertTrue(runtime.partialUnits() > 0L, "tiny dust must occupy partial units");

        ItemStack extracted = runtime.extract(1, false);
        assertEquals(1, extracted.getCount(), "whole extraction must return one item");
        assertEquals(0, runtime.wholeCount(), "whole count must drop to zero");
        assertTrue(runtime.partialUnits() > 0L, "partial units must remain");

        SensorReading reading = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine);
        assertEquals(0L, reading.value(), "partial-only content must not read as whole items");
        assertEquals((long) runtime.capacity(), reading.max());
    }

    @Test
    void insertionSlotIsNotDoubleCounted() {
        MaterialId copper = MaterialId.gt6Modern("copper");
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));

        // Unit-level: standalone runtime proves insertItem writes whole count into catalog, not slot 0.
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(machine.massStorage().capacity(), () -> {}, () -> true);
        net.neoforged.neoforge.items.IItemHandler handler = runtime.itemHandler(Direction.UP);
        assertEquals(ItemStack.EMPTY, handler.getStackInSlot(0),
                "slot 0 must be empty: no pending storage to double-count");

        ItemStack offered = dust(copper).copyWithCount(3);
        ItemStack remainder = handler.insertItem(0, offered, false);
        assertTrue(remainder.isEmpty(), "insertion slot must accept the whole offer");
        assertEquals(3, runtime.wholeCount(), "the whole offer becomes whole catalog count");
        assertEquals(ItemStack.EMPTY, handler.getStackInSlot(0),
                "slot 0 must stay empty: insertion slot never holds the offered stack");

        // State roundtrip: standalone save/load through the same persistence API as a real host.
        CompoundTag tag = runtime.save(REGISTRIES);
        machine.massStorage().load(tag, REGISTRIES);
        assertEquals(ItemStack.EMPTY, machine.massStorage().itemHandler(Direction.UP).getStackInSlot(0),
                "slot 0 must remain empty after load");

        // Registered-host source measurement after persistence roundtrip;
        // live-world activation is tested separately in native GameTests.
        SensorReading reading = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine);
        assertEquals((long) machine.massStorage().wholeCount(), reading.value());
        assertEquals(3L, reading.value(), "exactly the absorbed whole count");
        assertEquals((long) machine.massStorage().capacity(), reading.max(),
                "reading max is the original max content");
    }

    @Test
    void restrictedTransferShutterDoesNotSuppressRawReading() {
        MaterialId copper = MaterialId.gt6Modern("copper");
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));
        CatalogMassStorageRuntime runtime = machine.massStorage();
        runtime.insert(dust(copper).copyWithCount(2), false);

        org.gt6modern.core.attachment.SideAttachment blockingShutter =
                Gt6Attachments.SHUTTER.interact(
                        AttachmentSide.NORTH,
                        Gt6Attachments.SHUTTER.defaultAttachment(),
                        AttachmentInteraction.use(0, 0, false))
                        .attachment();
        machine.installCover(Direction.NORTH, blockingShutter);
        assertNull(machine.itemHandler(Direction.NORTH),
                "shutter cover must gate the north item handler");

        SensorReading reading = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine);
        assertEquals(2L, reading.value(), "transfer gate must not suppress the raw reading");
        assertEquals((long) runtime.capacity(), reading.max());
    }

    // ------------------------------------------------------------------
    // Provider: redstone wire
    // ------------------------------------------------------------------

    @Test
    void redstoneZeroIntegerAndFractionalRawUseProgressValueAnd16000Max() {
        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        CatalogRedstoneRuntime runtime = wire.redstoneRuntime();
        if (runtime == null) {
            throw new AssertionError("redstone wire must expose a redstone runtime");
        }

        SensorReading zero = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire);
        assertEquals(0L, zero.value());
        assertEquals(16000L, zero.max(), "progressmeter max must be 16000, not 15000");

        runtime.restoreLegacySignal(15);
        SensorReading integer = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire);
        long fullRaw = 15L * org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE;
        assertEquals(1000L * fullRaw / org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE,
                integer.value(), "full raw signal must read 15000");
        assertEquals(runtime.progressValue(), integer.value());
        assertEquals(16000L, integer.max());

        CompoundTag tag = runtime.save();
        tag.putLong("raw", 7L * org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE
                + org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE / 2L);
        runtime.load(tag);
        SensorReading fractional = SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire);
        assertEquals(1000L * runtime.rawSignal()
                / org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE,
                fractional.value(), "fractional raw must read the exact scaled progress");
        assertEquals(7499L, fractional.value(), "integer half truncates to 7499");
        assertEquals(runtime.progressValue(), fractional.value());
        assertEquals(16000L, fractional.max());
    }

    @Test
    void negativeRawRestorationIsRejectedAndStateUnchanged() {
        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        CatalogRedstoneRuntime runtime = wire.redstoneRuntime();
        runtime.restoreLegacySignal(15);

        long progressBefore = runtime.progressValue();
        long rawBefore = runtime.rawSignal();
        CompoundTag tag = runtime.save();
        tag.putLong("raw", -1L);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(tag));
        assertEquals(progressBefore, runtime.progressValue(),
                "rejected load must leave the progress value unchanged");
        assertEquals(rawBefore, runtime.rawSignal(),
                "rejected load must leave the raw signal unchanged");
    }

    // ------------------------------------------------------------------
    // Read-only guarantee
    // ------------------------------------------------------------------

    @Test
    void repeatedReadsLeaveMassSourceUnchanged() {
        MaterialId copper = MaterialId.gt6Modern("copper");
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));
        CatalogMassStorageRuntime runtime = machine.massStorage();
        runtime.insert(dust(copper).copyWithCount(5), false);
        runtime.insert(tinyDust(copper), false);

        CompoundTag before = machine.saveWithoutMetadata(REGISTRIES);
        int wholeBefore = runtime.wholeCount();
        long partialBefore = runtime.partialUnits();
        int modeBefore = runtime.mode();

        SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine);
        SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine);

        CompoundTag after = machine.saveWithoutMetadata(REGISTRIES);
        assertEquals(before, after, "repeated reads must not mutate the machine serialization");
        assertEquals(wholeBefore, runtime.wholeCount(), "whole count must be unchanged");
        assertEquals(partialBefore, runtime.partialUnits(), "partial units must be unchanged");
        assertEquals(modeBefore, runtime.mode(), "mode must be unchanged");
    }

    @Test
    void repeatedReadsLeaveWireSourceUnchanged() {
        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        CatalogRedstoneRuntime runtime = wire.redstoneRuntime();
        runtime.restoreLegacySignal(9);

        CompoundTag before = wire.saveWithoutMetadata(REGISTRIES);
        long rawBefore = runtime.rawSignal();
        int receivedBefore = runtime.receivedSide();
        int modeBefore = runtime.mode();
        int visualBefore = runtime.visualSignal();
        int comparatorBefore = runtime.comparatorSignal();

        SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire);
        SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire);

        CompoundTag after = wire.saveWithoutMetadata(REGISTRIES);
        assertEquals(before, after, "repeated reads must not mutate the wire serialization");
        assertEquals(rawBefore, runtime.rawSignal(), "raw signal must be unchanged");
        assertEquals(receivedBefore, runtime.receivedSide(), "received side must be unchanged");
        assertEquals(modeBefore, runtime.mode(), "mode must be unchanged");
        assertEquals(visualBefore, runtime.visualSignal(), "visual signal must be unchanged");
        assertEquals(comparatorBefore, runtime.comparatorSignal(),
                "comparator signal must be unchanged");
    }
}
