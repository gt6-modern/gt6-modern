// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * Modern equivalent of the legacy Bumbliary machine body (pinned legacy
 * {@code 3703e403}, MTE 32741 basic / 32007 advanced): top-side access angers the
 * swarm (resets the breeding countdown) and opens the GUI; a creative player gets the
 * scoop variant that may extract the queen. Non-top sides do not open the machine.
 */
public final class BumbliaryBlock extends BaseEntityBlock {
    public static final MapCodec<BumbliaryBlock> CODEC = simpleCodec(
        properties -> new BumbliaryBlock(properties, false));

    private final boolean advanced;

    public BumbliaryBlock(Properties properties, boolean advanced) {
        super(properties);
        this.advanced = advanced;
    }

    public boolean advanced() {
        return advanced;
    }

    /** Placeholder machine material; the painted-steel look is a provenance follow-up. */
    public static Properties buildProperties() {
        // No noLootTable: the generated identity drop (loot_table/blocks/<id>)
        // preserves the machine body in survival breaking (G08 review).
        return Properties.of()
            .strength(2.0F, 6.0F)
            .sound(net.minecraft.world.level.block.SoundType.METAL);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BumbliaryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, Gt6BlockEntities.BUMBLIARY.get(),
            BumbliaryBlockEntity::serverTick);
    }

    /** Legacy {@code onBlockActivated3}: only the top side interacts. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
        Player player, BlockHitResult hit) {
        if (hit.getDirection() != net.minecraft.core.Direction.UP) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BumbliaryBlockEntity be) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (player.getAbilities().instabuild) {
                    // Creative players get the scoop GUI; it may take a caged princess or
                    // drone, but legacy canTakeOutOfSlotGUI still refuses the living queen.
                    serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inventory, p) -> be.openScoopMenu(id, inventory),
                        be.getDisplayName()), pos);
                } else {
                    be.angerByPlayer();
                    be.sting(level, player);
                    serverPlayer.openMenu(be, pos);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Legacy {@code breakDrop}: living bees die, contents drop. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state,
        Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BumbliaryBlockEntity be) {
            for (ItemStack stack : be.breakContents()) {
                Block.popResource(level, pos, stack);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
        boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
