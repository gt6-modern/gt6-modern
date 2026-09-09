// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;

/** Real blocks/capabilities, accelerated by invoking their production tickers; no injected HU/steam/KU. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SurvivalSteamGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, batch = "survival_steam")
    public void emptyHandRetrievesUnlitFuelThroughPlayerPipeline(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/1102")).get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 2));
        helper.useBlock(pos, player, hit);
        if (!player.getMainHandItem().isEmpty()) throw new GameTestAssertException("fuel insertion fixture failed");
        helper.useBlock(pos, player, hit);
        if (!player.getMainHandItem().is(Items.COAL) || player.getMainHandItem().getCount() != 2)
            throw new GameTestAssertException("real empty-hand pipeline did not retrieve unlit fuel");
        if (((MachineBlockEntity)helper.getBlockEntity(pos)).survivalSteam().box.snapshot().fuelCount() != 0)
            throw new GameTestAssertException("fuel extraction duplicated inventory");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "survival_steam")
    public void emptyHandRetrievesEarnedAshThroughPlayerPipeline(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/1102")).get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
        helper.useBlock(pos, player, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(pos, player, hit);
        var machine = (MachineBlockEntity)helper.getBlockEntity(pos);
        for (int tick=0; tick<1250; tick++)
            MachineBlockEntity.serverTick(helper.getLevel(), absolute, machine.getBlockState(), machine);
        if (machine.survivalSteam().box.snapshot().ashCount() != 1)
            throw new GameTestAssertException("combustion did not earn the ash fixture");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pos, player, hit);
        ItemStack ash = player.getMainHandItem();
        if (ash.getCount() != 1 || !(ash.getItem() instanceof org.gt6modern.neoforge.item.MaterialFormItem)
            || !org.gt6modern.neoforge.item.MaterialFormStacks.material(ash).toString().equals("gt6modern:dark_ashes"))
            throw new GameTestAssertException("real empty-hand pipeline did not retrieve earned ash");
        if (machine.survivalSteam().box.snapshot().ashCount() != 0)
            throw new GameTestAssertException("ash extraction duplicated inventory");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "survival_steam")
    public void playerFuelAndWaterDrivePipeEngineAndCrusherThroughReload(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos boxPos = new BlockPos(2, 1, 3), boilerPos = boxPos.above(), pipePos = boilerPos.above();
        BlockPos enginePos = pipePos.east(), crusherPos = enginePos.east();
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/1102")).get());
        helper.setBlock(boilerPos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/boiler_tank/1202")).get());
        helper.setBlock(pipePos, Gt6Blocks.BRONZE_FLUID_PIPE.get());
        helper.setBlock(enginePos, Gt6Blocks.BRONZE_STEAM_ENGINE.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        helper.setBlock(crusherPos, Gt6Blocks.KINETIC_CRUSHER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var boxBlock = (MachineBlock)helper.getBlockState(boxPos).getBlock();
        var boilerBlock = (MachineBlock)helper.getBlockState(boilerPos).getBlock();
        BlockPos boxAbsolute = helper.absolutePos(boxPos), boilerAbsolute = helper.absolutePos(boilerPos);
        player.setPos(Vec3.atCenterOf(boxAbsolute.north()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 16));
        boxBlock.useItemOn(player.getMainHandItem(), helper.getBlockState(boxPos), level, boxAbsolute, player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(boxAbsolute), Direction.NORTH, boxAbsolute, false));
        if (!player.getMainHandItem().isEmpty()) throw new GameTestAssertException("player coal was not inserted");
        for (int i=0; i<4; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            boilerBlock.useItemOn(player.getMainHandItem(), helper.getBlockState(boilerPos), level, boilerAbsolute, player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(boilerAbsolute), Direction.NORTH, boilerAbsolute, false));
            if (!player.getMainHandItem().is(Items.BUCKET)) throw new GameTestAssertException("water bucket was not consumed");
        }
        var crusher = (CrusherBlockEntity)helper.getBlockEntity(crusherPos);
        ItemStack ore = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:copper_ore")));
        if (!crusher.inventory().insertItem(0, ore, false).isEmpty()) throw new GameTestAssertException("copper ore insertion failed");
        MachineBlockEntity box = (MachineBlockEntity)helper.getBlockEntity(boxPos);
        MachineBlockEntity boiler = (MachineBlockEntity)helper.getBlockEntity(boilerPos);
        for (int i=0; i<20; i++) {
            MachineBlockEntity.serverTick(level, boxAbsolute, box.getBlockState(), box);
            MachineBlockEntity.serverTick(level, boilerAbsolute, boiler.getBlockState(), boiler);
        }
        if (box.survivalSteam().box.snapshot().heat() != 0 || boiler.survivalSteam().boiler.snapshot().steam() != 0)
            throw new GameTestAssertException("unlit box created energy");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        boxBlock.useItemOn(player.getMainHandItem(), box.getBlockState(), level, boxAbsolute, player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(boxAbsolute), Direction.NORTH, boxAbsolute, false));
        var pipe = (BronzeFluidPipeBlockEntity)helper.getBlockEntity(pipePos);
        var engine = (BronzeSteamEngineBlockEntity)helper.getBlockEntity(enginePos);
        // Existing player control: let the boiler accumulate enough pressure before opening
        // the engine. At only 48 L/t its <=12 KU/t cannot sustain the Crusher's 16-KU packets.
        engine.toggleStoppedByPlayer();
        boolean reloaded = false;
        boolean engineStarted = false;
        for (int tick=0; tick<16000; tick++) {
            MachineBlockEntity.serverTick(level, boxAbsolute, box.getBlockState(), box);
            MachineBlockEntity.serverTick(level, boilerAbsolute, boiler.getBlockState(), boiler);
            if (!engineStarted && boiler.survivalSteam().boiler.snapshot().steam() >= 460000) {
                engine.toggleStoppedByPlayer();
                engineStarted = true;
            }
            BronzeFluidPipeBlockEntity.serverTick(level, helper.absolutePos(pipePos), pipe.getBlockState(), pipe);
            BronzeSteamEngineBlockEntity.serverTick(level, helper.absolutePos(enginePos), engine.getBlockState(), engine);
            CrusherBlockEntity.serverTick(level, helper.absolutePos(crusherPos), crusher.getBlockState(), crusher);
            if (tick == 3000) {
                var boxSave = box.saveWithoutMetadata(level.registryAccess());
                var boilerSave = boiler.saveWithoutMetadata(level.registryAccess());
                var expectedBox = box.survivalSteam().box.snapshot();
                var expectedBoiler = boiler.survivalSteam().boiler.snapshot();
                level.removeBlockEntity(boxAbsolute); level.removeBlockEntity(boilerAbsolute);
                box = new MachineBlockEntity(boxAbsolute, helper.getBlockState(boxPos));
                boiler = new MachineBlockEntity(boilerAbsolute, helper.getBlockState(boilerPos));
                box.loadWithComponents(boxSave, level.registryAccess());
                boiler.loadWithComponents(boilerSave, level.registryAccess());
                level.setBlockEntity(box); level.setBlockEntity(boiler);
                if (!expectedBox.equals(box.survivalSteam().box.snapshot()) || !expectedBoiler.equals(boiler.survivalSteam().boiler.snapshot()))
                    throw new GameTestAssertException("combustion/pressure changed on block entity reload");
                reloaded = true;
            }
            ItemStack output = crusher.inventory().getStackInSlot(1);
            if (!output.isEmpty()) {
                if (!reloaded || output.getCount() != 2 || !crusher.inventory().getStackInSlot(0).isEmpty()
                    || !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output.getItem()).toString().equals("gt6modern:copper_crushed"))
                    throw new GameTestAssertException("crusher completion did not conserve ore/output");
                helper.succeed(); return;
            }
        }
        throw new GameTestAssertException("coal/water chain did not complete Crusher: steam=" + boiler.survivalSteam().boiler.snapshot().steam()
            + ", KU=" + engine.engine().storedKineticUnits() + ", engineStarted=" + engineStarted
            + ", engine=" + engine.engine().snapshot() + ", crusher=" + crusher.processingState()
            + ", crusherKU=" + crusher.kineticEnergy().snapshot());
    }
}
