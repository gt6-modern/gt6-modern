// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * P12-E06 S3: per-item battery charge state, the modern counterpart of the legacy
 * battery item NBT pair ({@code NBT_ENERGY}/{@code NBT_CAPACITY}). Charge and
 * discharge granularity is packet-based and owned by the host machine (the legacy
 * battery box passes its own {@code mInput}/{@code mOutput} as packet sizes), so
 * only the stored/capacity pair lives here.
 */
public record BatteryItemEnergy(long stored, long capacity) {
    public static final Codec<BatteryItemEnergy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.LONG.fieldOf("stored").forGetter(BatteryItemEnergy::stored),
        Codec.LONG.fieldOf("capacity").forGetter(BatteryItemEnergy::capacity)
    ).apply(instance, BatteryItemEnergy::new));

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
