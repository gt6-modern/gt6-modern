// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BarrelToolGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void actualSoftHammerSealsTransferAndPaysSourceWear(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        var tank = place(helper, pos, 32715);
        require(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "Fixture fill failed");
        var tool = tool("softhammer");
        use(helper, pos, tool);
        require(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
            "Soft hammer did not seal barrel inlet");
        require(tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Sealed barrel still drained");
        // Behavior_Tool scales10000 sourceWork by the manual tool's mDamage100 /10000.
        require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == 100, "Seal action did not pay source tool wear");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void actualWrenchStartsGravityOutput(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        var tank = place(helper, pos, 32715);
        var below = place(helper, pos.below(), 32102);
        tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        use(helper, pos, tool("wrench"));
        helper.runAfterDelay(2, () -> {
            require(below.getFluidInTank(0).getAmount() == 1000 && tank.getFluidInTank(0).isEmpty(),
                "Wrench-enabled barrel did not transfer liquid downward on server tick");
            helper.succeed();
        });
    }
    @GameTest(template = TEMPLATE)
    public void actualPlungerDiscardsOnlyOneBucketAndPaysActualAmount(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        var tank = place(helper, pos, 32715);
        tank.fill(new FluidStack(Fluids.WATER, 2000), IFluidHandler.FluidAction.EXECUTE);
        var tool = tool("plunger");
        use(helper, pos, tool);
        require(tank.getFluidInTank(0).getAmount() == 1000, "Plunger did not discard exactly1000mB");
        require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == 10, "Plunger wear differs from scaled discarded amount");
        helper.succeed();
    }
    private static IFluidHandler place(GameTestHelper helper, BlockPos pos, int id) {
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get());
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        require(handler != null, "Fixture barrel capability missing");
        return handler;
    }
    private static ItemStack tool(String path) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + path)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern(path.equals("wrench") ? "steel" : "rubber"), MaterialId.gt6Modern("wood"),
            100000, 0, 0, 0, 0, "default"));
        require(ToolItemStateAdapter.supportsAction(stack, path), "Configured tool fixture does not support action " + path);
        return stack;
    }
    private static void use(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var absolute = helper.absolutePos(pos);
        helper.getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
