// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeLeafHarvestGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /** Catches the placeholder self-drop table reached by ordinary tree harvesting. */
    @GameTest(template = EMPTY_TEMPLATE)
    public void grownHazelLeavesDoNotSelfDropWithoutShears(GameTestHelper helper) {
        BlockPos base = new BlockPos(3, 2, 3);
        var species = OverworldTrees.Species.HAZEL;
        Gt6SaplingBlock sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(species.saplingBlock());
        var leaves = Gt6Blocks.decorBlock(species.leavesBlock());
        helper.setBlock(base.below(), Blocks.DIRT);
        helper.setBlock(base, sapling);
        for (int trigger = 0; trigger < 2; trigger++) {
            if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(base),
                    helper.getBlockState(base), RandomSource.create(6L))) {
                throw new GameTestAssertException("hazel fixture did not grow from its sapling");
            }
        }
        BlockPos leaf = base.above(4);
        helper.assertBlockPresent(leaves, leaf);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.getLevel().destroyBlock(helper.absolutePos(leaf), true, player);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(helper.absolutePos(leaf)).inflate(2));
        if (drops.stream().anyMatch(entity -> entity.getItem().is(leaves.asItem()))) {
            throw new GameTestAssertException(
                "ordinary grown-leaf harvest returned leaf block instead of the legacy sapling/fruit lottery"
            );
        }
        helper.succeed();
    }
}
