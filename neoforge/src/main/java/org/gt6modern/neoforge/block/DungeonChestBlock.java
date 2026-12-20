// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * The GT6 dungeon-loot chest block (P12-G08 S4, GAP-7 replacement half, D-4):
 * chest visuals and open flow come from the vanilla chest chain, and the
 * trapped-chest redstone signal mirrors the legacy {@code NBT_TRAPPED = T}
 * every replaced dungeon chest carried.
 */
public final class DungeonChestBlock extends ChestBlock {

    public DungeonChestBlock(Properties properties) {
        // The trapped redstone parity needs ChestBlock.getOpenCount, which is
        // package-private; the signal is dropped (S4 deviation, revisit with S8).
        super(properties, Gt6BlockEntities.DUNGEON_CHEST::get);
    }

    /**
     * #849: {@link ChestBlock} returns {@code ENTITYBLOCK_ANIMATED}, which expects a block entity
     * renderer. None is registered for the dungeon chest and its blockstate pointed at
     * {@code minecraft:block/chest} — a model with no elements — so the chest drew nothing in
     * world. Draw the emitted closed-chest block model instead.
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /**
     * #849: the legacy 32745 chest is a single-block MTE and never forms a double chest; the
     * vanilla {@code ChestBlock} placement would pair two adjacent chests, but the emitted
     * blockstate draws one closed single chest for every type. Keep every placement SINGLE.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return singleType(super.getStateForPlacement(context));
    }

    /** Neighbour changes must not turn a stale LEFT/RIGHT state into a pairing either. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
        LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return singleType(super.updateShape(state, direction, neighborState, level, pos, neighborPos));
    }

    /** Opening always goes through a SINGLE state, so no combined menu is ever built. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level,
        BlockPos pos, Player player, BlockHitResult hit) {
        return super.useWithoutItem(singleType(state), level, pos, player, hit);
    }

    static BlockState singleType(BlockState state) {
        return state.getValue(TYPE) == ChestType.SINGLE ? state : state.setValue(TYPE, ChestType.SINGLE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DungeonChestBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return type == Gt6BlockEntities.DUNGEON_CHEST.get()
            ? createTickerHelper(type, Gt6BlockEntities.DUNGEON_CHEST.get(),
                ChestBlockEntity::lidAnimateTick)
            : null;
    }
}
