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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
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
 * B04 progressmeter five-family adapter checks. Uses the real registered
 * machine and transport catalog block entities and the real
 * {@link SensorProgressMeasurements} helper seam. The energy family observes
 * the provider's latest raw accounting-epoch counters through the pure
 * {@code measureSource} seam; it does not claim world/tick/post dispatch
 * coverage. No mocks, no invented world fixture and no new production seams.
 * This file is delivered unrun; only an actual Gradle {@code neoforge unitTest}
 * execution may claim PASS.
 */
class B04SensorProgressMeasurementsTest {

    @Test
    void brassProviderKeepsAbsentLevelAndRemovedSourceClosed() {
        var brass = new org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity(
            BlockPos.ZERO, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        assertEquals(new SensorReading(0, 64), brass.progressSensorReading(42));
        assertNull(brass.getLevel());
        assertEquals(SensorReading.ZERO,
            presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, brass)));
        brass.setRemoved();
        assertEquals(SensorReading.ZERO,
            presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, brass)));
    }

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

    /**
     * First registered ITEM_PIPE legacy id. Item pipes now expose a progress
     * bridge; with no authoritative level the item projection is ZERO rather
     * than an invented game time.
     */
    private static int firstItemPipeLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered item pipe transport entry"))
                .legacyId();
    }

    /** First registered FLUID_PIPE legacy id; the fluid progress bridge fixture. */
    private static int firstFluidPipeLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered fluid pipe transport entry"))
                .legacyId();
    }

    /** First registered ELECTRIC_WIRE legacy id; the energy-wire bridge-absence fixture. */
    private static int firstElectricWireLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.ELECTRIC_WIRE).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered electric wire transport entry"))
                .legacyId();
    }

    /** First registered LOGISTICS_WIRE legacy id; the unsupported-kind fixture. */
    private static int firstLogisticsWireLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.LOGISTICS_WIRE).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered logistics wire transport entry"))
                .legacyId();
    }

    // ------------------------------------------------------------------
    // Kind and argument validation
    // ------------------------------------------------------------------

    @Test
    void nullAndWrongKindAreRejectedByMeasureSource() {
        MachineBlockEntity machine = newHost(MASS_IDS.get(0));
        assertThrows(IllegalArgumentException.class,
                () -> presentProgressReading(SensorProgressMeasurements.measureSource(null, machine)));
        assertThrows(IllegalArgumentException.class, () -> presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.ITEMOMETER, machine)));
        assertThrows(IllegalArgumentException.class, () -> presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.FLUIDOMETER, machine)));
    }

    @Test
    void nullAndWrongKindAreRejectedByMeasure() {
        assertThrows(IllegalArgumentException.class,
                () -> presentProgressReading(SensorProgressMeasurements.measure(null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, null, BlockPos.ZERO, Direction.NORTH)));
    }

    @Test
    void nullLevelAndNullSideYieldZero() {
        assertEquals(SensorReading.ZERO, presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, BlockPos.ZERO, Direction.NORTH)));
        assertEquals(SensorReading.ZERO, presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, BlockPos.ZERO, null)));
        assertEquals(SensorReading.ZERO, presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, null, null, Direction.NORTH)));
    }

    @Test
    void nullSourceYieldsZero() {
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, null)));
    }

    // ------------------------------------------------------------------
    // Unsupported providers
    // ------------------------------------------------------------------

    @Test
    void unsupportedOrdinaryChestWithItemsYieldsZero() {
        ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        chest.setItem(0, new ItemStack(Items.STONE, 64));
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, chest)));
    }

    @Test
    void spawnerYieldsSpawnDelay() {
        SpawnerBlockEntity spawner =
                new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        assertEquals(new SensorReading(20L, Long.MAX_VALUE),
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, spawner)));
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
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine)));
    }

    @Test
    void unsupportedLogisticsWireSelectionYieldsZero() {
        int legacyId = firstLogisticsWireLegacyId();
        CatalogTransportBlockEntity transport = newTransport(legacyId, BlockPos.ZERO);
        assertNull(transport.redstoneRuntime(), "logistics wire must not expose a redstone runtime");
        assertNull(transport.energyRuntime(), "logistics wire must not expose an energy runtime");
        assertTrue(transport.itemPipeProgressReading(0L).isEmpty(),
                "logistics wire must not expose an item pipe progress bridge");
        assertTrue(transport.fluidPipeProgressReading().isEmpty(),
                "logistics wire must not expose a fluid pipe progress bridge");
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, transport)));
    }

    // ------------------------------------------------------------------
    // Provider: pipe bridge family absence/presence (real registered hosts)
    // ------------------------------------------------------------------

    @Test
    void pipeBridgeFamilyAbsenceOnNonPipeFamilies() {
        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        assertTrue(wire.itemPipeProgressReading(123L).isEmpty(),
                "redstone wire must not expose an item pipe progress bridge");
        assertTrue(wire.fluidPipeProgressReading().isEmpty(),
                "redstone wire must not expose a fluid pipe progress bridge");

        CatalogTransportBlockEntity energy = newTransport(firstElectricWireLegacyId(), BlockPos.ZERO);
        assertTrue(energy.itemPipeProgressReading(123L).isEmpty(),
                "energy wire must not expose an item pipe progress bridge");
        assertTrue(energy.fluidPipeProgressReading().isEmpty(),
                "energy wire must not expose a fluid pipe progress bridge");
    }

    @Test
    void itemPipeBridgePresentAndAbsentAuthoritativeLevelYieldsZero() {
        CatalogTransportBlockEntity pipe = newTransport(firstItemPipeLegacyId(), BlockPos.ZERO);
        assertNull(pipe.getLevel(),
                "an unplaced host has no authoritative level");
        java.util.Optional<SensorReading> reading = pipe.itemPipeProgressReading(42L);
        assertTrue(reading.isPresent(), "item pipe must expose a progress bridge");
        assertEquals(0L, reading.get().value(),
                "fresh item pipe has no routed stacks");
        assertTrue(pipe.fluidPipeProgressReading().isEmpty(),
                "item pipe must not expose a fluid pipe progress bridge");
        assertTrue(reading.get().max() > 0L, "reading max must be a positive provider bound");
        assertEquals(reading, pipe.itemPipeProgressReading(42L),
                "repeated item bridge reads must be stable");
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, pipe)),
                "absent authoritative level must project ZERO through the pure source seam");
    }

    @Test
    void fluidPipeBridgePresentAndRawEpochReadStableDespiteTankFill() {
        CatalogTransportBlockEntity pipe = newTransport(firstFluidPipeLegacyId(), BlockPos.ZERO);
        java.util.Optional<SensorReading> empty = pipe.fluidPipeProgressReading();
        assertTrue(empty.isPresent(), "fluid pipe must expose a progress bridge");
        SensorReading emptyReading = empty.get();
        assertTrue(emptyReading.max() > 0L,
                "fluid pipe empty reading must have a positive provider max");
        assertEquals(0L, emptyReading.value(), "empty fluid pipe reads zero");
        assertTrue(pipe.itemPipeProgressReading(42L).isEmpty(),
                "fluid pipe must not expose an item pipe progress bridge");
        assertEquals(emptyReading,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, pipe)),
                "pure source seam must agree with the real fluid bridge empty reading");

        IFluidHandler handler = pipe.fluidHandler(Direction.UP);
        if (handler == null) {
            throw new AssertionError("fluid pipe must expose a fluid handler");
        }
        int admitted = handler.fill(
                new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
                IFluidHandler.FluidAction.EXECUTE);
        assertTrue(admitted > 0, "tank fill must admit some fluid");
        assertTrue(pipe.pressureReading().orElseThrow().value() > 0L,
                "tank fill must be visible as actual fluid stock via pressure reading");

        SensorReading afterFill = pipe.fluidPipeProgressReading().orElseThrow();
        assertEquals(emptyReading, afterFill,
                "fluid bridge reads the raw persisted epoch, unaffected by tank fill");
        assertEquals(afterFill, pipe.fluidPipeProgressReading().orElseThrow(),
                "repeated fluid bridge reads must be identical");
        assertEquals(afterFill,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, pipe)),
                "pure source seam must agree with the real fluid bridge reading");
        assertEquals(pipe.pressureReading().orElseThrow().max(), afterFill.max(),
                "fluid bridge max must match the pressureReading max (same total capacity)");
    }

    @Test
    void removedPipesYieldZeroThroughSensorSource() {
        CatalogTransportBlockEntity itemPipe = newTransport(firstItemPipeLegacyId(), BlockPos.ZERO);
        itemPipe.setRemoved();
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, itemPipe)),
                "removed item pipe must read zero through the pure source seam");

        CatalogTransportBlockEntity fluidPipe = newTransport(firstFluidPipeLegacyId(), BlockPos.ZERO);
        fluidPipe.setRemoved();
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, fluidPipe)),
                "removed fluid pipe must read zero through the pure source seam");
    }

    @Test
    void removedBlockEntitiesYieldZero() {
        for (String id : MASS_IDS) {
            MachineBlockEntity machine = newHost(id);
            machine.setRemoved();
            assertEquals(SensorReading.ZERO,
                    presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine)),
                    "removed mass host must read zero for " + id);
        }

        CatalogTransportBlockEntity wire = newRedstoneWire(BlockPos.ZERO);
        wire.setRemoved();
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire)));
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

            SensorReading empty = presentProgressReading(SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine));
            assertEquals(0L, empty.value(), "empty whole count for " + id);
            assertEquals((long) capacity, empty.max(), "capacity max for " + id);

            assertTrue(runtime.insert(dust(copper), false).isEmpty(), "dust must insert for " + id);
            SensorReading positive = presentProgressReading(SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine));
            assertEquals(1L, positive.value(), "positive whole count for " + id);
            assertEquals((long) capacity, positive.max(), "capacity max for " + id);

            ItemStack bulk = dust(copper).copyWithCount(capacity);
            runtime.insert(bulk, false);
            SensorReading full = presentProgressReading(SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, machine));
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

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine));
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
        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine));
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

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, machine));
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

        SensorReading zero = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(0L, zero.value());
        assertEquals(16000L, zero.max(), "progressmeter max must be 16000, not 15000");

        runtime.restoreLegacySignal(15);
        SensorReading integer = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        long fullRaw = 15L * org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE;
        assertEquals(1000L * fullRaw / org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE,
                integer.value(), "full raw signal must read 15000");
        assertEquals(runtime.progressValue(), integer.value());
        assertEquals(16000L, integer.max());

        CompoundTag tag = runtime.save();
        tag.putLong("raw", 7L * org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE
                + org.gt6modern.core.transport.redstone.RedstoneWireLogic.MAX_RANGE / 2L);
        runtime.load(tag);
        SensorReading fractional = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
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

        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine));
        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, machine));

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

        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));

        CompoundTag after = wire.saveWithoutMetadata(REGISTRIES);
        assertEquals(before, after, "repeated reads must not mutate the wire serialization");
        assertEquals(rawBefore, runtime.rawSignal(), "raw signal must be unchanged");
        assertEquals(receivedBefore, runtime.receivedSide(), "received side must be unchanged");
        assertEquals(modeBefore, runtime.mode(), "mode must be unchanged");
        assertEquals(visualBefore, runtime.visualSignal(), "visual signal must be unchanged");
        assertEquals(comparatorBefore, runtime.comparatorSignal(),
                "comparator signal must be unchanged");
    }
    // ------------------------------------------------------------------
    // Provider: energy wire / cable (legacy source-accounting epoch)
    // ------------------------------------------------------------------

    private static java.util.List<CatalogTransportBlockEntity> newEnergyWires() {
        java.util.List<CatalogTransportBlockEntity> wires = new java.util.ArrayList<>();
        for (TransportKind kind : java.util.List.of(TransportKind.ELECTRIC_WIRE, TransportKind.ELECTRIC_CABLE)) {
            for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries(kind)) {
                Block block = Gt6Blocks.catalogTransportBlocks()
                        .get(ResourceLocation.fromNamespaceAndPath(
                                entry.id().namespace(), entry.id().path()))
                        .get();
                wires.add(new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
            }
        }
        assertTrue(!wires.isEmpty(), "at least one registered energy wire/cable entry is required");
        return wires;
    }

    @Test
    void energyEveryEntryEmptyEpochReadsZeroOverBandwidth() {
        for (CatalogTransportBlockEntity wire : newEnergyWires()) {
            org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
            if (runtime == null) {
                throw new AssertionError("energy wire must expose an energy runtime: "
                        + wire.definition().id());
            }
            org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();
            assertTrue(state.packetBandwidth() > 0L, "bandwidth must be positive");

            SensorReading empty = presentProgressReading(SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, wire));
            assertEquals(0L, empty.value(), "empty epoch reads zero packets");
            assertEquals(state.packetBandwidth(), empty.max(), "empty max is packet bandwidth");
        }
    }

    @Test
    void energyAcceptedEpochReadsRawPacketsAndRejectsOverCounting() {
        CatalogTransportBlockEntity wire = newEnergyWires().get(0);
        org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
        org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();
        long bandwidth = state.packetBandwidth();

        // Offer 4 packets at the rated size accounting for the first epoch.
        org.gt6modern.core.energy.EnergyPacket offer = new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                state.maximumPacketSize(), 4L);
        long billed = state.accountAccepted(offer, 1L, false);
        assertEquals(1L, billed,
                "accepting a single packet within bandwidth bills the accepted count");
        assertEquals(1L, state.packetsThisTick(), "epoch accumulates only accepted packets");

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(1L, reading.value(), "reading is the raw accepted packet count");
        assertEquals(bandwidth, reading.max(), "reading max stays packet bandwidth");

        long rejected = state.accountAccepted(offer, 0L, false);
        assertEquals(0L, rejected, "zero accepted packets bill nothing");
        assertEquals(1L, state.packetsThisTick(), "rejection must not change the epoch");

        SensorReading afterReject = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(1L, afterReject.value(), "rejected call leaves the epoch unchanged");
    }

    @Test
    void energySimulatedAcceptanceDoesNotAdvanceEpoch() {
        CatalogTransportBlockEntity wire = newEnergyWires().get(0);
        org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
        org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();

        org.gt6modern.core.energy.EnergyPacket offer = new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                state.maximumPacketSize(), 3L);
        long simulated = state.accountAccepted(offer, 3L, true);
        assertEquals(3L, simulated, "simulation predicts the same billed value");
        assertEquals(0L, state.packetsThisTick(), "simulation must not advance packets");
        assertEquals(0L, state.wattsThisTick(), "simulation must not accumulate watts");

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(0L, reading.value(), "simulated epoch reads zero");
        assertEquals(state.packetBandwidth(), reading.max());
    }

    @Test
    void energyOverBandwidthEpochStaysObservable() {
        CatalogTransportBlockEntity wire = newEnergyWires().get(0);
        org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
        org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();
        long bandwidth = state.packetBandwidth();
        long offered = bandwidth + 1L;

        assertEquals(bandwidth + 1L, offered, "chosen offer must exceed bandwidth by one");
        // Pre-advance so a later advance past the first tick clears the epoch.
        state.advanceTick(10L);

        org.gt6modern.core.energy.EnergyPacket offer = new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                state.maximumPacketSize(), offered);
        state.accountAccepted(offer, offered, false);
        assertTrue(state.packetsThisTick() > bandwidth,
                "accepted packets stay above bandwidth, not clamped");
        assertTrue(state.burnCounter() > 0, "over-bandwidth accounting registers burn");

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(state.packetsThisTick(), reading.value(),
                "raw epoch above bandwidth is visible");
        assertEquals(bandwidth, reading.max(), "max stays bandwidth even when exceeded");

        state.advanceTick(11L);
        SensorReading cleared = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(0L, cleared.value(), "adjacent advance clears the observed epoch");
    }

    @Test
    void energyEpochSaturatesAtLongMaxLikeSensorStateClamp() {
        CatalogTransportBlockEntity wire = newEnergyWires().get(0);
        org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
        org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();

        state.advanceTick(10L);
        org.gt6modern.core.energy.EnergyPacket huge = new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 1L, Long.MAX_VALUE);
        state.accountAccepted(huge, Long.MAX_VALUE, false);
        state.accountAccepted(huge, Long.MAX_VALUE, false);
        assertEquals(Long.MAX_VALUE, state.packetsThisTick(),
                "packet epoch saturates at Long.MAX_VALUE");

        SensorReading reading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, wire));
        assertEquals(Long.MAX_VALUE, reading.value(), "raw epoch exposes saturated value");
        assertEquals(state.packetBandwidth(), reading.max());

        org.gt6modern.core.machine.sensor.SensorState sensorState =
                new org.gt6modern.core.machine.sensor.SensorState();
        sensorState.tick(reading.value(), reading.max());
        assertEquals(65535, sensorState.displayed());
        assertEquals(Integer.MAX_VALUE, sensorState.currentValue(),
                "ring average saturates to INT_MAX");
        assertEquals((int) state.packetBandwidth(), sensorState.currentMax(),
                "currentMax is the clamped rating");
    }

    @Test
    void energySnapshotPurityAgainstControlTwinAdvanceAndDecay() {
        CatalogTransportBlockEntity wire = newEnergyWires().get(0);
        org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime runtime = wire.energyRuntime();
        org.gt6modern.core.transport.energy.ElectricWireState state = runtime.state();
        long rating = state.maximumPacketSize();
        long bandwidth = state.packetBandwidth();
        long loss = state.perSegmentLoss();

        // Seed the live and control twin identically with overloaded burn.
        state.advanceTick(10L);
        org.gt6modern.core.energy.EnergyPacket overload = new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                rating, bandwidth + 1L);
        state.accountAccepted(overload, bandwidth + 1L, false);
        assertTrue(state.burnCounter() > 0, "seed must register burn");

        org.gt6modern.core.transport.energy.ElectricWireState twin =
                new org.gt6modern.core.transport.energy.ElectricWireState(rating, bandwidth, loss);
        twin.advanceTick(10L);
        twin.accountAccepted(overload, bandwidth + 1L, false);

        long packetsBefore = state.packetsThisTick();
        long wattsBefore = state.wattsThisTick();
        long lastWattageBefore = state.lastWattage();
        int burnBefore = state.burnCounter();
        long contactBefore = state.contactDamage();

        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
        presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));

        assertEquals(packetsBefore, state.packetsThisTick(), "read must not change packets");
        assertEquals(wattsBefore, state.wattsThisTick(), "read must not change watts");
        assertEquals(lastWattageBefore, state.lastWattage(), "read must not change last wattage");
        assertEquals(burnBefore, state.burnCounter(), "read must not change burn counter");
        assertEquals(contactBefore, state.contactDamage(), "contact damage directly unchanged");

        state.advanceTick(11L);
        twin.advanceTick(11L);
        assertEquals(twin.packetsThisTick(), state.packetsThisTick(), "same-tick packets");
        assertEquals(twin.wattsThisTick(), state.wattsThisTick(), "same-tick watts");
        assertEquals(twin.lastWattage(), state.lastWattage(), "same-tick last wattage");
        assertEquals(twin.burnCounter(), state.burnCounter(), "same-tick burn counter");
        assertEquals(twin.contactDamage(), state.contactDamage(), "same-tick contact damage");

        // Loaded-tick decay observes phase 2; drive both forward in lockstep.
        state.advanceTick(12L);
        state.advanceTick(13L);
        twin.advanceTick(12L);
        twin.advanceTick(13L);
        assertEquals(twin.burnCounter(), state.burnCounter(), "decay epoch stays in sync");
    }

    @Test
    void energyEveryEntryChargedRemovedAndStale() {
        var wireEntries = newEnergyWires();
        assertTrue(wireEntries.stream().anyMatch(w -> w.definition().kind() == TransportKind.ELECTRIC_WIRE));
        assertTrue(wireEntries.stream().anyMatch(w -> w.definition().kind() == TransportKind.ELECTRIC_CABLE));
        for (var wire : wireEntries) {
            var state = wire.energyRuntime().state();
            state.advanceTick(10L);
            state.accountAccepted(new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, state.maximumPacketSize(), 1L), 1L, false);
            SensorReading reading1 = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
            SensorReading reading2 = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
            assertEquals(new SensorReading(1L, state.packetBandwidth()), reading1);
            assertEquals(new SensorReading(1L, state.packetBandwidth()), reading2);
            assertEquals(state.maximumPacketSize(), state.wattsThisTick());
            assertNotEquals(reading1.value(), state.wattsThisTick());
            state.advanceTick(10L);
            SensorReading stillSame = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
            assertEquals(1L, stillSame.value());
            state.advanceTick(11L);
            SensorReading cleared = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire));
            assertEquals(0L, cleared.value());
            assertEquals(state.packetBandwidth(), cleared.max());
            wire.setRemoved();
            assertEquals(SensorReading.ZERO, presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire)));
        }
    }


    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        org.junit.jupiter.api.Assertions.assertTrue(reading.isPresent(),
            "existing progress source must remain representable");
        return reading.orElseThrow();
    }
}
