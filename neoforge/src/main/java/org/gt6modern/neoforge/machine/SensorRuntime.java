// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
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
 * <p>Measurement semantics: the sensor samples the tile entity adjacent to its
 * connection side and derives {@code (value, max)} from it. The catalog stores
 * the sensor family's legacy class as a simple name, so the kind is resolved
 * exactly once from {@code MachineCatalogEntry.legacyClass()} at construction
 * time instead of being guessed per tick. Only the five container-backed
 * families listed in {@link SensorMeasurementKind} are measurable; every other
 * legacy class is unsupported, which means {@link #supportsMeasurement()} is
 * false and the tick path never samples any capability and never manufactures
 * a source-derived {@code (0, 0)} signal. An unsupported sensor therefore
 * emits no redstone because the shell gates unsupported sources.
 *
 * <p>The connection side is the block's horizontal facing in this slice;
 * legacy wrench re-routing of the second facing is deferred. Source-world
 * fluid blocks (legacy {@code IFluidBlock}/{@code Blocks.water} fallback) are
 * NOT implemented in this container-only phase.
 */
final class SensorRuntime {
    private final SensorMeasurementKind kind;
    private SensorState state = new SensorState();
    private SensorReading lastReading;

    /**
     * Resolves the measurement kind from the catalog legacy class exactly once.
     * An unsupported class name (including fully-qualified names, other sensor
     * families and partial matches) resolves to {@code null} and leaves the
     * runtime permanently unsupported.
     */
    SensorRuntime(String legacyClass) {
        this.kind = SensorMeasurementKind.ofLegacyClass(legacyClass).orElse(null);
    }

    SensorState state() {
        return state;
    }

    /** True only for the five container-backed families this phase actually measures. */
    boolean supportsMeasurement() {
        return kind != null;
    }

    /**
     * Last source-derived reading, or {@link Optional#empty()} before the first
     * measurement and for unsupported sources. Empty is deliberately distinct
     * from a measured {@code (0, 0)}: a supported kind reading a genuinely
     * absent relevant container produces a real {@code (0, 0)} reading, while an
     * unsupported source never samples anything at all.
     */
    Optional<SensorReading> lastReading() {
        return Optional.ofNullable(lastReading);
    }

    /**
     * Normal server tick: sample the neighbour with the resolved kind and
     * recompute. Unsupported sources do not touch any capability and keep the
     * ephemeral reading empty, so they cannot affect redstone through a fake
     * source-derived sample.
     */
    boolean tick(Level level, BlockPos pos, Direction connectionSide) {
        if (kind == null) return false;
        SensorReading reading = measure(level, pos.relative(connectionSide), connectionSide.getOpposite(), kind);
        lastReading = reading;
        return state.tick(reading.value(), reading.max());
    }

    private static SensorReading measure(Level level, BlockPos neighborPos,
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
     * Restores persisted mode/set point; the redstone level is re-derived on the
     * next tick. The ephemeral reading is cleared so {@link #lastReading()} is
     * empty until the next real measurement.
     */
    void load(SensorMode mode, int setPoint) {
        state = new SensorState(mode, setPoint);
        lastReading = null;
    }
}
