// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.block.TreeHoleBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeSapContainerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void realMapleSapFillsSinglePortableCupWithoutConsumingWrongFaceOrStack(GameTestHelper helper) {
        BlockPos base = new BlockPos(4, 2, 4);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 15; y++) for (int z = -3; z <= 3; z++) helper.setBlock(base.offset(x, y, z), Blocks.AIR);
        helper.setBlock(base.below(), Blocks.DIRT);
        var sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(OverworldTrees.Species.MAPLE.saplingBlock());
        helper.setBlock(base, sapling);
        var random = RandomSource.create(6);
        for (int n = 0; n < 2; n++) if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(base), helper.getBlockState(base), random)) {
            throw new GameTestAssertException("maple growth fixture failed");
        }
        var pos = helper.absolutePos(base.above());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack drill = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_hand_drill")));
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(drill,
            new org.gt6modern.core.machine.tool.ToolItemState(1, org.gt6modern.core.material.MaterialId.gt6Modern("steel"),
                org.gt6modern.core.material.MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        if (!(helper.getLevel().getBlockEntity(pos) instanceof TreeHoleBlockEntity hole)) throw new GameTestAssertException("real maple drilling failed");
        for (int tick = 0; tick < 120_000 && !hole.available(Direction.NORTH); tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), pos, hole.getBlockState(), hole);
        if (!hole.available(Direction.NORTH)) throw new GameTestAssertException("healthy grown maple never regenerated sap");
        var cup = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32739"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cup, 2));
        helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        if (!hole.available(Direction.NORTH) || player.getMainHandItem().getCount() != 2) throw new GameTestAssertException("stacked cups consumed sap or item");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cup));
        helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
        if (!hole.available(Direction.NORTH)) throw new GameTestAssertException("wrong face consumed sap");
        helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        var handler = FluidUtil.getFluidHandler(player.getMainHandItem()).orElse(null);
        if (handler == null || handler.getFluidInTank(0).getAmount() != 250 || hole.available(Direction.NORTH)) {
            throw new GameTestAssertException("single portable cup did not receive exactly250mB maple sap in hand");
        }
        if (!BuiltInRegistries.FLUID.getKey(handler.getFluidInTank(0).getFluid()).equals(ResourceLocation.parse("gt6modern:maplesap"))) {
            throw new GameTestAssertException("harvest changed maple sap fluid identity");
        }
        for (int tick = 0; tick < 120_000 && !hole.available(Direction.NORTH); tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), pos, hole.getBlockState(), hole);
        if (!hole.available(Direction.NORTH)) throw new GameTestAssertException("maple failed repeated regeneration");
        // A full real cup must preserve both its original fluid components and the source.
        var fullCup = player.getMainHandItem().copy();
        helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        if (!hole.available(Direction.NORTH) || !ItemStack.isSameItemSameComponents(fullCup, player.getMainHandItem())) {
            throw new GameTestAssertException("full portable cup mutated sap or components");
        }
        if (hole.openFluidTapSource(Direction.SOUTH) != null) throw new GameTestAssertException("wrong side opened sap transaction");
        var session = hole.openFluidTapSource(Direction.NORTH);
        if (session == null || hole.openFluidTapSource(Direction.NORTH) != null) throw new GameTestAssertException("sap session missing/exclusive ownership broken");
        var action = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var portion = session.drain(100, action);
        if (portion.getAmount() != 100) throw new GameTestAssertException("partial sap drain lost quantity");
        session.restoreExactly(portion);
        if (session.getFluidInTank(0).getAmount() != 250) throw new GameTestAssertException("sap rollback did not restore exact source");
        var retained = session.drain(100, action); session.close();
        for (int tick = 0; tick < 600; tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), pos, hole.getBlockState(), hole);
        for (int tick = 0; tick < 137; tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), pos, hole.getBlockState(), hole);
        var snapshot = hole.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(pos);
        var restored = new TreeHoleBlockEntity(pos, helper.getLevel().getBlockState(pos));
        restored.loadWithComponents(snapshot, helper.getLevel().registryAccess()); helper.getLevel().setBlockEntity(restored);
        if (restored.cycle().elapsed() != 0) throw new GameTestAssertException(
            "reloaded partial sap restored transient timer: expected0 got" + restored.cycle().elapsed());
        var tapItem = new ItemStack(Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/placeable/32728")).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tapItem);
        tapItem.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        var tapPos = pos.north(); var cupPos = tapPos.below();
        helper.getLevel().setBlock(cupPos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32739")).get().defaultBlockState(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.getLevel().getBlockState(tapPos).useWithoutItem(helper.getLevel(), player,
            new BlockHitResult(Vec3.atCenterOf(tapPos), Direction.NORTH, tapPos, false));
        var target = (org.gt6modern.neoforge.machine.PorcelainCupBlockEntity) helper.getLevel().getBlockEntity(cupPos);
        int delivered = target.fluidHandler(Direction.UP).getFluidInTank(0).getAmount();
        if (retained.getAmount() != 100 || delivered != 150 || restored.openFluidTapSource(Direction.NORTH) != null) {
            throw new GameTestAssertException("actual Tap after partial-save restore failed 100+150=250 conservation: delivered=" + delivered);
        }
        helper.succeed();
    }
}
