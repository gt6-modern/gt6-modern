// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.HitResult;
import net.minecraft.tags.BiomeTags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Sneak-placeable catalog item shell for legacy small portable fluid containers. */
public final class PortableFluidMachineBlockItem extends MachineBlockItem {
    private final Predicate<ItemStack> placementStateValid;

    public PortableFluidMachineBlockItem(
        Block block, MachineCatalogEntry entry, Properties properties,
        Predicate<ItemStack> placementStateValid
    ) {
        super(block, entry, properties.stacksTo(16));
        this.placementStateValid = Objects.requireNonNull(
            placementStateValid, "placementStateValid"
        );
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (canWater() && fillCauldron(context)) return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        if (context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!placementStateValid.test(context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        return super.useOn(context);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var collected = collectSource(level, player, hand);
        if (collected.getResult().consumesAction()) return collected;
        var stack = player.getItemInHand(hand);
        if (canDrink()) {
            var rule = DrinkFluidConsumption.drink(stack).orElse(null);
            if (rule != null && player.canEat(rule.alwaysDrinkable())) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
        }
        return collected;
    }

    @Override public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return canDrink() ? DrinkFluidConsumption.drink(stack).map(rule -> Math.max(32, rule.nutrition() * 8)).orElse(0) : 0;
    }

    @Override public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return canDrink() ? DrinkFluidConsumption.drink(stack).map(rule -> rule.eating()
            ? net.minecraft.world.item.UseAnim.EAT : net.minecraft.world.item.UseAnim.DRINK).orElse(net.minecraft.world.item.UseAnim.NONE)
            : net.minecraft.world.item.UseAnim.NONE;
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity) {
        if (canDrink() && entity instanceof Player player) DrinkFluidConsumption.consume(stack, player);
        return stack;
    }

    private boolean canDrink() {
        return getBlock() instanceof CeramicJugBlock || getBlock() instanceof PorcelainCupBlock || getBlock() instanceof ThermosBlock;
    }

    private InteractionResultHolder<ItemStack> collectSource(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canWater() || stack.getCount() != 1) return InteractionResultHolder.pass(stack);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.mayInteract(player, hit.getBlockPos())
            || !player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack)) {
            return InteractionResultHolder.pass(stack);
        }
        var pos = hit.getBlockPos();
        var source = level.getBlockState(pos);
        // A waterlogged host is not a fluid block and must never be removed with its contents.
        if (!(source.getBlock() instanceof LiquidBlock) || !source.getFluidState().isSource()) {
            return InteractionResultHolder.pass(stack);
        }
        var tank = FluidUtil.getFluidHandler(stack).orElse(null);
        var offered = new FluidStack(source.getFluidState().getType(), 1000);
        // WD.infiniteWater: river/lake biome and seaLevel-15..seaLevel, not two-neighbor source regeneration.
        boolean infinite = offered.is(Fluids.WATER) && level.getBiome(pos).is(BiomeTags.IS_RIVER)
            && pos.getY() >= level.getSeaLevel() - 15 && pos.getY() <= level.getSeaLevel();
        int accepted = tank == null ? 0 : tank.fill(offered, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0 || !infinite && accepted != 1000) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (infinite) {
            tank.fill(offered, IFluidHandler.FluidAction.EXECUTE);
            return InteractionResultHolder.success(stack);
        }
        // Both stores are server-owned on this thread; remove only after full preflight.
        if (!level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3)) return InteractionResultHolder.pass(stack);
        if (tank.fill(offered, IFluidHandler.FluidAction.EXECUTE) != 1000) {
            level.setBlock(pos, source, 3);
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    private boolean canWater() {
        return getBlock() instanceof CeramicJugBlock || getBlock() instanceof MeasuringPotBlock;
    }

    private boolean fillCauldron(UseOnContext context) {
        var player = context.getPlayer();
        var stack = context.getItemInHand();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (player == null || stack.getCount() != 1 || !level.mayInteract(player, pos)
            || !player.mayUseItemAt(pos, context.getClickedFace(), stack)) return false;
        var state = level.getBlockState(pos);
        int current = state.is(Blocks.CAULDRON) ? 0
            : state.is(Blocks.WATER_CAULDRON) ? state.getValue(LayeredCauldronBlock.LEVEL) : 3;
        if (current >= 3) return false;
        var tank = FluidUtil.getFluidHandler(stack).orElse(null);
        if (tank == null) return false;
        var fluid = tank.getFluidInTank(0);
        if (!fluid.is(Fluids.WATER)) return false;
        int levels = fluid.getAmount() >= 1000 && current == 0 ? 3
            : fluid.getAmount() >= 667 && current <= 1 ? 2 : fluid.getAmount() >= 334 ? 1 : 0;
        if (levels == 0) return false;
        int cost = levels == 3 ? 1000 : levels == 2 ? 667 : 334;
        var request = fluid.copyWithAmount(cost);
        if (tank.drain(request, IFluidHandler.FluidAction.SIMULATE).getAmount() != cost) return false;
        if (level.isClientSide) return true;
        if (!level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, current + levels), 3)) return false;
        if (tank.drain(request, IFluidHandler.FluidAction.EXECUTE).getAmount() != cost) {
            level.setBlock(pos, state, 3);
            return false;
        }
        return true;
    }
}
