// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.transport.CatalogRedstoneRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Progressmeter supports mass storage count/capacity, redstone progressValue/16000,
 * and electric wire/cable packetsThisTick/packetBandwidth.
 * Reads the raw latest provider epoch without advancing or normalizing.
 * Missing, removed and unsupported block entities return SensorReading.ZERO.
 * Never null.
 */
final class SensorProgressMeasurements {

    /** Legacy redstone-wire progress max, from the pinned source. */
    private static final long REDSTONE_PROGRESS_MAX = 16000L;

    private SensorProgressMeasurements() {}

    /**
     * Measure a progressmeter reading. Only {@link SensorMeasurementKind#PROGRESSMETER}
     * is supported; a null or other kind throws. A non-server, null level,
     * null sensor position or null input side yields ZERO.
     */
    static SensorReading measure(SensorMeasurementKind kind, Level level, BlockPos sensorPos, Direction inputSide) {
        if (kind == null || !kind.isProgressFamily()) {
            throw new IllegalArgumentException("unsupported progress measurement kind: " + kind);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return SensorReading.ZERO;
        }
        if (sensorPos == null || inputSide == null) {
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
     * Pure source-reading helper. Rejects a null or wrong kind with
     * {@link IllegalArgumentException}. A missing, removed or unsupported block
     * entity yields ZERO. The three supported families are a mass-storage
     * machine (whole count / capacity), a redstone-wire transport (legacy
     * progress value / 16000) and an energy-wire transport (latest raw
     * accounting-epoch packets / packet bandwidth).</p>
     */
    static SensorReading measureSource(SensorMeasurementKind kind, BlockEntity blockEntity) {
        if (kind == null || !kind.isProgressFamily()) {
            throw new IllegalArgumentException("unsupported progress measurement kind: " + kind);
        }
        if (blockEntity == null || blockEntity.isRemoved()) {
            return SensorReading.ZERO;
        }
        if (blockEntity instanceof MachineBlockEntity machine) {
            CatalogMassStorageRuntime massStorage = machine.massStorage();
            if (massStorage != null) {
                return new SensorReading(massStorage.wholeCount(), massStorage.capacity());
            }
            return SensorReading.ZERO;
        }
        if (blockEntity instanceof CatalogTransportBlockEntity transport) {
            CatalogRedstoneRuntime redstoneRuntime = transport.redstoneRuntime();
            if (redstoneRuntime != null) {
                return new SensorReading(redstoneRuntime.progressValue(), REDSTONE_PROGRESS_MAX);
            }
            org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime energyRuntime = transport.energyRuntime();
            if (energyRuntime != null) {
                org.gt6modern.core.transport.energy.ElectricWireState wireState = energyRuntime.state();
                return new SensorReading(wireState.packetsThisTick(), wireState.packetBandwidth());
            }
            return SensorReading.ZERO;
        }
        return SensorReading.ZERO;
    }
}
