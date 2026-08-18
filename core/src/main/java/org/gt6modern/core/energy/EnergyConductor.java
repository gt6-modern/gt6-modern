// SPDX-License-Identifier: LGPL-3.0-or-later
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
        if (!packet.energyType().equals(family)) return result(0, Optional.empty(), false);
        long absoluteSize = packet.absoluteSize();
        if (absoluteSize <= perSegmentLoss) return result(0, Optional.empty(), false);
        long nextCount = Math.addExact(packetsThisTick, packet.packetCount());
        boolean overloaded = absoluteSize > maximumPacketSize || nextCount > packetBandwidth;
        long outputSize = absoluteSize - perSegmentLoss;
        long signedOutput = packet.signedSize() < 0 ? -outputSize : outputSize;
        EnergyPacket output = new EnergyPacket(family, signedOutput, packet.packetCount());
        if (!simulate) packetsThisTick = nextCount;
        return new EnergyConductionResult(
            packet.packetCount(), Optional.of(output), overloaded,
            simulate ? packetsThisTick : nextCount
        );
    }

    public void beginTick() { packetsThisTick = 0; }
    public EnergyTypeId family() { return family; }
    public long packetsThisTick() { return packetsThisTick; }

    private EnergyConductionResult result(long count, Optional<EnergyPacket> output, boolean overloaded) {
        return new EnergyConductionResult(count, output, overloaded, packetsThisTick);
    }
}
