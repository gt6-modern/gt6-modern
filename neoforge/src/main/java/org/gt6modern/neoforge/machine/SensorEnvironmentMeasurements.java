// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Standalone environment temperature measurement, replicating legacy
 * MultiTileEntityThermometer behaviour against the current API.
 */
final class SensorEnvironmentMeasurements {

    /** Lava melting threshold in Kelvin (legacy 773K). */
    private static final long LAVA_KELVIN = 773L;
    /** Fire threshold in Kelvin (legacy 473K). */
    private static final long FIRE_KELVIN = 473L;

    private SensorEnvironmentMeasurements() {}

    static SensorReading temperature(ServerLevel level, BlockPos target, LevelChunk targetChunk) {
        return temperature(
                level,
                target,
                targetChunk.getBlockState(target),
                targetChunk.getBlockEntities().get(target));
    }

    static SensorReading temperature(ServerLevel level, BlockPos target, BlockState targetState, BlockEntity targetBe) {
        // Real provider temperature takes priority and is returned as-is.
        if (targetBe instanceof ToolSmelteryBlockEntity smeltery) {
            long temp = smeltery.temperatureKelvin();
            return new SensorReading(temp, providerMax(targetState.getBlock()));
        }
        if (targetBe instanceof ToolMoldBlockEntity mold) {
            long temp = mold.temperatureKelvin();
            return new SensorReading(temp, providerMax(targetState.getBlock()));
        }
        if (targetBe instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity transport) {
            java.util.Optional<SensorReading> pipeReading = transport.fluidPipeTemperatureReading();
            if (pipeReading.isPresent()) {
                return pipeReading.get();
            }
        }

        // Environment fallback: ambient plus target + 6 neighbours, fire / lava.
        long environment = ToolThermalEnvironment.ambientKelvin(level, target);
        environment = Math.max(environment, blockEnvironmentKelvin(targetState));
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = target.relative(direction);
            LevelChunk neighbourChunk = level.getChunkSource().getChunkNow(neighbour.getX() >> 4, neighbour.getZ() >> 4);
            if (neighbourChunk == null) {
                continue;
            }
            environment = Math.max(environment, blockEnvironmentKelvin(neighbourChunk.getBlockState(neighbour)));
        }
        return new SensorReading(environment, 0L);
    }

    private static long providerMax(net.minecraft.world.level.block.Block block) {
        NamespacedId id = NamespacedId.parse(
                BuiltInRegistries.BLOCK.getKey(block).toString());
        var profile = ToolThermalCatalog.all().get(id);
        return profile != null ? profile.maximumTemperatureKelvin() : 0L;
    }

    private static long blockEnvironmentKelvin(BlockState state) {
        if (state.getFluidState().is(FluidTags.LAVA)) {
            return LAVA_KELVIN;
        }
        if (state.getBlock() instanceof BaseFireBlock) {
            return FIRE_KELVIN;
        }
        return 0L;
    }
}
