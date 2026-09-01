// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Immutable per-chunk placement semantics for one GT6-style bedrock ore
 * (legacy {@code WorldgenOresBedrock}).
 *
 * <p>Legacy semantics (WorldgenOresBedrock.java L141-142): every matching
 * chunk rolls {@code random.nextInt(mProbability) == 0}; a passing roll plants
 * one unminable bedrock-ore deposit in the bedrock floor plus a muffin-shaped
 * extractable ore blob directly above it. The deposit frequency is therefore
 * {@code 1 / probabilityPerChunk} per chunk per definition, independent of the
 * large-vein weight competition.</p>
 */
public record BedrockOreDefinition(
    NamespacedId id,
    boolean enabledByDefault,
    int probabilityPerChunk,
    MaterialId primaryMaterial,
    boolean indicatorRocks,
    IndicatorFlower indicatorFlower,
    WorldgenPlacementScope placementScope
) {
    public BedrockOreDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(primaryMaterial, "primaryMaterial");
        Objects.requireNonNull(indicatorFlower, "indicatorFlower");
        Objects.requireNonNull(placementScope, "placementScope");
        if (probabilityPerChunk <= 0) {
            throw new IllegalArgumentException(
                "Bedrock-ore probability must be positive"
            );
        }
    }

    /**
     * Semantic identity of the legacy indicator-flower pair
     * ({@code BlocksGT.FlowersA}/{@code FlowersB} block + 0-15 metadata).
     * The modern flower registry resolves this pair without persisting a
     * numeric block metadata ordinal; it remains the lossless catalog key.
     */
    public record IndicatorFlower(Palette palette, int meta) {
        public enum Palette {
            FLOWERS_A,
            FLOWERS_B,
            /**
             * T127G-W-I2 (D100): the six pure-Nether registrations
             * (Loader_Worldgen.java L758-L763) use the constructor without a
             * flower argument, so their legacy {@code mIndicatorFlowers} is
             * {@code false} while {@code mIndicatorRocks} stays true.
             */
            NONE
        }

        /** Sentinel for registrations that carry no indicator flower. */
        public static IndicatorFlower none() {
            return new IndicatorFlower(Palette.NONE, 0);
        }

        public IndicatorFlower {
            Objects.requireNonNull(palette, "palette");
            if (meta < 0 || meta > 15) {
                throw new IllegalArgumentException(
                    "Legacy flower metadata is bound to 4 bits (0-15)"
                );
            }
        }
    }
}
