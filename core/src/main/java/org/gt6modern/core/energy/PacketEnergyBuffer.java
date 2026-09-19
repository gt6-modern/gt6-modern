// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;

/** Family-aware, whole-packet GT6 receiver that never converts through Forge Energy. */
public final class PacketEnergyBuffer {
    private final EnergyFamilyDefinition family;
    private final long minimumPacketSize;
    private final long recommendedPacketSize;
    private final long maximumPacketSize;
    private final long capacity;
    private long storedUnits;
    private int lastSign;

    public PacketEnergyBuffer(
        EnergyFamilyDefinition family,
        long minimumPacketSize,
        long recommendedPacketSize,
        long maximumPacketSize,
        long capacity
    ) {
        this.family = Objects.requireNonNull(family, "family");
        if (minimumPacketSize <= 0 || recommendedPacketSize < minimumPacketSize
                || maximumPacketSize < recommendedPacketSize || capacity <= 0) {
            throw new IllegalArgumentException("Invalid packet receiver limits");
        }
        this.minimumPacketSize = minimumPacketSize;
        this.recommendedPacketSize = recommendedPacketSize;
        this.maximumPacketSize = maximumPacketSize;
        this.capacity = capacity;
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
        long accepted = Math.min(packet.packetCount(), (capacity - storedUnits) / size);
        if (!simulate && accepted > 0) {
            storedUnits = Math.addExact(storedUnits, Math.multiplyExact(size, accepted));
            lastSign = family.negativeSizeAllowed() ? Long.signum(packet.signedSize()) : 1;
        }
        return current(accepted, false);
    }

    public boolean consumeExact(long units, boolean simulate) {
        if (units <= 0) throw new IllegalArgumentException("Consumed energy must be positive");
        if (units > storedUnits) return false;
        if (!simulate) {
            storedUnits -= units;
            if (storedUnits == 0) lastSign = 0;
        }
        return true;
    }

    public EnergyFamilyDefinition family() { return family; }
    public long minimumPacketSize() { return minimumPacketSize; }
    public long recommendedPacketSize() { return recommendedPacketSize; }
    public long maximumPacketSize() { return maximumPacketSize; }
    public long capacity() { return capacity; }
    public long storedUnits() { return storedUnits; }
    public int lastSign() { return lastSign; }

    public PacketEnergySnapshot snapshot() {
        return new PacketEnergySnapshot(
            PacketEnergySnapshot.CURRENT_SCHEMA_VERSION, family.id(), storedUnits, lastSign
        );
    }

    public void restore(PacketEnergySnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != PacketEnergySnapshot.CURRENT_SCHEMA_VERSION
                || !snapshot.energyType().equals(family.id()) || snapshot.storedUnits() > capacity) {
            throw new IllegalArgumentException("Incompatible packet energy snapshot");
        }
        storedUnits = snapshot.storedUnits();
        lastSign = snapshot.lastSign();
    }

    private EnergyReception current(long accepted, boolean overcharged) {
        return new EnergyReception(accepted, storedUnits, overcharged);
    }
}
