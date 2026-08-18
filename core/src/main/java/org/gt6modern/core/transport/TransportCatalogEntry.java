// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Exact expanded definition of one legacy transport registration. */
public record TransportCatalogEntry(
    NamespacedId id,
    TransportKind kind,
    MaterialId materialId,
    int legacyId,
    String variant,
    long maximumPacketSize,
    long bandwidth,
    long perSegmentLoss,
    long capacity,
    long routingCost,
    int channelCount,
    long maximumTemperature,
    int diameterPixels,
    Set<String> flags,
    String sourceFile,
    int sourceLine
) implements Comparable<TransportCatalogEntry> {
    public TransportCatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(flags, "flags");
        Objects.requireNonNull(sourceFile, "sourceFile");
        flags = Set.copyOf(flags);
        if (legacyId < 0 || maximumPacketSize < 0 || bandwidth < 0 || perSegmentLoss < 0
                || capacity < 0 || routingCost < 0 || channelCount <= 0
                || maximumTemperature < 0 || diameterPixels <= 0 || sourceLine <= 0) {
            throw new IllegalArgumentException("Invalid transport definition: " + id);
        }
        boolean energy = kind == TransportKind.ROTATIONAL_AXLE
            || kind == TransportKind.ELECTRIC_WIRE || kind == TransportKind.ELECTRIC_CABLE;
        if (energy && (maximumPacketSize == 0 || bandwidth == 0)) {
            throw new IllegalArgumentException("Energy conductor has no limits: " + id);
        }
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    @Override
    public int compareTo(TransportCatalogEntry other) {
        return id.compareTo(other.id);
    }
}
