// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.junit.jupiter.api.Test;

class B04SensorPanelCodecTest {

    @Test
    void schemaTwoRoundTripPreservesCompleteSnapshot() {
        SensorState state = new SensorState(SensorMode.SCALE, 0);
        state.tick(120L, 480L);
        state.setAveragingLength(4);
        state.tick(120L, 480L);
        state.tick(240L, 480L);
        state.toggleHexadecimal();
        state.setSetPoint(65000);

        SensorState.Snapshot before = state.snapshot();
        assertEquals(65000, before.setPoint());
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        SensorPanelCodec.Loaded loaded = SensorPanelCodec.load(tag, Direction.UP);

        SensorState.Snapshot after = loaded.state().snapshot();
        assertEquals(before.mode(), after.mode());
        assertEquals(before.hexadecimal(), after.hexadecimal());
        assertEquals(before.setPoint(), after.setPoint());
        assertEquals(before.redstone(), after.redstone());
        assertEquals(before.displayed(), after.displayed());
        assertEquals(before.currentValue(), after.currentValue());
        assertEquals(before.currentMax(), after.currentMax());
        assertEquals(before.averagingIndex(), after.averagingIndex());
        assertArrayEquals(before.averagingValues(), after.averagingValues());
        assertEquals(Direction.NORTH, loaded.front());
        assertEquals(Direction.SOUTH, loaded.input());
    }

    @Test
    void schemaOneMigrationResetsReadingsAndDerivesFacings() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("mode", SensorMode.GREATER.ordinal());
        tag.putInt("set_point", 9999);

        SensorPanelCodec.Loaded loaded = SensorPanelCodec.load(tag, Direction.WEST);

        assertEquals(SensorMode.GREATER, loaded.state().mode());
        assertEquals(9999, loaded.state().setPoint());
        assertEquals(0, loaded.state().currentValue());
        assertEquals(0, loaded.state().currentMax());
        assertEquals(0, loaded.state().displayed());
        assertEquals(1, loaded.state().averagingLength());
        assertEquals(Direction.EAST, loaded.front());
        assertEquals(Direction.WEST, loaded.input());
        assertFalse(loaded.state().hexadecimal());
    }

    @Test
    void unknownSchemaThrows() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 7);
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void malformedTypeThrows() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putString("redstone", "9");
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void malformedModeThrows() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putInt("mode", 99);
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void unknownDirectionThrows() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putString("front", "sideways");
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void equalFacingsThrow() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putString("input", Direction.NORTH.getName());
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void oversizedAveragingArrayThrows() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putIntArray("averaging", new int[40000]);
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void outOfRangeIndexThrows() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        tag.putIntArray("averaging", new int[] {0, 0});
        tag.putInt("averaging_index", 5);
        assertThrows(IllegalArgumentException.class,
            () -> SensorPanelCodec.load(tag, Direction.NORTH));
    }

    @Test
    void visualRoundTripIsCompactAndBounded() {
        SensorState state = new SensorState(SensorMode.PERCENT, 100);
        state.setAveragingLength(7);
        state.tick(50L, 100L);

        SensorPanelCodec.Visual visual =
            SensorPanelCodec.visual(state, Direction.EAST, Direction.WEST);
        CompoundTag tag = SensorPanelCodec.saveVisual(visual);
        assertFalse(tag.contains("averaging"));

        SensorPanelCodec.Visual loaded = SensorPanelCodec.loadVisual(tag);
        assertEquals(visual.mode(), loaded.mode());
        assertEquals(visual.hexadecimal(), loaded.hexadecimal());
        assertEquals(visual.displayed(), loaded.displayed());
        assertEquals(visual.setPoint(), loaded.setPoint());
        assertEquals(visual.averagingLength(), loaded.averagingLength());
        assertEquals(visual.redstone(), loaded.redstone());
        assertEquals(visual.front(), loaded.front());
        assertEquals(visual.input(), loaded.input());
    }

    @Test
    void visualRejectsMalformedVersion() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 9);
        tag.putInt("mode", 0);
        assertThrows(IllegalArgumentException.class, () -> SensorPanelCodec.loadVisual(tag));
    }

    @Test
    void visualRejectsOutOfRangeFields() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        CompoundTag tag = SensorPanelCodec.saveVisual(
            SensorPanelCodec.visual(state, Direction.NORTH, Direction.SOUTH));
        tag.putInt("redstone", 99);
        assertThrows(IllegalArgumentException.class, () -> SensorPanelCodec.loadVisual(tag));
    }

    @Test
    void coreSnapshotAndVisualStaySeparate() {
        SensorState state = new SensorState(SensorMode.FULL, 0);
        state.setAveragingLength(5);
        CompoundTag full = SensorPanelCodec.save(state, Direction.NORTH, Direction.SOUTH);
        assertTrue(full.contains("averaging"));
        assertEquals(5, full.getIntArray("averaging").length);

        CompoundTag compact = SensorPanelCodec.saveVisual(
            SensorPanelCodec.visual(state, Direction.NORTH, Direction.SOUTH));
        assertFalse(compact.contains("averaging"));
    }

    private static void assertArrayEquals(int[] expected, int[] actual) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], "index " + i);
        }
    }
}
