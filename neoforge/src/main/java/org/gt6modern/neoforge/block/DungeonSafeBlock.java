// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.item.DungeonKeyItem;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * The key-locked dungeon safe block (P12-G08 S7, GAP-11 lock half, D-5):
 * chest visuals from the vanilla chest chain, open flow gated by the
 * {@code gt.key} binding of {@link DungeonSafeBlockEntity} (legacy MTE 3010
 * Key-Locked Safe lane).
 *
 * <p>{@link net.minecraft.world.item.BlockItem} right-clicks: a key item
 * runs the legacy {@code Behavior_Key} flow (bind/mint/open), any other
 * item on a bound safe is refused; a bound safe never opens without its
 * key. Dungeon safes carry no clone permission — a blank key cannot clone
 * their id (deviation note: legacy cloning requires an owner-authorized
 * lock, which a worldgen-placed safe has none of).</p>
 */
public final class DungeonSafeBlock extends ChestBlock {

    public DungeonSafeBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties, Gt6BlockEntities.DUNGEON_SAFE::get);
    }

    /**
     * #483: {@link ChestBlock} returns {@code ENTITYBLOCK_ANIMATED}, which expects a block
     * entity renderer to draw the chest. None is registered for the safe; its visual is the
     * generated dedicated-sheet chest model, so the block opts into {@code MODEL}. The lid
     * ticker stays for {@link DungeonSafeBlockEntity} compatibility, but nothing animates it:
     * the safe draws as a closed chest.
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /**
     * #483 review: a safe never pairs. {@link ChestBlock#getStateForPlacement} would turn two
     * adjacent same-facing safes into LEFT/RIGHT halves, and the combined chest menu would then
     * show the locked half's inventory to whoever opens the blank or unlocked half without its
     * key. Keep {@link ChestType#SINGLE} on every placement; facing and waterlogging still come
     * from the vanilla implementation.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return singleType(super.getStateForPlacement(context));
    }

    /**
     * Neighbour changes must never leave a safe in a paired type: vanilla's
     * {@link ChestBlock#updateShape} would turn a SINGLE safe next to a stale LEFT/RIGHT one into
     * its opposite half, and a stale LEFT/RIGHT state left in a save is normalised back to
     * {@link ChestType#SINGLE} as soon as anything next to it changes (hoppers and comparators
     * read the state through {@link ChestBlock#getContainer}, which cannot be overridden here).
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
        LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return singleType(super.updateShape(state, direction, neighborState, level, pos, neighborPos));
    }

    /**
     * The only type a safe may be opened as: {@link ChestType#SINGLE}. A stale LEFT/RIGHT state
     * left in a save is opened as its own single safe, never as a combined menu.
     */
    static BlockState singleType(BlockState state) {
        return state.getValue(TYPE) == ChestType.SINGLE ? state : state.setValue(TYPE, ChestType.SINGLE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DungeonSafeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state, BlockEntityType<T> type) {
        return type == Gt6BlockEntities.DUNGEON_SAFE.get()
            ? createTickerHelper(type, Gt6BlockEntities.DUNGEON_SAFE.get(),
                ChestBlockEntity::lidAnimateTick)
            : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
        BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof DungeonSafeBlockEntity safe) {
            if (stack.getItem() instanceof DungeonKeyItem) {
                if (!level.isClientSide) {
                    long heldId = DungeonKeyItem.getKeyId(stack);
                    if (heldId == 0 && !safe.isLocked()) {
                        // legacy Behavior_Key L53-57: a blank key on a blank lock
                        // mints and binds 1 + max(nextInt(1e6), nanoTime).
                        heldId = 1 + Math.max(level.random.nextInt(1000000), System.nanoTime());
                        DungeonKeyItem.setKeyId(stack, heldId);
                    }
                    if (heldId == 0 || !safe.useKey(player, heldId)) {
                        return ItemInteractionResult.FAIL;
                    }
                    player.openMenu(safe);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (safe.isLocked()) {
                return ItemInteractionResult.FAIL;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level,
        BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof DungeonSafeBlockEntity safe && safe.isLocked()) {
            return InteractionResult.FAIL;
        }
        // Even a stale LEFT/RIGHT state opens only this safe, never a combined menu.
        return super.useWithoutItem(singleType(state), level, pos, player, hit);
    }
}
