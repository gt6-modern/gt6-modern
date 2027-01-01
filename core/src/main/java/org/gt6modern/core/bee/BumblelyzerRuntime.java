// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.Optional;

/**
 * Pure per-tick Bumblelyzer machine runtime: the dynamic scanning/pass-through job
 * lifecycle around {@link BumblelyzerLogic} recipe resolution.
 *
 * <p>The platform shell (NeoForge block entity) resolves the ItemStack-level analysis,
 * offers the semantic input state plus the available honey and paper-plate resources
 * through {@link #tryStart}, applies the returned consumption atomically, and then
 * ticks with a per-tick power verdict. Energy cost is charged by the caller from the
 * buffer every powered tick ({@code energyPerTick} units), matching the legacy
 * BasicMachine energy drain at {@code NBT_INPUT}-gated input.</p>
 *
 * <p>State transitions: {@code IDLE → (tryStart+begin) → RUNNING → COMPLETED → IDLE}.
 * The runtime never mutates resources itself — preflight only; consumption ownership
 * stays with the caller so a failed output insertion cannot leak inputs.</p>
 */
public final class BumblelyzerRuntime {

    /** One accepted start: the resolved output plus the cost the caller must apply. */
    public record StartPlan(
        BumbleItemState output,
        int parallelCount,
        long durationTicks,
        long energyPerTick,
        long honeyMbToConsume,
        long platesToConsume
    ) {
        public StartPlan {
            if (parallelCount <= 0) throw new IllegalArgumentException("parallelCount must be positive");
            if (durationTicks <= 0) throw new IllegalArgumentException("durationTicks must be positive");
            if (energyPerTick < 0) throw new IllegalArgumentException("energyPerTick must not be negative");
            if (honeyMbToConsume < 0 || platesToConsume < 0) {
                throw new IllegalArgumentException("Negative resource consumption");
            }
        }

        /** Convenience for a single-copy plan. */
        public StartPlan(BumbleItemState output, long durationTicks, long energyPerTick,
            long honeyMbToConsume, long platesToConsume) {
            this(output, 1, durationTicks, energyPerTick, honeyMbToConsume, platesToConsume);
        }
    }

    /** One tick outcome; {@code COMPLETED} fires exactly once, then the runtime is idle. */
    public enum TickEvent {
        /** No active job; the caller may call {@link #tryStart} again. */
        IDLE,
        /** The active job progressed (powered tick) or stalled (unpowered tick). */
        RUNNING,
        /** The active job finished on this tick; the job is cleared ({@link BumblelyzerRuntime#idle()} is true) and the caller publishes its own pending output. */
        COMPLETED
    }

    private StartPlan plan;
    private long remainingTicks;

    /** True when no job is running and a new one may start. */
    public boolean idle() {
        return plan == null;
    }

    /** The currently active plan; null while idle. */
    public StartPlan activePlan() {
        return plan;
    }

    /** Ticks remaining until completion; 0 while idle. */
    public long remainingTicks() {
        return remainingTicks;
    }

    /**
     * Resolves the recipe for the input against the offered resources. Empty when the
     * machine is busy, the input is invalid, or the scanning branch lacks honey or a
     * paper plate. Pass-through always resolves (its only cost is energy, checked per
     * tick by the caller).
     */
    public Optional<StartPlan> tryStart(BumbleItemState input, long honeyMb, long plates) {
        return tryStart(input, 1, honeyMb, plates, 1, Long.MAX_VALUE);
    }

    /**
     * Resolves one analyzer run against the supplied batch resources, matching the
     * legacy {@code MultiTileEntityBasicMachine.checkRecipe} parallel rules: up to
     * {@code NBT_PARALLEL} = 64 copies per run, capped by the available input items,
     * the free output room, the honey/paper consumption and the machine voltage gate
     * ({@code mInput / mEUt}, clamped to at least one copy). The recipe duration is
     * unchanged while the per-tick energy scales with the copy count (legacy
     * {@code mParallelDuration = false}: {@code mMinEnergy = mEUt * count}).
     *
     * @param beesAvailable bee items in the input slot (one per copy)
     * @param outputRoom free room for the resolved output stack (one slot item per copy)
     * @param inputLimit legacy {@code NBT_INPUT} of the tier (32/128/512/2048/8192)
     */
    public Optional<StartPlan> tryStart(BumbleItemState input, int beesAvailable,
        long honeyMb, long plates, int outputRoom, long inputLimit) {
        if (plan != null) return Optional.empty();
        if (beesAvailable <= 0 || outputRoom <= 0) return Optional.empty();
        return BumblelyzerLogic.analyze(input).map(analysis -> {
            int copies = Math.min(BumblelyzerLogic.PARALLEL_LIMIT,
                Math.min(beesAvailable, outputRoom));
            if (analysis.energyUnitsPerTick() > 0) {
                long voltageCap = Math.max(1, inputLimit / analysis.energyUnitsPerTick());
                copies = (int) Math.min(copies, voltageCap);
            }
            if (!analysis.passThrough()) {
                copies = (int) Math.min(copies, honeyMb / analysis.honeyDropsMb());
                copies = (int) Math.min(copies, plates / analysis.paperTinyPlates());
            }
            if (copies <= 0) return null;
            return new StartPlan(
                analysis.output(),
                copies,
                analysis.durationTicks(),
                analysis.energyUnitsPerTick() * copies,
                analysis.honeyDropsMb() * copies,
                analysis.paperTinyPlates() * copies);
        });
    }

    /**
     * Accepts a plan previously returned by {@link #tryStart}; the caller must apply
     * the plan's resource consumption before or atomically with this call.
     */
    public void begin(StartPlan accepted) {
        if (plan != null) throw new IllegalStateException("Runtime is busy");
        this.plan = java.util.Objects.requireNonNull(accepted, "plan");
        this.remainingTicks = accepted.durationTicks();
    }

    /**
     * Advances the active job one tick. A powered tick decrements the countdown; an
     * unpowered tick stalls it (legacy machine pause semantics). When the countdown
     * reaches zero the job completes and this method returns {@link TickEvent#COMPLETED}
     * exactly once, clearing the plan; the following tick reports {@code IDLE}.
     */
    public TickEvent tick(boolean powered) {
        if (plan == null) return TickEvent.IDLE;
        if (powered && remainingTicks > 0) remainingTicks--;
        if (remainingTicks == 0) {
            plan = null;
            return TickEvent.COMPLETED;
        }
        return TickEvent.RUNNING;
    }

    /** Test/inspection hook: completes the active job immediately, returning COMPLETED. */
    public TickEvent forceComplete() {
        if (plan == null) return TickEvent.IDLE;
        remainingTicks = 0;
        plan = null;
        return TickEvent.COMPLETED;
    }
}
