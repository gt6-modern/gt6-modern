// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;

/**
 * Read-only tick telemetry and acceptance accounting for a pure-core LU laser wire.
 *
 * <p>This type is intentionally free of any Minecraft dependency. It models only the
 * LU (Laser) energy family: unlimited transfer rating, no loss, and unlimited packet
 * count. It is not persisted; a freshly constructed instance starts at zero.</p>
 */
public final class LaserWireState {

    private long transferredThisTick;
    private long lastTransferred;
    private long lastAdvanceTick = Long.MIN_VALUE;
    private boolean anchored;

    public LaserWireState() {}

    /**
     * Account for an accepted packet portion.
     *
     * <p>Only {@code accepted} in {@code [0, packet.packetCount()]} is meaningful; values
     * outside that range are rejected (returns 0) and the packet family must be LU.
     * On acceptance the transferred amount is saturated add of
     * {@code packet.absoluteSize() * accepted}, saturating at {@link Long#MAX_VALUE}.</p>
     *
     * @return the number of accepted packets, or 0 if the packet is rejected
     */
    public long accountAccepted(EnergyPacket packet, long accepted, boolean simulate) {
        if (packet == null) return 0;
        if (!StarterEnergyTypes.LIGHT.equals(packet.energyType())) return 0;
        long count = packet.packetCount();
        if (accepted < 0 || accepted > count) return 0;
        long delta = saturatedMultiply(packet.absoluteSize(), accepted);
        if (!simulate) {
            transferredThisTick = saturatedAdd(transferredThisTick, delta);
        }
        return accepted;
    }

    /**
     * Advance the tick counter. Idempotent for the same tick. The first call anchors
     * the state without clearing any accounting already recorded before it. Every
     * subsequent distinct tick rolls {@code lastTransferred} to the previous tick's
     * {@code transferredThisTick} when adjacent, otherwise to zero, and clears the
     * current tick's accounting.
     */
    public void advanceTick(long tick) {
        if (!anchored) {
            anchored = true;
            lastAdvanceTick = tick;
            return;
        }
        if (tick == lastAdvanceTick) return;
        boolean adjacent = tick == lastAdvanceTick + 1;
        lastTransferred = adjacent ? transferredThisTick : 0;
        transferredThisTick = 0;
        lastAdvanceTick = tick;
    }

    public long transferredThisTick() {
        return transferredThisTick;
    }

    public long lastTransferred() {
        return lastTransferred;
    }

    private static long saturatedAdd(long a, long b) {
        if (b > 0 && a > Long.MAX_VALUE - b) return Long.MAX_VALUE;
        if (b < 0 && a < Long.MIN_VALUE - b) return Long.MIN_VALUE;
        return a + b;
    }

    private static long saturatedMultiply(long a, long b) {
        if (a == 0 || b == 0) return 0;
        if (b > Long.MAX_VALUE / a) return Long.MAX_VALUE;
        return a * b;
    }
}
