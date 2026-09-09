// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeLeafDecayGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void grownLeavesDecayAfterFellingButRealPlayerPlacedLeavesPersist(GameTestHelper helper) {
        BlockPos base = new BlockPos(4, 2, 4);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 6; y++) for (int z = -3; z <= 3; z++) helper.setBlock(base.offset(x, y, z), Blocks.AIR);
        helper.setBlock(base.below(), Blocks.DIRT);
        var sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.saplingBlock());
        helper.setBlock(base, sapling); var random = RandomSource.create(6);
        for (int n = 0; n < 2; n++) if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(base), helper.getBlockState(base), random)) {
            throw new GameTestAssertException("hazel growth fixture failed");
        }
        var leaf = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        var top = helper.absolutePos(base.above(4));
        helper.getLevel().getBlockState(top).randomTick(helper.getLevel(), top, random);
        if (!helper.getLevel().getBlockState(top).is(leaf)) throw new GameTestAssertException("healthy generated canopy decayed");
        for (int y = 0; y <= 3; y++) helper.getLevel().destroyBlock(helper.absolutePos(base.above(y)), false);
        helper.getLevel().getBlockState(top).randomTick(helper.getLevel(), top, random);
        if (!helper.getLevel().isEmptyBlock(top)) throw new GameTestAssertException("felled generated canopy did not decay on production tick");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var soil = helper.absolutePos(base.below());
        var held = new ItemStack(leaf); player.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        var placed = helper.absolutePos(base);
        if (!helper.getLevel().getBlockState(placed).is(leaf)) throw new GameTestAssertException("real leaf BlockItem placement failed");
        for (int n = 0; n < 20; n++) helper.getLevel().getBlockState(placed).randomTick(helper.getLevel(), placed, random);
        if (!helper.getLevel().getBlockState(placed).is(leaf)) throw new GameTestAssertException("player placed leaves decayed without logs");
        helper.succeed();
    }
}
