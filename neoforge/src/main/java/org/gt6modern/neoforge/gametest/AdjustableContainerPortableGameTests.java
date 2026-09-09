// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.BarometerGasCylinderBlockEntity;
import org.gt6modern.neoforge.machine.MeasuringPotBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class AdjustableContainerPortableGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void fourMeasuringPotsCarryTheirAdjustedLimitAndContentsThroughRealItemPlacement(GameTestHelper helper) {
        verify(helper, new int[]{32738, 32743, 32744, 32077}, new FluidStack(Fluids.WATER, 500), 950);
    }
    @GameTest(template = TEMPLATE)
    public void fourGasCylindersCarryTheirAdjustedLimitAndContentsThroughRealItemPlacement(GameTestHelper helper) {
        var hydrogen = Gt6Fluids.catalog().resolveLegacyName("hydrogen").orElseThrow().id();
        verify(helper, new int[]{32055, 32056, 32057, 32078}, new FluidStack(Gt6Fluids.source(hydrogen).get(), 500), 7500);
    }
    private static void verify(GameTestHelper helper, int[] ids, FluidStack fluid, int limit) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        for (int index = 0; index < ids.length; index++) {
            var pos = new BlockPos(1 + index * 2, 2, 2);
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + ids[index])).get();
            helper.setBlock(pos, block);
            var entity = helper.getBlockEntity(pos);
            if (entity instanceof MeasuringPotBlockEntity pot) pot.adjustLimit(true, false, 0, false);
            else if (entity instanceof BarometerGasCylinderBlockEntity cylinder) cylinder.adjustLimit(true, false, 0, false);
            var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
            require(tank != null && tank.getTankCapacity(0) == limit, "Adjusted limit fixture failed " + ids[index]);
            require(tank.fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE) == 500, "World fill fixture failed " + ids[index]);
            var clone = block.getCloneItemStack(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos));
            var saved = clone.save(helper.getLevel().registryAccess());
            var restored = ItemStack.parse(helper.getLevel().registryAccess(), saved).orElseThrow();
            var itemTank = FluidUtil.getFluidHandler(restored).orElseThrow(() -> new GameTestAssertException("Adjusted container has no portable fluid capability"));
            require(itemTank.getTankCapacity(0) == limit && itemTank.getFluidInTank(0).getAmount() == 500,
                "Item serialization lost limit or contents " + ids[index]);
            require(restored.getMaxStackSize() == 1, "Filled adjustable container is stackable " + ids[index]);
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos.below(), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, restored);
            var anchor = helper.absolutePos(pos.below());
            require(restored.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor).add(0, 0.5, 0), Direction.UP, anchor, false))).consumesAction(),
                "Adjusted container did not place " + ids[index]);
            var placed = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
            require(placed != null && placed.getTankCapacity(0) == limit && placed.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount() == 500,
                "Placement lost adjusted limit or contents " + ids[index]);
        }
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
