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
 * Progressmeter measurement (two-provider adapter). Pure read-only look at the
 * block entity neighbouring the sensor on its input side. The progressmeter has
 * exactly two supported providers:
 *
 * <ul>
 *   <li>a mass-storage machine block entity, whose whole-item content is read
 *       against its capacity; and</li>
 *   <li>a redstone-wire transport block entity, whose legacy progress value is
 *       read against the fixed 16000 max.</li>
 * </ul>
 *
 * <p>There is deliberately no generic fallback: a vanilla chest with items, a
 * mob spawner, any other machine and any other transport kind all yield ZERO
 * rather than an invented reading. No chunk force-loading, no capability
 * lookup, no ticking, no clocks, no caches and no transfer gates are used; the
 * value is taken from the provider as-is.</p>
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
     * entity yields ZERO. The only two supported providers are a mass-storage
     * machine (whole count / capacity) and a redstone-wire transport (legacy
     * progress value / 16000).</p>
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
            return SensorReading.ZERO;
        }
        return SensorReading.ZERO;
    }
}
