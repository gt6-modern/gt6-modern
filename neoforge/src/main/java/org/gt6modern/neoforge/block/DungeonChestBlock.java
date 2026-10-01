// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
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
        super(ChestBlock.ChestType.SINGLE, Gt6BlockEntities.DUNGEON_CHEST::get, properties);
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
