// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.fluid.FluidId;

/**
 * T127G-W-I3 (D101): the single Nether lava-spring registration (legacy
 * {@code WorldgenFluidSpring}, Loader_Worldgen.java L797, {@code GEN_NETHER}).
 *
 * <p>Legacy values (L797: {@code nether.fluid.lava, T, Blocks.lava, 0, 100,
 * 1, FL.Lava.make(500), GEN_NETHER}): metadata is 0 and the next constructor
 * argument is the probability 100, consumed directly by
 * {@code random.nextInt(mProbability)} (WorldgenFluidSpring L51-L62),
 * 500 mB spring fluid payload (body-only per D096 - the TE is deferred),
 * indicator type 1 (the D096(e) lava-fix value, WorldgenFluidSpring
 * constructor order L51), vanilla lava body block (meta 0).</p>
 *
 * <p>The dedicated {@code Gt6NetherLavaSpringFeature} keeps the D096 body-only
 * policy with a Nether biome modifier; no new block is required
 * (the body is the vanilla lava block, resolved directly by
 * {@code Gt6NetherLavaSpringFeature} when the configured body id is
 * {@code minecraft:lava}).</p>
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
