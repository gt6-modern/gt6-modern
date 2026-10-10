// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.energy.ElectricWireState;
import org.gt6modern.core.transport.energy.LaserWireState;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Transport-flow measurement (electrometer / laserometer). Pure read-only
 * look at the transport block entity neighbouring the sensor on its input side.
 * No chunk force-loading, no capability lookup, no mutation, no temporal
 * freshness inference: values are taken from the wire state's last-tick
 * telemetry as-is.
 */
final class SensorTransportMeasurements {

    private SensorTransportMeasurements() {}

    /**
     * Measure a transport-flow reading. Only the two transport-flow kinds are
     * supported; anything else throws. A non-server or null level yields ZERO.
     */
    static SensorReading measure(SensorMeasurementKind kind, Level level, BlockPos sensorPos, Direction inputSide) {
        if (!kind.isTransportFlowFamily()) {
            throw new IllegalArgumentException("unsupported transport measurement kind: " + kind);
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
        var blockEntity = chunk.getBlockEntities().get(target);
        if (blockEntity == null || blockEntity.isRemoved()) {
            return SensorReading.ZERO;
        }
        if (!(blockEntity instanceof CatalogTransportBlockEntity transport)) {
            return SensorReading.ZERO;
        }
        if (kind == SensorMeasurementKind.ELECTROMETER) {
            var runtime = transport.energyRuntime();
            if (runtime == null) {
                return SensorReading.ZERO;
            }
            return electricReading(runtime.state());
        }
        if (kind == SensorMeasurementKind.LASEROMETER) {
            var runtime = transport.laserRuntime();
            if (runtime == null) {
                return SensorReading.ZERO;
            }
            return laserReading(runtime.state());
        }
        return SensorReading.ZERO;
    }

    /**
     * Pure electric-wire reading helper. Exposed package-private for
     * deterministic tests: value = last tick's delivered EU, max = per-packet
     * rating multiplied by bandwidth. Takes the state as-is; never advances or
     * copies it.
     */
    static SensorReading electricReading(ElectricWireState state) {
        if (state == null) {
            return SensorReading.ZERO;
        }
        long value = state.lastWattage();
        long max = state.maximumPacketSize() * state.packetBandwidth();
        return new SensorReading(value, max);
    }

    /**
     * Pure laser-wire reading helper. value = last tick's transferred LU,
     * max is the pinned 65535 scale ceiling (values above are reported as-is,
     * not clamped). Takes the state as-is.
     */
    static SensorReading laserReading(LaserWireState state) {
        if (state == null) {
            return SensorReading.ZERO;
        }
        return new SensorReading(state.lastTransferred(), 65535L);
    }
}
