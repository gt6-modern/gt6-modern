// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * Modern equivalent of the legacy bumblehive block body (pinned legacy
 * {@code 3703e403}, {@code MultiTileEntityBumbleHive}): pumpkin-level hardness and
 * blast resistance, extremely flammable (fire spread 300, flammability 300), no loot
 * table (the block itself is a worldgen structure block), and contents that drop only
 * through a player harvest — an explosion destroys the stored bees.
 */
public final class BumbleHiveBlock extends BaseEntityBlock {
    public static final MapCodec<BumbleHiveBlock> CODEC = simpleCodec(BumbleHiveBlock::new);

    public BumbleHiveBlock(Properties properties) {
        super(properties);
    }

    /** Legacy {@code getFireSpreadSpeed}/{@code getFlammability}: 300/300, wood tier. */
    @Override public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return true;
    }

    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 300;
    }

    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 300;
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BumbleHiveBlockEntity(pos, state);
    }

    /** Player harvest ({@code IMTE_OnBlockHarvested} + {@code canDrop}): contents drop. */
    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BumbleHiveBlockEntity hive) {
            for (ItemStack stack : hive.harvestContents()) {
                Block.popResource(level, pos, stack);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected void onRemove(
        BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston
    ) {
        // Non-player removal (explosion, replacement) destroys the contents: the legacy
        // mDroppable flag is only set on a player harvest (IMTE_OnBlockHarvested).
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Legacy pumpkin-anchored material properties, kept off the shared catalog path. */
    public static Properties buildProperties() {
        return Properties.ofFullCopy(Blocks.CARVED_PUMPKIN).noLootTable();
    }
}
