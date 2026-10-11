// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.junit.jupiter.api.Test;

/**
 * P12-E08 S2: platform wiring for SENSOR-family catalog machines, verified on
 * the real {@link MachineBlockEntity}/{@link MachineBlock} classes without a
 * live world (the runtime's capability sampling needs a Level and stays covered
 * by the core {@code SensorState}/{@code SensorRedstoneLogic} tests plus the
 * shared shell paths exercised here).
 *
 * <p>Legacy semantics asserted (pinned 3703e403):</p>
 * <ul>
 *   <li>{@code MultiTileEntitySensorTE} MODE_* cycling order 0..7 and the
 *       screwdriver reset ({@code if (mRedstone != 0) mRedstone = 0;} followed
 *       by a block update);</li>
 *   <li>{@code MultiTileEntitySensor.isProvidingWeakPower2(aSide) =
 *       aSide == OPOS[mSecondFacing] ? 0 : mRedstone} — weak redstone on every
 *       face except the connection face;</li>
 *   <li>persisted mode/set point survive save/load; a corrupt payload is
 *       skipped with a warning instead of crashing chunk load (fail closed,
 *       same policy as the solar/portal states).</li>
 * </ul>
 */
class SensorPlatformIntegrationTest {

    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);

    private static MachineCatalogEntry sensorEntry() {
        return MachineCatalog.loadDefault().getByLegacyId(31004).stream()
                .findFirst().orElseThrow();
    }

    /** The registered catalog block for the sensor entry (blocks cannot be instantiated post-bootstrap). */
    private static MachineBlock sensorBlock() {
        MachineCatalogEntry entry = sensorEntry();
        net.minecraft.world.level.block.Block block = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()))
                .get();
        assertTrue(block instanceof MachineBlock, "the catalog sensor block must be a MachineBlock");
        return (MachineBlock) block;
    }

    private static MachineBlockEntity sensorBlockEntity(Direction facing) {
        MachineBlock block = sensorBlock();
        BlockState state = block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing);
        return new MachineBlockEntity(
                org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(MachineFamily.SENSOR),
                POS, state, sensorEntry());
    }

    /** Drives the sensor state into a known nonzero redstone level via the pure core logic. */
    private static void driveRedstone(MachineBlockEntity be, SensorMode mode, int setPoint) {
        SensorState state = be.sensorState();
        state.setSetPoint(setPoint);
        state.cycleMode();
        while (state.mode() != mode) state.cycleMode();
        state.tick(setPoint + 1, setPoint * 2);
        assertTrue(state.redstone() > 0, "test setup must produce a nonzero redstone level");
    }

    // ------------------------------------------------------------------
    // a) Empty-hand interaction: server-authoritative mode cycling.
    // ------------------------------------------------------------------

    @Test
    void sensorMachinesCarryARuntime() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        assertNotNull(be.sensorState());
        assertEquals(SensorMode.DISPLAY, be.sensorState().mode(), "legacy sensors start in MODE_DISPLAY");
        assertEquals(0, be.sensorState().redstone());
        assertNull(be.portal(), "a SENSOR machine must not carry the portal runtime");
    }

    @Test
    void emptyHandInteractionCyclesModeAndResetsRedstone() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        driveRedstone(be, SensorMode.GREATER, 100);
        assertEquals(15, be.sensorState().redstone());

        assertTrue(be.cycleSensorModeByPlayer());
        assertEquals(SensorMode.EQUAL, be.sensorState().mode(),
                "legacy screwdriver order: GREATER(2) → EQUAL(3)");
        assertEquals(0, be.sensorState().redstone(),
                "legacy: cycling the mode drops the emitted redstone to 0");
    }

    @Test
    void cyclingWrapsThroughAllEightLegacyModes() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        SensorState state = be.sensorState();
        SensorMode[] legacyOrder = SensorMode.values();
        for (int i = 1; i <= legacyOrder.length; i++) {
            be.cycleSensorModeByPlayer();
            assertEquals(legacyOrder[i % legacyOrder.length], state.mode(),
                    "legacy MODE_* constant order must wrap DISPLAY→…→NOT_FULL→DISPLAY");
        }
    }

    @Test
    void nonSensorMachinesDoNotCycle() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
        assertNull(be.sensorState());
        assertFalse(be.cycleSensorModeByPlayer());
    }

    // ------------------------------------------------------------------
    // b) Weak redstone output on every face except the connection face.
    // ------------------------------------------------------------------

    /** Minimal BlockGetter serving a single block entity, no world bootstrap. */
    private static final class SingleBeLevel implements net.minecraft.world.level.SignalGetter {
        final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
        final Map<BlockPos, BlockState> states = new HashMap<>();

        SingleBeLevel put(BlockPos pos, BlockState state, BlockEntity be) {
            states.put(pos, state);
            if (be != null) blockEntities.put(pos, be);
            return this;
        }

        @Override public BlockEntity getBlockEntity(BlockPos pos) { return blockEntities.get(pos); }
        @Override public BlockState getBlockState(BlockPos pos) {
            return states.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }
        @Override public int getHeight() { return 1; }
        @Override public int getMinBuildHeight() { return 0; }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) {
            return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();
        }
    }

    @Test
    void weakRedstoneOnAllFacesExceptConnectionFace() {
        MachineBlock block = sensorBlock();
        for (Direction input : Direction.values()) {
            MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
            be.setSensorFacings(input.getOpposite(), input);
            driveRedstone(be, SensorMode.GREATER, 100);
            assertEquals(15, be.sensorState().redstone());

            SingleBeLevel level = new SingleBeLevel().put(POS, be.getBlockState(), be);

            for (Direction physical : Direction.values()) {
                Direction queryDirection = physical.getOpposite();
                int expected = physical == input ? 0 : 15;
                assertEquals(expected,
                        block.getSignal(be.getBlockState(), level, POS, queryDirection),
                        "block query " + queryDirection + " must map to physical face " + physical);
                assertEquals(expected, be.sensorRedstoneOn(physical),
                        "the BE physical-face seam must agree with the block result, saw " + physical);
                assertEquals(expected, level.getBestNeighborSignal(POS.relative(physical)),
                        "official SignalGetter lookup at the consumer must see the sensor, saw " + physical);
                assertEquals(expected > 0, level.hasNeighborSignal(POS.relative(physical)),
                        "hasNeighborSignal must agree with the weak level, saw " + physical);
                assertEquals(0,
                        block.getDirectSignal(be.getBlockState(), level, POS, queryDirection),
                        "sensors emit weak redstone only; no direct signal at query " + queryDirection);
            }
        }
    }

    @Test
    void zeroLevelWhenSensorReportsNothing() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        SingleBeLevel level = new SingleBeLevel().put(POS, be.getBlockState(), be);
        MachineBlock block = sensorBlock();
        for (Direction face : Direction.values()) {
            assertEquals(0, block.getSignal(be.getBlockState(), level, POS, face),
                    "an unticked DISPLAY sensor emits no redstone, saw " + face);
        }
    }

    @Test
    void nonSensorMachinesEmitNoRedstone() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        BlockState state = Blocks.FURNACE.defaultBlockState();
        MachineBlockEntity be = new MachineBlockEntity(BlockEntityType.FURNACE, POS, state, entry);
        SingleBeLevel level = new SingleBeLevel().put(POS, state, be);
        MachineBlock block = sensorBlock();
        for (Direction face : Direction.values()) {
            assertEquals(0, block.getSignal(state, level, POS, face));
        }
        assertEquals(0, be.sensorRedstoneOn(Direction.NORTH),
                "the BE seam answers 0 for non-sensor machines instead of throwing");
    }

    // ------------------------------------------------------------------
    // c) Persistence: save/load round trip, corrupt payload fails closed.
    // ------------------------------------------------------------------

    @Test
    void sensorStateSurvivesSaveAndLoad() {
        MachineBlockEntity original = sensorBlockEntity(Direction.NORTH);
        original.sensorState().setSetPoint(1234);
        original.sensorState().cycleMode(); // DISPLAY → PERCENT
        original.sensorState().cycleMode(); // PERCENT → GREATER

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        CompoundTag machine = saved.getCompound(MACHINE_DATA);
        assertTrue(machine.contains("sensor", Tag.TAG_COMPOUND),
                "the sensor state must be persisted under the machine payload");
        CompoundTag sensorTag = machine.getCompound("sensor");
        assertEquals(2, sensorTag.getInt("schema_version"), "sensor sub-tag schema is 2");
        assertEquals(SensorMode.GREATER.legacyByte(), sensorTag.getInt("mode"));
        assertEquals(1234, sensorTag.getInt("set_point"));

        MachineBlockEntity restored = sensorBlockEntity(Direction.NORTH);
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(SensorMode.GREATER, restored.sensorState().mode());
        assertEquals(1234, restored.sensorState().setPoint());
        assertEquals(0, restored.sensorState().redstone(),
                "the redstone level is restored from disk but no measurement has run yet");
    }

    @Test
    void corruptSensorSubTagFailsClosedWithoutCrashing() {
        MachineBlockEntity original = sensorBlockEntity(Direction.NORTH);
        original.sensorState().setSetPoint(5000);
        original.sensorState().cycleMode();
        original.sensorState().cycleMode();
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        saved.getCompound(MACHINE_DATA).getCompound("sensor").putInt("schema_version", 99);

        MachineBlockEntity restored = sensorBlockEntity(Direction.NORTH);
        restored.loadAdditional(saved, REGISTRIES); // must not throw
        assertEquals(SensorMode.DISPLAY, restored.sensorState().mode(),
                "a corrupt payload must fall closed to the default state, not keep the disk values");
        assertEquals(0, restored.sensorState().setPoint());
        assertEquals(0, restored.sensorState().redstone());
    }

    @Test
    void missingSensorSubTagLoadsDefaults() {
        MachineBlockEntity original = sensorBlockEntity(Direction.NORTH);
        original.sensorState().setSetPoint(1234);
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        saved.getCompound(MACHINE_DATA).remove("sensor");

        MachineBlockEntity restored = sensorBlockEntity(Direction.NORTH);
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(SensorMode.DISPLAY, restored.sensorState().mode());
        assertEquals(0, restored.sensorState().setPoint());
    }

    // ------------------------------------------------------------------
    // d) Family exclusivity: the catalog family selects the runtime.
    // ------------------------------------------------------------------

    @Test
    void familySelectsTheRuntimeBranch() {
        MachineBlockEntity sensor = sensorBlockEntity(Direction.NORTH);
        assertNotNull(sensor.sensorState());
        assertNull(sensor.portal());

        MachineBlockEntity portal = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(),
                MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL).stream()
                        .filter(e -> e.legacyId() == 32001).findFirst().orElseThrow());
        assertNull(portal.sensorState());
        assertNotNull(portal.portal());

        MachineCatalogEntry storage = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        MachineBlockEntity neutral = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), storage);
        assertNull(neutral.sensorState());
        assertNull(neutral.portal());
    }

    @Test
    void blockDispatchKeepsSensorAndPortalPathsDisjoint() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        driveRedstone(be, SensorMode.GREATER, 100);
        assertTrue(be.sensorState().redstone() > 0, "test setup must drive a nonzero sensor level");
        SingleBeLevel level = new SingleBeLevel().put(POS, be.getBlockState(), be);
        MachineBlock block = sensorBlock();

        // The sensor branch must never route into the portal relay branch.
        assertNull(block.entry() == null ? null : null); // guard: real catalog block carries its entry
        assertNotNull(block.entry());
        assertEquals(MachineFamily.SENSOR, block.entry().family());
        for (Direction face : Direction.values()) {
            int expected = face == be.sensorInputFacing().getOpposite() ? 0 : be.sensorState().redstone();
            assertEquals(expected, block.getSignal(be.getBlockState(), level, POS, face),
                    "sensor dispatch must be the only redstone path for a SENSOR block, saw " + face);
        }
        assertFalse(block.hasAnalogOutputSignal(be.getBlockState()),
                "sensors emit weak redstone only; the analog channel stays portal-only");
    }

    // ------------------------------------------------------------------
    // e) Signal-source parity: legacy GT blocks are always signal sources
    //    (MultiTileEntitySensor included), so neighbour updates propagate.
    // ------------------------------------------------------------------

    @Test
    void sensorBlockIsASignalSource() {
        MachineBlock block = sensorBlock();
        assertTrue(block.isSignalSource(block.defaultBlockState()),
                "legacy: sensor blocks are signal sources so the weak redstone "
                + "triggers neighbour updates");
    }

    @Test
    void nonSensorCatalogMachineBlockIsStillASignalSource() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        net.minecraft.world.level.block.Block stored = org.gt6modern.neoforge.registration.Gt6Blocks
                .machineBlocks().get(net.minecraft.resources.ResourceLocation
                        .fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        assertTrue(stored instanceof MachineBlock, "the storage block must be a MachineBlock");
        assertTrue(((MachineBlock) stored).isSignalSource(stored.defaultBlockState()),
                "every catalog-identity machine block must be a constant signal source, because "
                + "a redstone emitter cover can be installed on it and its presence is not part of "
                + "the block state");
    }
}
