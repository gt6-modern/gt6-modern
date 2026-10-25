// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.energy.ElectricWireState;
import org.gt6modern.core.transport.energy.LaserWireState;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Transport-flow measurement (electrometer / laserometer / tachometer). Pure read-only
 * look at the transport block entity neighbouring the sensor on its input side.
 * No chunk force-loading, no capability lookup, no mutation, no temporal
 * freshness inference: values are taken from the transport provider's last-tick
 * telemetry as-is.
 */
final class SensorTransportMeasurements {

    private SensorTransportMeasurements() {}

    /**
     * Measure a transport-flow reading. Only the transport-flow kinds are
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
        ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(
                serverLevel, sensorPos.relative(inputSide), inputSide.getOpposite());
        BlockEntity blockEntity = target == null ? null : target.blockEntity();
        return measureSource(kind, blockEntity);
    }

    /**
     * Pure leaf reading source. Rejects a wrong kind with
     * {@link IllegalArgumentException}; a null, removed or non-transport
     * block entity, or a missing runtime for the requested transport type, yields
     * ZERO. A present runtime is mapped through the corresponding transport
     * reading helper.
     */
    static SensorReading measureSource(SensorMeasurementKind kind, BlockEntity blockEntity) {
        if (!kind.isTransportFlowFamily()) {
            throw new IllegalArgumentException("unsupported transport measurement kind: " + kind);
        }
        if (blockEntity == null || blockEntity.isRemoved()) {
            return SensorReading.ZERO;
        }
        if (kind == SensorMeasurementKind.TACHOMETER && blockEntity instanceof CustomGearboxBlockEntity gearbox) {
            return gearbox.rotationReading();
        }
        if (!(blockEntity instanceof CatalogTransportBlockEntity transport)) {
            return SensorReading.ZERO;
        }
        if (kind == SensorMeasurementKind.TACHOMETER) {
            return transport.axleRotationReading().orElse(SensorReading.ZERO);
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
