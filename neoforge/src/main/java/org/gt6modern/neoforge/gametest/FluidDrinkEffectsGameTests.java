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
public final class FluidDrinkEffectsGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void rainbowSapCuresBeforeApplyingBothCertainSourceEffects(GameTestHelper helper) {
        // Loader_Fluids:464: milk cure, regeneration60/4/100%, haste900/2/100%, sugar20.
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 1));
        var stack = rainbowSap();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "Rainbow sap drinking did not start");
        stack.finishUsingItem(helper.getLevel(), player);
        require(!player.hasEffect(MobEffects.POISON), "Rainbow sap did not cure existing poison");
        var regeneration = player.getEffect(MobEffects.REGENERATION);
        require(regeneration != null && regeneration.getDuration() == 60 && regeneration.getAmplifier() == 4,
            "Rainbow sap did not apply source regeneration after milk cure");
        var haste = player.getEffect(MobEffects.DIG_SPEED);
        require(haste != null && haste.getDuration() == 900 && haste.getAmplifier() == 2,
            "Rainbow sap did not apply second certain source effect");
        require(PlayerFoodTracker.snapshot(player).sugar() == 20, "Rainbow sap sugar was not applied exactly once");
        require(FluidUtil.getFluidHandler(stack).orElseThrow().getFluidInTank(0).isEmpty(), "Effects were not paid by250mB");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void fluidRemovedDuringDrinkingCannotGrantUnpaidFoodOrEffects(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        var stack = rainbowSap();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "Drink did not start before interference");
        var handler = FluidUtil.getFluidHandler(stack).orElseThrow();
        require(handler.drain(1, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1, "Interference fixture failed");
        stack.finishUsingItem(helper.getLevel(), player);
        require(player.getFoodData().getFoodLevel() == 10 && PlayerFoodTracker.snapshot(player).sugar() == 0,
            "Incomplete serving granted unpaid nutrition or sugar");
        require(!player.hasEffect(MobEffects.REGENERATION) && !player.hasEffect(MobEffects.DIG_SPEED), "Incomplete serving granted unpaid effects");
        require(handler.getFluidInTank(0).getAmount() == 249, "Rejected serving lost remaining fluid");
        helper.succeed();
    }

    private static ItemStack rainbowSap() {
        // Rainbow sap is magical: the source Aluminium Thermos is magic-proof, the ceramic jug is not.
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32737")).get());
        var fluid = Gt6Fluids.catalog().resolveLegacyName("rainbowsap").orElseThrow().id();
        int filled = FluidUtil.getFluidHandler(stack).orElseThrow().fill(new FluidStack(Gt6Fluids.source(fluid).get(), 250),
            IFluidHandler.FluidAction.EXECUTE);
        require(filled == 250, "Rainbow sap Thermos32737 fixture fill returned " + filled);
        return stack;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
