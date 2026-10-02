// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The GT6 dungeon-loot chest (P12-G08 S4, GAP-7 replacement half, D-4;
 * pinned legacy {@code 3703e403}, {@code ChestGenHooksChestReplacer} +
 * {@code MultiTileEntityChest.generateDungeonLoot}):
 * a trapped-vanilla-parity chest that rolls its carried loot table on first
 * open and spills the legacy XP orb shower.
 *
 * <p>Legacy mapping: the replaced chest carried {@code gt.dungeonloot=<category>}
 * and filled on first open with {@code ST.generateLoot}, spawning five XP orbs
 * of {@code 5 + 2d5} and clearing the marker. The modern chest instead carries
 * the vanilla loot table id it replaced (merged with the GT6 injection pool by
 * the {@code gt6modern:chest_injection_*} global loot modifiers), which keeps
 * vanilla-table contents and the GT6 entries in one place.</p>
 */
public final class DungeonChestBlockEntity extends ChestBlockEntity {

    public DungeonChestBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntityType<?> getType() {
        return org.gt6modern.neoforge.registration.Gt6BlockEntities.DUNGEON_CHEST.get();
    }

    @Override
    public void unpackLootTable(net.minecraft.world.entity.player.Player player) {
        ResourceKey<LootTable> pending = getLootTable();
        super.unpackLootTable(player);
        if (pending != null && getLootTable() == null && level != null && !level.isClientSide) {
            // Legacy generateDungeonLoot: five orbs of 5 + 2d5 around the chest.
            for (int i = 0; i < 5; i++) {
                double dx = 0.4 + (i % 2) * 0.2;
                double dz = 0.4 + (i / 2) * 0.2;
                level.addFreshEntity(new ExperienceOrb(level,
                    worldPosition.getX() + dx, worldPosition.getY() + 1.25,
                    worldPosition.getZ() + dz, 5 + level.random.nextInt(5) * 2));
            }
        }
    }
}
