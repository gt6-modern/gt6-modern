// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.attachment.covers.ResourceFilterMode;
import org.gt6modern.neoforge.attachment.Gt6Attachments;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassControllerCoverUseGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerFilterInitialSampleAndRepeatPreserveInventory(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH attachment changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(snapshotW),
                "WEST attachment changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST attachment changed after non-edge offhand click");
            SideAttachment filterW0 = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            B04MassStorageToolGameTests.require(
                filterW0.id().equals(snapshotW.id()),
                "WEST id changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                !Gt6Attachments.ITEM_FILTER.filterId(filterW0).isPresent(),
                "WEST filter must remain empty after non-edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after non-edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after non-edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after non-edge offhand click");

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            // 4. Repeat edge click with same registry id but differing components must not overwrite WEST.
            SideAttachment westConfigured = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();

            ItemStack offIron2 = new ItemStack(Items.IRON_INGOT, 7);
            offIron2.set(DataComponents.CUSTOM_NAME, Component.literal("sample two"));
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron2.copy());
            ItemStack offSnap2 = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westConfigured),
                "WEST changed after repeated edge click with same-id different component");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap2),
                "Off hand changed after repeated edge click with same-id different component");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after repeated edge click with same-id different component");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            ItemStack offDiamond = new ItemStack(Items.DIAMOND, 4);
            offDiamond.set(DataComponents.CUSTOM_NAME, Component.literal("sample diamond"));
            h.player().setItemInHand(InteractionHand.OFF_HAND, offDiamond.copy());
            ItemStack offSnap3 = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westConfigured),
                "WEST changed after repeated edge click with different registry id");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap3),
                "Off hand changed after repeated edge click with different registry id");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after repeated edge click with different registry id");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            // 5. Empty both hands, mainhand center and edge clicks must not change attachments or mass.
            h.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            h.player().setShiftKeyDown(false);

            SideAttachment beforeEmptyN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment beforeEmptyW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment beforeEmptyE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            int beforeEmptyMode = h.machine().massStorage().mode();
            long beforeEmptyWhole = h.machine().massStorage().wholeCount();
            long beforeEmptyPartial = h.machine().massStorage().partialUnits();
            ItemStack beforeEmptyFilter = h.machine().massStorage().filterStack().copy();

            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(beforeEmptyN),
                "NORTH changed after empty-hand center click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(beforeEmptyW),
                "WEST changed after empty-hand center click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(beforeEmptyE),
                "EAST changed after empty-hand center click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == beforeEmptyMode,
                "Mass mode changed after empty-hand center click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == beforeEmptyWhole,
                "Mass whole changed after empty-hand center click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == beforeEmptyPartial,
                "Mass partial changed after empty-hand center click");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), beforeEmptyFilter),
                "Mass filter changed after empty-hand center click");

            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, northEdge);
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(beforeEmptyN),
                "NORTH changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(beforeEmptyW),
                "WEST changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(beforeEmptyE),
                "EAST changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == beforeEmptyMode,
                "Mass mode changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == beforeEmptyWhole,
                "Mass whole changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == beforeEmptyPartial,
                "Mass partial changed after empty-hand edge click");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), beforeEmptyFilter),
                "Mass filter changed after empty-hand edge click");

        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerFilterToolsPayExactWorkAndPreserveHost(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            String[] toolSuffixes = {"screwdriver","screwdriver","magnifying_glass","softhammer","softhammer","magnifying_glass"};
            long[] expectedWear = {10L,10L,1L,100L,100L,1L};
            for (int step = 0; step < toolSuffixes.length; step++) {
                ItemStack tool = B04MassStorageToolGameTests.tool(toolSuffixes[step]);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, tool);
                ItemStack beforeTool = h.player().getMainHandItem().copy();
                SideAttachment beforeCover = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, northEdge);
                B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeTool, expectedWear[step]);
                SideAttachment afterCover = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                ResourceFilterMode expectedMode = (step == 0) ? ResourceFilterMode.BLACKLIST : ResourceFilterMode.WHITELIST;
                B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(afterCover) == expectedMode, "step " + step + " mode");
                Optional<NamespacedId> expectedFilterId = (step <= 2) ? Optional.of(ironId) : Optional.empty();
                B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(afterCover).equals(expectedFilterId), "step " + step + " filterId");
                if (step == 2 || step == 4 || step == 5) {
                    B04MassStorageToolGameTests.require(afterCover.equals(beforeCover), "step " + step + " west unchanged");
                }
                B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "controller unchanged");
                B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE), "shutter unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == massMode0, "mode unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == massWhole0, "whole unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == massPartial0, "partial unchanged");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "filter unchanged");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getOffhandItem(), offSnap), "offhand unchanged");
            }
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerShutterToolsAndBlockedTargetsPreserveHost(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            // ===== PHASE 1: right-edge (EAST) tool sequence =====
            Vec3 rightEdge = new Vec3(h.abs().getX() + 0.9, h.abs().getY() + 0.5, h.abs().getZ());
            
            B04MassStorageToolGameTests.require(
                Gt6Attachments.SHUTTER.mode(h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow())
                    == org.gt6modern.core.attachment.covers.ShutterMode.NORMAL,
                "EAST shutter initially NORMAL");
            
            String[] triSuffixes = { "screwdriver", "screwdriver", "magnifying_glass" };
            long[] triWear = { 10L, 10L, 1L };
            org.gt6modern.core.attachment.covers.ShutterMode[] triExpected = {
                org.gt6modern.core.attachment.covers.ShutterMode.INVERTED,
                org.gt6modern.core.attachment.covers.ShutterMode.NORMAL,
                org.gt6modern.core.attachment.covers.ShutterMode.NORMAL
            };
            for (int i = 0; i < triSuffixes.length; i++) {
                ItemStack t = B04MassStorageToolGameTests.tool(triSuffixes[i]);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, t);
                ItemStack before = h.player().getMainHandItem().copy();
                SideAttachment eastBefore = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, rightEdge);
                B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), before, triWear[i]);
                SideAttachment coverE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                if (i == 2) {
                    B04MassStorageToolGameTests.require(coverE.equals(eastBefore), "step " + i + " east unchanged");
                }
                B04MassStorageToolGameTests.require(
                    Gt6Attachments.SHUTTER.mode(coverE) == triExpected[i],
                    "EAST mode after " + triSuffixes[i] + " #" + i);
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                    "NORTH unchanged after " + triSuffixes[i] + " #" + i);
                SideAttachment coverW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                B04MassStorageToolGameTests.require(coverW.equals(westAfter), "WEST unchanged after " + triSuffixes[i] + " #" + i);
                B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == massMode0, "mass mode unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == massWhole0, "mass whole unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == massPartial0, "mass partial unchanged");
                B04MassStorageToolGameTests.require(
                    ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "filter unchanged");
                B04MassStorageToolGameTests.require(
                    ItemStack.matches(h.player().getOffhandItem(), offSnap), "offhand unchanged");
            }
            
            // ===== PHASE 2: blocked actions, BOTH at WEST(leftEdge=northEdge) and EAST(rightEdge), softhammer EAST only =====
            String[] blockedTools = { "wrench", "wirecutter", "monkey_wrench", "pincers", "knife" };
            for (String suffix : blockedTools) {
                for (int target = 0; target < 2; target++) {
                    Vec3 edge = (target == 0) ? northEdge : rightEdge;
                    ItemStack t = B04MassStorageToolGameTests.tool(suffix);
                    h.player().setItemInHand(InteractionHand.MAIN_HAND, t);
                    ItemStack before = h.player().getMainHandItem().copy();
                    SideAttachment nBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
                    SideAttachment wBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                    SideAttachment eBefore = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                    B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, edge);
                    ItemStack actual = h.player().getMainHandItem();
                    B04MassStorageToolGameTests.require(
                        ItemStack.matches(before, actual),
                        "blocked " + suffix + " target=" + target + " stack unchanged");
                    B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(nBefore),
                        "blocked " + suffix + " target=" + target + " NORTH unchanged");
                    B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(wBefore),
                        "blocked " + suffix + " target=" + target + " WEST unchanged");
                    B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(eBefore),
                        "blocked " + suffix + " target=" + target + " EAST unchanged");
                    B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                        "blocked " + suffix + " target=" + target + " NORTH equals base snapshot");
                    B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westAfter),
                        "blocked " + suffix + " target=" + target + " WEST equals base snapshot");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == massMode0, "blocked mass mode");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == massWhole0, "blocked mass whole");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == massPartial0, "blocked mass partial");
                    B04MassStorageToolGameTests.require(
                        ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "blocked filter unchanged");
                    B04MassStorageToolGameTests.require(
                        ItemStack.matches(h.player().getOffhandItem(), offSnap), "blocked offhand unchanged");
                }
            }
            
            // softhammer: EAST only
            {
                ItemStack t = B04MassStorageToolGameTests.tool("softhammer");
                h.player().setItemInHand(InteractionHand.MAIN_HAND, t);
                ItemStack before = h.player().getMainHandItem().copy();
                SideAttachment nBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
                SideAttachment wBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment eBefore = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, rightEdge);
                ItemStack actual = h.player().getMainHandItem();
                B04MassStorageToolGameTests.require(ItemStack.matches(before, actual), "blocked softhammer EAST stack unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(nBefore),
                    "blocked softhammer EAST NORTH unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(wBefore),
                    "blocked softhammer EAST WEST unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(eBefore),
                    "blocked softhammer EAST EAST unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                    "blocked softhammer EAST NORTH equals base snapshot");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westAfter),
                    "blocked softhammer EAST WEST equals base snapshot");
                B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == massMode0, "blocked softhammer mass mode");
                B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == massWhole0, "blocked softhammer mass whole");
                B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == massPartial0, "blocked softhammer mass partial");
                B04MassStorageToolGameTests.require(
                    ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "blocked softhammer filter unchanged");
                B04MassStorageToolGameTests.require(
                    ItemStack.matches(h.player().getOffhandItem(), offSnap), "blocked softhammer offhand unchanged");
            }
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerToolsOffhandAndCreativePreserveInventory(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            Vec3 rightEdge = new Vec3(h.abs().getX() + .9, h.abs().getY() + .5, h.abs().getZ());
            
            // SURVIVAL phase
            B04MassStorageToolGameTests.require(!h.player().isCreative(), "player survival");
            String[] survivalTools = {"screwdriver", "screwdriver", "magnifying_glass", "magnifying_glass"};
            Direction[] survivalDirs = {Direction.NORTH, Direction.NORTH, Direction.NORTH, Direction.NORTH};
            Vec3[] survivalEdges = {northEdge, rightEdge, northEdge, rightEdge};
            AttachmentSide[] survivalSides = {AttachmentSide.WEST, AttachmentSide.EAST, AttachmentSide.WEST, AttachmentSide.EAST};
            for (int i = 0; i < 4; i++) {
                ItemStack tool = B04MassStorageToolGameTests.tool(survivalTools[i]);
                h.player().setItemInHand(InteractionHand.OFF_HAND, tool);
                ItemStack beforeTool = h.player().getOffhandItem().copy();
                SideAttachment beforeW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment beforeE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                int mode0 = h.machine().massStorage().mode();
                long whole0 = h.machine().massStorage().wholeCount();
                long partial0 = h.machine().massStorage().partialUnits();
                B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, survivalDirs[i], survivalEdges[i]);
                if (survivalTools[i].equals("screwdriver")) {
                    B04MassStorageToolGameTests.assertWear(helper, h.player().getOffhandItem(), beforeTool, 10L);
                } else {
                    B04MassStorageToolGameTests.assertWear(helper, h.player().getOffhandItem(), beforeTool, 1L);
                }
                B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), mainSnap), "main hand unchanged");
                SideAttachment afterW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment afterE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                if (survivalSides[i] == AttachmentSide.WEST) {
                    B04MassStorageToolGameTests.require(afterE.equals(beforeE), "east unchanged");
                } else {
                    B04MassStorageToolGameTests.require(afterW.equals(beforeW), "west unchanged");
                }
                B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "north unchanged");
                if (i == 0) {
                    B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(afterW) == ResourceFilterMode.BLACKLIST, "west blacklist");
                } else if (i == 1) {
                    B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(afterE) == org.gt6modern.core.attachment.covers.ShutterMode.INVERTED, "east inverted");
                } else if (i == 2) {
                    B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(afterW) == ResourceFilterMode.BLACKLIST, "west blacklist unchanged");
                    B04MassStorageToolGameTests.require(afterW.equals(beforeW), "west fully unchanged mag");
                } else if (i == 3) {
                    B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(afterE) == org.gt6modern.core.attachment.covers.ShutterMode.INVERTED, "east inverted unchanged");
                    B04MassStorageToolGameTests.require(afterE.equals(beforeE), "east fully unchanged mag");
                }
                B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(afterW).equals(java.util.Optional.of(ironId)), "west filter id");
                B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == mode0, "mass mode");
                B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == whole0, "mass whole");
                B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == partial0, "mass partial");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "mass filter unchanged");
            }
            
            // CREATIVE phase
            h.player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            try {
                B04MassStorageToolGameTests.require(h.player().isCreative(), "player creative");
                String[] creativeTools = {"screwdriver", "screwdriver", "magnifying_glass", "magnifying_glass"};
                Direction[] creativeDirs = {Direction.NORTH, Direction.NORTH, Direction.NORTH, Direction.NORTH};
                Vec3[] creativeEdges = {northEdge, rightEdge, northEdge, rightEdge};
                AttachmentSide[] creativeSides = {AttachmentSide.WEST, AttachmentSide.EAST, AttachmentSide.WEST, AttachmentSide.EAST};
                for (int i = 0; i < 4; i++) {
                    ItemStack tool = B04MassStorageToolGameTests.tool(creativeTools[i]);
                    h.player().setItemInHand(InteractionHand.OFF_HAND, tool);
                    ItemStack beforeTool = h.player().getOffhandItem().copy();
                    SideAttachment beforeW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                    SideAttachment beforeE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                    int mode0 = h.machine().massStorage().mode();
                    long whole0 = h.machine().massStorage().wholeCount();
                    long partial0 = h.machine().massStorage().partialUnits();
                    B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, creativeDirs[i], creativeEdges[i]);
                    B04MassStorageToolGameTests.require(ItemStack.matches(beforeTool, h.player().getOffhandItem()), "creative tool unchanged");
                    B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), mainSnap), "main hand unchanged");
                    SideAttachment afterW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                    SideAttachment afterE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                    if (creativeSides[i] == AttachmentSide.WEST) {
                        B04MassStorageToolGameTests.require(afterE.equals(beforeE), "east unchanged");
                    } else {
                        B04MassStorageToolGameTests.require(afterW.equals(beforeW), "west unchanged");
                    }
                    B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "north unchanged");
                    if (i == 0) {
                        B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(afterW) == ResourceFilterMode.WHITELIST, "west whitelist");
                    } else if (i == 1) {
                        B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(afterE) == org.gt6modern.core.attachment.covers.ShutterMode.NORMAL, "east normal");
                    } else if (i == 2) {
                        B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(afterW) == ResourceFilterMode.WHITELIST, "west whitelist unchanged");
                        B04MassStorageToolGameTests.require(afterW.equals(beforeW), "west fully unchanged mag");
                    } else if (i == 3) {
                        B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(afterE) == org.gt6modern.core.attachment.covers.ShutterMode.NORMAL, "east normal unchanged");
                        B04MassStorageToolGameTests.require(afterE.equals(beforeE), "east fully unchanged mag");
                    }
                    B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(afterW).equals(java.util.Optional.of(ironId)), "west filter id");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == mode0, "mass mode");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == whole0, "mass whole");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == partial0, "mass partial");
                    B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "mass filter unchanged");
                }
            } finally {
                h.player().setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            }
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerOrdinaryUnsupportedTargetsRemainUnchanged(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            for (int suffix : new int[]{0, 1025, 1026, 1021, 1018}) {
                if (h.machine().attachments().attachment(AttachmentSide.WEST).isPresent())
                    B04MassStorageToolGameTests.require(h.machine().attachments().remove(AttachmentSide.WEST).isPresent(), "remove WEST");
                if (suffix != 0) {
                    ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                    Item item = BuiltInRegistries.ITEM.get(registryId);
                    B04MassStorageToolGameTests.require(item != Items.AIR, "missing");
                    h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                    B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.WEST, Vec3.atCenterOf(h.abs()).add(-.5, 0, 0));
                    B04MassStorageToolGameTests.require(h.player().getMainHandItem().getCount() == 1, "consume one");
                    B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().id().equals(Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id()), "actual ID");
                }
                B04MassStorageToolGameTests.require(!h.player().isShiftKeyDown(), "shift false");
                ItemStack mainNamed = new ItemStack(Items.IRON_INGOT);
                mainNamed.set(DataComponents.CUSTOM_NAME, Component.literal("iron_ingot"));
                h.player().setItemInHand(InteractionHand.MAIN_HAND, mainNamed);
                h.player().getMainHandItem().setCount(7);
                ItemStack offNamed = new ItemStack(Items.STICK);
                offNamed.set(DataComponents.CUSTOM_NAME, Component.literal("stick"));
                h.player().setItemInHand(InteractionHand.OFF_HAND, offNamed);
                h.player().getOffhandItem().setCount(3);
                ItemStack originalMain = h.player().getMainHandItem().copy();
                ItemStack originalOff = h.player().getOffhandItem().copy();
                java.util.Optional<SideAttachment> northSnap = h.machine().attachments().attachment(AttachmentSide.NORTH);
                java.util.Optional<SideAttachment> westSnap = h.machine().attachments().attachment(AttachmentSide.WEST);
                java.util.Optional<SideAttachment> eastSnap = h.machine().attachments().attachment(AttachmentSide.EAST);
                for (int clickIndex = 0; clickIndex < 3; clickIndex++) {
                    Vec3 point;
                    if (clickIndex == 0) point = B04MassStorageToolGameTests.northCenter(h);
                    else if (clickIndex == 1) point = northEdge;
                    else point = northEdge;
                    if (clickIndex == 2) {
                        h.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        h.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    }
                    B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, point);
                    B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).equals(northSnap), "N unchanged");
                    B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.WEST).equals(westSnap), "W unchanged");
                    B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.EAST).equals(eastSnap), "E unchanged");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == massMode0, "mode");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == massWhole0, "whole");
                    B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == massPartial0, "partial");
                    B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "filter");
                    if (clickIndex == 0 || clickIndex == 1) {
                        B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), originalMain), "main kept");
                        B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getOffhandItem(), originalOff), "off kept");
                    } else {
                        B04MassStorageToolGameTests.require(h.player().getMainHandItem().isEmpty(), "main empty");
                        B04MassStorageToolGameTests.require(h.player().getOffhandItem().isEmpty(), "off empty");
                    }
                }
            }
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerShiftEmptyRemovesOnlyOuterCoverOnce(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            h.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            h.player().setShiftKeyDown(true);
            net.minecraft.world.item.Item controllerItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:cover_controller"));
            B04MassStorageToolGameTests.require(!controllerItem.equals(net.minecraft.world.item.Items.AIR), "controller item missing");
            int before=0;
            for(int slot=0;slot<h.player().getInventory().getContainerSize();slot++){ItemStack s=h.player().getInventory().getItem(slot);if(s.is(controllerItem))before+=s.getCount();}
            for(net.minecraft.world.entity.item.ItemEntity e:helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(h.abs()).inflate(2))){ItemStack s=e.getItem();if(s.is(controllerItem))before+=s.getCount();}
            B04MassStorageToolGameTests.click(h,InteractionHand.MAIN_HAND,Direction.NORTH,northEdge);
            B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).isEmpty(),"north cover not removed");
            B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westAfter),"west changed");
            B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),"east changed");
            B04MassStorageToolGameTests.require(h.machine().massStorage().mode()==massMode0,"mode changed");
            B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount()==massWhole0,"whole changed");
            B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits()==massPartial0,"partial changed");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(),massFilter0),"filter changed");
            int after=0;
            for(int slot=0;slot<h.player().getInventory().getContainerSize();slot++){ItemStack s=h.player().getInventory().getItem(slot);if(s.is(controllerItem))after+=s.getCount();}
            for(net.minecraft.world.entity.item.ItemEntity e:helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(h.abs()).inflate(2))){ItemStack s=e.getItem();if(s.is(controllerItem))after+=s.getCount();}
            B04MassStorageToolGameTests.require(after==before+1,"cover count mismatch");
            h.player().setShiftKeyDown(false);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerConsumedOwnerRejectsOrdinaryFilterSample(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "consumed owner assertion 1");
            B04MassStorageToolGameTests.require(!h.machine().isRemoved(), "consumed owner assertion 2");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow()).isEmpty(), "consumed owner assertion 3");
            B04MassStorageToolGameTests.require(h.machine().canUseStorage(h.player()), "consumed owner assertion 4");
            B04MassStorageToolGameTests.require(MassStorageToolInteractions.canUseControllerCover(h.machine(), h.player()), "consumed owner assertion 5");
            MassStorageRemoval removal = h.machine().massStorageRemoval();
            B04MassStorageToolGameTests.require(removal != null, "consumed owner assertion 6");
            java.util.List<ItemStack> consumedDrops = removal.takeDropsForRemoval(helper.getLevel().registryAccess(), false);
            B04MassStorageToolGameTests.require(removal.removed(), "consumed owner assertion 7");
            B04MassStorageToolGameTests.require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "consumed owner assertion 8");
            B04MassStorageToolGameTests.require(!h.machine().isRemoved(), "consumed owner assertion 9");
            B04MassStorageToolGameTests.require(h.machine().canUseStorage(h.player()), "consumed owner assertion 10");
            B04MassStorageToolGameTests.require(!MassStorageToolInteractions.canUseControllerCover(h.machine(), h.player()), "consumed owner assertion 11");
            CatalogMassStorageRuntime postRuntime = h.machine().massStorage();
            B04MassStorageToolGameTests.require(postRuntime != null, "consumed owner assertion 12");
            int postMode = postRuntime.mode();
            long postWhole = postRuntime.wholeCount();
            long postPartial = postRuntime.partialUnits();
            ItemStack postFilter = postRuntime.filterStack().copy();
            SideAttachment postN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment postW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment postE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(postN.equals(snapshotN), "consumed owner assertion 13");
            B04MassStorageToolGameTests.require(postW.equals(snapshotW), "consumed owner assertion 14");
            B04MassStorageToolGameTests.require(postE.equals(snapshotE), "consumed owner assertion 15");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(postW).isEmpty(), "consumed owner assertion 16");
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);
            B04MassStorageToolGameTests.require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "consumed owner assertion 17");
            B04MassStorageToolGameTests.require(!h.machine().isRemoved(), "consumed owner assertion 18");
            SideAttachment afterN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment afterW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment afterE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(afterW.equals(snapshotW), "consumed owner assertion 19");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(afterW).isEmpty(), "consumed owner assertion 20");
            B04MassStorageToolGameTests.require(afterN.equals(snapshotN), "consumed owner assertion 21");
            B04MassStorageToolGameTests.require(afterE.equals(snapshotE), "consumed owner assertion 22");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), mainSnap), "consumed owner assertion 23");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getOffhandItem(), offSnap), "consumed owner assertion 24");
            CatalogMassStorageRuntime finalRuntime = h.machine().massStorage();
            B04MassStorageToolGameTests.require(finalRuntime != null, "consumed owner assertion 25");
            B04MassStorageToolGameTests.require(finalRuntime.mode() == postMode, "consumed owner assertion 26");
            B04MassStorageToolGameTests.require(finalRuntime.wholeCount() == postWhole, "consumed owner assertion 27");
            B04MassStorageToolGameTests.require(finalRuntime.partialUnits() == postPartial, "consumed owner assertion 28");
            B04MassStorageToolGameTests.require(ItemStack.matches(finalRuntime.filterStack(), postFilter), "consumed owner assertion 29");
            B04MassStorageToolGameTests.require(h.machine().massStorageRemoval().removed(), "consumed owner assertion 30");
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerBusyBlocksToolsButAllowsOrdinarySample(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow()).isEmpty(), "consumed owner assertion 3");
            B04MassStorageToolGameTests.require(h.machine().massStorage().canUseTools(), "tools usable after");
            int[] callbackCount = {0};
            long mainOriginal = h.machine().massStorage().wholeCount();
            ItemStack toolBefore = h.player().getMainHandItem().copy();
            CatalogMassStorageRuntime ms = h.machine().massStorage();
            int bMode = ms.mode();
            long bWhole = ms.wholeCount();
            long bPartial = ms.partialUnits();
            ItemStack bFilter = ms.filterStack().copy();
            long ret = h.machine().massStorage().useSoftHammer(offer -> {
                callbackCount[0]++;
                B04MassStorageToolGameTests.require(!h.machine().massStorage().canUseTools(), "reentrant busy");
                B04MassStorageToolGameTests.require(
                    MassStorageToolInteractions.canUseControllerCover(h.machine(), h.player()),
                    "cover usable during callback");
                h.player().setItemInHand(InteractionHand.MAIN_HAND, B04MassStorageToolGameTests.tool("screwdriver"));
                ItemStack toolPre = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, northEdge);
                B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), toolPre), "main tool unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "N unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(snapshotW), "W unchanged");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE), "E unchanged");
                h.player().setItemInHand(InteractionHand.OFF_HAND, offSnap.copy());
                ItemStack offPre = h.player().getOffhandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);
                var west = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                B04MassStorageToolGameTests.require(
                    Gt6Attachments.ITEM_FILTER.filterId(west).equals(java.util.Optional.of(new NamespacedId("minecraft", "iron_ingot"))),
                    "west iron");
                B04MassStorageToolGameTests.require(
                    Gt6Attachments.ITEM_FILTER.mode(west) == ResourceFilterMode.WHITELIST, "west whitelist");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getOffhandItem(), offPre), "offhand unchanged");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.player().getMainHandItem(), toolPre), "main tool unchanged 2");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "N unchanged 2");
                B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE), "E unchanged 2");
                B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == bMode, "mode unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == bWhole, "whole unchanged");
                B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == bPartial, "partial unchanged");
                B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), bFilter), "filter unchanged");
                return 0;
            }, offer -> 0);
            B04MassStorageToolGameTests.require(callbackCount[0] == 1, "one callback");
            B04MassStorageToolGameTests.require(h.machine().massStorage().canUseTools(), "tools usable after");
            B04MassStorageToolGameTests.require(h.machine().massStorage().mode() == bMode, "post mode");
            B04MassStorageToolGameTests.require(h.machine().massStorage().wholeCount() == bWhole, "post whole");
            B04MassStorageToolGameTests.require(h.machine().massStorage().partialUnits() == bPartial, "post partial");
            B04MassStorageToolGameTests.require(ItemStack.matches(h.machine().massStorage().filterStack(), bFilter), "post filter");
            var westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.filterId(westAfter).equals(java.util.Optional.of(new NamespacedId("minecraft", "iron_ingot"))),
                "west still iron");
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST, "west still whitelist");
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerProxyConfigurationPersistsWithCompactVisuals(GameTestHelper helper) {
        B04MassStorageToolGameTests.Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            // 1. Place three technological covers via actual click placement.
            int[] suffixes = new int[] { 1025, 1023, 1026 };
            Direction[] sides = new Direction[] { Direction.NORTH, Direction.WEST, Direction.EAST };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                Direction side = sides[i];
                ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
                Item item = BuiltInRegistries.ITEM.get(registryId);
                B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
                Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
                B04MassStorageToolGameTests.require(
                    h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
                    "Expected one cover item left in main hand after placing on " + side);
                AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
                AttachmentId actual = h.machine().attachments()
                    .attachment(AttachmentSide.valueOf(side.name()))
                    .orElseThrow()
                    .id();
                B04MassStorageToolGameTests.require(
                    actual.equals(expected),
                    "Expected attachment " + expected + " on " + side + " but got " + actual);
            }

            // 2. Snapshot attachments and mass state, then offhand non-edge click must not change anything.
            SideAttachment snapshotN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment snapshotW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            SideAttachment snapshotE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();

            int massMode0 = h.machine().massStorage().mode();
            long massWhole0 = h.machine().massStorage().wholeCount();
            long massPartial0 = h.machine().massStorage().partialUnits();
            ItemStack massFilter0 = h.machine().massStorage().filterStack().copy();

            h.player().setShiftKeyDown(false);

            ItemStack mainStick = new ItemStack(Items.STICK, 1);
            ItemStack offIron = new ItemStack(Items.IRON_INGOT, 7);
            offIron.set(DataComponents.CUSTOM_NAME, Component.literal("sample one"));
            h.player().setItemInHand(InteractionHand.MAIN_HAND, mainStick.copy());
            h.player().setItemInHand(InteractionHand.OFF_HAND, offIron.copy());

            ItemStack mainSnap = h.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            ItemStack offSnap = h.player().getItemInHand(InteractionHand.OFF_HAND).copy();

            // 3. Edge click on NORTH configures WEST filter to minecraft:iron_ingot.
            NamespacedId ironId = new NamespacedId("minecraft", "iron_ingot");
            Vec3 northEdge = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.OFF_HAND, Direction.NORTH, northEdge);

            SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            Optional<NamespacedId> filterId = Gt6Attachments.ITEM_FILTER.filterId(westAfter);
            B04MassStorageToolGameTests.require(
                filterId.equals(Optional.of(ironId)),
                "WEST filter id expected minecraft:iron_ingot but got " + filterId);
            B04MassStorageToolGameTests.require(
                Gt6Attachments.ITEM_FILTER.mode(westAfter) == ResourceFilterMode.WHITELIST,
                "WEST mode must remain WHITELIST");

            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN),
                "NORTH changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(snapshotE),
                "EAST changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.MAIN_HAND), mainSnap),
                "Main hand changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.player().getItemInHand(InteractionHand.OFF_HAND), offSnap),
                "Off hand changed after edge offhand click");

            B04MassStorageToolGameTests.require(
                h.machine().massStorage().mode() == massMode0, "Mass mode changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().wholeCount() == massWhole0, "Mass whole changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                h.machine().massStorage().partialUnits() == massPartial0, "Mass partial changed after edge offhand click");
            B04MassStorageToolGameTests.require(
                ItemStack.matches(h.machine().massStorage().filterStack(), massFilter0), "Mass filter changed after edge offhand click");

            var rightEdge = new Vec3(h.abs().getX() + .9D, h.abs().getY() + .5D, h.abs().getZ());
            ItemStack westTool = B04MassStorageToolGameTests.tool("screwdriver");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, westTool);
            ItemStack westBefore = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, northEdge);
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), westBefore, 10L);
            var westAtt = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(westAtt) == ResourceFilterMode.BLACKLIST, "west filter blacklist after west screwdriver");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(westAtt).equals(java.util.Optional.of(new NamespacedId("minecraft", "iron_ingot"))), "west filter id iron_ingot");
            var eastAttInit = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(eastAttInit) == org.gt6modern.core.attachment.covers.ShutterMode.NORMAL, "east shutter normal baseline");
            ItemStack eastTool = B04MassStorageToolGameTests.tool("screwdriver");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, eastTool);
            ItemStack eastBefore = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, rightEdge);
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), eastBefore, 10L);
            var eastAtt = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(eastAtt) == org.gt6modern.core.attachment.covers.ShutterMode.INVERTED, "east shutter inverted after east screwdriver");
            var savedN = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            var savedW = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            var savedE = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(westAtt).equals(Gt6Attachments.ITEM_FILTER.filterId(savedW)), "west filterid stable");
            B04MassStorageToolGameTests.require(eastAtt.equals(savedE), "east attachment stable");

            B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(snapshotN), "controller unchanged");

            var registries = helper.getLevel().registryAccess();
            var saved = h.machine().saveWithoutMetadata(registries);
            MachineBlockEntity fresh = new MachineBlockEntity(h.abs(), h.machine().getBlockState());
            fresh.loadWithComponents(saved, registries);

            var freshN = fresh.attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            var freshW = fresh.attachments().attachment(AttachmentSide.WEST).orElseThrow();
            var freshE = fresh.attachments().attachment(AttachmentSide.EAST).orElseThrow();
            B04MassStorageToolGameTests.require(freshN.equals(savedN), "fresh north equals saved north");
            B04MassStorageToolGameTests.require(freshW.equals(savedW), "fresh west equals saved west");
            B04MassStorageToolGameTests.require(freshE.equals(savedE), "fresh east equals saved east");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.filterId(freshW).equals(java.util.Optional.of(new NamespacedId("minecraft", "iron_ingot"))), "fresh west filter id");
            B04MassStorageToolGameTests.require(Gt6Attachments.ITEM_FILTER.mode(freshW) == ResourceFilterMode.BLACKLIST, "fresh west blacklist");
            B04MassStorageToolGameTests.require(Gt6Attachments.SHUTTER.mode(freshE) == org.gt6modern.core.attachment.covers.ShutterMode.INVERTED, "fresh east inverted");
            B04MassStorageToolGameTests.require(fresh.massStorage().mode() == massMode0, "fresh mass mode baseline");
            B04MassStorageToolGameTests.require(fresh.massStorage().wholeCount() == massWhole0, "fresh mass whole baseline");
            B04MassStorageToolGameTests.require(fresh.massStorage().partialUnits() == massPartial0, "fresh mass partial baseline");
            B04MassStorageToolGameTests.require(ItemStack.matches(fresh.massStorage().filterStack(), massFilter0), "fresh mass filterstack baseline");

            var update = fresh.getUpdateTag(registries);
            B04MassStorageToolGameTests.require(update.contains("gt6modern_attachment_visuals", net.minecraft.nbt.Tag.TAG_COMPOUND), "update has attachment visuals compound");
            var envelope = update.getCompound("gt6modern_attachment_visuals");
            var visual = org.gt6modern.neoforge.attachment.SideAttachmentNbtCodec.readVisual(envelope);
            var atts = visual.attachments();
            var vW = atts.get(AttachmentSide.WEST);
            var vE = atts.get(AttachmentSide.EAST);
            var vN = atts.get(AttachmentSide.NORTH);
            B04MassStorageToolGameTests.require(vW.id().equals(freshW.id()), "visual west id matches fresh");
            B04MassStorageToolGameTests.require(vW.fields().values().equals(java.util.Map.of("mode", "blacklist")), "visual west fields mode blacklist");
            B04MassStorageToolGameTests.require(vE.id().equals(freshE.id()), "visual east id matches fresh");
            B04MassStorageToolGameTests.require(vE.fields().values().equals(java.util.Map.of("mode", "inverted")), "visual east fields mode inverted");
            B04MassStorageToolGameTests.require(vN.id().equals(savedN.id()), "visual north id matches saved");
            B04MassStorageToolGameTests.require(vN.fields().values().equals(Gt6Attachments.COVER_CONTROLLER.visualState(savedN).values()), "visual north matches controller visualState");
            B04MassStorageToolGameTests.require(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(savedW), "source west unchanged");
            B04MassStorageToolGameTests.require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "world BE still source machine");
            B04MassStorageToolGameTests.require(fresh != h.machine(), "fresh instance independent of source");
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
}
