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
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ThermosBlockEntity;
import org.gt6modern.neoforge.machine.FluidFunnelBlock;
import org.gt6modern.neoforge.machine.FluidTapBlock;
import org.gt6modern.neoforge.machine.MeasuringPotBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime boundary coverage for the dedicated portable Thermos Can 32737. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ThermosGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation THERMOS =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32737");
    private static final ResourceLocation POT =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32738");
    private static final ResourceLocation FUNNEL =
        ResourceLocation.parse("gt6modern:machine/placeable/32723");
    private static final ResourceLocation TAP =
        ResourceLocation.parse("gt6modern:machine/placeable/32728");

    @GameTest(template = TEMPLATE)
    public void registeredThermosIsSneakOnlyTopOnlyAndPreservesDropPayload(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(2, 1, 2);
        BlockPos thermosPos = anchor.above();
        helper.setBlock(anchor, net.minecraft.world.level.block.Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack thermosItem = new ItemStack(Gt6Items.catalogMachineBlockItems().get(THERMOS).get());
        IFluidHandler itemHandler = FluidUtil.getFluidHandler(thermosItem).orElseThrow(() ->
            new GameTestAssertException("registered thermos item has no fluid capability")
        );
        FluidStack namedWater = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000);
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("preserve in thermos"));
        if (itemHandler.fill(namedWater, IFluidHandler.FluidAction.EXECUTE) != 1_000) {
            throw new GameTestAssertException("thermos item did not accept water");
        }

        ItemStack stacked = thermosItem.copy();
        stacked.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stacked);
        player.setShiftKeyDown(true);
        stacked.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(thermosPos).isAir() || stacked.getCount() != 2) {
            throw new GameTestAssertException("stacked filled thermos placed or changed");
        }
        ItemStack malformed = thermosItem.copy();
        malformed.remove(DataComponents.MAX_STACK_SIZE);
        player.setItemInHand(InteractionHand.MAIN_HAND, malformed);
        malformed.useOn(context(helper, player, anchor));
        if (!helper.getBlockState(thermosPos).isAir() || malformed.getCount() != 1) {
            throw new GameTestAssertException("malformed filled thermos placed or changed");
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, thermosItem);
        player.setShiftKeyDown(false);
        if (thermosItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("thermos placed without sneak");
        }
        player.setShiftKeyDown(true);
        if (!thermosItem.useOn(context(helper, player, anchor)).consumesAction()) {
            throw new GameTestAssertException("thermos did not place while sneaking");
        }
        if (!helper.getBlockState(thermosPos).is(Gt6Blocks.machineBlocks().get(THERMOS).get())) {
            throw new GameTestAssertException("placed block is not exact thermos 32737");
        }
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(thermosPos), side
            ) != null) throw new GameTestAssertException("generic capability on " + side);
        }
        if (helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(thermosPos), null
        ) != null) throw new GameTestAssertException("generic unsided capability");

        ThermosBlockEntity thermos = (ThermosBlockEntity) helper.getBlockEntity(thermosPos);
        if (thermos.fluidTapTarget(Direction.UP) == null
            || thermos.fluidTapTarget(Direction.NORTH) != null
            || thermos.openFluidFunnelTarget(Direction.NORTH) != null) {
            throw new GameTestAssertException("thermos top-only attachment boundary failed");
        }
        List<ItemStack> drops = Block.getDrops(
            helper.getBlockState(thermosPos), helper.getLevel(), helper.absolutePos(thermosPos),
            thermos, player, ItemStack.EMPTY
        );
        if (drops.size() != 1 || !drops.getFirst().is(Gt6Items.catalogMachineBlockItems().get(THERMOS).get())) {
            throw new GameTestAssertException("thermos did not produce its exact portable drop");
        }
        assertSamePayload(FluidUtil.getFluidHandler(drops.getFirst()).orElse(null), namedWater);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void productionFunnelAndTapUseOnlyTheThermosTopRoute(GameTestHelper helper) {
        BlockPos thermos = new BlockPos(3, 1, 3);
        BlockPos funnel = thermos.above();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(thermos, Gt6Blocks.machineBlocks().get(THERMOS).get().defaultBlockState());
        helper.setBlock(funnel, Gt6Blocks.machineBlocks().get(FUNNEL).get().defaultBlockState()
            .setValue(FluidFunnelBlock.FACING, Direction.DOWN));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        helper.useBlock(funnel, player);
        ThermosBlockEntity filled = (ThermosBlockEntity) helper.getBlockEntity(thermos);
        if (filled.state().contents().orElseThrow().amountMb() != 1_000) {
            throw new GameTestAssertException("production funnel did not commit to Thermos top");
        }
        if (!player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)
            || player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("production funnel did not conserve the emptied bucket");
        }

        BlockPos tap = thermos.above();
        BlockPos source = tap.north();
        helper.setBlock(source, Gt6Blocks.machineBlocks().get(POT).get().defaultBlockState());
        IFluidHandler sourceTank = ((MeasuringPotBlockEntity) helper.getBlockEntity(source))
            .fluidHandler(Direction.UP);
        if (sourceTank == null || sourceTank.fill(new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE
        ) != 1_000) throw new GameTestAssertException("tap source setup failed");
        helper.setBlock(tap, Gt6Blocks.machineBlocks().get(TAP).get().defaultBlockState()
            .setValue(FluidTapBlock.FACING, Direction.NORTH));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(tap, player);
        FluidStack sourceAfter = sourceTank.getFluidInTank(0);
        long thermosAfter = filled.state().contents().orElseThrow().amountMb();
        if (sourceAfter.getAmount() != 750 || thermosAfter != 1_250
            || sourceAfter.getAmount() + thermosAfter != 2_000
            || !sourceAfter.is(net.minecraft.world.level.material.Fluids.WATER)) {
            throw new GameTestAssertException("empty-hand tap did not conserve exact 250 mB water");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void productionFunnelRejectsFullInventoryThenReopensWithoutFluidLoss(GameTestHelper helper) {
        BlockPos thermosPos = new BlockPos(5, 1, 3);
        BlockPos funnelPos = thermosPos.above();
        helper.setBlock(thermosPos, Gt6Blocks.machineBlocks().get(THERMOS).get().defaultBlockState());
        helper.setBlock(funnelPos, Gt6Blocks.machineBlocks().get(FUNNEL).get().defaultBlockState()
            .setValue(FluidFunnelBlock.FACING, Direction.DOWN));
        ThermosBlockEntity thermos = (ThermosBlockEntity) helper.getBlockEntity(thermosPos);
        Player opening = helper.makeMockPlayer(GameType.SURVIVAL);
        opening.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        helper.useBlock(funnelPos, opening);
        FluidStack before = thermos.state().contents().orElseThrow().amountMb() == 1_000
            ? new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000) : FluidStack.EMPTY;
        if (before.isEmpty()) throw new GameTestAssertException("opening funnel fill failed");

        Player full = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int slot = 0; slot < 36; slot++) {
            full.getInventory().setItem(slot, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
        }
        full.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET, 2));
        helper.useBlock(funnelPos, full);
        if (!full.getMainHandItem().is(net.minecraft.world.item.Items.WATER_BUCKET)
            || full.getMainHandItem().getCount() != 2
            || thermos.state().contents().orElseThrow().amountMb() != before.getAmount()) {
            throw new GameTestAssertException("full-inventory funnel preflight mutated container or Thermos");
        }
        full.getInventory().setItem(0, ItemStack.EMPTY);
        full.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        helper.useBlock(funnelPos, full);
        if (!full.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)
            || thermos.state().contents().orElseThrow().amountMb() != 2_000) {
            throw new GameTestAssertException("funnel session did not reopen after preflight rejection");
        }
        helper.succeed();
    }

    private static UseOnContext context(GameTestHelper helper, Player player, BlockPos anchor) {
        BlockPos absolute = helper.absolutePos(anchor);
        return new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    private static void assertSamePayload(IFluidHandler handler, FluidStack expected) {
        if (handler == null) throw new GameTestAssertException("thermos drop has no item handler");
        FluidStack actual = handler.getFluidInTank(0);
        if (actual.getAmount() != expected.getAmount()
            || !FluidStack.isSameFluidSameComponents(actual, expected)) {
            throw new GameTestAssertException("thermos drop lost exact fluid components: " + actual);
        }
    }
}
