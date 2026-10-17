// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * B04 progressmeter adapter checks for the dedicated battery-box / crystal-charger
 * host {@link BatteryBoxBlockEntity}, which {@link SensorProgressMeasurements}
 * reads as {@code energyStored() / bufferMax()} (raw long).
 *
 * <p>Persisted fixtures route their buffer through the provider load path, which
 * clamps an over-max value down to the buffer ceiling; that clamp is a property of
 * these fixtures only. Live reception can still exceed max and is covered by native
 * tests, not here.</p>
 *
 * <p>Every expected voltage and buffer maximum is taken from this test's own
 * pinned literal table, never from {@link LegacyVoltages} or provider output.
 * Hosts are the real catalog blocks instantiated through the production
 * {@code EntityBlock#newBlockEntity} path. Provider readings are produced only
 * through {@link SensorProgressMeasurements} and then fed into
 * {@link SensorState}; no live world tick is claimed.</p>
 */
class B04BatteryProgressMeasurementsTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String DATA = "gt6modern_battery_box";

    /** Pinned literal voltages for tiers 0..9 (independent of the provider table). */
    private static final long[] TIER_VOLTAGES = {
        8L, 32L, 128L, 512L, 2048L, 8192L, 32768L, 131072L, 524288L, 2097152L
    };

    private record HostRange(int[] ids, int slots, String legacyClass) {}

    private static int[] range(int start) {
        int[] ids = new int[10];
        for (int i = 0; i < 10; i++) {
            ids[i] = start + i;
        }
        return ids;
    }

    private static final List<HostRange> HOST_RANGES = List.of(
            new HostRange(range(10080), 4, "MultiTileEntityBatteryBox"),
            new HostRange(range(10090), 16, "MultiTileEntityBatteryBoxLarge"),
            new HostRange(range(10130), 4, "MultiTileEntityCrystalCharger"),
            new HostRange(range(10140), 16, "MultiTileEntityCrystalChargerLarge"));

    // ------------------------------------------------------------------
    // Real host resolution (catalog by legacy id, real registrations)
    // ------------------------------------------------------------------

    private static MachineCatalogEntry catalogEntry(int legacyId) {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        assertEquals(1, matches.size(), "legacy id " + legacyId + " must resolve to exactly one catalog entry");
        return matches.get(0);
    }

    private static Block hostBlock(int legacyId) {
        String id = catalogEntry(legacyId).id().toString();
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        if (supplier == null) {
            throw new AssertionError("no registered block for catalog id " + id + " (legacy " + legacyId + ")");
        }
        return supplier.get();
    }

    private static BlockState hostState(int legacyId) {
        return hostBlock(legacyId).defaultBlockState();
    }

    private static BlockEntity newHostEntity(BlockState state, String what) {
        if (!(state.getBlock() instanceof EntityBlock entityBlock)) {
            throw new AssertionError(what + " block is not an EntityBlock");
        }
        return entityBlock.newBlockEntity(BlockPos.ZERO, state);
    }

    private static BatteryBoxBlockEntity newBox(int legacyId) {
        BlockState state = hostState(legacyId);
        BlockEntity be = newHostEntity(state, "legacy " + legacyId);
        if (!(be instanceof BatteryBoxBlockEntity box)) {
            throw new AssertionError("legacy id " + legacyId + " did not create a BatteryBoxBlockEntity");
        }
        assertSame(Gt6BlockEntities.BATTERY_BOX.get(), box.getType(),
                "dedicated host type for legacy " + legacyId);
        return box;
    }

    private static int slotCount(BatteryBoxBlockEntity box) {
        return box.saveWithFullMetadata(REGISTRIES)
                .getCompound(DATA)
                .getList("slots", Tag.TAG_COMPOUND)
                .size();
    }

    private static SensorReading read(BatteryBoxBlockEntity box) {
        return presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, box));
    }

    /**
     * Complete outer NBT tag for a real load: the payload is produced by the live
     * entity (all owned fields present and typed), then scalars are overwritten and
     * cell stacks installed. This is an NBT fixture, not a live world tick.
     */
    private static CompoundTag fixturePayload(int legacyId, long energy, int mode, boolean stopped,
                                              long totalEmitted, List<ItemStack> cells) {
        BatteryBoxBlockEntity seed = newBox(legacyId);
        CompoundTag outer = seed.saveWithFullMetadata(REGISTRIES);
        CompoundTag root = outer.getCompound(DATA);
        root.putLong("energy", energy);
        root.putInt("mode", mode);
        root.putBoolean("stopped", stopped);
        root.putLong("total_emitted", totalEmitted);
        int slots = root.getList("slots", Tag.TAG_COMPOUND).size();
        ListTag slotList = new ListTag();
        for (int i = 0; i < slots; i++) {
            ItemStack cell = i < cells.size() ? cells.get(i) : null;
            slotList.add(cell == null || cell.isEmpty() ? new CompoundTag() : cell.save(REGISTRIES));
        }
        root.put("slots", slotList);
        outer.put(DATA, root);
        return outer;
    }

    private static BatteryBoxBlockEntity loadFixture(CompoundTag outer) {
        String machineId = outer.getCompound(DATA).getString("machine_id");
        ResourceLocation catalogId = ResourceLocation.parse(machineId);
        var supplier = Gt6Blocks.machineBlocks().get(catalogId);
        if (supplier == null) {
            throw new AssertionError("payload machine_id has no registered block: " + machineId);
        }
        BlockState state = supplier.get().defaultBlockState();
        BlockEntity be = BlockEntity.loadStatic(BlockPos.ZERO, state, outer, REGISTRIES);
        if (!(be instanceof BatteryBoxBlockEntity box)) {
            throw new AssertionError("payload machine_id is not a dedicated battery host: " + machineId);
        }
        return box;
    }

    /** Registered passive EU cell by catalog legacy id 14001, resolved through the catalog. */
    private static ItemStack passiveEuCell(long stored, long capacity, String name) {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(14001);
        assertEquals(1, matches.size(), "legacy 14001 must resolve to exactly one catalog entry");
        String id = matches.get(0).id().toString();
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        if (supplier == null) {
            throw new AssertionError("no registered block for passive cell id " + id);
        }
        ItemStack cell = new ItemStack(supplier.get());
        cell.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        cell.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return cell;
    }

    // ------------------------------------------------------------------
    // (1) Forty dedicated host types, exact legacyClass and independent maxima
    // ------------------------------------------------------------------

    @Test
    void allFortyLegacyIdsResolveToExactClassAndDedicatedHost() {
        // Every host range id must carry the pinned legacyClass exactly.
        int total = 0;
        for (HostRange range : HOST_RANGES) {
            for (int legacyId : range.ids()) {
                MachineCatalogEntry entry = catalogEntry(legacyId);
                assertEquals(legacyId, entry.legacyId(), "catalog legacy id for " + legacyId);
                assertEquals(range.legacyClass(), entry.legacyClass(),
                        "legacyClass for legacy " + legacyId);

                BlockState state = hostState(legacyId);
                BlockEntity be = newHostEntity(state, "legacy " + legacyId);
                assertTrue(be instanceof BatteryBoxBlockEntity,
                        "legacy " + legacyId + " must resolve to a dedicated battery host, got "
                                + (be == null ? "null" : be.getClass().getName()));
                total++;
            }
        }
        assertEquals(40, total, "four legacy classes x ten ids");

        // Full-catalog structural assertion: exactly the four legacyClass values above,
        // forty entries total, ten per legacyClass.
        List<MachineCatalogEntry> hosts = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> HOST_RANGES.stream()
                        .anyMatch(r -> r.legacyClass().equals(e.legacyClass())))
                .toList();
        assertEquals(40, hosts.size(), "exactly forty dedicated host catalog entries");
        for (HostRange range : HOST_RANGES) {
            long count = hosts.stream()
                    .filter(e -> range.legacyClass().equals(e.legacyClass()))
                    .count();
            assertEquals(10L, count, "ten entries for legacyClass " + range.legacyClass());
        }
    }

    @Test
    void everyHostEmptyReadsZeroOverIndependentMaxAndNonzeroReadsIndependentExpectation() {
        for (HostRange range : HOST_RANGES) {
            for (int i = 0; i < range.ids().length; i++) {
                int legacyId = range.ids()[i];
                long voltage = TIER_VOLTAGES[i];
                long expectedMax = Math.multiplyExact(voltage, 320L * range.slots());

                BatteryBoxBlockEntity empty = newBox(legacyId);
                assertEquals(range.slots(), slotCount(empty), "slot count for legacy " + legacyId);
                assertEquals(expectedMax, empty.bufferMax(), "buffer max for legacy " + legacyId);

                SensorReading emptyReading = read(empty);
                assertEquals(0L, emptyReading.value(), "empty buffer for legacy " + legacyId);
                assertEquals(expectedMax, emptyReading.max(), "empty max for legacy " + legacyId);

                long expectedEnergy = voltage; // one packet worth, always <= independent max
                CompoundTag payload = fixturePayload(legacyId, expectedEnergy, 2, false, 7L, List.of());
                BatteryBoxBlockEntity loaded = loadFixture(payload);
                assertEquals(expectedEnergy, loaded.energyStored(), "persisted energy for legacy " + legacyId);
                SensorReading reading = read(loaded);
                assertEquals(expectedEnergy, reading.value(), "nonzero buffer for legacy " + legacyId);
                assertEquals(expectedMax, reading.max(), "nonzero max for legacy " + legacyId);
            }
        }
    }

    // ------------------------------------------------------------------
    // (2) Read purity: full outer NBT + cell components unchanged
    // ------------------------------------------------------------------

    @Test
    void repeatedReadsPreserveFullOuterNbtAndCellComponents() {
        long energy = 4096L;
        ItemStack cell = passiveEuCell(500L, 1_000L, "read-purity-name");
        CompoundTag payload = fixturePayload(10080, energy, 3, true, 77L, List.of(cell));
        BatteryBoxBlockEntity box = loadFixture(payload);

        CompoundTag before = box.saveWithFullMetadata(REGISTRIES);
        ItemStack cellBefore = box.itemHandler(null).getStackInSlot(0).copy();
        assertEquals(energy, box.energyStored(), "fixture energy");
        assertEquals("read-purity-name",
                cellBefore.get(DataComponents.CUSTOM_NAME).getString(), "fixture cell name");
        assertEquals(500L, cellBefore.get(Gt6DataComponents.BATTERY_ENERGY.get()).stored(), "fixture cell stored");

        SensorReading first = read(box);
        SensorReading second = read(box);
        assertEquals(first, second, "repeated reads must be stable");
        assertEquals(energy, first.value(), "reading is the buffer, not the cell charge");
        assertNotEquals(first.value(), 500L, "buffer must not equal the unequal cell charge");

        assertEquals(before, box.saveWithFullMetadata(REGISTRIES),
                "repeated reads must not change the full outer NBT");
        ItemStack cellAfter = box.itemHandler(null).getStackInSlot(0);
        assertTrue(ItemStack.isSameItemSameComponents(cellBefore, cellAfter),
                "cell item and components unchanged");
        assertEquals(cellBefore.getCount(), cellAfter.getCount(), "cell count unchanged");
        assertEquals(500L, cellAfter.get(Gt6DataComponents.BATTERY_ENERGY.get()).stored(),
                "cell stored charge unchanged by reads");
        assertEquals(1_000L, cellAfter.get(Gt6DataComponents.BATTERY_ENERGY.get()).capacity(),
                "cell capacity unchanged by reads");
    }

    // ------------------------------------------------------------------
    // (3) Null / removed / kind validation on a real host
    // ------------------------------------------------------------------

    @Test
    void nullRemovedAndAllNonProgressKindsBehave() {
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, null)),
                "null source reads ZERO");

        BatteryBoxBlockEntity live = newBox(10080);
        assertThrows(IllegalArgumentException.class,
                () -> presentProgressReading(SensorProgressMeasurements.measureSource(null, live)),
                "null kind must throw");
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isProgressFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> presentProgressReading(SensorProgressMeasurements.measureSource(kind, live)),
                    "non-progress kind " + kind + " must throw for a progressmeter source");
        }

        for (int legacyId : new int[] {10080, 10090, 10130, 10140}) {
            BatteryBoxBlockEntity removed = newBox(legacyId);
            removed.setRemoved();
            assertEquals(SensorReading.ZERO,
                    presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, removed)),
                    "removed host reads ZERO for legacy " + legacyId);
        }
    }

    // ------------------------------------------------------------------
    // (4) Consumer → SensorState fixed expectations from real box fixtures
    // ------------------------------------------------------------------

    /** box 10080 max = 8 * 320 * 4 = 10240; fed through measureSource then SensorState. */
    private static SensorReading box10080(long stored) {
        CompoundTag payload = fixturePayload(10080, stored, 0, false, 0L, List.of());
        return read(loadFixture(payload));
    }

    @Test
    void consumerModesMatchFixedExpectationsOnRealBoxReadings() {
        // energy 5120 / max 10240.
        SensorReading half = box10080(5120L);
        SensorReading full = box10080(10240L);
        assertEquals(5120L, half.value(), "half buffer value");
        assertEquals(10240L, half.max(), "box max");
        assertEquals(10240L, full.value(), "full buffer value");

        SensorState display = new SensorState(SensorMode.DISPLAY, 0);
        display.tick(half.value(), half.max());
        assertEquals(5120, display.displayed(), "DISPLAY shows the value truncated to a short");
        assertEquals(0, display.redstone(), "DISPLAY emits no redstone");

        SensorState percent = new SensorState(SensorMode.PERCENT, 0);
        percent.tick(half.value(), half.max());
        assertEquals(50, percent.displayed(), "PERCENT displays 100 * 5120 / 10240 = 50");
        assertEquals(8, percent.redstone(), "PERCENT scales 50 onto 0..15 as 8");

        SensorState fullState = new SensorState(SensorMode.FULL, 0);
        fullState.tick(full.value(), full.max());
        assertEquals(15, fullState.redstone(), "FULL at value == max emits 15");

        SensorState fullHalf = new SensorState(SensorMode.FULL, 0);
        fullHalf.tick(half.value(), half.max());
        assertEquals(0, fullHalf.redstone(), "FULL at half of max emits 0");

        SensorState notFullHalf = new SensorState(SensorMode.NOT_FULL, 0);
        notFullHalf.tick(half.value(), half.max());
        assertEquals(15, notFullHalf.redstone(), "NOT_FULL at half of max emits 15");

        SensorState notFullAtMax = new SensorState(SensorMode.NOT_FULL, 0);
        notFullAtMax.tick(full.value(), full.max());
        assertEquals(0, notFullAtMax.redstone(), "NOT_FULL at max emits 0");
    }

    @Test
    void averagingUsesRealSourceReadingsAndTracksLatestMax() {
        SensorReading first = box10080(400L);               // 400 / 10240
        SensorReading second = read(loadFixture(fixturePayload(10090, 800L, 0, false, 0L, List.of())));
        assertEquals(400L, first.value(), "first source value");
        assertEquals(10240L, first.max(), "first source max");
        assertEquals(800L, second.value(), "second source value (large box)");
        assertEquals(40960L, second.max(), "second source max (large box 8*320*16)");

        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(4);
        assertEquals(4, state.averagingLength(), "configured window length");

        state.tick(first.value(), first.max());
        assertEquals(100, state.currentValue(), "average over 4 slots with one 400 entry = 100");
        assertEquals(10240, state.currentMax(), "currentMax is the latest sample's max");

        state.tick(second.value(), second.max());
        assertEquals(300, state.currentValue(), "average over 4 slots with 400 and 800 = 300");
        assertEquals(40960, state.currentMax(), "currentMax tracks the newer larger max, not averaged");
    }

    @Test
    void removedNonzeroSourceReadsZeroThenFillsSensorToFull() {
        SensorReading live = box10080(5120L);
        assertEquals(5120L, live.value(), "live source is nonzero");
        assertNotEquals(SensorReading.ZERO, live, "live source differs from ZERO");

        CompoundTag payload = fixturePayload(10080, 5120L, 0, false, 0L, List.of());
        BatteryBoxBlockEntity box = loadFixture(payload);
        box.setRemoved();
        SensorReading removed = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, box));
        assertEquals(SensorReading.ZERO, removed, "removed source reads ZERO");

        SensorState state = new SensorState(SensorMode.FULL, 0);
        state.tick(removed.value(), removed.max());
        assertEquals(15, state.redstone(), "FULL on the removed zero reading emits 15");
    }

    // ------------------------------------------------------------------
    // (5) High-tier long values and saturated SensorState
    // ------------------------------------------------------------------

    private static final long TIER9_LARGE_MAX = 2_097_152L * 320L * 16L; // 10_737_418_240

    @Test
    void highTierPersistedBufferAboveIntMaxReadsAsLongAndFillsSensor() {
        assertEquals(10_737_418_240L, TIER9_LARGE_MAX, "pinned large tier-9 max literal");
        long stored = 3_000_000_000L;
        assertTrue(stored > Integer.MAX_VALUE, "fixture must exceed int max");
        assertTrue(stored < TIER9_LARGE_MAX, "fixture must stay below buffer max");

        SensorReading reading = read(loadFixture(
                fixturePayload(10099, stored, 0, false, 0L, List.of())));
        assertEquals(stored, reading.value(), "raw long reading above int max");
        assertEquals(TIER9_LARGE_MAX, reading.max(), "raw long max");

        SensorState state = new SensorState(SensorMode.FULL, 0);
        state.tick(reading.value(), reading.max());
        assertEquals(Integer.MAX_VALUE, state.currentValue(), "saturated value clamps to INT_MAX");
        assertEquals(Integer.MAX_VALUE, state.currentMax(), "saturated max clamps to INT_MAX");
        assertEquals(15, state.redstone(), "both above INT_MAX and equal after saturation reads FULL");
    }

    @Test
    void highTierTinyBufferReadsNotFull() {
        SensorReading tiny = read(loadFixture(
                fixturePayload(10099, 64L, 0, false, 0L, List.of())));
        assertEquals(64L, tiny.value(), "tiny buffer value");
        assertEquals(TIER9_LARGE_MAX, tiny.max(), "high-tier max");

        SensorState state = new SensorState(SensorMode.NOT_FULL, 0);
        state.tick(tiny.value(), tiny.max());
        assertEquals(64, state.currentValue(), "small value is not saturated");
        assertEquals(15, state.redstone(), "tiny buffer below max reads NOT_FULL as 15");
    }

    // ------------------------------------------------------------------
    // (6) Documented boundary: persisted fixtures clamp, live reception may not
    // ------------------------------------------------------------------

    @Test
    void persistedOverMaxBufferIsClampedByTheLoadPath() {
        long overMax = TIER9_LARGE_MAX + 1_000_000L;
        SensorReading reading = read(loadFixture(
                fixturePayload(10099, overMax, 0, false, 0L, List.of())));
        assertEquals(TIER9_LARGE_MAX, reading.value(), "provider load clamps an over-max buffer to max");
        assertEquals(TIER9_LARGE_MAX, reading.max(), "max is the buffer ceiling");
    }

    // ------------------------------------------------------------------
    // (7) Real non-battery hosts stay excluded (three exact verified hosts)
    // ------------------------------------------------------------------

    @Test
    void registeredNonBatteryHostsStayExcludedFromTheBatteryAdapters() {
        // (a) Passive EU cell 14001: a real PassiveBatteryBlockEntity, excluded from battery adapters.
        BlockEntity passiveBe = newHostEntity(hostState(14001), "legacy 14001");
        assertTrue(passiveBe instanceof PassiveBatteryBlockEntity,
                "legacy 14001 must create a PassiveBatteryBlockEntity, got " + passiveBe.getClass().getName());
        CompoundTag passiveOuter = passiveBe.saveWithFullMetadata(REGISTRIES);
        passiveOuter.getCompound("gt6modern_passive_battery").putLong("energy", 123L);
        BlockEntity reloadedPassive =
                BlockEntity.loadStatic(BlockPos.ZERO, hostState(14001), passiveOuter, REGISTRIES);
        assertTrue(reloadedPassive instanceof PassiveBatteryBlockEntity,
                "reloaded 14001 must stay a PassiveBatteryBlockEntity, got "
                        + reloadedPassive.getClass().getName());
        assertEquals(123L,
                reloadedPassive.saveWithFullMetadata(REGISTRIES)
                        .getCompound("gt6modern_passive_battery").getLong("energy"),
                "passive battery persisted energy retained");
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(
                        SensorMeasurementKind.PROGRESSMETER, reloadedPassive)),
                "passive EU cell host must not be a battery adapter source");

        // (b) Electric heater 10001: a real EnergyConverterBlockEntity, excluded from battery adapters.
        BlockEntity converterBe = newHostEntity(hostState(10001), "legacy 10001");
        assertTrue(converterBe instanceof EnergyConverterBlockEntity,
                "legacy 10001 must create an EnergyConverterBlockEntity, got "
                        + converterBe.getClass().getName());
        CompoundTag converterOuter = converterBe.saveWithFullMetadata(REGISTRIES);
        converterOuter.getCompound("gt6modern_energy_converter").putLong("storage", 1L);
        BlockEntity reloadedConverter =
                BlockEntity.loadStatic(BlockPos.ZERO, hostState(10001), converterOuter, REGISTRIES);
        assertTrue(reloadedConverter instanceof EnergyConverterBlockEntity,
                "reloaded 10001 must stay an EnergyConverterBlockEntity, got "
                        + reloadedConverter.getClass().getName());
        assertEquals(1L,
                reloadedConverter.saveWithFullMetadata(REGISTRIES)
                        .getCompound("gt6modern_energy_converter").getLong("storage"),
                "converter persisted storage retained");
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(
                        SensorMeasurementKind.PROGRESSMETER, reloadedConverter)),
                "energy converter host must not be a battery adapter source");

        // (c) Basic machine 20001: a real MachineBlockEntity with a basicProcessing stream, excluded.
        BlockEntity basicBe = newHostEntity(hostState(20001), "legacy 20001");
        assertTrue(basicBe instanceof MachineBlockEntity,
                "legacy 20001 must create a MachineBlockEntity, got " + basicBe.getClass().getName());
        assertNotNull(((MachineBlockEntity) basicBe).basicProcessing(),
                "legacy 20001 must expose a basicProcessing stream");
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(
                        SensorMeasurementKind.PROGRESSMETER, basicBe)),
                "basic processing machine host must not be a battery adapter source");
    }

    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        org.junit.jupiter.api.Assertions.assertTrue(reading.isPresent(),
            "existing progress source must remain representable");
        return reading.orElseThrow();
    }
}
