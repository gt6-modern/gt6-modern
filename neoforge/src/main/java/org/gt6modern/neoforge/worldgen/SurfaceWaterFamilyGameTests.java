// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real-world mutation coverage for CW-1/D127 preserved water-family hosts. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SurfaceWaterFamilyGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void waterloggedChestKeepsExactStateAndEntityWhileColumnContinues(
        GameTestHelper helper
    ) {
        BlockPos chestPos = new BlockPos(3, 2, 3);
        BlockPos upperWater = chestPos.above();
        BlockPos lowerWater = chestPos.below();
        BlockState chestState = Blocks.CHEST.defaultBlockState().setValue(
            BlockStateProperties.WATERLOGGED,
            true
        );
        helper.setBlock(chestPos, chestState);
        helper.setBlock(upperWater, Blocks.WATER);
        helper.setBlock(lowerWater, Blocks.WATER);

        ChestBlockEntity before = (ChestBlockEntity) helper.getBlockEntity(chestPos);
        before.setItem(0, new ItemStack(Items.DIAMOND, 3));
        BlockState beforeState = helper.getBlockState(chestPos);
        CompoundTag beforeData = before.saveWithoutMetadata(
            helper.getLevel().registryAccess()
        );

        BlockPos absoluteChest = helper.absolutePos(chestPos);
        Block replacement = Gt6Blocks.surfaceWaterBlock(
            OverworldSurfaceWaters.Kind.OCEAN.blockId()
        );
        if (replacement == null || !Gt6SurfaceWaterFeature.replaceColumn(
            helper.getLevel(),
            absoluteChest.getX(),
            absoluteChest.getZ(),
            absoluteChest.getY() + 1,
            absoluteChest.getY() - 1,
            OverworldSurfaceWaters.Kind.OCEAN,
            replacement.defaultBlockState()
        )) {
            throw new GameTestAssertException(
                "surface-water column did not replace the bare water cells"
            );
        }

        BlockEntity after = helper.getBlockEntity(chestPos);
        if (after != before) {
            throw new GameTestAssertException(
                "surface-water pass replaced the waterlogged chest BlockEntity"
            );
        }
        if (!helper.getBlockState(chestPos).equals(beforeState)) {
            throw new GameTestAssertException(
                "surface-water pass changed the waterlogged chest blockstate"
            );
        }
        CompoundTag afterData = after.saveWithoutMetadata(
            helper.getLevel().registryAccess()
        );
        if (!afterData.equals(beforeData)) {
            throw new GameTestAssertException(
                "surface-water pass changed the waterlogged chest payload"
            );
        }
        if (!helper.getBlockState(upperWater).is(replacement)
            || !helper.getBlockState(lowerWater).is(replacement)) {
            throw new GameTestAssertException(
                "preserved chest interrupted replacement of water below it"
            );
        }
        helper.succeed();
    }
}
