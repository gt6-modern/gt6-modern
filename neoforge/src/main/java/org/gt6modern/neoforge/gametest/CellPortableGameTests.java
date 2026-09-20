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
import net.minecraft.world.level.block.Block;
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
public final class CellPortableGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void stackedFilledCellsPlaceOneAndKeepExactlyOneBucketsContentsEach(GameTestHelper helper) {
        var cell = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32611")).get());
        var handler = FluidUtil.getFluidHandler(cell).orElseThrow(() ->
            new GameTestAssertException("Cell item has no registered fluid capability"));
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
            "Cell item failed to store one bucket");
        require(cell.getMaxStackSize() == 64, "Filled Cells must retain legacy stack limit 64");
        cell.setCount(2);
        require(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "A stacked Cell item must refuse fluid extraction");
        require(handler.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE) == 0,
            "A stacked Cell item must refuse fluid insertion");

        BlockPos anchor = new BlockPos(2, 1, 2);
        helper.setBlock(anchor, Blocks.STONE);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, cell);
        BlockPos absolute = helper.absolutePos(anchor);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
        require(cell.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
            "Stacked filled Cell did not place one Cell");
        require(cell.getCount() == 1, "Placing one filled Cell did not consume exactly one item");
        BlockPos placed = anchor.above();
        var drops = Block.getDrops(helper.getBlockState(placed), helper.getLevel(), helper.absolutePos(placed),
            helper.getBlockEntity(placed), player, ItemStack.EMPTY);
        require(drops.size() == 1, "Cell drop count changed");
        int droppedAmount = FluidUtil.getFluidHandler(drops.getFirst()).orElseThrow().drain(
            1000, IFluidHandler.FluidAction.EXECUTE).getAmount();
        int retainedAmount = FluidUtil.getFluidHandler(cell).orElseThrow().drain(
            1000, IFluidHandler.FluidAction.EXECUTE).getAmount();
        require(droppedAmount == 1000 && retainedAmount == 1000, "Filled Cell stack placement lost or duplicated fluid");
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
