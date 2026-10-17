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
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogRedstoneRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Progressmeter supports mass storage count/capacity, redstone progressValue/16000,
 * electric wire/cable packetsThisTick/packetBandwidth, item-pipe projected
 * current-window progress (including the independent Brass lane), fluid-pipe raw persisted epoch progress, and the
 * battery-box/crystal-charger host's internal machine buffer
 * energyStored/bufferMax (raw long, overshoot unchanged; not installed-item charge).
 * Reads the latest provider epoch without advancing. The item-pipe branch is
 * projected onto the actual authoritative server level game time (never an
 * invented time); the fluid and electric branches read the raw epoch value
 * without time normalization. Missing, removed and unsupported block entities
 * return a present SensorReading.ZERO. Basic-processing hosts and authorized
 * parts expose the retained phase projection; only unrepresentable blocked work
 * yields an empty reading. Never advances a provider or repairs a binding.
 */
final class SensorProgressMeasurements {

    /** Legacy redstone-wire progress max, from the pinned source. */
    private static final long REDSTONE_PROGRESS_MAX = 16000L;

    private SensorProgressMeasurements() {}

    /**
     * Measure a progressmeter reading. Only {@link SensorMeasurementKind#PROGRESSMETER}
     * is supported; a null or other kind throws. A non-server, null level,
     * null sensor position or null input side yields ZERO. When the first adjacent
     * block entity is an extender/bridge relay host, the reading is forwarded one
     * hop through the production resolver to the relay's progress target.
     */
    static Optional<SensorReading> measure(SensorMeasurementKind kind, Level level, BlockPos sensorPos, Direction inputSide) {
        if (kind == null || !kind.isProgressFamily()) {
            throw new IllegalArgumentException("unsupported progress measurement kind: " + kind);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return Optional.of(SensorReading.ZERO);
        }
        if (sensorPos == null || inputSide == null) {
            return Optional.of(SensorReading.ZERO);
        }
        BlockPos target = sensorPos.relative(inputSide);
        LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
        if (chunk == null) {
            return Optional.of(SensorReading.ZERO);
        }
        BlockEntity blockEntity = chunk.getBlockEntities().get(target);
        if (blockEntity instanceof MachineBlockEntity machine && machine.extender() != null) {
            ExtenderTargetResolver.Target resolved =
                    ExtenderTargetResolver.progressTarget(machine, inputSide.getOpposite());
            return resolved == null
                    ? Optional.of(SensorReading.ZERO)
                    : measureSource(kind, resolved.blockEntity());
        }
        return measureSource(kind, blockEntity);
    }

    /**
     * Pure source-reading helper. Rejects a null or wrong kind with
     * {@link IllegalArgumentException}. A missing, removed or unsupported block
     * entity yields ZERO. The supported families are a mass-storage machine
     * (whole count / capacity), a barrel host (its live seal clock from
     * {@code BarrelOperatingState}, exposed via {@code progressSensorReading}),
     * the vanilla spawner's live countdown delay (raw {@code spawnDelay} with a
     * {@code Long.MAX_VALUE} reference max), a redstone-wire transport (legacy
     * progress value / 16000), an energy-wire transport (latest raw
     * accounting-epoch packets / packet bandwidth), an item-pipe transport
     * (projected progress over the current window containing the actual
     * authoritative server game time), a fluid-pipe transport (raw persisted
     * progress epoch, not normalized to the projected item window) and a
     * battery-box/crystal-charger host (its internal machine buffer
     * energyStored / bufferMax, raw long with overshoot unchanged, not the
     * installed-item charge). Basic-processing hosts and authorized multiblock
     * parts use the host's read-only phase projection, preserving empty when
     * blocked work is outside the long range.</p>
     */
    static Optional<SensorReading> measureSource(SensorMeasurementKind kind, BlockEntity blockEntity) {
        if (kind == null || !kind.isProgressFamily()) {
            throw new IllegalArgumentException("unsupported progress measurement kind: " + kind);
        }
        if (blockEntity == null || blockEntity.isRemoved()) {
            return Optional.of(SensorReading.ZERO);
        }
        if (blockEntity instanceof MachineBlockEntity machine) {
            CatalogMassStorageRuntime massStorage = machine.massStorage();
            if (massStorage != null) {
                return Optional.of(new SensorReading(massStorage.wholeCount(), massStorage.capacity()));
            }
            return machine.processingProgressReading();
        }
        if (blockEntity instanceof BronzeDrumBlockEntity barrel) {
            return Optional.of(barrel.progressSensorReading());
        }
        if (blockEntity instanceof CatalogFluidStorageBlockEntity storage) {
            return Optional.of(storage.progressSensorReading());
        }
        if (blockEntity instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner) {
            return Optional.of(new SensorReading(spawner.getSpawner().spawnDelay, Long.MAX_VALUE));
        }
        if (blockEntity instanceof BatteryBoxBlockEntity box) {
            return Optional.of(new SensorReading(box.energyStored(), box.bufferMax()));
        }
        if (blockEntity instanceof BrassItemPipeBlockEntity brass) {
            return Optional.of(brass.getLevel() instanceof ServerLevel targetLevel
                ? brass.progressSensorReading(targetLevel.getGameTime())
                : SensorReading.ZERO);
        }
        if (blockEntity instanceof CatalogTransportBlockEntity transport) {
            CatalogRedstoneRuntime redstoneRuntime = transport.redstoneRuntime();
            if (redstoneRuntime != null) {
                return Optional.of(new SensorReading(redstoneRuntime.progressValue(), REDSTONE_PROGRESS_MAX));
            }
            org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime energyRuntime = transport.energyRuntime();
            if (energyRuntime != null) {
                org.gt6modern.core.transport.energy.ElectricWireState wireState = energyRuntime.state();
                return Optional.of(new SensorReading(wireState.packetsThisTick(), wireState.packetBandwidth()));
            }
            if (transport.definition().kind() == TransportKind.ITEM_PIPE) {
                return Optional.of(transport.getLevel() instanceof ServerLevel targetLevel
                    ? transport.itemPipeProgressReading(targetLevel.getGameTime())
                        .orElse(SensorReading.ZERO)
                    : SensorReading.ZERO);
            }
            return Optional.of(transport.fluidPipeProgressReading().orElse(SensorReading.ZERO));
        }
        return Optional.of(SensorReading.ZERO);
    }
}
