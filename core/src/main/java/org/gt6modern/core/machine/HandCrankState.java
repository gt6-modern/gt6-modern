// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;

/** Pure server-owned state for legacy MTE 32111's one-tick player crank pulse. */
public final class HandCrankState {
    /** Legacy advertised/recommended/minimum/maximum RU offer. */
    public static final long NOMINAL_RU = 16;
    private boolean active;

    public HandCrankState() {
        this(false);
    }

    public HandCrankState(boolean active) {
        this.active = active;
    }

    public boolean active() {
        return active;
    }

    /** Legacy activation latches the visual/redstone state before the next server tick. */
    public void activate() {
        active = true;
    }

    /**
     * Consumes the click latch and returns the legacy player's signed RU packet.
     * The old target-tracking loop is deliberately represented by a single supplied player effort.
     */
    public Optional<EnergyPacket> tickPlayer(PlayerEffort effort) {
        Objects.requireNonNull(effort, "effort");
        if (!active) return Optional.empty();
        active = false;
        return Optional.of(new EnergyPacket(
            StarterEnergyTypes.KINETIC_ROTATION,
            -ceilDiv(8L * effort.strengthMultiplier(), effort.weaknessDivisor()),
            effort.hastePackets()
        ));
    }

    /** Clears a restored latch when no live player target is available to produce it. */
    public void clearActive() {
        active = false;
    }

    public static long nominalRuOffer(boolean active) {
        return active ? NOMINAL_RU : 0;
    }

    private static long ceilDiv(long numerator, long divisor) {
        return Math.addExact(numerator, divisor - 1) / divisor;
    }

    /** Potion-normalized player factors supplied by the NeoForge boundary; all defaults are one. */
    public record PlayerEffort(long strengthMultiplier, long weaknessDivisor, long hastePackets) {
        public static final PlayerEffort DEFAULT = new PlayerEffort(2, 1, 1);

        public PlayerEffort {
            if (strengthMultiplier <= 0 || weaknessDivisor <= 0 || hastePackets <= 0) {
                throw new IllegalArgumentException("Hand crank player factors must be positive");
            }
        }
    }
}
