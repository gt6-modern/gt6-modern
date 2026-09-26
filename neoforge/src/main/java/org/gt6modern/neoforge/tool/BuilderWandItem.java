// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tool;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.tool.BuilderWandPlan;
import org.gt6modern.core.tool.BuilderWandPlan.Axis;
import org.gt6modern.core.tool.BuilderWandPlan.BlockIdentity;
import org.gt6modern.core.tool.BuilderWandPlan.InventorySlot;
import org.gt6modern.neoforge.machine.BuilderWandRepair;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * The Builder's Wand (legacy {@code ToolsGT.BUILDERWAND} /
 * {@code Behavior_Builderwand}).
 *
 * <p>Right-clicking a block scans a {@code (2q+1)^3} cube flattened along the
 * clicked face axis and repairs cells matching the clicked block from the
 * player's inventory; the player-facing semantics live in
 * {@link BuilderWandRepair} and the pure planning logic in core
 * {@code BuilderWandPlan}.</p>
 */
public class BuilderWandItem extends Item {

    /** Scan radius; legacy q = tool material quality + 1 (heliodor = 1). */
    private final int radius;

    public BuilderWandItem(int radius, Properties properties) {
        super(properties);
        this.radius = radius;
    }

    public BuilderWandItem(Properties properties) {
        this(1, properties);
    }

    public int radius() {
        return radius;
    }

    /**
     * Scan radius of the held wand: legacy
     * {@code MultiItemTool.getPrimaryMaterial(stack).mToolQuality + 1}. Falls back
     * to the constructor radius when the stack carries no tool state or its
     * material has no reviewed profile.
     */
    public int radiusFor(ItemStack wand) {
        return ToolItemStateAdapter.read(wand)
            .map(state -> RuleMaterialProfiles.all().get(state.primaryMaterialId()))
            .map(profile -> Math.max(1, profile.toolQuality() + 1))
            .orElse(radius);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos clicked = context.getClickedPos();
        BlockState anchorState = level.getBlockState(clicked);
        if (anchorState.isAir()) {
            return InteractionResult.PASS;
        }
        Direction face = context.getClickedFace();
        ItemStack wand = context.getItemInHand();
        BlockIdentity anchor = BuilderWandRepair.identityOf(anchorState);
        List<InventorySlot> inventory = BuilderWandRepair.summarizeInventory(player);

        List<BuilderWandPlan.Placement> plan = BuilderWandPlan.planReplacementScan(
            clicked.getX(), clicked.getY(), clicked.getZ(), axisOf(face), radiusFor(wand), anchor,
            (x, y, z) -> BuilderWandRepair.cellState(level, new BlockPos(x, y, z), face, player, wand),
            inventory);

        // Structure repair: missing (replaceable) cells of the clicked machine's
        // definition are filled from the inventory, legacy checkAndSetTarget style.
        List<BuilderWandPlan.Placement> repairPlan = BuilderWandRepair.planMissingCellFills(
            level, clicked, face, player, wand);
        List<BuilderWandPlan.Placement> combined = new java.util.ArrayList<>(plan);
        combined.addAll(repairPlan);

        int placed = execute(level, player, context.getHand(), face, combined);
        return placed > 0 ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /** Runs the plan: one BlockItem placement and one item + one damage per success. */
    static int execute(Level level, Player player, InteractionHand hand, Direction face,
                       List<BuilderWandPlan.Placement> plan) {
        if (plan.isEmpty()) {
            return 0;
        }
        int placed = 0;
        for (BuilderWandPlan.Placement placement : plan) {
            if (placed > 64) {
                break;
            }
            if (!player.getAbilities().instabuild && player.getItemInHand(hand).isEmpty()) {
                // Legacy doDamage(1): once the wand breaks, placing must stop
                // instead of finishing the plan on the player's inventory alone.
                break;
            }
            ItemStack source = player.getInventory().getItem(placement.slot());
            if (source.isEmpty() || !(source.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            BlockPos target = new BlockPos(placement.x(), placement.y(), placement.z());
            BlockPlaceContext placeContext = new BlockPlaceContext(level, player, hand, source,
                new BlockHitResult(Vec3.atCenterOf(target), face, target, false));
            if (!blockItem.place(placeContext).consumesAction()) {
                continue;
            }
            placed++;
            level.playSound(null, target, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
            if (!player.getAbilities().instabuild) {
                // Survival: legacy doDamage(1) on the wand; the placed item was
                // already consumed by BlockItem.place.
                player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return placed;
    }

    static Axis axisOf(Direction face) {
        return switch (face.getAxis()) {
            case X -> Axis.X;
            case Y -> Axis.Y;
            case Z -> Axis.Z;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("message.gt6modern.builder_wand.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
