// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;

import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;

import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

import org.gt6modern.core.energy.EnergyPacket;

import org.gt6modern.core.energy.EnergyReception;

import org.gt6modern.core.energy.StarterEnergyTypes;

import java.util.List;

import org.gt6modern.core.machine.BasicProcessingConfig;

import org.gt6modern.neoforge.machine.BasicProcessingInventory;

import org.gt6modern.core.machine.ProcessingTickEvent;

import org.gt6modern.core.recipe.EnergyRequirement;

import org.gt6modern.core.recipe.RecipeFlags;

import org.gt6modern.core.recipe.RecipeId;

import org.gt6modern.core.recipe.RecipeIngredient;

import org.gt6modern.core.recipe.RecipeItemSelector;

import org.gt6modern.core.recipe.UniversalProcessingRecipe;

import org.gt6modern.core.recipe.UniversalRecipeIndex;

import org.gt6modern.core.registry.NamespacedId;

import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MachineSwitchGameTests {

    private static final AttachmentId COVER_ID = AttachmentId.parse("gt6modern:cover_controller_redstone");
    private static final ResourceLocation COVER_ITEM_ID =
            ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1005");

    public B04MachineSwitchGameTests() {
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void ordinaryMachineSixFaces(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        runSixFaces(helper, block, false, null);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void batteryBoxSixFaces(GameTestHelper helper) {
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/battery_box/10080939"))
                .get();
        runSixFaces(helper, block, true, "gt6modern_battery_box");
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void energyConverterSixFaces(GameTestHelper helper) {
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/energy_converter/10040"))
                .get();
        runSixFaces(helper, block, true, "gt6modern_energy_converter");
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void unsupportedHostsRejectSwitch(GameTestHelper helper) {
        MachineCatalogEntry sensorEntry = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> e.family() == MachineFamily.SENSOR)
                .findFirst()
                .orElseThrow();
        Block sensor = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(sensorEntry.id().namespace(), sensorEntry.id().path()))
                .get();
        Block[] hosts = new Block[] {
                Gt6Blocks.BRASS_ITEM_PIPE.get(),
                Gt6Blocks.BRONZE_FLUID_PIPE.get(),
                sensor
        };
        for (int i = 0; i < hosts.length; i++) {
            BlockPos host = new BlockPos(3, 3, 3);
            Direction dir = Direction.NORTH;
            BlockPos absHost = helper.absolutePos(host);
            for (Direction d : Direction.values()) {
                helper.setBlock(host.relative(d), Blocks.AIR);
            }
            helper.setBlock(host, hosts[i]);
            ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(absHost.getX() + 2, absHost.getY(), absHost.getZ());
            ItemStack stack = new ItemStack(
                    Gt6Items.catalogStandaloneItems().get(COVER_ITEM_ID).get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                    new BlockHitResult(
                            Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5),
                            dir, absHost, false));
            helper.assertTrue(stack.getCount() == 1, "unsupported host must not consume cover item");
            SideAttachmentHost hostAttach = (SideAttachmentHost) helper.getBlockEntity(host);
            for (Direction d : Direction.values()) {
                AttachmentSide side = AttachmentSide.parse(d.getName());
                helper.assertTrue(hostAttach.attachments().attachment(side).isEmpty(),
                        "unsupported host face must have no attachment");
            }
            helper.setBlock(host, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void runSixFaces(GameTestHelper helper, Block block, boolean isStorage, String storageKey) {
        BlockPos host = new BlockPos(3, 3, 3);
        BlockPos absHost = helper.absolutePos(host);
        for (Direction d : Direction.values()) {
            helper.setBlock(host.relative(d), Blocks.AIR);
        }
        helper.setBlock(host, block);

        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(absHost.getX() + 2, absHost.getY(), absHost.getZ());

        SideAttachmentHost hostAttach = (SideAttachmentHost) helper.getBlockEntity(host);

        for (Direction dir : Direction.values()) {
            AttachmentSide side = AttachmentSide.parse(dir.getName());

            ItemStack stack = new ItemStack(Gt6Items.catalogStandaloneItems().get(COVER_ITEM_ID).get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                    new BlockHitResult(
                            Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5),
                            dir, absHost, false));
            helper.assertTrue(stack.getCount() == 0, "install must consume the cover item");
            for (Direction d : Direction.values()) {
                AttachmentSide s = AttachmentSide.parse(d.getName());
                boolean present = hostAttach.attachments().attachment(s).isPresent();
                if (d == dir) {
                    helper.assertTrue(present, "active face must have the cover attached");
                    helper.assertTrue(hostAttach.attachments().attachment(s).get().id().equals(COVER_ID),
                            "active face attachment must be the 1005 cover");
                } else {
                    helper.assertTrue(!present, "inactive face must have no attachment");
                }
            }

            helper.assertTrue(!machineOn(helper, host, isStorage, storageKey), "default machine must be OFF");

            helper.setBlock(host.relative(dir), Blocks.REDSTONE_BLOCK);
            helper.assertTrue(machineOn(helper, host, isStorage, storageKey),
                    "redstone on active neighbor must power the machine ON");

            helper.setBlock(host.relative(dir), Blocks.AIR);
            helper.setBlock(host.relative(dir.getOpposite()), Blocks.REDSTONE_BLOCK);
            helper.assertTrue(!machineOn(helper, host, isStorage, storageKey),
                    "redstone on opposite neighbor must leave the machine OFF");

            helper.setBlock(host.relative(dir.getOpposite()), Blocks.AIR);
// --- 1) Genuine screwdriver: first click -> inverted "1", machine ON, damage 5010; second click -> "0", OFF, damage 5020
{
    ItemStack screwdriver = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_screwdriver")));
    ToolItemStateAdapter.write(screwdriver, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
    player.setItemInHand(InteractionHand.MAIN_HAND, screwdriver);
    player.gameMode.useItemOn(player, helper.getLevel(), screwdriver, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5), dir, absHost, false));
    String invAfterFirst = hostAttach.attachments().attachment(side).orElseThrow().configuration().require("inverted");
    helper.assertTrue("1".equals(invAfterFirst), "first screwdriver click must set inverted=1, was " + invAfterFirst);
    helper.assertTrue(machineOn(helper, host, isStorage, storageKey), "machine must report ON after first screwdriver click");
    long dmgAfterFirst = ToolItemStateAdapter.read(screwdriver).orElseThrow().damage();
    helper.assertTrue(dmgAfterFirst == 5010L, "tool damage must be 5010 after first click, was " + dmgAfterFirst);

    player.gameMode.useItemOn(player, helper.getLevel(), screwdriver, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5), dir, absHost, false));
    String invAfterSecond = hostAttach.attachments().attachment(side).orElseThrow().configuration().require("inverted");
    helper.assertTrue("0".equals(invAfterSecond), "second screwdriver click must set inverted=0, was " + invAfterSecond);
    helper.assertTrue(!machineOn(helper, host, isStorage, storageKey), "machine must report OFF after second screwdriver click");
    long dmgAfterSecond = ToolItemStateAdapter.read(screwdriver).orElseThrow().damage();
    helper.assertTrue(dmgAfterSecond == 5020L, "tool damage must be 5020 after second click, was " + dmgAfterSecond);
}

// --- 2a) Plain STICK must be rejected: inverted stays "0", machine OFF
{
    ItemStack stick = new ItemStack(Items.STICK);
    player.setItemInHand(InteractionHand.MAIN_HAND, stick);
    player.gameMode.useItemOn(player, helper.getLevel(), stick, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5), dir, absHost, false));
    String invAfterStick = hostAttach.attachments().attachment(side).orElseThrow().configuration().require("inverted");
    helper.assertTrue("0".equals(invAfterStick), "STICK must not toggle inverted, expected 0 but was " + invAfterStick);
    helper.assertTrue(!machineOn(helper, host, isStorage, storageKey), "machine must stay OFF after STICK use");
}

// --- 2b) Broken (fully damaged) screwdriver: accepted item but no toggle, damage stays max 100000
{
    ItemStack brokenScrewdriver = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_screwdriver")));
    ToolItemStateAdapter.write(brokenScrewdriver, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100000, 100000, 0, 0, 0, "default"));
    player.setItemInHand(InteractionHand.MAIN_HAND, brokenScrewdriver);
    player.gameMode.useItemOn(player, helper.getLevel(), brokenScrewdriver, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5), dir, absHost, false));
    String invAfterBroken = hostAttach.attachments().attachment(side).orElseThrow().configuration().require("inverted");
    helper.assertTrue("0".equals(invAfterBroken), "broken screwdriver must not toggle inverted, expected 0 but was " + invAfterBroken);
    helper.assertTrue(!machineOn(helper, host, isStorage, storageKey), "machine must stay OFF after broken screwdriver use");
    long brokenDamage = ToolItemStateAdapter.read(brokenScrewdriver).orElseThrow().damage();
    helper.assertTrue(brokenDamage == 100000L, "broken screwdriver damage must stay 100000, was " + brokenDamage);
}

// --- 3) Save normal-OFF snapshot BEFORE modifying the world, then redstone power forces actual ON,
//        and loading the snapshot while still powered must NOT resurrect the stale OFF value.
{
    var be = helper.getBlockEntity(host);
    String coverIdBefore = hostAttach.attachments().attachment(side).orElseThrow().id().toString();

    // Snapshot the current normal (inverted="0", OFF) state while the world is still unpowered.
    CompoundTag offSnapshot = be.saveWithFullMetadata(helper.getLevel().registryAccess());

    // Now place real redstone power and assert the machine is actually ON.
    helper.setBlock(host.relative(dir), Blocks.REDSTONE_BLOCK);
    helper.assertTrue(machineOn(helper, host, isStorage, storageKey), "machine must report ON with adjacent redstone block power");

    // SAME block entity: load the stale OFF snapshot while world is STILL powered.
    be.loadWithComponents(offSnapshot, helper.getLevel().registryAccess());

    helper.assertTrue(machineOn(helper, host, isStorage, storageKey), "actual machine state must remain ON after loading stale OFF snapshot while powered");
    String invAfterLoad = hostAttach.attachments().attachment(side).orElseThrow().configuration().require("inverted");
    helper.assertTrue("0".equals(invAfterLoad), "configuration must remain inverted=0 after snapshot load, was " + invAfterLoad);
    String coverIdAfter = hostAttach.attachments().attachment(side).orElseThrow().id().toString();
    helper.assertTrue(coverIdBefore.equals(coverIdAfter), "installed cover id must be unchanged across load: before=" + coverIdBefore + " after=" + coverIdAfter);

    // Clear the power; the machine must fall back to actual OFF so the existing removal logic can run.
    helper.setBlock(host.relative(dir), Blocks.AIR);
    helper.assertTrue(!machineOn(helper, host, isStorage, storageKey), "machine must report OFF after redstone power removed");
}
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            SideAttachmentInteractions.useWithoutItem(helper.getLevel(), absHost, player,
                    new BlockHitResult(
                            Vec3.atCenterOf(absHost).add(dir.getStepX() * 0.5, dir.getStepY() * 0.5, dir.getStepZ() * 0.5),
                            dir, absHost, false));
            player.setShiftKeyDown(false);
            for (Direction d : Direction.values()) {
                AttachmentSide s = AttachmentSide.parse(d.getName());
                helper.assertTrue(hostAttach.attachments().attachment(s).isEmpty(),
                        "removal must clear each face attachment");
            }
            helper.assertTrue(machineOn(helper, host, isStorage, storageKey),
                    "removal of the cover must leave the machine ON");
        }
        helper.succeed();
    }

    private static boolean machineOn(GameTestHelper helper, BlockPos host, boolean isStorage, String storageKey) {
        var be = helper.getBlockEntity(host);
        if (isStorage) {
            var saved = be.saveWithFullMetadata(helper.getLevel().registryAccess());
            return !saved.getCompound(storageKey).getBoolean("stopped");
        }
        return ((MachineBlockEntity) be).basicProcessing().machineOn();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void batteryBoxRejectsForeignControlPayload(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/battery_box/10080939"))
                .get());
        for (Direction dir : Direction.values()) {
            helper.setBlock(pos.relative(dir), Blocks.AIR);
        }
        org.gt6modern.neoforge.machine.BatteryBoxBlockEntity box =
                (org.gt6modern.neoforge.machine.BatteryBoxBlockEntity) helper.getBlockEntity(pos);

        CompoundTag clean = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_battery_box"),
                "installing cover 1005 must stop the battery box");
        CompoundTag withSwitch = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        for (boolean missing : new boolean[] {false, true}) {
            box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);

            CompoundTag bad = withSwitch.copy();
            if (missing) {
                bad.remove("gt6modern_battery_box");
            } else {
                bad.getCompound("gt6modern_battery_box").putInt("schema_version", 999);
            }
            box.loadWithComponents(bad, helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);

            helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).isEmpty(),
                    "foreign control payload must not install cover 1005 (missing=" + missing + ")");
            helper.assertTrue(machineOn(helper, pos, true, "gt6modern_battery_box"),
                    "battery box must stay ON after foreign control payload (missing=" + missing + ")");
        }

        box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());

        CompoundTag badWithout = clean.copy();
        badWithout.remove("gt6modern_battery_box");
        box.loadWithComponents(badWithout, helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);

        helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).orElseThrow().id().equals(COVER_ID),
                "legitimate cover 1005 must survive a payload missing the battery root key");
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_battery_box"),
                "legitimate cover 1005 must keep the battery box stopped");

        helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(machineOn(helper, pos, true, "gt6modern_battery_box"),
                "redstone signal from above must switch the battery box ON");

        helper.setBlock(pos.above(), Blocks.AIR);
        org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_battery_box"),
                "removing the redstone signal must switch the battery box OFF");

        helper.succeed();
    }



    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void converterRejectsForeignControlPayload(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/energy_converter/10040"))
                .get());
        for (Direction dir : Direction.values()) {
            helper.setBlock(pos.relative(dir), Blocks.AIR);
        }
        org.gt6modern.neoforge.machine.EnergyConverterBlockEntity box =
                (org.gt6modern.neoforge.machine.EnergyConverterBlockEntity) helper.getBlockEntity(pos);

        CompoundTag clean = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_energy_converter"),
                "installing cover 1005 must stop the converter");
        CompoundTag withSwitch = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        for (boolean missing : new boolean[] {false, true}) {
            box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);

            CompoundTag bad = withSwitch.copy();
            if (missing) {
                bad.remove("gt6modern_energy_converter");
            } else {
                bad.getCompound("gt6modern_energy_converter").putInt("schema_version", 999);
            }
            box.loadWithComponents(bad, helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);

            helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).isEmpty(),
                    "foreign control payload must not install cover 1005 (missing=" + missing + ")");
            helper.assertTrue(machineOn(helper, pos, true, "gt6modern_energy_converter"),
                    "converter must stay ON after foreign control payload (missing=" + missing + ")");
        }

        box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());

        CompoundTag badWithout = clean.copy();
        badWithout.remove("gt6modern_energy_converter");
        box.loadWithComponents(badWithout, helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);

        helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).orElseThrow().id().equals(COVER_ID),
                "legitimate cover 1005 must survive a payload missing the converter root key");
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_energy_converter"),
                "legitimate cover 1005 must keep the converter stopped");

        helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(machineOn(helper, pos, true, "gt6modern_energy_converter"),
                "redstone signal from above must switch the converter ON");

        helper.setBlock(pos.above(), Blocks.AIR);
        org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(!machineOn(helper, pos, true, "gt6modern_energy_converter"),
                "removing the redstone signal must switch the converter OFF");

        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void ordinaryMachineRejectsForeignControlPayload(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        helper.setBlock(pos, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get());
        for (Direction dir : Direction.values()) {
            helper.setBlock(pos.relative(dir), Blocks.AIR);
        }
        org.gt6modern.neoforge.machine.MachineBlockEntity box =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) helper.getBlockEntity(pos);

        CompoundTag clean = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        helper.assertTrue(!machineOn(helper, pos, false, null),
                "installing cover 1005 must stop the ordinary machine");
        CompoundTag withSwitch = box.saveWithFullMetadata(helper.getLevel().registryAccess());

        for (boolean missing : new boolean[] {false, true}) {
            box.attachments().remove(AttachmentSide.UP);
            box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);
            helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).isEmpty(),
                    "clean reset must leave no cover 1005 before bad payload (missing=" + missing + ")");
            helper.assertTrue(machineOn(helper, pos, false, null),
                    "ordinary machine must be ON after clean reset (missing=" + missing + ")");

            CompoundTag bad = withSwitch.copy();
            if (missing) {
                bad.getCompound("gt6modern_machine").remove("basic_processing");
            } else {
                bad.getCompound("gt6modern_machine").getCompound("basic_processing").putInt("schema_version", 999);
            }
            box.loadWithComponents(bad, helper.getLevel().registryAccess());
            box.onLoad();
            org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                    helper.absolutePos(pos), box.getBlockState(), box);

            helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).isEmpty(),
                    "foreign control payload must not install cover 1005 (missing=" + missing + ")");
            helper.assertTrue(machineOn(helper, pos, false, null),
                    "ordinary machine must stay ON after foreign control payload (missing=" + missing + ")");
        }

        box.loadWithComponents(clean.copy(), helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        box.attachments().install(AttachmentSide.UP, Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());

        CompoundTag badWithout = clean.copy();
        badWithout.getCompound("gt6modern_machine").remove("basic_processing");
        box.loadWithComponents(badWithout, helper.getLevel().registryAccess());
        box.onLoad();
        org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);

        helper.assertTrue(box.attachments().attachment(AttachmentSide.UP).orElseThrow().id().equals(COVER_ID),
                "legitimate cover 1005 must survive a payload missing the basic processing component");
        helper.assertTrue(!machineOn(helper, pos, false, null),
                "legitimate cover 1005 must keep the ordinary machine stopped");

        helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(machineOn(helper, pos, false, null),
                "redstone signal from above must switch the ordinary machine ON");

        helper.setBlock(pos.above(), Blocks.AIR);
        org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(),
                helper.absolutePos(pos), box.getBlockState(), box);
        helper.assertTrue(!machineOn(helper, pos, false, null),
                "removing the redstone signal must switch the ordinary machine OFF");

        helper.succeed();
    }


    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void machineSwitchPreservesDistinctEnergyEndpointSemantics(GameTestHelper helper) {
        BlockPos boxRel = new BlockPos(2, 1, 3);
        BlockPos converterRel = new BlockPos(4, 1, 3);

        helper.setBlock(boxRel, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/battery_box/10080939")).get().defaultBlockState());
        helper.setBlock(converterRel, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/10040")).get().defaultBlockState());
        helper.setBlock(boxRel.north(), Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/battery_box/14000")).get().defaultBlockState());
        helper.setBlock(converterRel.north(), Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/battery_box/14000")).get().defaultBlockState());

        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxRel);
        PassiveBatteryBlockEntity boxSink = (PassiveBatteryBlockEntity) helper.getBlockEntity(boxRel.north());
        EnergyConverterBlockEntity converter = (EnergyConverterBlockEntity) helper.getBlockEntity(converterRel);
        PassiveBatteryBlockEntity converterSink = (PassiveBatteryBlockEntity) helper.getBlockEntity(converterRel.north());

        ItemStack battery = new ItemStack(Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/battery_box/14010")).get());
        ItemStack remainder = box.itemHandler(null).insertItem(0, battery, false);
        helper.assertTrue(remainder.isEmpty(), "the EU battery did not fit the box slot");

        // Capture cached SOUTH receiving handlers BEFORE 1005 installation.
        var boxInput = box.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(boxInput != null, "the box exposed no cached SOUTH handler");
        var rear = converter.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(rear != null, "the converter exposed no cached rear handler");

        // Seed box 4096 energy / converter 32 storage via own saved NBT roundtrip
        // preserving all other fields (stopped stays false).
        CompoundTag boxSaved = box.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag boxRoot = boxSaved.getCompound("gt6modern_battery_box");
        helper.assertTrue(!boxRoot.isEmpty(), "the battery box saved payload was empty");
        boxRoot.putLong("energy", 4096L);
        box.loadWithComponents(boxSaved, helper.getLevel().registryAccess());

        CompoundTag converterSaved = converter.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag converterRoot = converterSaved.getCompound("gt6modern_energy_converter");
        helper.assertTrue(!converterRoot.isEmpty(), "the converter saved payload was empty");
        converterRoot.putLong("storage", 32L);
        converter.loadWithComponents(converterSaved, helper.getLevel().registryAccess());

        // Both physical UP neighbors must start AIR, then install real 1005 attachments.
        helper.setBlock(boxRel.above(), Blocks.AIR.defaultBlockState());
        helper.setBlock(converterRel.above(), Blocks.AIR.defaultBlockState());
        box.attachments().install(AttachmentSide.UP,
            Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        converter.attachments().install(AttachmentSide.UP,
            Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());

        // OFF: box tick must not emit; sink and totalEmitted unchanged.
        long boxSinkBeforeOff = boxSink.energyStored();
        long boxEmittedBeforeOff = box.totalEmittedUnits();
        BatteryBoxBlockEntity.serverTick(helper.getLevel(), box.getBlockPos(), box.getBlockState(), box);
        helper.assertTrue(boxSink.energyStored() == boxSinkBeforeOff,
            "box emitted while stopped");
        helper.assertTrue(box.totalEmittedUnits() == boxEmittedBeforeOff,
            "box totalEmitted changed while stopped");

        // Cached box input simulate 8 EU accepted=1, no mutation.
        CompoundTag boxBeforeProbe = box.saveWithFullMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_battery_box").copy();
        EnergyReception boxProbe = boxInput.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1), true);
        helper.assertTrue(boxProbe.acceptedPackets() == 1, "the box rejected a simulated intake");
        helper.assertTrue(box.saveWithFullMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_battery_box").equals(boxBeforeProbe),
            "a simulated box intake mutated the box payload");

        // Cached box input execute 8 EU accepted=1; box energy +8 while OFF (tick-initialized budget).
        long boxEnergyBeforeExecute = box.energyStored();
        EnergyReception boxExec = boxInput.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1), false);
        helper.assertTrue(boxExec.acceptedPackets() == 1, "the box rejected a live intake");
        helper.assertTrue(box.energyStored() == boxEnergyBeforeExecute + 8L,
            "the box stored " + box.energyStored() + " after a live intake");

        // Converter while OFF rejects cached rear simulate/execute 32 EU; storage 32 unchanged.
        CompoundTag converterBeforeProbe = converter.saveWithFullMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_energy_converter").copy();
        long converterStorageBeforeProbe = converter.storageEnergy();
        EnergyReception rearProbe = rear.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32L, 1), true);
        helper.assertTrue(rearProbe.acceptedPackets() == 0,
            "the converter accepted a simulated intake while stopped");
        helper.assertTrue(converter.saveWithFullMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_energy_converter").equals(converterBeforeProbe),
            "a simulated converter intake mutated the converter payload");
        EnergyReception rearExec = rear.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32L, 1), false);
        helper.assertTrue(rearExec.acceptedPackets() == 0,
            "the converter accepted a live intake while stopped");
        helper.assertTrue(converter.storageEnergy() == converterStorageBeforeProbe,
            "the converter storage changed after a rejected intake while stopped");

        // Converter while OFF tick still emits 32 into actual sink and storage 0, totalEmitted +32.
        long converterSinkBeforeOff = converterSink.energyStored();
        long converterEmittedBeforeOff = converter.totalEmittedUnits();
        EnergyConverterBlockEntity.serverTick(helper.getLevel(), converter.getBlockPos(), converter.getBlockState(), converter);
        helper.assertTrue(converterSink.energyStored() - converterSinkBeforeOff == 32L,
            "the converter emitted "
                + (converterSink.energyStored() - converterSinkBeforeOff) + " instead of 32 while stopped");
        helper.assertTrue(converter.totalEmittedUnits() - converterEmittedBeforeOff == 32L,
            "the converter totalEmitted delta was "
                + (converter.totalEmittedUnits() - converterEmittedBeforeOff) + " while stopped");
        helper.assertTrue(converter.storageEnergy() == 0L,
            "the converter kept " + converter.storageEnergy() + " while stopped");

        // REDSTONE_BLOCK above both -> actual neighbor callbacks ON.
        helper.setBlock(boxRel.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.setBlock(converterRel.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());

        // One box tick moves one 8 EU packet from box to actual sink and totalEmitted +8.
        long boxSinkBeforeOn = boxSink.energyStored();
        long boxEnergyBeforeOn = box.energyStored();
        long boxEmittedBeforeOn = box.totalEmittedUnits();
        BatteryBoxBlockEntity.serverTick(helper.getLevel(), box.getBlockPos(), box.getBlockState(), box);
        helper.assertTrue(boxEnergyBeforeOn - box.energyStored() == 8L,
            "the box deducted " + (boxEnergyBeforeOn - box.energyStored()) + " instead of 8");
        helper.assertTrue(boxSink.energyStored() - boxSinkBeforeOn == 8L,
            "the box emitted " + (boxSink.energyStored() - boxSinkBeforeOn) + " instead of 8");
        helper.assertTrue(box.totalEmittedUnits() - boxEmittedBeforeOn == 8L,
            "the box totalEmitted delta was " + (box.totalEmittedUnits() - boxEmittedBeforeOn));

        // Converter cached receive 32 succeeds once ON.
        long converterStorageBeforeOn = converter.storageEnergy();
        EnergyReception rearOn = rear.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32L, 1), false);
        helper.assertTrue(rearOn.acceptedPackets() == 1,
            "the converter rejected a live intake while running");
        helper.assertTrue(converter.storageEnergy() == converterStorageBeforeOn + 32L,
            "the converter stored " + converter.storageEnergy() + " after a live intake while running");

        // Clear UP power -> OFF, then tick still flushes the 32 stored to sink despite OFF.
        helper.setBlock(converterRel.above(), Blocks.AIR.defaultBlockState());
        long converterSinkBeforeFlush = converterSink.energyStored();
        long converterEmittedBeforeFlush = converter.totalEmittedUnits();
        EnergyConverterBlockEntity.serverTick(helper.getLevel(), converter.getBlockPos(), converter.getBlockState(), converter);
        helper.assertTrue(converterSink.energyStored() - converterSinkBeforeFlush == 32L,
            "the converter emitted "
                + (converterSink.energyStored() - converterSinkBeforeFlush) + " instead of 32 after power off");
        helper.assertTrue(converter.totalEmittedUnits() - converterEmittedBeforeFlush == 32L,
            "the converter totalEmitted delta was "
                + (converter.totalEmittedUnits() - converterEmittedBeforeFlush) + " after power off");
        helper.assertTrue(converter.storageEnergy() == 0L,
            "the converter kept " + converter.storageEnergy() + " after power off");

        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 100)
    public static void machineSwitchControlsRealProcessingRuntime(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        BlockPos pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, block);
        helper.setBlock(pos.above(), Blocks.AIR);

        MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(pos);
        helper.assertTrue(machine != null, "expected MachineBlockEntity at test position");

        var runtime = machine.basicProcessing();
        helper.assertTrue(runtime != null, "expected basic processing runtime");

        var cached = machine.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(cached.receive(
                        new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36L, 1), false).storedUnits() == 36L,
                "expected cached native handler to store 36 units after seed execution");
        helper.assertTrue(cached.receive(
                        new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36L, 1), true).acceptedPackets() == 1L,
                "expected cached native handler to accept 1 KU before controller install");

        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK, 1));

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        UniversalProcessingRecipe recipe = new UniversalProcessingRecipe(
                RecipeId.gt6Modern("b04/machine_switch_runtime"), config.recipeMapId(),
                List.of(new RecipeIngredient(new RecipeItemSelector.Item(
                        NamespacedId.parse(net.minecraft.core.registries.BuiltInRegistries.ITEM
                                .getKey(Items.STICK).toString()), java.util.Map.of()), 1, false)),
                List.of(adapter.toRecipeInput(new ItemStack(Items.PAPER), helper.getLevel().registryAccess())
                        .orElseThrow()),
                List.of(10000), List.of(), List.of(), 2,
                new EnergyRequirement(config.acceptedEnergyType(), 4L), 0,
                new RecipeFlags(false, true, true));
        UniversalRecipeIndex index = new UniversalRecipeIndex(List.of(recipe));

        machine.attachments().install(AttachmentSide.UP,
                Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());

        helper.assertTrue(!runtime.machineOn(), "machine must be OFF after installing 1005 controller with no redstone signal");

        helper.assertTrue(cached.receive(
                        new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36L, 1), true).acceptedPackets() == 0L,
                "cached native handler must reject KU simulate while 1005 controller blocks processing");
        helper.assertTrue(cached.receive(
                        new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36L, 1), false).acceptedPackets() == 0L,
                "cached native handler must reject KU execution while 1005 controller blocks processing");
        helper.assertTrue(runtime.energyBuffer().storedUnits() == 36L,
                "stored energy must remain 36 while 1005 controller blocks processing");

        ProcessingTickEvent offTick = runtime.tick(index, helper.getLevel().registryAccess()).event();
        helper.assertTrue(offTick == ProcessingTickEvent.IDLE,
                "runtime must stay IDLE while 1005 controller keeps machine OFF");
        helper.assertTrue(runtime.inventory().getStackInSlot(0).getCount() == 1
                        && runtime.inventory().getStackInSlot(0).is(Items.STICK),
                "input STICK must remain untouched while machine is OFF");

        helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(runtime.machineOn(), "machine must be ON when REDSTONE_BLOCK powers the 1005 controller");

        ProcessingTickEvent progressedTick = runtime.tick(index, helper.getLevel().registryAccess()).event();
        helper.assertTrue(progressedTick == ProcessingTickEvent.PROGRESSED,
                "runtime must PROGRESS when 1005 controller powers machine ON");
        helper.assertTrue(runtime.energyBuffer().storedUnits() == 32L,
                "stored energy must drop to 32 after first powered progress");
        helper.assertTrue(runtime.inventory().getStackInSlot(0).isEmpty(),
                "input slot must be empty after consuming the STICK");

        helper.setBlock(pos.above(), Blocks.AIR);
        helper.assertTrue(!runtime.machineOn(), "machine must return OFF once redstone power removed");

        ProcessingTickEvent completedTick = runtime.tick(index, helper.getLevel().registryAccess()).event();
        helper.assertTrue(completedTick == ProcessingTickEvent.COMPLETED,
                "in-flight recipe must COMPLETE while OFF because residual stored energy finishes prior work");
        helper.assertTrue(runtime.energyBuffer().storedUnits() == 28L,
                "stored energy must drop to 28 after completion");
        ItemStack produced = runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START);
        helper.assertTrue(produced.is(Items.PAPER) && produced.getCount() == 1,
                "output slot must hold exactly one PAPER after completion");

        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK, 1));
        ProcessingTickEvent idleTick = runtime.tick(index, helper.getLevel().registryAccess()).event();
        helper.assertTrue(idleTick == ProcessingTickEvent.IDLE,
                "runtime must stay IDLE while OFF even with fresh input available");
        helper.assertTrue(runtime.inventory().getStackInSlot(0).getCount() == 1
                        && runtime.inventory().getStackInSlot(0).is(Items.STICK),
                "new input STICK must not be consumed while 1005 controller keeps machine OFF");
        ItemStack stillProduced = runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START);
        helper.assertTrue(stillProduced.is(Items.PAPER) && stillProduced.getCount() == 1,
                "existing output PAPER must be preserved while machine is OFF");
        helper.assertTrue(runtime.energyBuffer().storedUnits() == 28L,
                "stored energy must remain 28 while machine stays OFF");

        helper.succeed();
    }


    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 200)
    public static void machineSwitchRemovalOrdersAgainstSurvivorAndCoverController(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/basic_processing/20021"))
                .get());
        helper.setBlock(pos.west(), Blocks.AIR);
        helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);

        MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(pos);
        machine.attachments().install(AttachmentSide.WEST,
                Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        machine.attachments().install(AttachmentSide.EAST,
                Gt6Attachments.REGISTRY.require(COVER_ID).defaultAttachment());
        helper.assertTrue(machine.basicProcessing().machineOn(), "EAST switch installed last must command ON");

        machine.attachments().remove(AttachmentSide.EAST);
        helper.assertTrue(machine.basicProcessing().machineOn(), "removal must force ON immediately");

        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> helper.assertTrue(!machine.basicProcessing().machineOn(), "surviving WEST (signal 0) must command OFF"))
            .thenExecute(() -> machine.attachments().remove(AttachmentSide.WEST))
            .thenExecute(() -> helper.assertTrue(machine.basicProcessing().machineOn(), "removing last switch must force ON immediately"))
            .thenIdle(1)
            .thenExecute(() -> helper.assertTrue(machine.basicProcessing().machineOn(), "no switch left, must stay ON"))
            .thenExecute(() -> machine.basicProcessing().setMachineOn(false))
            .thenExecute(() -> machine.attachments().install(AttachmentSide.UP, Gt6Attachments.COVER_CONTROLLER.defaultAttachment()))
            .thenExecute(() -> machine.attachments().remove(AttachmentSide.UP))
            .thenExecute(() -> helper.assertTrue(!machine.basicProcessing().machineOn(), "cover controller must not force ON immediately"))
            .thenIdle(1)
            .thenExecute(() -> helper.assertTrue(!machine.basicProcessing().machineOn(), "cover controller must still not force ON after idle"))
            .thenSucceed();
    }

}
