// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** The four registered GT6 rotational-pump tiers (Loader_MultiTileEntities L1125-L1128). */
public enum RotationalPumpTier {
    SMALL(16001, 32),
    MEDIUM(16002, 128),
    LARGE(16003, 512),
    HUGE(16004, 2048);

    private final int legacyId;
    private final long inputRu;

    RotationalPumpTier(int legacyId, long inputRu) {
        this.legacyId = legacyId;
        this.inputRu = inputRu;
    }

    public int legacyId() { return legacyId; }
    public long inputRu() { return inputRu; }

    public static RotationalPumpTier forLegacyId(int legacyId) {
        for (RotationalPumpTier tier : values()) if (tier.legacyId == legacyId) return tier;
        throw new IllegalArgumentException("Not a rotational pump legacy id: " + legacyId);
    }
}
