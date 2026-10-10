// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Fluid-pipe pressure measurement (gibblometer / kilo-gibblometer). Pure
 * read-only look at the transport block entity neighbouring the sensor on its
 * input side. The raw aggregate fluid-pipe inventory/capacity is sourced from
 * the transport block entity's pressure telemetry and scaled through the
 * kind's signed divisor. No chunk force-loading, no capability lookup, no
 * ticking, no filters, no clocks and no cached provider: the value is taken
 * from the provider as-is.
 */
final class SensorPressureMeasurements {

    private SensorPressureMeasurements() {}

    /**
     * Measure a fluid-pipe pressure reading. Only the two pressure kinds are
     * supported; anything else throws. A non-server, null level or null side
     * yields ZERO.
     */
    static SensorReading measure(SensorMeasurementKind kind, Level level, BlockPos sensorPos, Direction inputSide) {
        if (!kind.isPressureFamily()) {
            throw new IllegalArgumentException("unsupported pressure measurement kind: " + kind);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return SensorReading.ZERO;
        }
        if (inputSide == null) {
            return SensorReading.ZERO;
        }
        BlockPos target = sensorPos.relative(inputSide);
        LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
        if (chunk == null) {
            return SensorReading.ZERO;
        }
        BlockEntity blockEntity = chunk.getBlockEntities().get(target);
        return measureSource(kind, blockEntity);
    }

    /**
     * Pure source-reading helper. Rejects a wrong kind with
     * {@link IllegalArgumentException}; a missing, removed or non-transport
     * block entity, or a non-fluid source, yields ZERO. A present fluid source
     * is mapped through the kind's signed divisor against the provider's raw
     * aggregate inventory/capacity.
     */
    static SensorReading measureSource(SensorMeasurementKind kind, BlockEntity blockEntity) {
        if (!kind.isPressureFamily()) {
            throw new IllegalArgumentException("unsupported pressure measurement kind: " + kind);
        }
        if (blockEntity == null || blockEntity.isRemoved()) {
            return SensorReading.ZERO;
        }
        if (!(blockEntity instanceof CatalogTransportBlockEntity transport)) {
            return SensorReading.ZERO;
        }
        Optional<SensorReading> raw = transport.pressureReading();
        if (raw.isEmpty()) {
            return SensorReading.ZERO;
        }
        SensorReading rawReading = raw.get();
        return kind.pressureReading(rawReading.value(), rawReading.max());
    }
}
