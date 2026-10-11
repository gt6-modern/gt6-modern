// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.junit.jupiter.api.Test;

/**
 * B04: sensor panel shell wiring — facings, persistence and the compact client
 * visual payload. Exercises the real {@link MachineBlockEntity} without a live
 * world; permission-gated tool paths are covered by native tool tests later.
 */
class B04SensorPanelShellTest {

    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SENSOR_VISUAL = "gt6modern_sensor_visual";
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(3, 70, 5);

    private static MachineCatalogEntry sensorEntry() {
        return MachineCatalog.loadDefault().getByLegacyId(31004).stream()
                .findFirst().orElseThrow();
    }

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
                .setValue(HorizontalDirectionalBlock.FACING, facing);
        return new MachineBlockEntity(
                Gt6BlockEntities.familyType(MachineFamily.SENSOR),
                POS, state, sensorEntry());
    }

    // ------------------------------------------------------------------
    // a) Facings: default sampling convention and explicit set, no block state.
    // ------------------------------------------------------------------

    @Test
    void defaultFacingsPreserveOldSamplingSide() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        assertEquals(Direction.SOUTH, be.sensorFrontFacing());
        assertEquals(Direction.NORTH, be.sensorInputFacing());
    }

    @Test
    void setSensorFacingsChangesOnlySensorFields() {
        MachineBlockEntity be = sensorBlockEntity(Direction.EAST);
        BlockState before = be.getBlockState();
        be.setSensorFacings(Direction.UP, Direction.DOWN);
        assertEquals(Direction.UP, be.sensorFrontFacing());
        assertEquals(Direction.DOWN, be.sensorInputFacing());
        assertEquals(before, be.getBlockState(), "facings must never touch the block state");
        assertEquals(Direction.EAST, be.getBlockState().getValue(HorizontalDirectionalBlock.FACING));
    }

    @Test
    void setSensorFacingsWorksForAllSixDirections() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        BlockState before = be.getBlockState();
        for (Direction front : Direction.values()) {
            Direction input = front.getOpposite();
            be.setSensorFacings(front, input);
            assertEquals(front, be.sensorFrontFacing());
            assertEquals(input, be.sensorInputFacing());
            assertEquals(before, be.getBlockState(),
                    "no sensor-facing block state property may be introduced");
        }
    }

    @Test
    void equalFacingsAreRejected() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        assertThrows(IllegalArgumentException.class,
                () -> be.setSensorFacings(Direction.UP, Direction.UP));
        assertThrows(NullPointerException.class,
                () -> be.setSensorFacings(null, Direction.UP));
    }

    // ------------------------------------------------------------------
    // b) Persistence: full ring, facings, hex flag and display survive.
    // ------------------------------------------------------------------

    @Test
    void fullSensorStateSurvivesSaveAndLoad() {
        MachineBlockEntity original = sensorBlockEntity(Direction.NORTH);
        original.setSensorFacings(Direction.EAST, Direction.WEST);
        original.sensorState().toggleHexadecimal();
        original.sensorState().setSetPoint(4321);
        original.sensorState().setAveragingLength(4);
        original.sensorState().tick(11, 20);
        original.sensorState().tick(22, 40);

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        CompoundTag sensorTag = saved.getCompound(MACHINE_DATA).getCompound("sensor");
        assertEquals(2, sensorTag.getInt("schema_version"));
        assertTrue(sensorTag.contains("averaging", Tag.TAG_INT_ARRAY));
        assertArrayEquals(original.sensorState().averagingValues(), sensorTag.getIntArray("averaging"));
        assertEquals(original.sensorState().averagingIndex(), sensorTag.getInt("averaging_index"));
        assertEquals(original.sensorState().displayed(), sensorTag.getInt("displayed"));
        assertEquals(original.sensorState().currentValue(), sensorTag.getInt("current_value"));
        assertEquals(original.sensorState().currentMax(), sensorTag.getInt("current_max"));
        assertEquals(original.sensorState().redstone(), sensorTag.getInt("redstone"));

        MachineBlockEntity restored = sensorBlockEntity(Direction.NORTH);
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(Direction.EAST, restored.sensorFrontFacing());
        assertEquals(Direction.WEST, restored.sensorInputFacing());
        assertEquals(original.sensorState().mode(), restored.sensorState().mode());
        assertTrue(restored.sensorState().hexadecimal());
        assertEquals(4321, restored.sensorState().setPoint());
        assertEquals(4, restored.sensorState().averagingLength());
        assertEquals(original.sensorState().redstone(), restored.sensorState().redstone());
        assertEquals(original.sensorState().displayed(), restored.sensorState().displayed());
        assertEquals(original.sensorState().currentValue(), restored.sensorState().currentValue());
        assertEquals(original.sensorState().currentMax(), restored.sensorState().currentMax());
        assertEquals(original.sensorState().averagingIndex(), restored.sensorState().averagingIndex());
        assertArrayEquals(original.sensorState().averagingValues(), restored.sensorState().averagingValues());

        original.sensorState().tick(77, 100);
        restored.sensorState().tick(77, 100);
        assertArrayEquals(original.sensorState().averagingValues(), restored.sensorState().averagingValues());
        assertEquals(original.sensorState().averagingIndex(), restored.sensorState().averagingIndex());
        assertEquals(original.sensorState().currentValue(), restored.sensorState().currentValue());
        assertEquals(original.sensorState().currentMax(), restored.sensorState().currentMax());
        assertEquals(original.sensorState().displayed(), restored.sensorState().displayed());
    }

    @Test
    void legacySchemaMigratesConnectionToFacings() {
        MachineBlockEntity restored = sensorBlockEntity(Direction.EAST);
        CompoundTag save = new CompoundTag();
        restored.saveAdditional(save, REGISTRIES);

        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putInt("schema_version", 1);
        legacyTag.putInt("mode", SensorMode.GREATER.legacyByte());
        legacyTag.putInt("set_point", 777);
        save.getCompound(MACHINE_DATA).put("sensor", legacyTag);

        restored.loadAdditional(save, REGISTRIES);
        assertEquals(SensorMode.GREATER, restored.sensorState().mode());
        assertEquals(777, restored.sensorState().setPoint());
        assertEquals(Direction.EAST, restored.sensorInputFacing());
        assertEquals(Direction.WEST, restored.sensorFrontFacing());
        assertEquals(0, restored.sensorState().redstone());
        assertEquals(1, restored.sensorState().averagingLength());
    }

    @Test
    void corruptAndMissingPayloadResetEverythingOnReusedEntity() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        be.setSensorFacings(Direction.UP, Direction.DOWN);
        be.sensorState().toggleHexadecimal();
        be.sensorState().setSetPoint(999);
        be.sensorState().setAveragingLength(5);

        CompoundTag corrupt = new CompoundTag();
        be.saveAdditional(corrupt, REGISTRIES);
        CompoundTag corruptSensor = new CompoundTag();
        corruptSensor.putInt("schema_version", 99);
        corrupt.getCompound(MACHINE_DATA).put("sensor", corruptSensor);

        be.loadAdditional(corrupt, REGISTRIES);
        assertEquals(SensorMode.DISPLAY, be.sensorState().mode());
        assertEquals(0, be.sensorState().setPoint());
        assertFalse(be.sensorState().hexadecimal());
        assertEquals(1, be.sensorState().averagingLength());
        assertEquals(Direction.SOUTH, be.sensorFrontFacing());
        assertEquals(Direction.NORTH, be.sensorInputFacing());

        be.setSensorFacings(Direction.UP, Direction.DOWN);
        be.sensorState().toggleHexadecimal();
        be.sensorState().setSetPoint(999);
        be.sensorState().setAveragingLength(5);

        CompoundTag missing = new CompoundTag();
        be.saveAdditional(missing, REGISTRIES);
        missing.getCompound(MACHINE_DATA).remove("sensor");

        be.loadAdditional(missing, REGISTRIES);
        assertEquals(SensorMode.DISPLAY, be.sensorState().mode());
        assertEquals(0, be.sensorState().setPoint());
        assertFalse(be.sensorState().hexadecimal());
        assertEquals(1, be.sensorState().averagingLength());
        assertEquals(Direction.SOUTH, be.sensorFrontFacing());
        assertEquals(Direction.NORTH, be.sensorInputFacing());
    }

    // ------------------------------------------------------------------
    // c) Client visual payload: compact, non-authoritative.
    // ------------------------------------------------------------------

    @Test
    void updateTagCarriesCompactVisualWithoutRing() {
        MachineBlockEntity be = sensorBlockEntity(Direction.NORTH);
        be.setSensorFacings(Direction.EAST, Direction.WEST);
        be.sensorState().setAveragingLength(4);
        be.sensorState().tick(5, 9);

        CompoundTag tag = be.getUpdateTag(REGISTRIES);
        assertTrue(tag.contains(SENSOR_VISUAL, Tag.TAG_COMPOUND));
        CompoundTag visual = tag.getCompound(SENSOR_VISUAL);
        assertFalse(visual.contains("averaging"), "the visual payload must omit the ring array");
        assertEquals(Direction.EAST.getName(), visual.getString("front"));
        assertEquals(Direction.WEST.getName(), visual.getString("input"));
    }

    @Test
    void handleUpdateTagSetsOnlyClientVisualWithoutMutatingState() {
        MachineBlockEntity source = sensorBlockEntity(Direction.NORTH);
        source.setSensorFacings(Direction.EAST, Direction.WEST);
        source.sensorState().setSetPoint(321);
        source.sensorState().setAveragingLength(3);
        source.sensorState().tick(4, 8);
        CompoundTag tag = source.getUpdateTag(REGISTRIES);

        MachineBlockEntity receiver = sensorBlockEntity(Direction.NORTH);
        receiver.handleUpdateTag(tag, REGISTRIES);

        // The receiver's authoritative state and facings stay untouched.
        assertEquals(SensorMode.DISPLAY, receiver.sensorState().mode());
        assertEquals(0, receiver.sensorState().setPoint());
        assertEquals(1, receiver.sensorState().averagingLength());
        assertEquals(Direction.SOUTH, receiver.sensorFrontFacing());
        assertEquals(Direction.NORTH, receiver.sensorInputFacing());
        assertEquals(0, receiver.sensorState().redstone());

        assertNotNull(receiver.sensorPanelVisual());
        assertEquals(SensorPanelCodec.loadVisual(tag.getCompound(SENSOR_VISUAL)),
                receiver.sensorPanelVisual());
    }

    @Test
    void malformedVisualIsCleared() {
        MachineBlockEntity receiver = sensorBlockEntity(Direction.NORTH);
        SensorPanelCodec.Visual fallback = receiver.sensorPanelVisual();

        SensorPanelCodec.Visual remoteVisual = new SensorPanelCodec.Visual(
                0, false, 123, 321, 7, 0, Direction.EAST, Direction.WEST);
        CompoundTag validTag = new CompoundTag();
        validTag.put(SENSOR_VISUAL, SensorPanelCodec.saveVisual(remoteVisual));
        receiver.handleUpdateTag(validTag, REGISTRIES);
        assertEquals(remoteVisual, receiver.sensorPanelVisual());
        assertEquals(0, receiver.sensorState().setPoint());

        CompoundTag malformedTag = new CompoundTag();
        CompoundTag malformedVisual = new CompoundTag();
        malformedVisual.putInt("schema_version", 99);
        malformedTag.put(SENSOR_VISUAL, malformedVisual);
        receiver.handleUpdateTag(malformedTag, REGISTRIES);
        assertEquals(fallback, receiver.sensorPanelVisual());

        receiver.handleUpdateTag(validTag, REGISTRIES);
        assertEquals(remoteVisual, receiver.sensorPanelVisual());
        receiver.handleUpdateTag(new CompoundTag(), REGISTRIES);
        assertEquals(fallback, receiver.sensorPanelVisual());

        assertEquals(SensorMode.DISPLAY, receiver.sensorState().mode());
        assertEquals(0, receiver.sensorState().setPoint());
        assertEquals(1, receiver.sensorState().averagingLength());
        assertEquals(Direction.SOUTH, receiver.sensorFrontFacing());
        assertEquals(Direction.NORTH, receiver.sensorInputFacing());
        assertEquals(0, receiver.sensorState().redstone());
    }

    @Test
    void nonSensorMachinesHaveNoVisual() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
                net.minecraft.world.level.block.entity.BlockEntityType.FURNACE, POS,
                net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(), entry);
        assertNull(be.sensorPanelVisual());
    }
}
