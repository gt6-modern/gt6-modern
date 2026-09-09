// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.DrinkFluidCatalog;
import org.gt6modern.core.machine.DrinkFluidDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Server-owned serving transaction; effects are applied only after exact fluid payment. */
final class DrinkFluidConsumption {
    private DrinkFluidConsumption() { }
    static Optional<DrinkFluidDefinition> drink(ItemStack stack) {
        if (stack.getCount() != 1) return Optional.empty();
        var tank = FluidUtil.getFluidHandler(stack).orElse(null);
        return drink(tank);
    }
    static Optional<DrinkFluidDefinition> drink(IFluidHandler tank) {
        if (tank == null) return Optional.empty();
        var contents = tank.getFluidInTank(0);
        if (contents.getAmount() < 250) return Optional.empty();
        var id = contents.is(Fluids.WATER) ? Optional.of(FluidId.parse("minecraft:water"))
            : Gt6Fluids.idOf(contents.getFluid());
        return id.flatMap(DrinkFluidCatalog.loadDefault()::find);
    }
    static boolean consume(ItemStack stack, Player player) {
        if (stack.getCount() != 1) return false;
        return consume(FluidUtil.getFluidHandler(stack).orElse(null), player);
    }
    static net.minecraft.world.InteractionResult interact(IFluidHandler tank, Player player) {
        var rule = drink(tank).orElse(null);
        if (rule == null || !player.canEat(rule.alwaysDrinkable())) return net.minecraft.world.InteractionResult.PASS;
        if (player.level().isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        return consume(tank, player) ? net.minecraft.world.InteractionResult.CONSUME : net.minecraft.world.InteractionResult.PASS;
    }
    private static boolean consume(IFluidHandler tank, Player player) {
        if (player.level().isClientSide) return false;
        var rule = drink(tank).orElse(null);
        if (rule == null || !player.canEat(rule.alwaysDrinkable())) return false;
        var serving = tank.getFluidInTank(0).copyWithAmount(250);
        if (tank.drain(serving, IFluidHandler.FluidAction.SIMULATE).getAmount() != 250) return false;
        var paid = tank.drain(serving, IFluidHandler.FluidAction.EXECUTE);
        if (paid.getAmount() != 250) {
            if (!paid.isEmpty()) tank.fill(paid, IFluidHandler.FluidAction.EXECUTE);
            return false;
        }
        if (rule.nutrition() > 0) player.getFoodData().eat(rule.nutrition(), rule.saturation());
        if (rule.extinguish()) player.clearFire();
        if (rule.milk()) player.removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.MILK);
        DrinkFluidEffects.apply(player, rule);
        if (rule.explosive()) {
            player.level().explode(player, player.getX(), player.getY(), player.getZ(), 4.0F, true,
                net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "exploded"));
            var type = player.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(key);
            player.hurt(new net.minecraft.world.damagesource.DamageSource(type), Float.MAX_VALUE);
        }
        PlayerFoodTracker.change(player, rule.trackers());
        return true;
    }
}
