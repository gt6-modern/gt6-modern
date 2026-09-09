// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidContainerDrinkGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void coconutMilkConsumptionChangesHungerAndSugarAndCostsOnly250Mb(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        var stack = container(32740, fluid("coconutmilk", 500));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Jug did not start registered coconut milk drinking");
        stack.finishUsingItem(helper.getLevel(), player);
        require(player.getFoodData().getFoodLevel() == 16, "Drink did not apply source nutrition6");
        require(PlayerFoodTracker.snapshot(player).sugar() == 20, "Drink did not apply source sugar20");
        require(amount(stack) == 250, "One drink did not consume exactly250mB");
        player.getFoodData().setFoodLevel(20);
        require(!stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Non-always-edible coconut milk ignored full hunger");
        require(amount(stack) == 250, "Rejected drink consumed fluid");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void fullHungerWaterStillExtinguishesAndConsumesOneServing(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(20);
        player.setRemainingFireTicks(200);
        var stack = container(32739, new FluidStack(Fluids.WATER, 250));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Always-drinkable water could not start at full hunger");
        stack.finishUsingItem(helper.getLevel(), player);
        require(!player.isOnFire(), "Water drinking did not extinguish player");
        require(amount(stack) == 0, "Water extinguish did not cost250mB");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void thermosMilkCuresActualPoisonAndAddsSourceFat(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 1));
        var stack = container(32737, fluid("milk", 250));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
            "Thermos did not start registered milk drinking");
        stack.finishUsingItem(helper.getLevel(), player);
        require(!player.hasEffect(MobEffects.POISON), "Milk did not cure actual poison");
        require(PlayerFoodTracker.snapshot(player).fat() == 10, "Milk did not add source fat10");
        require(amount(stack) == 0, "Milk effect did not consume250mB");
        helper.succeed();
    }
    private static ItemStack container(int id, FluidStack fluid) {
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get());
        require(FluidUtil.getFluidHandler(stack).orElseThrow().fill(fluid, IFluidHandler.FluidAction.EXECUTE)
            == fluid.getAmount(), "Drink fixture failed fluid fill");
        return stack;
    }
    private static FluidStack fluid(String legacy, int amount) {
        var id = Gt6Fluids.catalog().resolveLegacyName(legacy).orElseThrow().id();
        return new FluidStack(Gt6Fluids.source(id).get(), amount);
    }
    private static int amount(ItemStack stack) {
        return FluidUtil.getFluidHandler(stack).orElseThrow().getFluidInTank(0).getAmount();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
