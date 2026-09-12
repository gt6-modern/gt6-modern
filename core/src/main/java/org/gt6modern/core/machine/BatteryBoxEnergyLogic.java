// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;

/**
 * ISSUE-176 follow-up / P12-E06 slice S1: pure-core port of the legacy
 * {@code TileEntityBase10EnergyBatBox} per-second battery scan and the
 * mode-clamped emission (legacy onTick2 battery section + mActive emission).
 *
 * <p>Legacy semantics carried over: the energy-level band
 * {@code bind3(mEnergy / (mInput * 40 * invsize()))} selects the per-second
 * battery action — bands 0-1 drain batteries into the buffer (mOutput per
 * packet, 40x / 20x amplification), bands 6-7 fill batteries from the buffer
 * (mInput per injection), bands 2-5 do nothing. Emission when active and not
 * stopped emits {@code mode == 0 ? batteryCount : min(mode, batteryCount)}
 * packets of {@code output} units each. The buffer clamps at 0.</p>
 */
public final class BatteryBoxEnergyLogic {
    /** Legacy bind3 bands for the battery action decision. */
    public enum BatteryAction {
        /** Band 0-1: drain batteries into the buffer. */
        EXTRACT,
        /** Band 2-5: no battery action. */
        NONE,
        /** Band 6-7: fill batteries from the buffer. */
        INJECT
    }

    /** One battery slot abstraction (pure; the item layer adapts real items). */
    public interface BatteryCell {
        /** Whether this cell can accept an injection of {@code units}. */
        boolean canInject();

        /** Whether this cell can be drained by {@code units}. */
        boolean canExtract();

        /** Transfers up to {@code units} into the cell; returns units transferred. */
        long inject(long units);

        /** Drains up to {@code units} from the cell; returns units drained. */
        long extract(long units);
    }

    private BatteryBoxEnergyLogic() {
    }

    /**
     * Legacy {@code UT.Code.bind3(mEnergy / (mInput * 40 * invsize()))}:
     * the energy band 0-7 that selects the battery action.
     */
    public static int energyBand(long energy, long inputPerPacket, int inventorySize) {
        long divisor = inputPerPacket * 40L * inventorySize;
        long band = Math.floorDiv(energy, divisor);
        if (band < 0) band = 0;
        if (band > 7) band = 7;
        return (int) band;
    }

    /** The per-second battery action for the current band. */
    public static BatteryAction batteryAction(int band) {
        if (band <= 1) return BatteryAction.EXTRACT;
        if (band >= 6) return BatteryAction.INJECT;
        return BatteryAction.NONE;
    }

    /**
     * Legacy per-second battery scan: one pass over the cells, either draining
     * each drainable cell ({@code output} units per packet, {@code multiplier}
     * packets) into the buffer, or filling each injectable cell from the
     * buffer ({@code input} units per injection). Returns the net units added
     * to the buffer.
     */
    public static long scanBatteries(
        List<BatteryCell> cells,
        BatteryAction action,
        long input,
        long output,
        long multiplier,
        long bufferEnergy
    ) {
        long delta = 0;
        for (BatteryCell cell : cells) {
            if (action == BatteryAction.EXTRACT && cell.canExtract()) {
                long drained = cell.extract(output * multiplier);
                if (drained > 0) delta += drained;
            } else if (action == BatteryAction.INJECT && cell.canInject()) {
                long room = output + input > 0 ? bufferEnergy + delta : 0;
                long injectable = Math.min(input * multiplier, room);
                if (injectable > 0) {
                    long filled = cell.inject(injectable);
                    if (filled > 0) delta -= filled;
                }
            }
        }
        return delta;
    }

    /**
     * Legacy emission packet count: mode 0 emits as many packets as there are
     * drainable batteries; modes 1-15 emit at most that many packets.
     */
    public static long emissionPackets(int mode, long batteryCount) {
        return mode == 0 ? batteryCount : Math.min(mode, batteryCount);
    }
}
