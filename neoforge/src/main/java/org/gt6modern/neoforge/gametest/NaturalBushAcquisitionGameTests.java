// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.BushBerry;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.Gt6SurfacePlantFeature;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NaturalBushAcquisitionGameTests {
    /** Exercises all source-selected berry identities through the natural core/side writer and harvest. */
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allEightOwnedBerriesAndStringAreHarvestableFromNaturalClusters(GameTestHelper helper) throws Exception {
        String[] berries = {"STRING", "BLUEBERRY", "CANDLEBERRY", "CRANBERRY", "CURRANTS_BLACK", "CURRANTS_WHITE", "CURRANTS_RED", "BLACKBERRY", "RASPBERRY"};
        int[] foods = {-1, 110, 130, 140, 150, 160, 170, 180, 190};
        var core = Gt6SurfacePlantFeature.class.getDeclaredMethod("placeBushCore", WorldGenLevel.class, BlockPos.class, Block.class, BushBerry.class);
        var sides = Gt6SurfacePlantFeature.class.getDeclaredMethod("placeBushSides", WorldGenLevel.class, BlockPos.class, Block.class);
        core.setAccessible(true); sides.setAccessible(true);
        var writer = new Gt6SurfacePlantFeature(); var bush = Gt6Blocks.bushBlock();
        BlockPos ground = new BlockPos(3, 1, 3);
        for (int n = 0; n < berries.length; n++) {
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) for (int z = -1; z <= 1; z++) helper.setBlock(ground.offset(x, y, z), Blocks.AIR);
            helper.setBlock(ground, Blocks.DIRT);
            var berry = BushBerry.valueOf(berries[n]);
            if (!(boolean) core.invoke(writer, helper.getLevel(), helper.absolutePos(ground), bush, berry)) throw new GameTestAssertException("natural core rejected " + berry);
            sides.invoke(writer, helper.getLevel(), helper.absolutePos(ground), bush);
            helper.assertBlockProperty(ground.above(), BushBlock.AGE, 3);
            helper.assertBlockProperty(ground.above().east(), BushBlock.ATTACHED, true);
            helper.assertBlockProperty(ground.above().east(), BushBlock.BERRY, berry);
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.useBlock(ground.above(), player);
            var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse(foods[n] < 0 ? "minecraft:string" : "gt6modern:standalone_multi_item_food_" + foods[n]));
            int count = player.getInventory().items.stream().filter(stack -> stack.is(expected)).mapToInt(ItemStack::getCount).sum();
            if (count < 1 || count > 2) throw new GameTestAssertException("natural " + berry + " yielded wrong product/count " + count);
            helper.assertBlockProperty(ground.above(), BushBlock.AGE, 0);
        }
        helper.succeed();
    }
}
