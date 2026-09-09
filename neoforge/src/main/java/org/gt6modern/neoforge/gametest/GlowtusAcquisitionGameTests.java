// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.block.GlowtusBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.Gt6SurfacePlantFeature;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class GlowtusAcquisitionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allSixteenDroppedColorsSurviveRealItemSerializationAndWaterPlacement(GameTestHelper helper) {
        var water = helper.absolutePos(new BlockPos(3, 1, 3)); var flower = water.above();
        var block = Gt6Blocks.decorBlock(NamespacedId.parse("gt6modern:glowtus"));
        helper.getLevel().setBlock(water, Blocks.WATER.defaultBlockState(), 3);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5); player.setXRot(90); player.setYRot(0);
        for (int color = 0; color < 16; color++) {
            helper.getLevel().setBlock(flower, block.defaultBlockState().setValue(GlowtusBlock.VARIANT, color), 3);
            helper.getLevel().destroyBlock(flower, true);
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(flower).inflate(1), entity -> entity.getItem().is(block.asItem()));
            if (drops.size() != 1) throw new GameTestAssertException("color " + color + " drop count was " + drops.size());
            var original = drops.getFirst().getItem();
            var restored = ItemStack.parse(helper.getLevel().registryAccess(), original.save(helper.getLevel().registryAccess())).orElseThrow();
            drops.getFirst().discard();
            if (!ItemStack.matches(original, restored) || GlowtusBlock.itemVariant(restored) != color) throw new GameTestAssertException("serialized color mismatch " + color);
            player.setItemInHand(InteractionHand.MAIN_HAND, restored);
            restored.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (!helper.getLevel().getBlockState(flower).is(block) || helper.getLevel().getBlockState(flower).getValue(GlowtusBlock.VARIANT) != color
                    || !player.getMainHandItem().isEmpty()) throw new GameTestAssertException("actual water placement failed color " + color);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void naturalGlowtusHarvestAndRealBlockItemReplantPreserveColor(GameTestHelper helper) throws Exception {
        var water = helper.absolutePos(new BlockPos(3, 1, 3)); var flower = water.above();
        var block = Gt6Blocks.decorBlock(NamespacedId.parse("gt6modern:glowtus"));
        helper.getLevel().setBlock(water, Blocks.WATER.defaultBlockState(), 3);
        helper.getLevel().removeBlock(flower, false);
        var place = Gt6SurfacePlantFeature.class.getDeclaredMethod("placeGlowtus", WorldGenLevel.class, BlockPos.class, BlockState.class, RandomSource.class);
        place.setAccessible(true);
        if (!(boolean) place.invoke(new Gt6SurfacePlantFeature(), helper.getLevel(), water, Blocks.WATER.defaultBlockState(), RandomSource.create(6))) {
            throw new GameTestAssertException("natural Glowtus writer failed water fixture");
        }
        int color = helper.getLevel().getBlockState(flower).getValue(GlowtusBlock.VARIANT);
        if (color == 0) throw new GameTestAssertException("fixture must exercise nondefault Glowtus color");
        helper.getLevel().destroyBlock(flower, true);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(flower).inflate(1), entity -> entity.getItem().is(block.asItem()));
        if (drops.size() != 1 || drops.getFirst().getItem().getCount() != 1) throw new GameTestAssertException("natural Glowtus must drop exactlyone flower");
        var held = drops.getFirst().getItem().copy(); drops.getFirst().discard();
        var player = helper.makeMockPlayer(GameType.SURVIVAL); player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setPos(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5);
        player.setXRot(90); player.setYRot(0);
        held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!helper.getLevel().getBlockState(flower).is(block) || helper.getLevel().getBlockState(flower).getValue(GlowtusBlock.VARIANT) != color) {
            throw new GameTestAssertException("natural Glowtus color lost across actual harvest/replant");
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void glowtusUsesSourceLilyHeightAndCannotRemainWithoutSourceWater(GameTestHelper helper) {
        var water = helper.absolutePos(new BlockPos(3, 1, 3)); var flower = water.above();
        var block = Gt6Blocks.decorBlock(NamespacedId.parse("gt6modern:glowtus"));
        helper.getLevel().setBlock(water, Blocks.WATER.defaultBlockState(), 3);
        helper.getLevel().setBlock(flower, block.defaultBlockState().setValue(GlowtusBlock.VARIANT, 9), 3);
        if (helper.getLevel().getBlockState(flower).getShape(helper.getLevel(), flower).bounds().getYsize() != 1.0 / 64) {
            throw new GameTestAssertException("Glowtus selection is not source1/64 lily height");
        }
        helper.getLevel().setBlock(water, Blocks.DIRT.defaultBlockState(), 3);
        if (!helper.getLevel().isEmptyBlock(flower)) throw new GameTestAssertException("Glowtus remained floating after loss of source water");
        int count = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(flower).inflate(1), entity -> entity.getItem().is(block.asItem()))
            .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (count != 1) throw new GameTestAssertException("lost-water Glowtus must drop1 not " + count);
        var player = helper.makeMockPlayer(GameType.SURVIVAL); var held = new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(water), Direction.UP, water, false)));
        if (!helper.getLevel().isEmptyBlock(flower) || held.getCount() != 1) throw new GameTestAssertException("Glowtus accepted land placement or consumed rejected item");
        helper.succeed();
    }
}
