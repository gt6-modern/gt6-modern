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
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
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

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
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

}
