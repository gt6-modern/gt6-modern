// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.filter;

import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;

/** The four source Filter profiles, distinct from the eight ordinary extenders. */
public enum FilterProfile {
    ITEMS(30256, true, false, false),
    FLUIDS(30257, false, true, false),
    BOTH(30258, true, true, false),
    PREFIX(30259, true, true, true);

    private final int legacyId;
    private final boolean inventory;
    private final boolean fluid;
    private final boolean prefix;

    FilterProfile(int legacyId, boolean inventory, boolean fluid, boolean prefix) {
        this.legacyId = legacyId;
        this.inventory = inventory;
        this.fluid = fluid;
        this.prefix = prefix;
    }

    public int legacyId() { return legacyId; }
    public boolean inventory() { return inventory; }
    public boolean fluid() { return fluid; }
    public boolean prefix() { return prefix; }

    public static FilterProfile of(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM) return null;
        for (FilterProfile profile : values()) {
            if (entry.legacyId() == profile.legacyId
                    && entry.legacyClass().equals(profile.prefix
                        ? "MultiTileEntityFilterPrefix" : "MultiTileEntityFilter")) return profile;
        }
        return null;
    }
}
