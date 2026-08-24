// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 9 (D096): one Overworld {@code WorldgenFluidSpring}
 * registration (gregtech/worldgen/WorldgenFluidSpring.java L51,
 * Loader_Worldgen.java L782-L788).
 *
 * <p>Legacy semantics carried over as pure data:</p>
 * <ul>
 * <li>per-chunk selection {@code 1/mProbability} from the worldgen random
 *     stream (L62), one spring per chunk at most (the
 *     {@code CAN_GENERATE_BEDROCK_ORE} latch - mutually exclusive with the
 *     bedrock-ore deposit of the same chunk);</li>
 * <li>the capped Y0-6 fluid body block identity (legacy placed the GT fluid
 *     block {@code mBlock} at Y1-6 and sealed Y1-7 walls with deepslate
 *     family stone, L72-75);</li>
 * <li>the spring source fluid and its per-push amount (legacy
 *     {@code MultiTileEntityFluidSpring} TE payload, 1/16 per bedrock block
 *     at Y0 for {@code i > 2}, L77-79);</li>
 * <li>the indicator-grass type (0 = none, 1-3 = yellow/brown grass
 *     patches, L82-100).</li>
 * </ul>
 *
 * <p>The spring TileEntity behavior (infinite re-production, activation
 * when uncovered) is machine-domain and deferred with the D091 floor-block
 * precedent; the modern placement feature writes the fluid body only (the
 * legacy {@code mSpringFluid} TE placement is a no-op without the TE, which
 * a clean legacy install expresses as {@code NF}).</p>
 */
public record FluidSpringDefinition(
    String springId,
    int probability,
    FluidId bodyFluid,
    NamespacedId bodyBlock,
    FluidId springFluid,
    long springFluidAmountMb,
    int indicatorType
) {
    public FluidSpringDefinition {
        Objects.requireNonNull(springId, "springId");
        Objects.requireNonNull(bodyFluid, "bodyFluid");
        Objects.requireNonNull(bodyBlock, "bodyBlock");
        Objects.requireNonNull(springFluid, "springFluid");
        if (springId.isBlank()) {
            throw new IllegalArgumentException("Spring id must not be blank");
        }
        if (probability < 1) {
            throw new IllegalArgumentException("Probability must be positive");
        }
        if (springFluidAmountMb < 0) {
            throw new IllegalArgumentException("Spring fluid amount must not be negative");
        }
        if (indicatorType < 0 || indicatorType > 3) {
            throw new IllegalArgumentException("Indicator type must be 0..3");
        }
    }

    public boolean hasSpringFluid() {
        return springFluidAmountMb > 0;
    }

    public boolean hasIndicator() {
        return indicatorType > 0;
    }
}
