// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;

/** Family-aware, whole-packet GT6 receiver that never converts through Forge Energy. */
public final class PacketEnergyBuffer extends AbstractWholePacketEnergyBuffer {
    private final EnergyFamilyDefinition family;
    private int lastSign;

    public PacketEnergyBuffer(
        EnergyFamilyDefinition family,
        long minimumPacketSize,
        long recommendedPacketSize,
        long maximumPacketSize,
        long capacity
    ) {
        super(requireFamily(family, minimumPacketSize), recommendedPacketSize, maximumPacketSize, capacity,
            "Invalid packet receiver limits");
        this.family = family;
    }

    /** Keeps the pre-refactor validation precedence: a null family fails before the limit checks. */
    private static long requireFamily(EnergyFamilyDefinition family, long minimumPacketSize) {
        Objects.requireNonNull(family, "family");
        return minimumPacketSize;
    }

    public EnergyReception receive(EnergyPacket packet, boolean simulate) {
        Objects.requireNonNull(packet, "packet");
        if (!packet.energyType().equals(family.id())) return current(0, false);
        if (packet.signedSize() < 0 && !family.negativeSizeAllowed()) return current(0, false);
        long size = family.sizeIrrelevant() ? 1 : packet.absoluteSize();
        if (size > maximumPacketSize) {
            return current(family.exploding() ? packet.packetCount() : 0, family.exploding());
        }
        if (size < minimumPacketSize) return current(0, false);
        long accepted = acceptWholePackets(size, packet.packetCount(), simulate);
        if (!simulate && accepted > 0) {
            lastSign = family.negativeSizeAllowed() ? Long.signum(packet.signedSize()) : 1;
        }
        return current(accepted, false);
    }

    public boolean consumeExact(long units, boolean simulate) {
        if (units <= 0) throw new IllegalArgumentException("Consumed energy must be positive");
        if (!hasUnits(units)) return false;
        if (!simulate) {
            removeUnits(units);
            if (storedUnits() == 0) lastSign = 0;
        }
        return true;
    }

    public EnergyFamilyDefinition family() { return family; }
    public long minimumPacketSize() { return minimumPacketSize; }
    public long recommendedPacketSize() { return recommendedPacketSize; }
    public long maximumPacketSize() { return maximumPacketSize; }
    public long capacity() { return capacityUnits(); }
    public int lastSign() { return lastSign; }

    public PacketEnergySnapshot snapshot() {
        return new PacketEnergySnapshot(
            PacketEnergySnapshot.CURRENT_SCHEMA_VERSION, family.id(), storedUnits(), lastSign
        );
    }

    public void restore(PacketEnergySnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != PacketEnergySnapshot.CURRENT_SCHEMA_VERSION
                || !snapshot.energyType().equals(family.id())
                || snapshot.storedUnits() > capacityUnits()) {
            throw new IllegalArgumentException("Incompatible packet energy snapshot");
        }
        storedUnits = snapshot.storedUnits();
        lastSign = snapshot.lastSign();
    }

    private EnergyReception current(long accepted, boolean overcharged) {
        return new EnergyReception(accepted, storedUnits(), overcharged);
    }
}
