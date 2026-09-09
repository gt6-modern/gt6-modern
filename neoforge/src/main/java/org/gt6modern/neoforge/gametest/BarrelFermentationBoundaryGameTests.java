// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BarrelFermentationBoundaryGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos POS = new BlockPos(2, 2, 2);
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void recipeWhoseOutputRoundsToZeroStillConsumesItsInput(GameTestHelper helper) {
        prepare(helper, 1);
        // Source FL.mul(..., false): floor(25*1/50)=0; clock ceil(1024*1/50)=21.
        helper.runAfterDelay(24, () -> {
            require(tank(helper).getFluidInTank(0).isEmpty(), "Completed zero-yield fermentation retained its1mB input");
            helper.succeed();
        });
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void savedMidProcessBarrelContinuesItsPersistedClockInANewBlockEntity(GameTestHelper helper) {
        prepare(helper, 2);
        helper.runAfterDelay(20, () -> {
            var registries = helper.getLevel().registryAccess();
            var saved = helper.getBlockEntity(POS).saveWithFullMetadata(registries);
            long progress = saved.getCompound("gt6modern_barrel").getLong("sealed_ticks");
            require(progress > 0, "Fermentation clock did not advance before save");
            var block = helper.getBlockState(POS);
            helper.setBlock(POS, Blocks.AIR);
            helper.setBlock(POS, block);
            helper.getBlockEntity(POS).loadWithComponents(saved, registries);
            require(helper.getBlockEntity(POS).saveWithFullMetadata(registries).getCompound("gt6modern_barrel")
                .getLong("sealed_ticks") == progress, "New block entity lost persisted fermentation progress");
            helper.runAfterDelay(25, () -> {
                var result = tank(helper).getFluidInTank(0);
                require(result.is(Gt6Fluids.source(FluidId.gt6Modern("potion_weakness")).get()) && result.getAmount() == 1,
                    "Reloaded fermentation restarted its clock or lost its output");
                helper.succeed();
            });
        });
    }
    private static void prepare(GameTestHelper helper, int amount) {
        helper.setBlock(POS, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32070")).get());
        require(tank(helper).fill(new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("potion_thick")).get(), amount),
            IFluidHandler.FluidAction.EXECUTE) == amount, "Fermentation boundary fill failed");
        var entity = helper.getBlockEntity(POS);
        var saved = entity.saveWithFullMetadata(helper.getLevel().registryAccess());
        var mode = new CompoundTag();
        mode.putInt("mode", 2);
        mode.putLong("sealed_ticks", 0);
        saved.put("gt6modern_barrel", mode);
        entity.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(tank(helper).drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "Boundary fixture was not sealed");
    }
    private static IFluidHandler tank(GameTestHelper helper) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(POS), Direction.UP);
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
