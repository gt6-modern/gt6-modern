// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.TreeHoleBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.Gt6TreeFeature;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NaturalTreeAcquisitionGameTests {
    static final String GROWTH_TEMPLATE = "transportconnectiongametests.treegrowth";
    @GameTest(template = NaturalTreeAcquisitionGameTests.GROWTH_TEMPLATE)
    public void allNineNaturalTreeWritersCreateSpeciesLeavesAndExpectedHoleIdentity(GameTestHelper helper) throws Exception {
        BlockPos base = new BlockPos(7, 2, 7);
        var grow = Gt6TreeFeature.class.getDeclaredMethod("tryGrow", WorldGenLevel.class,
            OverworldTrees.Species.class, BlockPos.class, BlockState.class, RandomSource.class);
        grow.setAccessible(true);
        for (var species : OverworldTrees.SPECIES) {
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 20; y++) for (int z = -6; z <= 6; z++) helper.setBlock(base.offset(x, y, z), Blocks.AIR);
            helper.setBlock(base.below(), Blocks.DIRT);
            boolean success = (boolean) grow.invoke(new Gt6TreeFeature(), helper.getLevel(), species,
                helper.absolutePos(base.below()), Blocks.DIRT.defaultBlockState(), RandomSource.create(6));
            if (!success) throw new GameTestAssertException("natural writer failed owned species " + species);
            helper.assertBlockPresent(Gt6Blocks.decorBlock(species.logBlock()), base);
            int leaves = 0; int holes = 0;
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 20; y++) for (int z = -6; z <= 6; z++) {
                var pos = helper.absolutePos(base.offset(x, y, z)); var state = helper.getLevel().getBlockState(pos);
                if (state.is(Gt6Blocks.decorBlock(species.leavesBlock()))) leaves++;
                if (helper.getLevel().getBlockEntity(pos) instanceof TreeHoleBlockEntity) holes++;
            }
            if (leaves == 0 || holes != (species == OverworldTrees.Species.RUBBER ? 1 : 0)) {
                throw new GameTestAssertException("natural species outputs lost " + species + " leaves=" + leaves + " holes=" + holes);
            }
        }
        helper.succeed();
    }
    /** Tests the real natural tree writer after its independent biome/column selection. */
    @GameTest(template = NaturalTreeAcquisitionGameTests.GROWTH_TEMPLATE)
    public void naturalRubberReplacesLeavesLikeSaplingAndCreatesProductEndpoint(GameTestHelper helper) throws Exception {
        BlockPos base = new BlockPos(3, 2, 3);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 11; y++) for (int z = -2; z <= 2; z++) helper.setBlock(base.offset(x, y, z), Blocks.AIR);
        helper.setBlock(base.below(), Blocks.DIRT);
        helper.setBlock(base.above(), Gt6Blocks.decorBlock(OverworldTrees.Species.MAPLE.leavesBlock()));
        var grow = Gt6TreeFeature.class.getDeclaredMethod("tryGrow", WorldGenLevel.class,
            OverworldTrees.Species.class, BlockPos.class, BlockState.class, RandomSource.class);
        grow.setAccessible(true);
        boolean success = (boolean) grow.invoke(new Gt6TreeFeature(), helper.getLevel(), OverworldTrees.Species.RUBBER,
            helper.absolutePos(base.below()), Blocks.DIRT.defaultBlockState(), RandomSource.create(6));
        if (!success) throw new GameTestAssertException("natural tree refused replaceable leaves accepted by sapling growth");
        int endpoints = 0;
        for (int dy = 1; dy <= 3; dy++) if (helper.getLevel().getBlockEntity(helper.absolutePos(base.above(dy))) instanceof TreeHoleBlockEntity) endpoints++;
        if (endpoints != 1) throw new GameTestAssertException("natural rubber omitted its single product endpoint");
        helper.succeed();
    }
}
