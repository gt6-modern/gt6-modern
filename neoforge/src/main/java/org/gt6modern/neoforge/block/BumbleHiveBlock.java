// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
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

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (BumbleToolInteractions.isThermometer(stack)) {
            // Legacy onToolClick2 thermometer branch (MultiTileEntityBumbleHive.java:71-74):
            // envTemp and biome rainfall, no cached sample.
            if (level instanceof ServerLevel) {
                BumbleToolInteractions.sendThermometerReading(player,
                    BumbliaryBlockEntity.temperature(level, pos),
                    BumbliaryBlockEntity.humidity(level, pos));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Legacy {@code addToolTips} (MultiTileEntityBumbleHive.java:63-66). */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
        List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.gt6modern.bumble.thermometer"));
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
