// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;

/**
 * Persistence and compact client payload codec for the B04 sensor panel.
 *
 * <p>Schema contract:</p>
 * <ul>
 *   <li>schema = 2 is the current full sensor save. It stores the complete
 *       {@link SensorState.Snapshot} (mode, hex, set point, redstone, display,
 *       current value/max, ring index and the full averaging array) plus the
 *       front/input facings as stable {@link Direction#getName()} strings.</li>
 *   <li>schema = 1 is the legacy save. It only carries mode and set point; the
 *       facings are migrated from a single external connection, the readings
 *       and ring are reset exactly like loading an unpopulated legacy tile.</li>
 * </ul>
 *
 * <p>The visual payload is intentionally compact and MUST NOT contain the
 * averaging array; it is schema 1 of the client packet and only reports the
 * fields the renderer needs.</p>
 */
public final class SensorPanelCodec {
    public static final int SCHEMA_CURRENT = 2;
    public static final int SCHEMA_LEGACY = 1;
    public static final int SCHEMA_VISUAL = 1;

    private static final String KEY_SCHEMA = "schema_version";
    private static final String KEY_MODE = "mode";
    private static final String KEY_HEX = "hex";
    private static final String KEY_SET_POINT = "set_point";
    private static final String KEY_REDSTONE = "redstone";
    private static final String KEY_DISPLAYED = "displayed";
    private static final String KEY_CURRENT_VALUE = "current_value";
    private static final String KEY_CURRENT_MAX = "current_max";
    private static final String KEY_AVERAGING_INDEX = "averaging_index";
    private static final String KEY_AVERAGING = "averaging";
    private static final String KEY_FRONT = "front";
    private static final String KEY_INPUT = "input";

    private static final String KEY_AVERAGING_LENGTH = "averaging_length";

    private static final int MIN_AVERAGING = 1;
    private static final int MAX_AVERAGING = 32767;
    private static final int MAX_LEGACY_SET_POINT = 9999;
    private static final int MAX_HEX_SET_POINT = 65535;

    private SensorPanelCodec() { }

    /** Result of a full sensor load: the restored state plus both facings. */
    public record Loaded(SensorState state, Direction front, Direction input) { }

    /**
     * Serializes the full sensor state using the current schema. The snapshot's
     * complete ring array and index are preserved verbatim.
     */
    public static CompoundTag save(SensorState state, Direction front, Direction input) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(front, "front");
        Objects.requireNonNull(input, "input");
        if (front == input) {
            throw new IllegalArgumentException("Sensor front and input must differ");
        }
        SensorState.Snapshot snapshot = state.snapshot();

        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_SCHEMA, SCHEMA_CURRENT);
        tag.putInt(KEY_MODE, snapshot.mode().legacyByte() & 0xFF);
        tag.putBoolean(KEY_HEX, snapshot.hexadecimal());
        tag.putInt(KEY_SET_POINT, snapshot.setPoint());
        tag.putInt(KEY_REDSTONE, snapshot.redstone());
        tag.putInt(KEY_DISPLAYED, snapshot.displayed());
        tag.putInt(KEY_CURRENT_VALUE, snapshot.currentValue());
        tag.putInt(KEY_CURRENT_MAX, snapshot.currentMax());
        tag.putInt(KEY_AVERAGING_INDEX, snapshot.averagingIndex());
        tag.putIntArray(KEY_AVERAGING, snapshot.averagingValues());
        tag.putString(KEY_FRONT, front.getName());
        tag.putString(KEY_INPUT, input.getName());
        return tag;
    }

    /**
     * Loads a full sensor save, accepting both schemas. The legacy migration
     * derives the facings from {@code oldConnection} and resets all readings
     * and the averaging ring, mirroring an empty tile before any tick.
     */
    public static Loaded load(CompoundTag tag, Direction oldConnection) {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(oldConnection, "oldConnection");
        if (!tag.contains(KEY_SCHEMA, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing or non-int sensor schema");
        }
        int schema = tag.getInt(KEY_SCHEMA);
        if (schema == SCHEMA_LEGACY) {
            return loadLegacy(tag, oldConnection);
        }
        if (schema == SCHEMA_CURRENT) {
            return loadCurrent(tag);
        }
        throw new IllegalArgumentException("Unknown sensor schema: " + schema);
    }

    private static Loaded loadLegacy(CompoundTag tag, Direction oldConnection) {
        if (!tag.contains(KEY_MODE, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Legacy sensor mode must be an int");
        }
        int mode = tag.getInt(KEY_MODE);
        SensorMode sensorMode = modeFromLegacyId(mode);
        if (!tag.contains(KEY_SET_POINT, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Legacy sensor set point must be an int");
        }
        int setPoint = tag.getInt(KEY_SET_POINT);
        if (setPoint < 0 || setPoint > MAX_LEGACY_SET_POINT) {
            throw new IllegalArgumentException("Legacy sensor set point out of range: " + setPoint);
        }

        SensorState.Snapshot snapshot = new SensorState.Snapshot(
            sensorMode, false, setPoint, 0, 0, 0, 0, 0, new int[] {0});
        SensorState state = SensorState.restore(snapshot);
        Direction front = oldConnection.getOpposite();
        Direction input = oldConnection;
        return new Loaded(state, front, input);
    }

    private static Loaded loadCurrent(CompoundTag tag) {
        requireType(tag, KEY_MODE, Tag.TAG_INT);
        requireType(tag, KEY_HEX, Tag.TAG_BYTE);
        requireType(tag, KEY_SET_POINT, Tag.TAG_INT);
        requireType(tag, KEY_REDSTONE, Tag.TAG_INT);
        requireType(tag, KEY_DISPLAYED, Tag.TAG_INT);
        requireType(tag, KEY_CURRENT_VALUE, Tag.TAG_INT);
        requireType(tag, KEY_CURRENT_MAX, Tag.TAG_INT);
        requireType(tag, KEY_AVERAGING_INDEX, Tag.TAG_INT);
        requireType(tag, KEY_AVERAGING, Tag.TAG_INT_ARRAY);
        requireType(tag, KEY_FRONT, Tag.TAG_STRING);
        requireType(tag, KEY_INPUT, Tag.TAG_STRING);

        SensorMode mode = modeFromLegacyId(tag.getInt(KEY_MODE));
        boolean hexadecimal = tag.getBoolean(KEY_HEX);
        int setPoint = tag.getInt(KEY_SET_POINT);
        int redstone = tag.getInt(KEY_REDSTONE);
        int displayed = tag.getInt(KEY_DISPLAYED);
        int currentValue = tag.getInt(KEY_CURRENT_VALUE);
        int currentMax = tag.getInt(KEY_CURRENT_MAX);
        int averagingIndex = tag.getInt(KEY_AVERAGING_INDEX);
        int[] averaging = tag.getIntArray(KEY_AVERAGING);

        if (averaging.length < MIN_AVERAGING || averaging.length > MAX_AVERAGING) {
            throw new IllegalArgumentException("Averaging array length out of range: " + averaging.length);
        }
        if (setPoint < 0 || setPoint > MAX_HEX_SET_POINT) {
            throw new IllegalArgumentException("Sensor set point out of range: " + setPoint);
        }

        Direction front = directionByName(tag.getString(KEY_FRONT), KEY_FRONT);
        Direction input = directionByName(tag.getString(KEY_INPUT), KEY_INPUT);
        if (front == input) {
            throw new IllegalArgumentException("Sensor front and input must differ");
        }

        SensorState.Snapshot snapshot = new SensorState.Snapshot(
            mode, hexadecimal, setPoint, redstone, displayed,
            currentValue, currentMax, averagingIndex, averaging);
        SensorState state = SensorState.restore(snapshot);
        return new Loaded(state, front, input);
    }

    /** Compact client-facing snapshot; deliberately omits the averaging array. */
    public record Visual(
        int mode,
        boolean hexadecimal,
        int displayed,
        int setPoint,
        int averagingLength,
        int redstone,
        Direction front,
        Direction input) {

        public Visual {
            modeFromLegacyId(mode);
            if (displayed < 0 || displayed > 65535) {
                throw new IllegalArgumentException("displayed out of range: " + displayed);
            }
            if (setPoint < 0 || setPoint > MAX_HEX_SET_POINT) {
                throw new IllegalArgumentException("setPoint out of range: " + setPoint);
            }
            if (averagingLength < MIN_AVERAGING || averagingLength > MAX_AVERAGING) {
                throw new IllegalArgumentException("averagingLength out of range: " + averagingLength);
            }
            if (redstone < 0 || redstone > 15) {
                throw new IllegalArgumentException("redstone out of range: " + redstone);
            }
            Objects.requireNonNull(front, "front");
            Objects.requireNonNull(input, "input");
            if (front == input) {
                throw new IllegalArgumentException("front and input must differ");
            }
        }
    }

    /** Builds the compact visual payload from live state and facings. */
    public static Visual visual(SensorState state, Direction front, Direction input) {
        Objects.requireNonNull(state, "state");
        return new Visual(
            state.mode().legacyByte() & 0xFF,
            state.hexadecimal(),
            state.displayed(),
            state.setPoint(),
            state.averagingLength(),
            state.redstone(),
            front,
            input);
    }

    /** Serializes the compact visual payload using the visual schema. No ring array is written. */
    public static CompoundTag saveVisual(Visual visual) {
        Objects.requireNonNull(visual, "visual");
        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_SCHEMA, SCHEMA_VISUAL);
        tag.putInt(KEY_MODE, visual.mode() & 0xFF);
        tag.putBoolean(KEY_HEX, visual.hexadecimal());
        tag.putInt(KEY_DISPLAYED, visual.displayed());
        tag.putInt(KEY_SET_POINT, visual.setPoint());
        tag.putInt(KEY_AVERAGING_LENGTH, visual.averagingLength());
        tag.putInt(KEY_REDSTONE, visual.redstone());
        tag.putString(KEY_FRONT, visual.front().getName());
        tag.putString(KEY_INPUT, visual.input().getName());
        return tag;
    }

    /** Parses and validates a compact visual payload. Rejects malformed versions, types, ranges and facings. */
    public static Visual loadVisual(CompoundTag tag) {
        Objects.requireNonNull(tag, "tag");
        if (!tag.contains(KEY_SCHEMA, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing or non-int visual schema");
        }
        if (tag.getInt(KEY_SCHEMA) != SCHEMA_VISUAL) {
            throw new IllegalArgumentException("Unknown visual schema: " + tag.getInt(KEY_SCHEMA));
        }
        requireType(tag, KEY_MODE, Tag.TAG_INT);
        requireType(tag, KEY_HEX, Tag.TAG_BYTE);
        requireType(tag, KEY_DISPLAYED, Tag.TAG_INT);
        requireType(tag, KEY_SET_POINT, Tag.TAG_INT);
        requireType(tag, KEY_AVERAGING_LENGTH, Tag.TAG_INT);
        requireType(tag, KEY_REDSTONE, Tag.TAG_INT);
        requireType(tag, KEY_FRONT, Tag.TAG_STRING);
        requireType(tag, KEY_INPUT, Tag.TAG_STRING);

        int mode = tag.getInt(KEY_MODE);
        modeFromLegacyId(mode);
        Direction front = directionByName(tag.getString(KEY_FRONT), KEY_FRONT);
        Direction input = directionByName(tag.getString(KEY_INPUT), KEY_INPUT);
        if (front == input) {
            throw new IllegalArgumentException("Visual front and input must differ");
        }
        return new Visual(
            mode,
            tag.getBoolean(KEY_HEX),
            tag.getInt(KEY_DISPLAYED),
            tag.getInt(KEY_SET_POINT),
            tag.getInt(KEY_AVERAGING_LENGTH),
            tag.getInt(KEY_REDSTONE),
            front,
            input);
    }

    private static SensorMode modeFromLegacyId(int id) {
        SensorMode[] values = SensorMode.values();
        if (id < 0 || id >= values.length) {
            throw new IllegalArgumentException("Sensor mode out of range: " + id);
        }
        return values[id];
    }

    private static Direction directionByName(String name, String key) {
        Direction direction = Direction.byName(name);
        if (direction == null) {
            throw new IllegalArgumentException("Unknown direction for " + key + ": " + name);
        }
        return direction;
    }

    private static void requireType(CompoundTag tag, String key, int expected) {
        if (!tag.contains(key, expected)) {
            throw new IllegalArgumentException("Field " + key + " must be tag type " + expected);
        }
    }
}
