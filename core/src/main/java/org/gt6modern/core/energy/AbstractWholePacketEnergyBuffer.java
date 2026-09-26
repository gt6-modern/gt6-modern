// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

/**
 * ISSUE-176: shared whole-packet receiver skeleton for
 * {@link PacketEnergyBuffer} and {@link KineticEnergyBuffer} — the validated
 * packet window, the stored-unit bookkeeping and the capacity clamp. The
 * family gate, overflow policy, phase/sign tracking and persistence remain
 * in the concrete buffers.
 */
public abstract class AbstractWholePacketEnergyBuffer {
    protected final long minimumPacketSize;
    protected final long recommendedPacketSize;
    protected final long maximumPacketSize;
    private final long capacity;
    protected long storedUnits;

    protected AbstractWholePacketEnergyBuffer(
        long minimumPacketSize,
        long recommendedPacketSize,
        long maximumPacketSize,
        long capacity,
        String invalidLimitsMessage
    ) {
        if (minimumPacketSize <= 0 || recommendedPacketSize < minimumPacketSize
                || maximumPacketSize < recommendedPacketSize || capacity <= 0) {
            throw new IllegalArgumentException(invalidLimitsMessage);
        }
        this.minimumPacketSize = minimumPacketSize;
        this.recommendedPacketSize = recommendedPacketSize;
        this.maximumPacketSize = maximumPacketSize;
        this.capacity = capacity;
    }

    protected final long capacityUnits() {
        return capacity;
    }

    public final long storedUnits() {
        return storedUnits;
    }

    /**
     * Accepts as many whole packets of {@code packetSize} as fit in the
     * remaining capacity and returns the accepted packet count.
     */
    protected final long acceptWholePackets(long packetSize, long packetCount, boolean simulate) {
        long accepted = Math.min(packetCount, (capacity - storedUnits) / packetSize);
        if (!simulate && accepted > 0) {
            storedUnits = Math.addExact(storedUnits, Math.multiplyExact(packetSize, accepted));
        }
        return accepted;
    }

    protected final boolean hasUnits(long requestedUnits) {
        return storedUnits >= requestedUnits;
    }

    protected final void removeUnits(long requestedUnits) {
        storedUnits -= requestedUnits;
    }
}
