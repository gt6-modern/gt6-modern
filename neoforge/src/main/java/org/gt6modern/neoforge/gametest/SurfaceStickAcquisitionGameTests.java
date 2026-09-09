// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.worldgen.Gt6SurfacePlantFeature;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SurfaceStickAcquisitionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void naturallyPlacedStickCanBePickedOnceWithoutMining(GameTestHelper helper) throws Exception {
        BlockPos ground = new BlockPos(3, 1, 3);
        helper.setBlock(ground, Blocks.DIRT); helper.setBlock(ground.above(), Blocks.AIR);
        var place = Gt6SurfacePlantFeature.class.getDeclaredMethod("placeSticks", WorldGenLevel.class, BlockPos.class, BlockState.class);
        place.setAccessible(true);
        if (!(boolean) place.invoke(new Gt6SurfacePlantFeature(), helper.getLevel(), helper.absolutePos(ground), Blocks.DIRT.defaultBlockState())) {
            throw new GameTestAssertException("natural sticks fixture did not place");
        }
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(ground.above(), player);
        if (!helper.getLevel().isEmptyBlock(helper.absolutePos(ground.above()))) throw new GameTestAssertException("natural stick did not disappear after hand pickup");
        int count = player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
        if (count != 1) throw new GameTestAssertException("natural stick pickup yielded " + count + " items instead of one");
        helper.useBlock(ground.above(), player);
        if (player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() != 1) throw new GameTestAssertException("repeat pickup duplicated stick");
        helper.succeed();
    }
}
