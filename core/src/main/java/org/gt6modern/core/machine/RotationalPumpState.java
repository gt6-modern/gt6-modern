// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/**
 * Pure state and energy rules for {@code MultiTileEntityPump}. World scanning and fluid mutation are platform work.
 * A pump cannot start work below 8192 RU; a successful drain spends legacy-scaled RU.
 */
public final class RotationalPumpState {
    public static final long START_THRESHOLD_RU = 8192;
    public static final long MINIMUM_DRAIN_COST_RU = 16;
    public static final long DRAIN_COST_PER_BUCKET_RU = 2048;
    public static final long RESCAN_INTERVAL_TICKS = 3000;

    private final RotationalPumpTier tier;
    private long storedRu;
    private boolean stopped;
    private boolean active;
    private long nextRescanTick;

    public RotationalPumpState(RotationalPumpTier tier) {
        this(tier, 0, false, false, 0);
    }

    public RotationalPumpState(RotationalPumpSnapshot snapshot) {
        this(snapshot.tier(), snapshot.storedRu(), snapshot.stopped(), snapshot.active(), snapshot.nextRescanTick());
    }

    private RotationalPumpState(
        RotationalPumpTier tier, long storedRu, boolean stopped, boolean active, long nextRescanTick
    ) {
        this.tier = Objects.requireNonNull(tier, "tier");
        if (storedRu < 0 || storedRu > maximumStoredRu(tier) || nextRescanTick < 0) {
            throw new IllegalArgumentException("Invalid rotational pump state");
        }
        this.storedRu = storedRu;
        this.stopped = stopped;
        this.active = active;
        this.nextRescanTick = nextRescanTick;
    }

    public RotationalPumpTier tier() { return tier; }
    public long storedRu() { return storedRu; }
    public boolean stopped() { return stopped; }
    public boolean active() { return active; }
    public long nextRescanTick() { return nextRescanTick; }

    /**
     * Accepts only whole packets in the legacy input/2..input*2 window. Like legacy {@code doInject}, the final whole
     * packet is rounded up and may exceed 8192 RU by at most {@code 2 * inputRu - 1}; it is not a hard capacity clamp.
     */
    public long receiveRu(long packetSize, long packetCount, boolean simulate) {
        if (packetSize == Long.MIN_VALUE || packetCount <= 0) return 0;
        packetSize = Math.abs(packetSize);
        if (packetSize < tier.inputRu() / 2 || packetSize > tier.inputRu() * 2) return 0;
        if (storedRu >= START_THRESHOLD_RU) return 0;
        long safelyBoundedCount = Math.min(packetCount, Long.MAX_VALUE / packetSize);
        long requestedUnits = Math.min(START_THRESHOLD_RU - storedRu, packetSize * safelyBoundedCount);
        long accepted = Math.min(packetCount, (requestedUnits / packetSize) + (requestedUnits % packetSize == 0 ? 0 : 1));
        if (!simulate && accepted > 0) storedRu = Math.addExact(storedRu, Math.multiplyExact(packetSize, accepted));
        return accepted;
    }

    /** Starts a server tick only when enabled, empty output storage, and the legacy threshold is met. */
    public boolean beginWork(boolean outputTankHasFluid) {
        active = !stopped && !outputTankHasFluid && storedRu >= START_THRESHOLD_RU;
        return active;
    }

    /** Charges legacy drain cost after a successful block mutation; a removed flowing block has zero yield but costs 16. */
    public boolean commitRemovedFluid(long amountMb) {
        if (!active || amountMb < 0) return false;
        long cost = drainCostRu(amountMb);
        if (storedRu < cost) return false;
        storedRu -= cost;
        return true;
    }

    /** Legacy non-pumpable-front probe spends a single RU when the pump is otherwise eligible. */
    public boolean commitNoPumpableFront() {
        if (!active || storedRu < START_THRESHOLD_RU) return false;
        storedRu--;
        return true;
    }

    public void setStopped(boolean stopped) {
        this.stopped = stopped;
        if (stopped) active = false;
    }

    public void scheduleRescan(long currentTick) {
        scheduleRescanAfter(currentTick, RESCAN_INTERVAL_TICKS);
    }

    /** Schedules an exact controller retry without exposing mutable timer state. */
    public void scheduleRescanAfter(long currentTick, long delayTicks) {
        if (currentTick < 0) throw new IllegalArgumentException("currentTick must be non-negative");
        if (delayTicks < 0) throw new IllegalArgumentException("delayTicks must be non-negative");
        nextRescanTick = Math.addExact(currentTick, delayTicks);
    }

    public boolean rescanDue(long currentTick) { return currentTick >= nextRescanTick; }

    public RotationalPumpSnapshot snapshot() {
        return new RotationalPumpSnapshot(RotationalPumpSnapshot.CURRENT_SCHEMA_VERSION, tier, storedRu,
            stopped, active, nextRescanTick);
    }

    public static long drainCostRu(long amountMb) {
        if (amountMb < 0) throw new IllegalArgumentException("amountMb must not be negative");
        long scaled = (Math.addExact(Math.multiplyExact(amountMb, DRAIN_COST_PER_BUCKET_RU), 999)) / 1000;
        return Math.max(MINIMUM_DRAIN_COST_RU, scaled);
    }

    public static long maximumStoredRu(RotationalPumpTier tier) {
        Objects.requireNonNull(tier, "tier");
        return START_THRESHOLD_RU + (tier.inputRu() * 2) - 1;
    }
}
