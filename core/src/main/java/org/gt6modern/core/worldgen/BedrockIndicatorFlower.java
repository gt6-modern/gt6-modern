// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Stable modern identity for one legacy {@code BlocksGT.FlowersA/B} metadata
 * value used by the active bedrock-ore catalogs.
 */
public record BedrockIndicatorFlower(
    BedrockOreDefinition.IndicatorFlower legacyIdentity,
    NamespacedId blockId,
    GroundKind groundKind
) {
    /** The two distinct legacy survival rules used by FlowersA and FlowersB. */
    public enum GroundKind {
        PLAINS,
        DESERT
    }

    public BedrockIndicatorFlower {
        Objects.requireNonNull(legacyIdentity, "legacyIdentity");
        Objects.requireNonNull(blockId, "blockId");
        Objects.requireNonNull(groundKind, "groundKind");
        if (legacyIdentity.palette()
                == BedrockOreDefinition.IndicatorFlower.Palette.NONE) {
            throw new IllegalArgumentException(
                "A flower block cannot represent the flowerless sentinel"
            );
        }
    }
}
