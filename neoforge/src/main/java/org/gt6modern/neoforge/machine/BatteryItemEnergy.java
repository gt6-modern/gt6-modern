// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * This component is only charge data and never grants energy capability.
 * Registered passive item identity supplies family, voltage, capacity, direction
 * and per-call packet limit; the box supplies requested packet size.
 *
 * <p>Persistent payload schema 1: {schema_version:1, stored, capacity}. Encode
 * always writes the exact int marker; on decode a genuinely absent marker is
 * migrated from the pre-versioned {stored, capacity} layout, while any present
 * but wrong-typed or unsupported marker fails decode and is never
 * reinterpreted as legacy.</p>
 */
public record BatteryItemEnergy(long stored, long capacity) {
    /** Current persistent payload schema. */
    public static final int SCHEMA_VERSION = 1;

    /**
     * Persistent codec. Direct map-based codec so marker presence is observable:
     * absent marker = legacy migration, present-but-wrong marker = decode error.
     */
    public static final Codec<BatteryItemEnergy> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<BatteryItemEnergy, T>> decode(DynamicOps<T> ops, T input) {
            DataResult<MapLike<T>> mapResult = ops.getMap(input);
            if (mapResult.error().isPresent()) {
                return DataResult.error(() -> "Battery charge payload is not a map");
            }
            MapLike<T> map = mapResult.getOrThrow();
            if (map.entries().anyMatch(entry -> ops.getStringValue(entry.getFirst())
                    .result().filter("schema_version"::equals).isPresent())) {
                T marker = map.get("schema_version");
                T canonical = ops.createInt(SCHEMA_VERSION);
                if (marker == null || !marker.equals(canonical)) {
                    return DataResult.error(() -> "Unsupported battery charge schema marker");
                }
            }
            T storedTag = map.get("stored");
            T capacityTag = map.get("capacity");
            if (storedTag == null || capacityTag == null) {
                return DataResult.error(() -> "Battery charge payload missing stored/capacity");
            }
            DataResult<Long> storedResult = Codec.LONG.parse(ops, storedTag);
            if (storedResult.error().isPresent()) {
                return DataResult.error(() -> "Battery charge stored is not a long");
            }
            DataResult<Long> capacityResult = Codec.LONG.parse(ops, capacityTag);
            if (capacityResult.error().isPresent()) {
                return DataResult.error(() -> "Battery charge capacity is not a long");
            }
            long stored = storedResult.getOrThrow();
            long capacity = capacityResult.getOrThrow();
            if (capacity < 0 || stored < 0 || stored > capacity) {
                return DataResult.error(
                    () -> "Invalid battery charge state: " + stored + "/" + capacity);
            }
            return DataResult.success(Pair.of(new BatteryItemEnergy(stored, capacity), input));
        }

        @Override
        public <T> DataResult<T> encode(BatteryItemEnergy value, DynamicOps<T> ops, T prefix) {
            return ops.mapBuilder()
                .add("schema_version", ops.createInt(SCHEMA_VERSION))
                .add("stored", ops.createLong(value.stored()))
                .add("capacity", ops.createLong(value.capacity()))
                .build(prefix);
        }
    };

    public static final StreamCodec<ByteBuf, BatteryItemEnergy> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_LONG, BatteryItemEnergy::stored,
        ByteBufCodecs.VAR_LONG, BatteryItemEnergy::capacity,
        BatteryItemEnergy::new
    );

    public BatteryItemEnergy {
        if (capacity < 0 || stored < 0 || stored > capacity) {
            throw new IllegalArgumentException("Invalid battery charge state: " + stored + "/" + capacity);
        }
    }

    /** Returns the state after storing up to {@code units} (whole units, clamped at capacity). */
    public BatteryItemEnergy withAdded(long units) {
        return new BatteryItemEnergy(Math.min(capacity, stored + Math.max(0, units)), capacity);
    }

    /** Returns the state after removing up to {@code units}, clamped at zero. */
    public BatteryItemEnergy withRemoved(long units) {
        return new BatteryItemEnergy(Math.max(0, stored - Math.max(0, units)), capacity);
    }
}
