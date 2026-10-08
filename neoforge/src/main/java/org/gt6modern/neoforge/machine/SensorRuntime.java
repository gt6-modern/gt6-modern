// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;

/**
 * Platform glue between a SENSOR-family catalog machine and the pure-core
 * sensor logic.
 *
 * <p>Measurement semantics (pinned legacy 3703e403): the sensor samples the
 * tile entity adjacent to its connection side and derives {@code (value, max)}
 * from it. This slice ports the five container-backed families; the TYPED
 * {@link #tick(Level, net.minecraft.core.BlockPos, Direction,
 * SensorMeasurementKind)} overload selects the exact source for the supplied
 * kind and never falls back between item and fluid. That typed overload is NOT
 * yet wired to catalog dispatch by this batch — it exists for the integration
 * writer to call once the resolved kind reaches the runtime.</p>
 *
 * <p>The connection side is the block's horizontal facing in this slice; legacy
 * wrench re-routing of the second facing is deferred. Source-world fluid blocks
 * (legacy {@code IFluidBlock}/{@code Blocks.water} fallback) are NOT
 * implemented in this container-only phase.</p>
 */
final class SensorRuntime {
    private SensorState state = new SensorState();

    SensorState state() {
        return state;
    }

    /**
     * Typed server tick: sample the neighbour with the given container-backed
     * kind and recompute. The caller must pass a kind resolved from the
     * catalog entry so unsupported sensors are never routed here with a
     * guessed kind.
     */
    boolean tick(Level level, net.minecraft.core.BlockPos pos, Direction connectionSide,
                 SensorMeasurementKind kind) {
        SensorReading reading = measure(level, pos.relative(connectionSide), connectionSide.getOpposite(), kind);
        return state.tick(reading.value(), reading.max());
    }

    private static SensorReading measure(Level level, net.minecraft.core.BlockPos neighborPos,
                                         Direction from, SensorMeasurementKind kind) {
        IItemHandler items = null;
        IFluidHandler fluids = null;
        if (kind.isItemFamily()) {
            items = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, from);
        } else {
            fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, from);
        }
        return SensorContainerMeasurements.measure(kind, items, fluids);
    }

    /**
     * TEMPORARY unintegrated entryless path: this three-argument signature is
     * retained only so {@code MachineBlockEntity} (owned by the integration
     * writer) still compiles. It probes fluid then item and reports
     * {@code (0, 0)} when neither is present; it is NOT correct catalog
     * dispatch and must not be treated as the production path for these
     * families. It must be removed once the integration writer passes the
     * resolved kind into the typed overload above.
     */
    boolean tick(Level level, net.minecraft.core.BlockPos pos, Direction connectionSide) {
        long[] sample = legacyMeasure(level, pos.relative(connectionSide), connectionSide.getOpposite());
        return state.tick(sample[0], sample[1]);
    }

    private static long[] legacyMeasure(Level level, net.minecraft.core.BlockPos neighborPos, Direction from) {
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, from);
        if (fluids != null) {
            SensorReading reading = SensorContainerMeasurements.measure(SensorMeasurementKind.FLUIDOMETER, null, fluids);
            return new long[] {reading.value(), reading.max()};
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, from);
        if (items != null) {
            SensorReading reading = SensorContainerMeasurements.measure(SensorMeasurementKind.ITEMOMETER, items, null);
            return new long[] {reading.value(), reading.max()};
        }
        return new long[] {0, 0};
    }

    /** Restores persisted mode/set point; the redstone level is re-derived on the next tick. */
    void load(SensorMode mode, int setPoint) {
        state = new SensorState(mode, setPoint);
    }
}
