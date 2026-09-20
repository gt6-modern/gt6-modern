// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BarrelFermentationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public void sealedBarrelUsesRealFermenterRecipeBelowItsNominalInputAmount(GameTestHelper helper) {
        var input = FluidId.gt6Modern("potion_thick");
        var output = FluidId.gt6Modern("potion_weakness");
        require(FluidProcessingRecipeManager.instance().recipes().stream().anyMatch(recipe ->
            recipe.recipeMapId().toString().equals("gt6modern:fermenter") && recipe.selector() == 0
                && recipe.fluidInputs().size() == 1 && recipe.fluidInputs().getFirst().fluidId().equals(input)
                && recipe.fluidInputs().getFirst().amountMb() == 50 && recipe.fluidOutputs().size() == 1
                && recipe.fluidOutputs().getFirst().fluidId().equals(output) && recipe.fluidOutputs().getFirst().amountMb() == 25
                && recipe.durationTicks() == 64 && recipe.requiredEnergy().unitsPerTick() == 16),
            "Pinned real fermenter recipe50->25/64ticks*16 was not loaded");
        var pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32070")).get());
        var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        require(tank != null && tank.fill(new FluidStack(Gt6Fluids.source(input).get(), 2),
            IFluidHandler.FluidAction.EXECUTE) == 2, "Fermentation fixture did not store2mB");
        var entity = helper.getBlockEntity(pos);
        var registries = helper.getLevel().registryAccess();
        var saved = entity.saveWithFullMetadata(registries);
        var mode = new CompoundTag();
        mode.putInt("mode", 2);
        mode.putLong("sealed_ticks", 0);
        saved.put("gt6modern_barrel", mode);
        entity.loadWithComponents(saved, registries);
        require(tank.drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "Sealed mode fixture was not restored");
        var clockAtTen = new java.util.concurrent.atomic.AtomicLong(-1);
        helper.runAfterDelay(10, () -> clockAtTen.set(entity.saveWithFullMetadata(registries)
            .getCompound("gt6modern_barrel").getLong("sealed_ticks")));
        // Source ignores nominal input sizes: ceil(64*16*2/50)=41 work ticks, then transforms to floor(25*2/50)=1.
        helper.runAfterDelay(44, () -> {
            var actual = tank.getFluidInTank(0);
            var runtimeMode = entity.saveWithFullMetadata(registries).getCompound("gt6modern_barrel");
            var matchingRules = FluidProcessingRecipeManager.instance().recipes().stream()
                .filter(recipe -> recipe.recipeMapId().toString().equals("gt6modern:fermenter")
                    && recipe.fluidInputs().stream().anyMatch(value -> value.fluidId().equals(input)))
                .map(recipe -> recipe.id() + "/" + recipe.requiredEnergy().energyType() + "/selector=" + recipe.selector())
                .toList();
            require(actual.is(Gt6Fluids.source(output).get()) && actual.getAmount() == 1,
                "Sealed real recipe did not scale2mB input into1mB output; actual=" + actual
                    + "; mode=" + runtimeMode + "; clockAt10=" + clockAtTen.get() + "; candidates=" + matchingRules
                    + "; selected=" + FluidProcessingRecipeManager.instance().index().findIgnoringAmounts(
                        org.gt6modern.core.recipe.RecipeMapId.gt6Modern("fermenter"), 0, java.util.List.of(input),
                        org.gt6modern.core.energy.EnergyTypeId.gt6Modern("heat"), Long.MAX_VALUE).map(recipe -> recipe.id().toString())
                    + "; outputDefinition=" + Gt6Fluids.catalog().get(output));
            require(tank.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Fermentation unexpectedly unsealed the barrel");
            helper.succeed();
        });
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
