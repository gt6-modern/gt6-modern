// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.Optional;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialHopperVariant;

/** Finite pinned sixty-material Hopper and Queue Hopper source capacities. */
public record HopperProfile(boolean queue, int slots) {
    public HopperProfile {
        int min = queue ? 2 : 1;
        if (slots < min || slots > 36) {
            throw new IllegalArgumentException(
                "slots must be in [" + min + ", 36] for queue=" + queue + ", got " + slots);
        }
    }

    /** Resolves only exact registered source identities; lookalikes are not Hopper hosts. */
    public static Optional<HopperProfile> forEntry(MachineCatalogEntry entry) {
        return MaterialHopperVariant.forEntry(entry).map(variant -> new HopperProfile(variant.queue(), variant.slots()));
    }
}
