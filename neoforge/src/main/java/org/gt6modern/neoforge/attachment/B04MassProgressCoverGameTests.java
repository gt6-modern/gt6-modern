package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTestHelper;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests;
import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.Host;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04MassProgressCoverGameTests {

    private static final ResourceLocation COVER_ID =
            ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1018");

    private static final Direction[] DIRECTIONS = Direction.values();

    @GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void progressCoverSixFaces(GameTestHelper helper) {
        for (Direction face : Direction.values()) {
            Host h = org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.host(helper, "wirecutter");
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1018"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 1));
            Vec3 hit = Vec3.atCenterOf(h.abs()).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            try {
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, face, hit);
                helper.assertTrue(h.player().getMainHandItem().isEmpty(), "main hand must be empty after cover placement");
                helper.assertTrue(h.machine().attachments().attachment(AttachmentDirections.attachmentSide(face)).isPresent(), "attachment must be present after cover placement");
                org.gt6modern.neoforge.machine.MachineBlockEntity.serverTick(helper.getLevel(), h.abs(), helper.getLevel().getBlockState(h.abs()), h.machine());
                SideAttachment installed = h.machine().attachments().attachment(AttachmentDirections.attachmentSide(face)).orElseThrow();
                helper.assertTrue("1".equals(installed.state().require("signal")), "cover state signal must be 1");
                helper.assertTrue(h.machine().massStorage().wholeCount() == 5, "wholeCount must stay 5");
                helper.assertTrue(h.machine().massStorage().partialUnits() == 0, "partialUnits must stay 0");
                for (Direction probe : Direction.values()) {
                    BlockPos neighbor = h.abs().relative(probe);
                    helper.assertTrue(helper.getLevel().getBestNeighborSignal(neighbor) == (probe == face ? 1 : 0), "best neighbor signal mismatch for " + probe);
                    helper.assertTrue(helper.getLevel().getDirectSignalTo(neighbor) == 0, "direct signal must be 0 for " + probe);
                }
                h.machine().attachments().remove(AttachmentDirections.attachmentSide(face));
            } finally {
                B04MassStorageToolGameTests.cleanup(helper);
            }
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void progressCoverToolsAndPersistence(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        SideAttachmentComponent attachments = h.machine().attachments();

        try {
            // --- Install cover from real item, assert consumed ---
            ItemStack freshCover = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1018")), 1);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, freshCover);
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            helper.assertTrue(h.player().getMainHandItem().isEmpty(), "cover item consumed");

            MachineBlockEntity machine = h.machine();
            MachineBlockEntity.serverTick(helper.getLevel(), h.abs(), helper.getLevel().getBlockState(h.abs()), machine);
            org.gt6modern.core.attachment.SideAttachment att = machine.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow();
            helper.assertTrue(att.state().require("signal").equals("1"), "raw signal 1");
            helper.assertTrue(helper.getLevel().getBestNeighborSignal(h.abs().north()) == 1, "weak 1");
            helper.assertTrue(helper.getLevel().getDirectSignalTo(h.abs().north()) == 0, "direct 0");

            // --- Screwdriver wear 10 -> weak 14 / direct 0 immediately, no new tick ---
            ItemStack beforeScrew = B04MassStorageToolGameTests.tool("screwdriver");
            ItemStack screwCopy = beforeScrew.copy();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, beforeScrew);
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), screwCopy, 10);
            helper.assertTrue(helper.getLevel().getBestNeighborSignal(h.abs().north()) == 14, "screwdriver weak 14");
            helper.assertTrue(helper.getLevel().getDirectSignalTo(h.abs().north()) == 0, "screwdriver direct 0");

            // --- Wirecutter wear 10 -> weak 14 / direct 14 ---
            ItemStack beforeCutter = B04MassStorageToolGameTests.tool("wirecutter");
            ItemStack cutterCopy = beforeCutter.copy();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, beforeCutter);
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), cutterCopy, 10);
            helper.assertTrue(helper.getLevel().getBestNeighborSignal(h.abs().north()) == 14, "wirecutter weak 14");
            helper.assertTrue(helper.getLevel().getDirectSignalTo(h.abs().north()) == 14, "wirecutter direct 14");

            // --- Same world tick preserves flags and 5 whole / 0 partial ---
            MachineBlockEntity.serverTick(helper.getLevel(), h.abs(), helper.getLevel().getBlockState(h.abs()), machine);
            helper.assertTrue(helper.getLevel().getBestNeighborSignal(h.abs().north()) == 14, "weak preserved 14");
            helper.assertTrue(helper.getLevel().getDirectSignalTo(h.abs().north()) == 14, "direct preserved 14");
            helper.assertTrue(machine.massStorage().wholeCount() == 5, "5 whole");
            helper.assertTrue(machine.massStorage().partialUnits() == 0, "0 partial");

            // --- Save/load SAME component, assert raw 1, strong/inverted true, query 14 ---
            net.minecraft.nbt.CompoundTag tag = machine.attachments().savePersistent();
            machine.attachments().loadPersistent(tag);
            org.gt6modern.core.attachment.SideAttachment reloaded = machine.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow();
            helper.assertTrue(reloaded.state().require("signal").equals("1"), "raw signal persisted 1");
            CatalogAttachmentBehavior coverBehavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_scale_progress"));
            helper.assertTrue(coverBehavior.strong(reloaded), "strong still true");
            helper.assertTrue(coverBehavior.inverted(reloaded), "inverted still true");
            helper.assertTrue(helper.getLevel().getBestNeighborSignal(h.abs().north()) == 14, "query persisted 14");

            // === magnifier semantics ===
            org.gt6modern.core.attachment.SideAttachment coverBefore = machine.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow();
            long wholeBefore = machine.massStorage().wholeCount();
            long partialBefore = machine.massStorage().partialUnits();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, B04MassStorageToolGameTests.tool("magnifying_glass"));
            long countBeforeMag = h.player().getMainHandItem().getCount();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            helper.assertTrue(h.player().getMainHandItem().getCount() == countBeforeMag, "magnifying glass must not consume item");
            helper.assertTrue(coverBefore.equals(machine.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow()), "NORTH attachment unchanged");
            helper.assertTrue(machine.massStorage().wholeCount() == wholeBefore && machine.massStorage().wholeCount() == 5, "whole count exact 5");
            helper.assertTrue(machine.massStorage().partialUnits() == partialBefore && machine.massStorage().partialUnits() == 0, "partial units exact 0");

            // --- Monkey wrench: toggles MODE_AUTO_OUTPUT, wear 100, cover unchanged / 5 whole 0 partial ---
            int mask = org.gt6modern.core.machine.storage.MassStorageState.MODE_AUTO_OUTPUT;
            int modeBefore = machine.massStorage().mode();
            ItemStack beforeWrench = B04MassStorageToolGameTests.tool("monkey_wrench");
            ItemStack wrenchCopy = beforeWrench.copy();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, beforeWrench);
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), wrenchCopy, 100);
            helper.assertTrue(machine.massStorage().mode() == (modeBefore ^ mask), "mode toggled");
            helper.assertTrue(machine.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow().state().require("signal").equals("1"), "wrench cover unchanged");
            helper.assertTrue(machine.massStorage().wholeCount() == 5, "wrench 5 whole");
            helper.assertTrue(machine.massStorage().partialUnits() == 0, "wrench 0 partial");
        } finally {
            // === cleanup semantics ===
            h.machine().attachments().remove(org.gt6modern.core.attachment.AttachmentSide.NORTH);
            B04MassStorageToolGameTests.cleanup(helper);
        }

        helper.succeed();
    }

}
