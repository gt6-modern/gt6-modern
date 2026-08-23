// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Immutable per-chunk placement semantics for one GT6-style small ore
 * (legacy {@code WorldgenOresSmall}).
 *
 * <p>Legacy semantics (WorldgenOresSmall.java L59-63): every matching chunk
 * generates {@code max(1, amount/2 + rnd(1+amount)/2)} single small-ore
 * blocks at uniformly random chunk-local x/z and a random y inside the
 * band. Unlike large veins there is no weight competition, no grid and no
 * indicator; unlike bedrock ores there is no probability gate — every chunk
 * pays the amount. Small ores are the early-game acquisition path.</p>
 */
public record SmallOreDefinition(
    org.gt6modern.core.registry.NamespacedId id,
    boolean enabledByDefault,
    int minimumYInclusive,
    int maximumYExclusive,
    int amount,
    MaterialId primaryMaterial,
    WorldgenPlacementScope placementScope
) {
    public SmallOreDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(primaryMaterial, "primaryMaterial");
        Objects.requireNonNull(placementScope, "placementScope");
        if (minimumYInclusive >= maximumYExclusive) {
            throw new IllegalArgumentException(
                "Small-ore Y band must have positive height"
            );
        }
        if (amount < 1) {
            throw new IllegalArgumentException("Small-ore amount must be at least 1");
        }
    }
}
