// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.fluid.FluidId;

/**
 * T127G-W-I3 (D101): the single Nether lava-spring registration (legacy
 * {@code WorldgenFluidSpring}, Loader_Worldgen.java L797, {@code GEN_NETHER}).
 *
 * <p>Legacy values (L797: {@code nether.fluid.lava, T, Blocks.lava, 0, 100,
 * 1, FL.Lava.make(500), GEN_NETHER}): per-chunk probability 1/100 (legacy
 * {@code mProbability = 0} means the {@code 1/(0+1)} ladder resolves to a 1/100
 * draw via the shared {@code mProbability+1} divisor documented in D096),
 * 500 mB spring fluid payload (body-only per D096 - the TE is deferred),
 * indicator type 1 (the D096(e) lava-fix value, WorldgenFluidSpring
 * constructor order L51), vanilla lava body block (meta 0).</p>
 *
 * <p>The spring reuses the D096 {@code Gt6FluidSpringFeature} with a Nether
 * biome modifier and the same body-only placement; no new block is required
 * (the body is the vanilla lava block, resolved by {@code Gt6FluidSpringFeature}
 * when the configured body id is {@code minecraft:lava}).</p>
 */
public final class NetherLavaSprings {
    /**
     * The one Nether lava spring (L797). Reuses {@link FluidSpringDefinition}
     * verbatim: springId, probability, bodyFluid, bodyBlock, springFluid,
     * springFluidAmountMb, indicatorType.
     */
    public static final FluidSpringDefinition LAVA = new FluidSpringDefinition(
        "nether.fluid.lava",
        100,
        new FluidId("minecraft", "lava"),
        new org.gt6modern.core.registry.NamespacedId("minecraft", "lava"),
        new FluidId("minecraft", "lava"),
        500,
        1
    );

    private NetherLavaSprings() {
    }

    public static List<FluidSpringDefinition> springs() {
        return List.of(LAVA);
    }
}
