// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.worldgen.BushGrowthState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Existing {@code gt6modern:bush} identity with legacy maturity and picking. */
public final class BushBlock extends BaseEntityBlock {
    public static final MapCodec<BushBlock> CODEC = simpleCodec(BushBlock::new);
    public static final IntegerProperty AGE = IntegerProperty.create(
        "age", BushGrowthState.MIN_STAGE, BushGrowthState.MATURE_STAGE
    );

    public BushBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, BushGrowthState.MIN_STAGE));
    }

    /** The stage used by legacy world generation: immediately harvestable. */
    public BlockState matureState() {
        return defaultBlockState().setValue(AGE, BushGrowthState.MATURE_STAGE);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BushBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type
    ) {
        return !serverAuthority(level.isClientSide) ? null : createTickerHelper(
            type, Gt6BlockEntities.BUSH.get(), BushBlockEntity::serverTick
        );
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hitResult
    ) {
        if (!isMature(state)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            harvest(level, pos, state, player, hitResult);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hitResult
    ) {
        if (!isMature(state)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            harvest(level, pos, state, player, hitResult);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void harvest(
        Level level, BlockPos pos, BlockState state,
        Player player, BlockHitResult hitResult
    ) {
        if (!(level.getBlockEntity(pos) instanceof BushBlockEntity bush)) {
            return;
        }
        BushGrowthState.HarvestResult result = bush.harvest(
            state, () -> level.random.nextInt(2)
        );
        if (!result.harvested()) {
            return;
        }

        ItemStack berries = new ItemStack(Items.STRING, result.berryCount());
        player.addItem(berries);
        if (!berries.isEmpty()) {
            Block.popResource(level, pos.relative(hitResult.getDirection()), berries);
        }
        level.setBlock(
            pos,
            state.setValue(AGE, result.state().stage()),
            Block.UPDATE_CLIENTS
        );
    }

    static boolean isMature(BlockState state) {
        return state.getValue(AGE) == BushGrowthState.MATURE_STAGE;
    }

    static boolean serverAuthority(boolean clientSide) {
        return !clientSide;
    }
}
