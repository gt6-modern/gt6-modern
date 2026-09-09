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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BarrelPortableGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void infinityItemNbtAndPlacedClonePreserveTenBillionMb(GameTestHelper helper) {
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32067")).get());
        var handler = FluidUtil.getFluidHandler(stack).orElseThrow();
        long accepted = 0;
        for (int part = 0; part < 5; part++) accepted += handler.fill(
            new FluidStack(Fluids.WATER, Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE);
        require(accepted == 10_000_000_000L, "Portable Infinity failed its long capacity");
        require(stack.getMaxStackSize() == 1, "Filled barrel did not become unstackable");
        var registries = helper.getLevel().registryAccess();
        var restored = ItemStack.parse(registries, stack.save(registries)).orElseThrow();
        var anchor = new BlockPos(2, 1, 2);
        helper.setBlock(anchor, Blocks.STONE);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, restored);
        var absolute = helper.absolutePos(anchor);
        require(restored.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false))).consumesAction(),
            "Long filled barrel failed real placement");
        require(restored.isEmpty(), "Barrel placement did not consume one item");
        var placed = anchor.above();
        var state = helper.getBlockState(placed);
        var clone = state.getBlock().getCloneItemStack(helper.getLevel(), helper.absolutePos(placed), state);
        var clonedHandler = FluidUtil.getFluidHandler(clone).orElseThrow();
        long drained = 0;
        for (int part = 0; part < 5; part++) drained += clonedHandler.drain(Integer.MAX_VALUE,
            IFluidHandler.FluidAction.EXECUTE).getAmount();
        require(drained == 10_000_000_000L, "Item NBT/place/clone truncated the long amount");
        require(clone.getMaxStackSize() == 16, "Emptied ordinary barrel did not restore stack16");
        helper.succeed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
