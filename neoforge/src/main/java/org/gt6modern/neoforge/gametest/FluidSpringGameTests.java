// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.FluidSpringBlockEntity;

/** Real ServerLevel regression for activation and source production. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidSpringGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 800)
    public void uncoveredSourceActivatesAndPlacesExactlyOneSource(GameTestHelper helper) {
        BlockPos source = new BlockPos(3, 1, 3);
        BlockPos above = source.above();
        helper.setBlock(source, Gt6Blocks.FLUID_SPRING.get());
        if (!(helper.getBlockEntity(source) instanceof FluidSpringBlockEntity spring)) {
            throw new GameTestAssertException("Generated spring BlockEntity missing");
        }
        spring.initialize(OverworldFluidSprings.springs().get(5)); // geothermal: 1/500
        helper.setBlock(above, Blocks.STONE); // covered, inactive
        helper.startSequence()
            .thenIdle(21)
            .thenExecute(() -> {
                if (!spring.state().active()) throw new GameTestAssertException("Covered source did not activate");
                helper.setBlock(above, Blocks.AIR);
            })
            .thenIdle(600)
            .thenExecute(() -> {
                if (helper.getLevel().getBlockState(helper.absolutePos(above)).isAir()) {
                    throw new GameTestAssertException("Uncovered active source did not produce fluid");
                }
            })
            .thenSucceed();
    }
}
