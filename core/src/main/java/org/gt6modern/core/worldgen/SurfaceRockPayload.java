// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Locale;

/** Reviewed payload identities carried by the first Overworld surface-rock slice. */
public enum SurfaceRockPayload {
    STONE_ROCK,
    FLINT,
    METEORIC_IRON_ROCK,
    METEORIC_IRON_RAW_ORE;

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static SurfaceRockPayload parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Surface-rock payload must not be blank");
        }
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown surface-rock payload: " + value, exception);
        }
    }
}
