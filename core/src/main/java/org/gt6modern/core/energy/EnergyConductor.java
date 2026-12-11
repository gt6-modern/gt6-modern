// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;
import java.util.Optional;

/** One EU wire/cable or RU axle segment with legacy packet loss and per-tick bandwidth. */
public final class EnergyConductor {
    private final EnergyTypeId family;
    private final long maximumPacketSize;
    private final long packetBandwidth;
    private final long perSegmentLoss;
    private long packetsThisTick;

    public EnergyConductor(
        EnergyTypeId family,
        long maximumPacketSize,
        long packetBandwidth,
        long perSegmentLoss
    ) {
        this.family = Objects.requireNonNull(family, "family");
        if (maximumPacketSize <= 0 || packetBandwidth <= 0 || perSegmentLoss < 0) {
            throw new IllegalArgumentException("Invalid conductor limits");
        }
        this.maximumPacketSize = maximumPacketSize;
        this.packetBandwidth = packetBandwidth;
        this.perSegmentLoss = perSegmentLoss;
    }

    public EnergyConductionResult transfer(EnergyPacket packet, boolean simulate) {
        Objects.requireNonNull(packet, "packet");
        if (!packet.energyType().equals(family)) return result(Optional.empty());
        long absoluteSize = packet.absoluteSize();
        if (absoluteSize <= perSegmentLoss) return result(Optional.empty());
        long nextCount = Math.addExact(packetsThisTick, packet.packetCount());
        long outputSize = absoluteSize - perSegmentLoss;
        long signedOutput = packet.signedSize() < 0 ? -outputSize : outputSize;
        EnergyPacket output = new EnergyPacket(family, signedOutput, packet.packetCount());
        if (!simulate) packetsThisTick = nextCount;
        return new EnergyConductionResult(Optional.of(output), simulate ? packetsThisTick : nextCount);
    }

    public void beginTick() { packetsThisTick = 0; }
    public EnergyTypeId family() { return family; }
    public long packetsThisTick() { return packetsThisTick; }
    /** Retained for the future wire BlockEntity burn-counter (D142); overload never alters a segment. */
    public long maximumPacketSize() { return maximumPacketSize; }
    /** Retained for the future wire BlockEntity burn-counter (D142); overload never alters a segment. */
    public long packetBandwidth() { return packetBandwidth; }

    private EnergyConductionResult result(Optional<EnergyPacket> output) {
        return new EnergyConductionResult(output, packetsThisTick);
    }
}
