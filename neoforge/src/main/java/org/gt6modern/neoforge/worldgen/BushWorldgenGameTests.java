// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real ServerLevel coverage for the bush placement path used by the feature. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BushWorldgenGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void productionFeatureBushPlacementStartsMature(GameTestHelper helper) {
        BlockPos ground = new BlockPos(3, 1, 3);
        BlockPos absoluteGround = helper.absolutePos(ground);
        BushBlock bush = Gt6Blocks.bushBlock();
        helper.setBlock(ground, Blocks.GRASS_BLOCK);

        boolean placed = new Gt6SurfacePlantFeature().placeBushCore(
            helper.getLevel(), absoluteGround, bush
        );

        if (!placed) {
            throw new GameTestAssertException(
                "Production surface-plant feature rejected prepared bush ground"
            );
        }
        helper.assertBlockProperty(ground.above(), BushBlock.AGE, 3);
        helper.succeed();
    }
}
