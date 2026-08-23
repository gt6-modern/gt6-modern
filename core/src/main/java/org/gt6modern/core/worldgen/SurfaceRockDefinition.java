// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** Immutable scheduling parameters for one legacy-style surface-rock feature. */
public record SurfaceRockDefinition(
    NamespacedId id,
    int amount,
    int probability
) {
    /** A chunk has only 16 x 16 distinct replacement-sampled targets. */
    public static final int MAX_AMOUNT = 16 * 16;

    public SurfaceRockDefinition {
        Objects.requireNonNull(id, "id");
        if (amount < 1 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException(
                "Surface-rock amount must be between one and " + MAX_AMOUNT
            );
        }
        if (probability < 1) {
            throw new IllegalArgumentException("Surface-rock probability must be at least one");
        }
    }
}
