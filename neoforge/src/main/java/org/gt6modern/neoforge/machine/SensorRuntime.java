// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.machine.sensor.TpsMeasurementWindow;

/**
 * Platform glue between a SENSOR-family catalog machine and the pure-core
 * sensor logic.
 *
 * <p>Measurement semantics: the sensor samples the tile entity adjacent to its
 * connection side and derives {@code (value, max)} from it. The catalog stores
 * the sensor family's legacy class as a simple name, so the kind is resolved
 * exactly once from {@code MachineCatalogEntry.legacyClass()} at construction
 * time instead of being guessed per tick. Only the supported families
 * listed in {@link SensorMeasurementKind} are measurable; every other legacy
 * class is unsupported, which means {@link #supportsMeasurement()} is false and
 * the tick path never samples any capability and never manufactures a
 * source-derived {@code (0, 0)} signal. An unsupported sensor therefore emits
 * no redstone because the shell gates unsupported sources.</p>
 *
 * <p>The five container-backed families sample a block-entity capability every
 * loaded tick. The three world-backed families read level/server state:
 * {@link SensorMeasurementKind#CHRONOMETER} reads {@code level.getDayTime()}
 * (NOT {@code getGameTime}, wall clock or {@code floorMod});
 * {@link SensorMeasurementKind#PLAYER_COUNTER} reads the actual server player
 * count/max; {@link SensorMeasurementKind#TPS_METER} is driven by a per-instance
 * {@link TpsMeasurementWindow}.</p>
 *
 * <p>TPS cadence: the pinned legacy meter keeps a local {@code aTimer%20}
 * wall-clock sample in its own tick ({@code MultiTileEntityTPSmeter.onTick2}),
 * separate from the global {@code SERVER_TIME%20} signal/display commit that
 * {@code MultiTileEntitySensorTE} performs in the server-tick post phase
 * ({@code GT_API_Proxy.SERVER_TICK_PO2T}, Phase.END, {@code onServerTickPost}).
 * Here the local sample is performed by {@link #tick} — the window is advanced
 * only and no reading/state is surfaced from the normal tick. The global commit
 * is performed once per 20-tick boundary by {@link #commitTpsPost()} via the
 * {@code SensorPostTickEvents} post handler, which is the port of that shared
 * server-post phase. The normal tick therefore never manufactures a
 * source-derived TPS reading.</p>
 *
 * <p>Dirty marking: only a tick that actually executes a persisted
 * {@link SensorState#tick} sample marks this runtime's host dirty. The TPS local
 * sample advances a non-persisted window and is therefore not dirty; the TPS
 * post commit always marks dirty. See {@link #sampledThisTick()}.</p>
 *
 * <p>The connection side is supplied by the shell as the sensor input facing;
 * the legacy wrench re-routing of both facings is handled by the panel
 * interactions layer, not by this runtime.</p>
 */
final class SensorRuntime {
    private final SensorMeasurementKind kind;
    private SensorState state = new SensorState();
    private SensorReading lastReading;
    private final TpsMeasurementWindow tpsWindow;
    private boolean sampledThisTick;

    /**
     * Resolves the measurement kind from the catalog legacy class exactly once.
     * An unsupported class name (including fully-qualified names, other sensor
     * families and partial matches) resolves to {@code null} and leaves the
     * runtime permanently unsupported. A fresh TPS window is created only for
     * the TPS meter, anchored at the current wall clock.
     */
    SensorRuntime(String legacyClass) {
        this.kind = SensorMeasurementKind.ofLegacyClass(legacyClass).orElse(null);
        this.tpsWindow = this.kind == SensorMeasurementKind.TPS_METER
            ? new TpsMeasurementWindow(System.currentTimeMillis())
            : null;
    }

    SensorState state() {
        return state;
    }

    /** True only for the families this phase actually measures. */
    boolean supportsMeasurement() {
        return kind != null;
    }

    /** True only for the TPS meter; the post-commit shell is gated on this. */
    boolean isTpsMeter() {
        return kind == SensorMeasurementKind.TPS_METER;
    }

    /**
     * True when this runtime is committed in the shared server-post phase
     * instead of the normal tick: the TPS meter (20-tick boundary), the
     * two B04 phase 1 transport-flow families (every server tick) and the
     * two fluid-pipe pressure families (every server tick).
     */
    boolean isPostTickMeasurement() {
        return kind == SensorMeasurementKind.TPS_METER
            || (kind != null && (kind.isTransportFlowFamily() || kind.isPressureFamily()
                || kind.isProgressFamily()));
    }

    /** True only for the two B04 phase 1 transport-flow meters. */
    boolean isTransportFlowMeter() {
        return kind != null && kind.isTransportFlowFamily();
    }

    /** True only for the two fluid-pipe pressure meters. */
    boolean isPressureMeter() {
        return kind != null && kind.isPressureFamily();
    }

    /** True only for the B04 progress meter. */
    boolean isProgressMeter() {
        return kind != null && kind.isProgressFamily();
    }

    /**
     * True when the last {@link #tick} actually executed a persisted
     * {@link SensorState#tick} sample for this instance. The host shell uses it
     * to decide whether the block entity must be marked dirty (and therefore
     * included in the next autosave). Cleared at the start of every normal tick
     * and set only on the branch that reaches {@code state.tick(...)}; the TPS
     * local sample and the unsupported/rejected early returns leave it false.
     */
    boolean sampledThisTick() {
        return sampledThisTick;
    }

    /**
     * Last source-derived reading, or {@link Optional#empty()} before the first
     * measurement and for unsupported sources. Empty is deliberately distinct
     * from a measured {@code (0, 0)}: a supported kind reading a genuinely
     * absent relevant container produces a real {@code (0, 0)} reading, while an
     * unsupported source never samples anything at all. For the TPS meter the
     * reading stays empty until the first permitted 20-tick sample.
     */
    Optional<SensorReading> lastReading() {
        return Optional.ofNullable(lastReading);
    }

    /**
     * Normal server tick. Unsupported sources do not touch any capability and
     * keep the ephemeral reading empty, so they cannot affect redstone through
     * a fake source-derived sample. Container families sample every tick; the
     * chronometer and player counter sample as described on the class
     * documentation.
     *
     * <p>For the TPS meter this is the local legacy {@code aTimer%20} sample
     * only: the window is advanced once per loaded server tick and no reading or
     * state is surfaced here. The reading/state commit happens on the shared
     * server-post phase via {@link #commitTpsPost()}. This method therefore
     * returns {@code false} for the TPS meter.</p>
     */
    boolean tick(Level level, BlockPos pos, Direction connectionSide) {
        sampledThisTick = false;
        if (kind == null) return false;
        if (kind.isWeightFamily()) {
            SensorReading reading = SensorWeightMeasurements.measure(kind, level, pos, connectionSide);
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind.isContainerFamily()) {
            SensorReading reading = measureContainer(level, pos.relative(connectionSide),
                connectionSide.getOpposite());
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind == SensorMeasurementKind.CHRONOMETER) {
            SensorReading reading = SensorMeasurementKind.chronometerReading(level.getDayTime());
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind == SensorMeasurementKind.PLAYER_COUNTER) {
            MinecraftServer server = level.getServer();
            if (server == null) return false;
            SensorReading reading = SensorMeasurementKind.playerCounterReading(
                server.getPlayerCount(), server.getMaxPlayers());
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind == SensorMeasurementKind.LUMINOMETER) {
            if (!(level instanceof ServerLevel serverLevel) || connectionSide == null) return false;
            ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(
                serverLevel, pos.relative(connectionSide), connectionSide.getOpposite());
            if (target == null) return false;
            SensorReading reading = new SensorReading(
                target.level().getMaxLocalRawBrightness(target.pos()), 15L);
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind == SensorMeasurementKind.THERMOMETER) {
            if (!(level instanceof ServerLevel serverLevel) || connectionSide == null) return false;
            ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(
                serverLevel, pos.relative(connectionSide), connectionSide.getOpposite());
            if (target == null) return false;
            SensorReading reading = SensorEnvironmentMeasurements.temperature(
                target.level(), target.pos(), target.state(), target.blockEntity());
            lastReading = reading;
            sampledThisTick = true;
            return state.tick(reading.value(), reading.max());
        }
        if (kind == SensorMeasurementKind.TPS_METER) {
            // Local legacy aTimer%20 sample: advance the window once per loaded
            // server tick. The global SERVER_TIME%20 commit is done in the
            // server-post phase, not here. The window is not persisted, so this
            // branch must not dirty the host.
            tpsWindow.onLoadedTick(System.currentTimeMillis());
            return false;
        }
        if (kind.isTransportFlowFamily()) {
            // B04 phase 1: transport flows are committed in the shared
            // server-post phase once per server tick. The normal tick never
            // samples, never dirties and never touches the ephemeral reading.
            return false;
        }
        if (kind.isPressureFamily()) {
            // Fluid-pipe pressure flows are committed in the shared
            // server-post phase once per server tick. The normal tick never
            // samples, never dirties and never touches the ephemeral reading.
            return false;
        }
        if (kind.isProgressFamily()) {
            // B04 progress meter: committed in the shared server-post phase
            // every server tick. The normal tick never samples, never dirties
            // and never touches the ephemeral reading.
            return false;
        }
        return false;
    }

    /**
     * Server-post commit for the TPS meter (legacy {@code onServerTickPost},
     * global {@code SERVER_TIME%20}). Called from the shared post phase only on
     * the 20-tick boundary. Surfaces the current window reading into the state
     * and reports whether the derived redstone level changed, so the shell can
     * fire block updates exactly as the legacy {@code causeBlockUpdate} does.
     */
    boolean commitTpsPost() {
        if (kind != SensorMeasurementKind.TPS_METER) return false;
        SensorReading reading = tpsWindow.reading();
        lastReading = reading;
        return state.tick(reading.value(), reading.max());
    }

    /**
     * Server-post commit for the B04 phase 1 transport-flow meters
     * ({@link SensorMeasurementKind#ELECTROMETER} and
     * {@link SensorMeasurementKind#LASEROMETER}). Called once per server tick
     * from the shared post phase. The actual source read is delegated to the
     * stage 2 helper {@code SensorTransportMeasurements.measure}.
     */
    boolean commitTransportPost(Level level, BlockPos pos, Direction connectionSide) {
        if (!isTransportFlowMeter()) return false;
        SensorReading reading = SensorTransportMeasurements.measure(kind, level, pos, connectionSide);
        lastReading = reading;
        return state.tick(reading.value(), reading.max());
    }

    /**
     * Server-post commit for the two fluid-pipe pressure meters
     * ({@link SensorMeasurementKind#GIBBLOMETER} and
     * {@link SensorMeasurementKind#KILO_GIBBLOMETER}). Called once per server
     * tick from the shared post phase. The actual source read is delegated to
     * {@code SensorPressureMeasurements.measure}.
     */
    boolean commitPressurePost(Level level, BlockPos pos, Direction connectionSide) {
        if (!isPressureMeter()) return false;
        SensorReading reading = SensorPressureMeasurements.measure(kind, level, pos, connectionSide);
        lastReading = reading;
        return state.tick(reading.value(), reading.max());
    }

    /**
     * Server-post commit for the B04 progress meter. Called once per server
     * tick from the shared post phase. The actual source read is delegated to
     * {@code SensorProgressMeasurements.measure}.
     */
    boolean commitProgressPost(Level level, BlockPos pos, Direction connectionSide) {
        if (!isProgressMeter()) return false;
        SensorReading reading = SensorProgressMeasurements.measure(kind, level, pos, connectionSide);
        lastReading = reading;
        return state.tick(reading.value(), reading.max());
    }

    private SensorReading measureContainer(Level level, BlockPos neighborPos, Direction from) {
        if (!(level instanceof ServerLevel serverLevel)) return SensorReading.ZERO;
        ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(serverLevel, neighborPos, from);
        if (target == null) return SensorReading.ZERO;
        if (target.blockEntity() == null && target.state().hasBlockEntity()) return SensorReading.ZERO;
        IItemHandler items = null;
        IFluidHandler fluids = null;
        if (kind.isItemFamily()) {
            // Same-position target: direct/self target keeps the original supplied-context capability
            // contract. The transparent terminal path uses the existing loaded-endpoint rules for
            // item pipes and chest partner loading.
            if (target.pos().equals(neighborPos)) {
                items = target.level().getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                        target.pos(), target.state(), target.blockEntity(), target.face());
            } else {
                items = ExtenderTargetResolver.items(target);
            }
        } else {
            fluids = ExtenderTargetResolver.fluids(target);
        }
        return SensorContainerMeasurements.measure(kind, items, fluids);
    }

    /**
     * Restores persisted mode/set point; the redstone level is re-derived on the
     * next tick. The ephemeral reading is cleared so {@link #lastReading()} is
     * empty until the next real measurement. The TPS window is intentionally
     * NOT reset here: the pinned {@code readNBT} never touches the TPS clock
     * fields, and the window is not persisted. A fresh block entity constructs a
     * fresh window in the constructor.
     */
    void load(SensorMode mode, int setPoint) {
        state = new SensorState(mode, setPoint);
        lastReading = null;
    }

    /**
     * Restores the full persisted sensor snapshot (ring, readings, hex flag).
     * The ephemeral reading is cleared. The TPS window is intentionally NOT
     * reset here; a fresh block entity constructs a fresh window in the
     * constructor.
     */
    void load(SensorState.Snapshot snapshot) {
        state = SensorState.restore(snapshot);
        lastReading = null;
    }
}
