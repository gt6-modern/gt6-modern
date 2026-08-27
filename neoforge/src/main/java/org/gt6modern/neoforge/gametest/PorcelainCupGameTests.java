// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime capability and portable state-transfer coverage for exact cup 32739. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PorcelainCupGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation CUP =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32739");

    @GameTest(template = TEMPLATE)
    public void filledItemSneakPlacesAndDropsWithoutFluidLoss(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(2, 1, 2);
        BlockPos cupPos = anchor.above();
        helper.setBlock(anchor, net.minecraft.world.level.block.Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cupItem = new ItemStack(Gt6Items.catalogMachineBlockItems().get(CUP).get());
        var itemHandler = FluidUtil.getFluidHandler(cupItem).orElseThrow(() ->
            new GameTestAssertException("registered cup item has no fluid capability")
        );
        if (itemHandler.fill(
                new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 250),
                IFluidHandler.FluidAction.EXECUTE
            ) != 250) {
            throw new GameTestAssertException("cup item did not accept exactly 250 mB water");
        }
        ItemStack malformedStack = cupItem.copy();
        malformedStack.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, malformedStack);
        player.setShiftKeyDown(true);
        malformedStack.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(cupPos).isAir() || malformedStack.getCount() != 2) {
            throw new GameTestAssertException("stacked filled cup duplicated contents through placement");
        }

        ItemStack missingStackLimit = cupItem.copy();
        missingStackLimit.remove(DataComponents.MAX_STACK_SIZE);
        player.setItemInHand(InteractionHand.MAIN_HAND, missingStackLimit);
        missingStackLimit.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(cupPos).isAir() || missingStackLimit.getCount() != 1) {
            throw new GameTestAssertException(
                "filled cup without synchronized stack limit changed placement state: block="
                    + helper.getBlockState(cupPos) + ", count=" + missingStackLimit.getCount()
                    + ", max=" + missingStackLimit.getMaxStackSize()
            );
        }

        ItemStack componentBearing = cupItem.copy();
        FluidStack namedWater = new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER, 250
        );
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("not representable"));
        componentBearing.set(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.copyOf(namedWater)
        );
        player.setItemInHand(InteractionHand.MAIN_HAND, componentBearing);
        componentBearing.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(cupPos).isAir() || componentBearing.getCount() != 1) {
            throw new GameTestAssertException("component-bearing filled cup placed");
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, cupItem);

        player.setShiftKeyDown(false);
        if (cupItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("cup placed without the required sneak modifier");
        }
        player.setShiftKeyDown(true);
        if (!cupItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("filled cup item did not place while sneaking");
        }
        if (!helper.getBlockState(cupPos).is(Gt6Blocks.machineBlocks().get(CUP).get())) {
            throw new GameTestAssertException("placed block is not exact cup 32739");
        }
        for (Direction direction : Direction.values()) {
            var blockHandler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(cupPos), direction
            );
            assertWater(blockHandler, "placed cup lost portable contents on " + direction);
        }
        var unsidedHandler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(cupPos), null
        );
        assertWater(unsidedHandler, "placed cup lost portable contents on unsided access");

        var blockEntity = helper.getBlockEntity(cupPos);
        List<ItemStack> drops = Block.getDrops(
            helper.getBlockState(cupPos), helper.getLevel(), helper.absolutePos(cupPos),
            blockEntity, player, ItemStack.EMPTY
        );
        if (drops.size() != 1 || !drops.getFirst().is(Gt6Items.catalogMachineBlockItems().get(CUP).get())) {
            throw new GameTestAssertException("cup did not produce its exact portable drop: " + drops);
        }
        assertWater(
            FluidUtil.getFluidHandler(drops.getFirst()).orElse(null),
            "cup drop lost placed contents"
        );
        helper.succeed();
    }

    private static UseOnContext context(GameTestHelper helper, Player player, BlockPos anchor) {
        BlockPos absolute = helper.absolutePos(anchor);
        return new UseOnContext(
            player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)
        );
    }

    private static void assertWater(IFluidHandler handler, String message) {
        if (handler == null) throw new GameTestAssertException(message + ": no capability");
        FluidStack contents = handler.getFluidInTank(0);
        if (!contents.is(net.minecraft.world.level.material.Fluids.WATER)
                || contents.getAmount() != 250) {
            throw new GameTestAssertException(message + ": " + contents);
        }
    }
}
