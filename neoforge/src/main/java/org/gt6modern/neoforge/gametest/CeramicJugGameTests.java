// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime capability and full-component portable transfer coverage for exact jug 32740. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class CeramicJugGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation JUG =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32740");

    @GameTest(template = TEMPLATE)
    public void componentBearingItemSneakPlacesAndDropsWithoutFluidLoss(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(2, 1, 2);
        BlockPos jugPos = anchor.above();
        helper.setBlock(anchor, net.minecraft.world.level.block.Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack jugItem = new ItemStack(Gt6Items.catalogMachineBlockItems().get(JUG).get());
        var itemHandler = FluidUtil.getFluidHandler(jugItem).orElseThrow(() ->
            new GameTestAssertException("registered jug item has no fluid capability")
        );
        FluidStack namedWater = new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER, 2_000
        );
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("preserve in jug"));
        if (itemHandler.fill(namedWater, IFluidHandler.FluidAction.EXECUTE) != 2_000) {
            throw new GameTestAssertException("jug item did not accept exactly 2000 mB water");
        }

        ItemStack malformedStack = jugItem.copy();
        malformedStack.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, malformedStack);
        player.setShiftKeyDown(true);
        malformedStack.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(jugPos).isAir() || malformedStack.getCount() != 2) {
            throw new GameTestAssertException("stacked filled jug duplicated contents");
        }

        ItemStack missingStackLimit = jugItem.copy();
        missingStackLimit.remove(DataComponents.MAX_STACK_SIZE);
        player.setItemInHand(InteractionHand.MAIN_HAND, missingStackLimit);
        missingStackLimit.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(jugPos).isAir() || missingStackLimit.getCount() != 1) {
            throw new GameTestAssertException("filled jug without synchronized stack limit placed");
        }

        assertRejectedFluidPlacement(helper, player, anchor, jugPos, "nitrogen", "gas");
        assertRejectedFluidPlacement(helper, player, anchor, jugPos, "sulfuric_acid", "acid");

        player.setItemInHand(InteractionHand.MAIN_HAND, jugItem);
        player.setShiftKeyDown(false);
        if (jugItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("jug placed without the required sneak modifier");
        }
        player.setShiftKeyDown(true);
        if (!jugItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("filled jug did not place while sneaking");
        }
        if (!helper.getBlockState(jugPos).is(Gt6Blocks.machineBlocks().get(JUG).get())) {
            throw new GameTestAssertException("placed block is not exact jug 32740");
        }
        for (Direction direction : Direction.values()) {
            assertNamedWater(helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(jugPos), direction
            ), namedWater, "placed jug lost contents on " + direction);
        }
        assertNamedWater(helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(jugPos), null
        ), namedWater, "placed jug lost contents on unsided access");

        var blockEntity = helper.getBlockEntity(jugPos);
        List<ItemStack> drops = Block.getDrops(
            helper.getBlockState(jugPos), helper.getLevel(), helper.absolutePos(jugPos),
            blockEntity, player, ItemStack.EMPTY
        );
        if (drops.size() != 1 || !drops.getFirst().is(Gt6Items.catalogMachineBlockItems().get(JUG).get())) {
            throw new GameTestAssertException("jug did not produce its exact portable drop: " + drops);
        }
        assertNamedWater(
            FluidUtil.getFluidHandler(drops.getFirst()).orElse(null), namedWater,
            "jug drop lost placed contents"
        );
        helper.succeed();
    }

    private static void assertRejectedFluidPlacement(
        GameTestHelper helper, Player player, BlockPos anchor, BlockPos jugPos,
        String fluidPath, String reason
    ) {
        FluidStack invalidFluid = new FluidStack(
            Gt6Fluids.source(FluidId.parse("gt6modern:" + fluidPath)).get(), 1_000
        );
        invalidFluid.set(DataComponents.CUSTOM_NAME, Component.literal("rejected " + reason));
        ItemStack invalidJug = new ItemStack(Gt6Items.catalogMachineBlockItems().get(JUG).get());
        invalidJug.set(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
            SimpleFluidContent.copyOf(invalidFluid)
        );
        invalidJug.set(DataComponents.MAX_STACK_SIZE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, invalidJug);
        invalidJug.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(jugPos).isAir() || invalidJug.getCount() != 1) {
            throw new GameTestAssertException(
                "component-bearing " + reason + " jug placed or lost its item"
            );
        }
    }

    private static UseOnContext context(GameTestHelper helper, Player player, BlockPos anchor) {
        BlockPos absolute = helper.absolutePos(anchor);
        return new UseOnContext(
            player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)
        );
    }

    private static void assertNamedWater(
        IFluidHandler handler, FluidStack expected, String message
    ) {
        if (handler == null) throw new GameTestAssertException(message + ": no capability");
        FluidStack contents = handler.getFluidInTank(0);
        if (contents.getAmount() != 2_000
            || !FluidStack.isSameFluidSameComponents(expected, contents)) {
            throw new GameTestAssertException(message + ": " + contents);
        }
    }
}
