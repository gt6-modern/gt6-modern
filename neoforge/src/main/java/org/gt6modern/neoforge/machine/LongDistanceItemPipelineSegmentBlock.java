// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** The unique existing longdistpipe_01 identity carries legacy BlockLongDistPipe item/meta0. */
public final class LongDistanceItemPipelineSegmentBlock extends Block {
    public LongDistanceItemPipelineSegmentBlock(Properties properties) { super(properties.requiresCorrectToolForDrops()); }

    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return canHarvestWith(player.getMainHandItem());
    }

    static boolean canHarvestWith(ItemStack stack) {
        var tool = harvestTool(stack);
        return tool != null && tool.quality() >= 3;
    }

    /** Mining roles differ from right-click roles: MonkeyWrench inherits Wrench mining. */
    private static HarvestTool harvestTool(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("gt6modern")) return null;
        long wear;
        int bonus;
        String action;
        switch (id.getPath()) {
            case "standalone_tool_wrench", "standalone_tool_wrench_lv" -> {
                wear = 250; bonus = 0; action = "wrench";
            }
            case "standalone_tool_monkey_wrench", "standalone_tool_monkey_wrench_lv" -> {
                wear = 250; bonus = 0; action = "monkeywrench";
            }
            case "standalone_tool_wrench_mv" -> { wear = 1000; bonus = 1; action = "wrench"; }
            case "standalone_tool_monkey_wrench_mv" -> { wear = 1000; bonus = 1; action = "monkeywrench"; }
            case "standalone_tool_wrench_hv" -> { wear = 4000; bonus = 1; action = "wrench"; }
            case "standalone_tool_monkey_wrench_hv" -> { wear = 4000; bonus = 1; action = "monkeywrench"; }
            default -> { return null; }
        }
        var current = ToolItemStateAdapter.read(stack);
        if (current.isEmpty() || !ToolItemStateAdapter.supportsAction(stack, action)) return null;
        ToolItemState state = current.get();
        boolean electricIdentity = id.getPath().endsWith("_lv") || id.getPath().endsWith("_mv") || id.getPath().endsWith("_hv");
        if (state.electric() != electricIdentity) return null;
        // Pure preflight: reserve no RNG and require even a physical-wear roll to be payable.
        // As in the shared adapter, a final use may cross durability, but a broken tool cannot start.
        if (state.use(wear, true).isEmpty()) return null;
        try {
            return new HarvestTool(action, wear,
                RuleMaterialProfiles.require(state.primaryMaterialId()).toolQuality() + bonus);
        } catch (IllegalArgumentException unresolvedMaterial) {
            return null;
        }
    }

    private record HarvestTool(String action, long wear, int quality) { }

    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
        boolean willHarvest, FluidState fluid) {
        ItemStack held = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        HarvestTool tool = harvestTool(held);
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide && player != null && !player.isCreative() && tool != null) {
            // Source MultiItemTool.onBlockDestroyed also charges a usable, under-level wrench.
            // Its block-break fee is 50/200/800 * hardness5, not endpoint right-click work10000.
            ToolItemStateAdapter.prepareUse(held, tool.action(), tool.wear() * 100, level.random)
                .ifPresent(next -> ToolItemStateAdapter.write(held, next));
        }
        return removed;
    }

    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
        BlockEntity blockEntity, ItemStack tool) {
        player.awardStat(Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005F);
        if (!(level instanceof ServerLevel server)) return;
        // Same loot context and one NeoForge drop event as Block.dropResources. The only local
        // change is the Wrench canCollect destination: inventory first, unchanged remainder to world.
        var drops = new java.util.ArrayList<ItemEntity>();
        if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) && !level.restoringBlockSnapshots) {
            for (ItemStack drop : Block.getDrops(state, server, pos, blockEntity, player, tool)) {
                if (!drop.isEmpty()) {
                    var entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                    entity.setDefaultPickUpDelay();
                    drops.add(entity);
                }
            }
        }
        var event = NeoForge.EVENT_BUS.post(new BlockDropsEvent(server, pos, state, blockEntity, drops, player, tool));
        if (event.isCanceled()) return;
        // Legacy zero-charge tools switch to their unusable identity before canCollect is read.
        // They still earned this block's drop, but cannot auto-collect it after the final payment.
        boolean collect = ToolItemStateAdapter.read(player.getMainHandItem())
            .map(current -> !current.electric() || current.storedEnergy() > 0).orElse(false);
        for (ItemEntity entity : event.getDrops()) {
            if (collect) player.getInventory().add(entity.getItem());
            if (!entity.getItem().isEmpty()) server.addFreshEntity(entity);
        }
        state.spawnAfterBreak(server, pos, tool, false);
        if (event.getDroppedExperience() > 0) popExperience(server, pos, event.getDroppedExperience());
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        LongDistanceItemPipelines.changed(level, pos);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) LongDistanceItemPipelines.removed(level, pos);
        super.onRemove(state, level, pos, replacement, moved);
    }
}
