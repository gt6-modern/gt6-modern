// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.gt6modern.core.loot.Gt6VanillaChestLoot;
import org.gt6modern.neoforge.block.DungeonChestBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * The GAP-7 replacement half (P12-G08 S4, D-4; pinned legacy {@code 3703e403},
 * {@code ChestGenHooksChestReplacer.WeightedRandomChestContentChestReplacer}):
 * when a player opens a still-unopened vanilla structure chest whose loot table
 * belongs to one of the eight replaced categories, the chest block is swapped
 * for the GT6 dungeon-loot chest (trapped redstone, drops itself) carrying the
 * same loot table — the loot then rolls on first open of the GT6 chest, with
 * the GT6 injection pool merged in by the chest-injection modifiers.
 *
 * <p>Legacy restricted the replacement to unmodified vanilla chests; the modern
 * equivalent requires {@code Blocks.CHEST} exactly (not trapped, not modded)
 * with a pending loot table. The replaced categories match
 * {@link Gt6VanillaChestLoot#REPLACED}; the bonus chest and the jungle
 * dispenser are loot-injected but not replaced, as in legacy.</p>
 */
public final class Gt6ChestReplacement {

    private static final Map<String, String> TABLE_TO_CATEGORY =
        Gt6VanillaChestLoot.VANILLA_TABLES;

    private Gt6ChestReplacement() {
    }

    public static void bootstrap() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS
            .addListener(Gt6ChestReplacement::onRightClick);
    }

    private static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(net.minecraft.world.level.block.Blocks.CHEST)) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof RandomizableContainerBlockEntity container)) {
            return;
        }
        ResourceKey<LootTable> table = container.getLootTable();
        if (table == null) {
            return; // already opened: legacy leaves opened chests alone too
        }
        String category = categoryFor(table.location());
        if (category == null || !Gt6VanillaChestLoot.REPLACED.contains(category)) {
            return;
        }
        replaceWithDungeonChest(level, pos, state, container);
    }

    /** Reverse of {@link Gt6VanillaChestLoot#VANILLA_TABLES}; null when not mapped. */
    public static String categoryFor(ResourceLocation table) {
        String id = table.toString();
        for (Map.Entry<String, String> entry : TABLE_TO_CATEGORY.entrySet()) {
            if (entry.getValue().equals(id)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static void replaceWithDungeonChest(Level level, BlockPos pos,
        BlockState vanillaState, RandomizableContainerBlockEntity container) {
        net.minecraft.world.level.block.state.properties.DirectionProperty facing =
            net.minecraft.world.level.block.ChestBlock.FACING;
        BlockState newState = Gt6Blocks.DUNGEON_CHEST.get().defaultBlockState();
        if (vanillaState.hasProperty(facing)) {
            newState = newState.setValue(facing, vanillaState.getValue(facing));
        }
        // Merge the carried loot into the new chest before the swap, then open
        // flow proceeds on the next interaction (vanilla cancels this click).
        ResourceKey<LootTable> table = container.getLootTable();
        long seed = container.getLootTableSeed();
        level.setBlock(pos, newState, 3);
        if (level.getBlockEntity(pos) instanceof DungeonChestBlockEntity dungeonChest) {
            dungeonChest.setLootTable(table);
            dungeonChest.setLootTableSeed(seed);
        }
    }
}
