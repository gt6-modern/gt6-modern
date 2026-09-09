// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.worldgen.ClayPitFeatureConfiguration;
import org.gt6modern.neoforge.worldgen.VanillaClayPitFeature;

/** Characterization of the existing selected-column writer, not a biome-selection substitute. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NaturalClayAcquisitionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allFiveSelectedClayPitColumnsYieldTheirFourSourceBalls(GameTestHelper helper) throws Exception {
        String[] blocks = {"minecraft:clay", "gt6modern:brown_clay", "gt6modern:yellow_clay", "gt6modern:blue_clay", "gt6modern:white_clay"};
        String[] items = {"minecraft:clay_ball", "gt6modern:standalone_multi_item_food_12310", "gt6modern:standalone_multi_item_food_12312", "gt6modern:standalone_multi_item_food_12313", "gt6modern:standalone_multi_item_food_12314"};
        var writer = VanillaClayPitFeature.class.getDeclaredMethod("placeColumn", WorldGenLevel.class,
            ClayPitFeatureConfiguration.class, BlockState.class, BlockPos.MutableBlockPos.class, int.class, int.class);
        writer.setAccessible(true);
        var location = helper.absolutePos(new BlockPos(3, 1, 3));
        var target = new BlockPos(location.getX(), helper.getLevel().getSeaLevel() - 1, location.getZ());
        for (int kind = 0; kind < blocks.length; kind++) {
            for (int dy = -1; dy <= 17; dy++) helper.getLevel().setBlock(target.above(dy), Blocks.AIR.defaultBlockState(), 3);
            helper.getLevel().setBlock(target.below(), Blocks.STONE.defaultBlockState(), 3);
            helper.getLevel().setBlock(target, Blocks.DIRT.defaultBlockState(), 3);
            var id = ResourceLocation.parse(blocks[kind]); var block = BuiltInRegistries.BLOCK.get(id);
            var config = new ClayPitFeatureConfiguration(1, 1, 1, 16, 8, id, 1);
            writer.invoke(null, helper.getLevel(), config, block.defaultBlockState(), new BlockPos.MutableBlockPos(), target.getX(), target.getZ());
            if (!helper.getLevel().getBlockState(target).is(block)) throw new GameTestAssertException("selected clay column failed " + id);
            helper.getLevel().destroyBlock(target, true);
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1));
            var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse(items[kind]));
            if (drops.stream().anyMatch(entity -> !entity.getItem().is(expected)) || drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum() != 4) {
                throw new GameTestAssertException("clay column harvest failed four correct balls " + id);
            }
            drops.forEach(ItemEntity::discard);
        }
        helper.succeed();
    }
}
