// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeGrowthCycle;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real ServerLevel mutation tests for the registered tree-sapling interaction. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeSaplingGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SAPLING = new BlockPos(3, 2, 3);

    @GameTest(template = EMPTY_TEMPLATE)
    public void acceptedTriggersStageThenConsumeSaplingIntoRegisteredHazelOutputs(
        GameTestHelper helper
    ) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.setBlock(SAPLING, sapling);
        BlockPos absolute = helper.absolutePos(SAPLING);

        if (!sapling.advanceTree(
                helper.getLevel(), absolute, helper.getBlockState(SAPLING),
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("first accepted trigger did not mature sapling");
        }
        if (!helper.getBlockState(SAPLING).is(sapling)
            || helper.getBlockState(SAPLING).getValue(Gt6SaplingBlock.STAGE)
                != TreeGrowthCycle.MATURE_STAGE) {
            throw new GameTestAssertException("sapling did not retain its registered mature state");
        }
        if (!sapling.advanceTree(
                helper.getLevel(), absolute, helper.getBlockState(SAPLING),
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("mature sapling rejected an unobstructed tree");
        }

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        helper.assertBlockPresent(log, SAPLING);
        helper.assertBlockPresent(log, SAPLING.above(2));
        helper.assertBlockPresent(leaves, SAPLING.above(4));
        helper.assertBlockNotPresent(sapling, SAPLING);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void canopyObstructionPreservesMatureSaplingAndPlacesNoTreeOutput(
        GameTestHelper helper
    ) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.getLevel().setBlock(
            helper.absolutePos(SAPLING),
            sapling.defaultBlockState().setValue(
                Gt6SaplingBlock.STAGE, TreeGrowthCycle.MATURE_STAGE
            ),
            Block.UPDATE_ALL
        );
        BlockPos obstruction = SAPLING.offset(1, 4, 0);
        helper.setBlock(obstruction, Blocks.STONE);

        boolean grew = sapling.advanceTree(
            helper.getLevel(), helper.absolutePos(SAPLING),
            helper.getBlockState(SAPLING), RandomSource.create(6L)
        );
        if (grew) {
            throw new GameTestAssertException("obstructed tree reported a successful commit");
        }
        if (!helper.getBlockState(SAPLING).is(sapling)
            || helper.getBlockState(SAPLING).getValue(Gt6SaplingBlock.STAGE)
                != TreeGrowthCycle.MATURE_STAGE) {
            throw new GameTestAssertException("obstruction consumed or reset the mature sapling");
        }
        helper.assertBlockPresent(Blocks.STONE, obstruction);

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    var state = helper.getBlockState(SAPLING.offset(dx, dy, dz));
                    if (state.is(log) || state.is(leaves)) {
                        throw new GameTestAssertException(
                            "obstructed growth leaked tree output at " + dx + "," + dy + "," + dz
                        );
                    }
                }
            }
        }
        helper.succeed();
    }

    private static Gt6SaplingBlock sapling(OverworldTrees.Species species) {
        return (Gt6SaplingBlock) Gt6Blocks.decorBlock(species.saplingBlock());
    }
}
