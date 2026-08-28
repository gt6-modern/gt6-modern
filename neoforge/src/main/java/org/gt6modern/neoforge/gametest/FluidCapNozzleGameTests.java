// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.FluidCapNozzleBlock;
import org.gt6modern.neoforge.machine.FluidCapNozzleTransfer;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime registration and real-host coverage for cap-nozzle transfers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidCapNozzleGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation PLASTIC_CAP_NOZZLE =
        ResourceLocation.parse("gt6modern:machine/placeable/32059");
    private static final ResourceLocation MEASURING_POT =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32738");
    private static final ResourceLocation BRONZE_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32102");
    private static final ResourceLocation INVAR_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32064");
    private static final ResourceLocation STAINLESS_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32716");
    private static final ResourceLocation STAINLESS_CAP_NOZZLE =
        ResourceLocation.parse("gt6modern:machine/placeable/32060");
    private static final ResourceLocation NITROGEN_BUCKET =
        ResourceLocation.parse("gt6modern:nitrogen_bucket");
    private static final ResourceLocation PLASMA_BUCKET =
        ResourceLocation.parse("gt6modern:heliumplasma_bucket");
    private static final ResourceLocation ACID_GAS_BUCKET =
        ResourceLocation.parse("gt6modern:hydrosulfuric_acid_bucket");

    @GameTest(template = TEMPLATE)
    public void realBronzeDrumAndRegisteredCapNozzlesConserveAcceptedGasAndRejectHazards(
        GameTestHelper helper
    ) {
        BlockPos nitrogenDrum = new BlockPos(2, 1, 1);
        BlockPos plasmaDrum = new BlockPos(2, 1, 3);
        BlockPos acidDrum = new BlockPos(2, 1, 5);
        BlockPos nitrogenNozzle = placeDrumAndNozzle(helper, nitrogenDrum, PLASTIC_CAP_NOZZLE);
        BlockPos plasmaNozzle = placeDrumAndNozzle(helper, plasmaDrum, PLASTIC_CAP_NOZZLE);
        BlockPos acidNozzle = placeDrumAndNozzle(helper, acidDrum, STAINLESS_CAP_NOZZLE);
        IFluidHandler tank = drumTank(helper, nitrogenDrum);
        BlockPos absoluteNitrogenDrum = helper.absolutePos(nitrogenDrum);
        for (Direction direction : Direction.values()) {
            if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, absoluteNitrogenDrum, direction
                ) == null) {
                throw new GameTestAssertException("real bronze drum has no capability on " + direction);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item nitrogen = Gt6Items.fluidBuckets().get(NITROGEN_BUCKET).get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(nitrogen));
        helper.useBlock(nitrogenNozzle, player);
        if (!player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)
            || tank.getFluidInTank(0).getAmount() != 1_000) {
            throw new GameTestAssertException("gas transfer through real cap-nozzle/drum did not commit exactly once");
        }

        Item plasma = Gt6Items.fluidBuckets().get(PLASMA_BUCKET).get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(plasma));
        IFluidHandler plasmaTank = drumTank(helper, plasmaDrum);
        FluidCapNozzleBlock plastic = (FluidCapNozzleBlock) Gt6Blocks.machineBlocks()
            .get(PLASTIC_CAP_NOZZLE).get();
        if (!FluidCapNozzleTransfer.isAllowed(plastic.definition(), fluid("heliumplasma"))) {
            throw new GameTestAssertException("real plastic cap-nozzle must admit plasma");
        }
        helper.useBlock(plasmaNozzle, player);
        assertUnchanged(player, plasma, plasmaTank, 0,
            "plastic cap-nozzle must pass plasma to bronze host rejection");

        Item acidGas = Gt6Items.fluidBuckets().get(ACID_GAS_BUCKET).get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(acidGas));
        IFluidHandler acidTank = drumTank(helper, acidDrum);
        FluidCapNozzleBlock stainless = (FluidCapNozzleBlock) Gt6Blocks.machineBlocks()
            .get(STAINLESS_CAP_NOZZLE).get();
        if (!FluidCapNozzleTransfer.isAllowed(stainless.definition(), fluid("hydrosulfuric_acid"))) {
            throw new GameTestAssertException("real stainless cap-nozzle must admit acid gas");
        }
        helper.useBlock(acidNozzle, player);
        assertUnchanged(player, acidGas, acidTank, 0,
            "acid-proof nozzle must pass acid gas to bronze host rejection");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void realInvarAndStainlessDrumsExposeAllFacesAndKeepAcidPolicyDistinct(GameTestHelper helper) {
        BlockPos invar = new BlockPos(2, 1, 1), stainless = new BlockPos(2, 1, 3);
        BlockPos invarNozzle = placeDrumAndNozzle(helper, invar, INVAR_DRUM, STAINLESS_CAP_NOZZLE);
        BlockPos stainlessNozzle = placeDrumAndNozzle(helper, stainless, STAINLESS_DRUM, PLASTIC_CAP_NOZZLE);
        for (BlockPos pos : java.util.List.of(invar, stainless)) {
            if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), null
                ) == null) {
                throw new GameTestAssertException("metal drum lacks unsided capability");
            }
            for (Direction side : Direction.values()) if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), side) == null) {
                throw new GameTestAssertException("metal drum lacks face capability: " + side);
            }
        }
        IFluidHandler invarTank = drumTank(helper, invar), stainlessTank = drumTank(helper, stainless);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item acid = Gt6Items.fluidBuckets().get(ACID_GAS_BUCKET).get();
        FluidCapNozzleBlock stainlessNozzleDefinition = (FluidCapNozzleBlock) Gt6Blocks.machineBlocks()
            .get(STAINLESS_CAP_NOZZLE).get();
        if (!FluidCapNozzleTransfer.isAllowed(stainlessNozzleDefinition.definition(), fluid("hydrosulfuric_acid"))) {
            throw new GameTestAssertException("stainless cap-nozzle must admit acid gas to test host policy");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(acid));
        helper.useBlock(invarNozzle, player);
        if (!player.getMainHandItem().is(acid) || !invarTank.getFluidInTank(0).isEmpty()) {
            throw new GameTestAssertException("Invar host rejection consumed the player container");
        }
        Item nitrogen = Gt6Items.fluidBuckets().get(NITROGEN_BUCKET).get();
        for (BlockPos nozzle : java.util.List.of(invarNozzle, stainlessNozzle)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(nitrogen));
            helper.useBlock(nozzle, player);
            if (!player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)) {
                throw new GameTestAssertException("real metal drum cap-nozzle did not commit nitrogen");
            }
        }
        if (invarTank.getFluidInTank(0).getAmount() != 1_000
            || stainlessTank.getFluidInTank(0).getAmount() != 1_000) {
            throw new GameTestAssertException("metal drum nitrogen commit drifted");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void realItemPlacesHorizontallyRejectsVerticalAndWaitsForAnExplicitHost(
        GameTestHelper helper
    ) {
        BlockPos host = new BlockPos(2, 1, 2);
        BlockPos nozzle = new BlockPos(3, 1, 2);
        helper.setBlock(
            host, Gt6Blocks.machineBlocks().get(MEASURING_POT).get().defaultBlockState()
        );
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack nozzleItem = new ItemStack(
            Gt6Blocks.machineBlocks().get(PLASTIC_CAP_NOZZLE).get()
        );
        player.setItemInHand(InteractionHand.MAIN_HAND, nozzleItem);
        BlockPos absoluteHost = helper.absolutePos(host);
        var placement = nozzleItem.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(
                Vec3.atCenterOf(absoluteHost), Direction.EAST, absoluteHost, false
            )
        ));
        if (!placement.consumesAction()) {
            throw new GameTestAssertException(
                "real cap-nozzle item placement was not accepted: " + placement
            );
        }
        var state = helper.getBlockState(nozzle);
        if (!state.is(Gt6Blocks.machineBlocks().get(PLASTIC_CAP_NOZZLE).get())
            || state.getValue(FluidCapNozzleBlock.FACING) != Direction.WEST) {
            throw new GameTestAssertException(
                "real cap-nozzle placement did not face its host: " + state
            );
        }

        Item nitrogenBucket = Gt6Items.fluidBuckets().get(NITROGEN_BUCKET).get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(nitrogenBucket));
        helper.useBlock(nozzle, player);
        if (!player.getMainHandItem().is(nitrogenBucket)
            || player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException(
                "non-host measuring pot unexpectedly consumed the gas container"
            );
        }

        BlockPos absoluteNozzle = helper.absolutePos(nozzle);
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, absoluteNozzle, side
                ) != null) {
                throw new GameTestAssertException(
                    "cap nozzle exposed a fluid capability on " + side
                );
            }
        }

        BlockPos verticalHost = new BlockPos(5, 1, 5);
        helper.setBlock(verticalHost, net.minecraft.world.level.block.Blocks.STONE);
        ItemStack verticalItem = new ItemStack(
            Gt6Blocks.machineBlocks().get(PLASTIC_CAP_NOZZLE).get()
        );
        player.setItemInHand(InteractionHand.MAIN_HAND, verticalItem);
        BlockPos absoluteVerticalHost = helper.absolutePos(verticalHost);
        var vertical = verticalItem.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(
                Vec3.atCenterOf(absoluteVerticalHost),
                Direction.UP,
                absoluteVerticalHost,
                false
            )
        ));
        if (vertical.consumesAction()
            || !helper.getBlockState(verticalHost.above()).is(
                net.minecraft.world.level.block.Blocks.AIR
            )) {
            throw new GameTestAssertException(
                "vertical cap-nozzle placement must be rejected: " + vertical
            );
        }
        helper.succeed();
    }

    private static BlockPos placeDrumAndNozzle(
        GameTestHelper helper, BlockPos drum, ResourceLocation nozzle
    ) {
        return placeDrumAndNozzle(helper, drum, BRONZE_DRUM, nozzle);
    }
    private static BlockPos placeDrumAndNozzle(
        GameTestHelper helper, BlockPos drum, ResourceLocation drumId, ResourceLocation nozzle
    ) {
        BlockPos placedNozzle = drum.east();
        helper.setBlock(drum, Gt6Blocks.machineBlocks().get(drumId).get().defaultBlockState());
        helper.setBlock(placedNozzle, Gt6Blocks.machineBlocks().get(nozzle).get()
            .defaultBlockState().setValue(FluidCapNozzleBlock.FACING, Direction.WEST));
        return placedNozzle;
    }

    private static IFluidHandler drumTank(GameTestHelper helper, BlockPos drum) {
        IFluidHandler result = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(drum), null
        );
        if (result == null) throw new GameTestAssertException("real bronze drum has no unsided capability");
        return result;
    }

    private static void assertUnchanged(
        Player player, Item expected, IFluidHandler tank, int expectedAmount, String message
    ) {
        if (!player.getMainHandItem().is(expected) || player.getMainHandItem().getCount() != 1
            || tank.getFluidInTank(0).getAmount() != expectedAmount) {
            throw new GameTestAssertException(message);
        }
    }

    private static FluidStack fluid(String path) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), 1_000);
    }
}
