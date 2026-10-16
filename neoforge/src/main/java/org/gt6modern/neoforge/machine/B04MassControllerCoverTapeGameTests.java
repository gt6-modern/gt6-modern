// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerMode;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.Host;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04MassControllerCoverTapeGameTests {

    private static void place(Host h, int suffix, Direction side) {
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

    private static ItemStack tape(int suffix, int remaining) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "standalone_multi_item_random_tools_" + suffix);
        var item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("missing tape item " + id);
        }
        ItemStack stack = new ItemStack(item, 1);
        stack.set(Gt6DataComponents.TAPE_REMAINING.get(), remaining);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("tape"));
        return stack;
    }

@GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeNorthToWestEmitter(GameTestHelper helper) {
    try {
        Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
        place(h, 1021, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);
        h.player().setShiftKeyDown(false);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
        B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
        int mode = runtime.mode();
        B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) != 0,
                "tape should seal via NORTH to WEST emitter");
        B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                "tape should preserve all other mode bits");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        ItemStack after = h.player().getMainHandItem();
        B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
        B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 9850,
                "tape remaining should be 9850");
        B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                "tape should transmute to 12001");
        B04MassStorageToolGameTests.require(
                Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                "tape custom name should survive");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
    } finally {
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}

@GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeProgressAndConductors(GameTestHelper helper) {
    for (int suffix : new int[]{1018, 1029, 1030}) {
        try {
            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
            place(h, suffix, Direction.WEST);
            place(h, 1025, Direction.NORTH);
            SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
            runtime.setMode(priorMode);
            h.player().setShiftKeyDown(suffix == 1030);
            InteractionHand hand = suffix == 1029 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (hand == InteractionHand.OFF_HAND) {
                h.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            h.player().setItemInHand(hand, tape(12000, 10000));
            B04MassStorageToolGameTests.click(h, hand, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
            int mode = runtime.mode();
            B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) != 0,
                    "tape should seal via NORTH to WEST emitter");
            B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                    "tape should preserve all other mode bits");
            B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
            B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
            B04MassStorageToolGameTests.require(runtime.filterStack() != null
                    && !runtime.filterStack().isEmpty()
                    && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
            ItemStack after = h.player().getItemInHand(hand);
            B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
            B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 9850,
                    "tape remaining should be 9850");
            B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                    ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                    "tape should transmute to 12001");
            B04MassStorageToolGameTests.require(
                    Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                    "tape custom name should survive");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                    "NORTH attachment unchanged");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                    "WEST attachment unchanged");
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
    }
    helper.succeed();
}

@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeCenterAndMissingTargetsKeepFullBalance(GameTestHelper helper) {
    for (int caseIndex = 0; caseIndex < 5; caseIndex++) {
        try {
            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
            place(h, 1025, Direction.NORTH);
            SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
            runtime.setMode(priorMode);
            h.player().setShiftKeyDown(false);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
            double[] xs = {0.5, 0.25, 0.75, 0.1, 0.1};
            double[] ys = {0.5, 0.5, 0.5, 0.5, 0.1};
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    new Vec3(h.abs().getX() + xs[caseIndex], h.abs().getY() + ys[caseIndex], h.abs().getZ()));
            int mode = runtime.mode();
            B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) == 0,
                    "tape should fail to seal case " + caseIndex);
            B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                    "tape should preserve all other mode bits");
            B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
            B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
            B04MassStorageToolGameTests.require(runtime.filterStack() != null
                    && !runtime.filterStack().isEmpty()
                    && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
            ItemStack after = h.player().getMainHandItem();
            B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
            B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "tape remaining should be 10000");
            B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                    ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                    "tape should transmute to 12001");
            B04MassStorageToolGameTests.require(
                    Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                    "tape custom name should survive");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                    "NORTH attachment unchanged");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).isEmpty(),
                    "WEST attachment should remain empty");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.SOUTH).isEmpty(),
                    "SOUTH attachment should remain empty");
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
    }
    helper.succeed();
}
@GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeBlockedTargetsLeaveUsedStackUnchanged(GameTestHelper helper) {
    for (int suffix : new int[]{1026, 1025}) {
        try {
            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
            place(h, suffix, Direction.WEST);
            place(h, 1025, Direction.NORTH);
            SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
            runtime.setMode(priorMode);
            h.player().setShiftKeyDown(false);
            InteractionHand hand = InteractionHand.MAIN_HAND;
            h.player().setItemInHand(hand, tape(12001, 500));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, hand, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
            int mode = runtime.mode();
            B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) == 0,
                    "tape should not seal via blocked targets");
            B04MassStorageToolGameTests.require(mode == priorMode,
                    "tape should leave mode unchanged");
            B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
            B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
            B04MassStorageToolGameTests.require(runtime.filterStack() != null
                    && !runtime.filterStack().isEmpty()
                    && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
            ItemStack after = h.player().getItemInHand(hand);
            B04MassStorageToolGameTests.require(ItemStack.matches(before, after), "used tape unchanged");
            B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
            B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 500,
                    "tape remaining should be 500");
            B04MassStorageToolGameTests.require(
                    Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                    "tape custom name should survive");
            B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                    ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                    "tape identity should stay 12001");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                    "NORTH attachment unchanged");
            B04MassStorageToolGameTests.require(
                    h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                    "WEST attachment unchanged");
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
    }
    helper.succeed();
}

@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeBudgetAndExhaustion(GameTestHelper helper) {
    for (boolean insufficient : new boolean[]{true, false}) {
        try {
            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", insufficient ? 151 : 1, 0);
            place(h, 1021, Direction.WEST);
            place(h, 1025, Direction.NORTH);
            SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
            runtime.setMode(priorMode);
            h.player().setShiftKeyDown(false);
            InteractionHand hand = InteractionHand.MAIN_HAND;
            h.player().setItemInHand(hand, tape(12001, insufficient ? 150 : 50));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, hand, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
            int mode = runtime.mode();
            if (insufficient) {
                B04MassStorageToolGameTests.require(mode == priorMode, "insufficient tape should leave mode unchanged");
                B04MassStorageToolGameTests.require(runtime.wholeCount() == 151, "whole count unchanged");
                B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
                B04MassStorageToolGameTests.require(runtime.filterStack() != null
                        && !runtime.filterStack().isEmpty()
                        && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
                ItemStack after = h.player().getItemInHand(hand);
                B04MassStorageToolGameTests.require(ItemStack.matches(before, after), "used tape unchanged");
                B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
                B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 150,
                        "tape remaining should be 150");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                        "NORTH attachment unchanged");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                        "WEST attachment unchanged");
            } else {
                B04MassStorageToolGameTests.require(mode == (priorMode | MassStorageState.MODE_SEALED),
                        "sufficient tape should seal");
                B04MassStorageToolGameTests.require(runtime.wholeCount() == 1, "whole count unchanged");
                B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
                B04MassStorageToolGameTests.require(runtime.filterStack() != null
                        && !runtime.filterStack().isEmpty()
                        && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
                ItemStack after = h.player().getItemInHand(hand);
                B04MassStorageToolGameTests.require(after.isEmpty(), "tape should be consumed");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                        "NORTH attachment unchanged");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                        "WEST attachment unchanged");
            }
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
    }
    helper.succeed();
}

@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeMinimumCostAndRepeatSeal(GameTestHelper helper) {
    try {
        Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 1, 0);
        place(h, 1021, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);
        h.player().setShiftKeyDown(false);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
        B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
        int mode = runtime.mode();
        B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) != 0,
                "tape should seal via NORTH to WEST emitter");
        B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                "tape should preserve all other mode bits");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 1, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        ItemStack after = h.player().getMainHandItem();
        B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
        B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 9900,
                "tape remaining should be 9900");
        B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                "tape should transmute to 12001");
        B04MassStorageToolGameTests.require(
                Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                "tape custom name should survive");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
        ItemStack snapshot = after.copy();
        int sealedMode = runtime.mode();
        B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
        B04MassStorageToolGameTests.require(ItemStack.matches(snapshot, h.player().getMainHandItem()),
                "held tape stack unchanged on repeat click");
        B04MassStorageToolGameTests.require(snapshot.get(Gt6DataComponents.TAPE_REMAINING.get()) == 9900,
                "tape remaining should stay 9900");
        B04MassStorageToolGameTests.require(runtime.mode() == sealedMode,
                "mode stays exactly sealed");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 1, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
    } finally {
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}
@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeCreativePreservesUsedBalance(GameTestHelper helper) {
    try {
        Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 151, 0);
        place(h, 1021, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);
        h.player().setShiftKeyDown(false);
        h.player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12001, 50));
        ItemStack before = h.player().getMainHandItem().copy();
        B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
        int mode = runtime.mode();
        B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) != 0,
                "creative tape should seal whole 151");
        B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                "creative tape should preserve all other mode bits");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 151, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        ItemStack after = h.player().getMainHandItem();
        B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
        B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 50,
                "creative tape should preserve remaining 50");
        B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                "tape id should stay 12001");
        B04MassStorageToolGameTests.require(
                Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                "tape custom name should survive");
        B04MassStorageToolGameTests.require(ItemStack.matches(before, after),
                "creative tape held data should be unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
    } finally {
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}

@GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeIgnoresTargetFaceObstruction(GameTestHelper helper) {
    Host h = null;
    ServerPlayer player=null; BlockState savedNorth=null,savedWest=null;
    try {
        h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
        place(h, 1029, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        savedNorth=helper.getLevel().getBlockState(h.abs().north());
        savedWest=helper.getLevel().getBlockState(h.abs().west());
        helper.getLevel().setBlock(h.abs().west(),Blocks.STONE.defaultBlockState(),2);
        helper.getLevel().setBlock(h.abs().north(),Blocks.AIR.defaultBlockState(),2);
        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);
        h.player().setShiftKeyDown(false);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
        player=org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.setPos(h.player().getX(),h.player().getY(),h.player().getZ());
        helper.assertTrue(!(player instanceof net.neoforged.neoforge.common.util.FakePlayer),"must not be FakePlayer");
        player.setItemInHand(InteractionHand.MAIN_HAND,tape(12000,10000));
        BlockHitResult hit = new BlockHitResult(new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()), Direction.NORTH, h.abs(), false);
        player.gameMode.useItemOn(player,player.level(),player.getItemInHand(InteractionHand.MAIN_HAND),InteractionHand.MAIN_HAND,hit);
        int mode = runtime.mode();
        B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) != 0,
                "tape should seal via NORTH to WEST emitter");
        B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                "tape should preserve all other mode bits");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        ItemStack after = player.getMainHandItem();
        B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
        B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                "tape remaining should be 10000");
        B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                "tape should transmute to 12001");
        B04MassStorageToolGameTests.require(
                Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                "tape custom name should survive");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
    } finally {
        if(savedNorth!=null)helper.getLevel().setBlock(h.abs().north(),savedNorth,2);
        if(savedWest!=null)helper.getLevel().setBlock(h.abs().west(),savedWest,2);
        if(player!=null && helper.getLevel().getServer()!=null)helper.getLevel().getServer().getPlayerList().remove(player);
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}


@GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeRespectsOriginalFaceObstruction(GameTestHelper helper) {
    Host h = null;
    ServerPlayer player=null; BlockState savedNorth=null,savedWest=null;
    try {
        h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
        place(h, 1029, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        savedNorth=helper.getLevel().getBlockState(h.abs().north());
        savedWest=helper.getLevel().getBlockState(h.abs().west());
        helper.getLevel().setBlock(h.abs().west(),Blocks.AIR.defaultBlockState(),2);
        helper.getLevel().setBlock(h.abs().north(),Blocks.STONE.defaultBlockState(),2);
        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);
        h.player().setShiftKeyDown(false);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
        player=org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.setPos(h.player().getX(),h.player().getY(),h.player().getZ());
        helper.assertTrue(!(player instanceof net.neoforged.neoforge.common.util.FakePlayer),"must not be FakePlayer");
        player.setItemInHand(InteractionHand.MAIN_HAND,tape(12000,10000));
        BlockHitResult hit = new BlockHitResult(new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()), Direction.NORTH, h.abs(), false);
        player.gameMode.useItemOn(player,player.level(),player.getItemInHand(InteractionHand.MAIN_HAND),InteractionHand.MAIN_HAND,hit);
        int mode = runtime.mode();
        B04MassStorageToolGameTests.require((mode & MassStorageState.MODE_SEALED) == 0,
                "tape should not seal via obstructed NORTH");
        B04MassStorageToolGameTests.require((mode & ~MassStorageState.MODE_SEALED) == priorMode,
                "tape should preserve all other mode bits");
        B04MassStorageToolGameTests.require(mode == priorMode,
                "tape should not change mode when NORTH obstructed");
        B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
        B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
        B04MassStorageToolGameTests.require(runtime.filterStack() != null
                && !runtime.filterStack().isEmpty()
                && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
        ItemStack after = player.getMainHandItem();
        B04MassStorageToolGameTests.require(after.getCount() == 1, "tape count stays one");
        B04MassStorageToolGameTests.require(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                "tape remaining should be 10000");
        B04MassStorageToolGameTests.require(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001")),
                "tape should transmute to 12001");
        B04MassStorageToolGameTests.require(
                Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                "tape custom name should survive");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                "NORTH attachment unchanged");
        B04MassStorageToolGameTests.require(
                h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                "WEST attachment unchanged");
    } finally {
        if(savedNorth!=null)helper.getLevel().setBlock(h.abs().north(),savedNorth,2);
        if(savedWest!=null)helper.getLevel().setBlock(h.abs().west(),savedWest,2);
        if(player!=null && helper.getLevel().getServer()!=null)helper.getLevel().getServer().getPlayerList().remove(player);
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}


@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void controllerTapeEventRefusalPrecedesConversion(GameTestHelper helper) {
    Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
    BlockHitResult hit = new BlockHitResult(
            new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()),
            Direction.NORTH, h.abs(), false);
    ServerPlayer player = null;
    try {
        place(h, 1021, Direction.WEST);
        place(h, 1025, Direction.NORTH);
        player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.setPos(h.player().getX(), h.player().getY(), h.player().getZ());
        helper.assertTrue(!(player instanceof net.neoforged.neoforge.common.util.FakePlayer),
                "mock player must not be a NeoForge FakePlayer");

        CatalogMassStorageRuntime runtime = h.machine().massStorage();
        int priorMode = runtime.mode() | MassStorageState.MODE_OVERFLOW;
        runtime.setMode(priorMode);

        SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();

        for (int mode = 0; mode <= 1; mode++) {
            ItemStack before = tape(12000, 10000);
            player.setItemInHand(InteractionHand.MAIN_HAND, before.copy());
            B04MassStorageDuctTapeGameTests.TapeDenyProbe probe =
                    new B04MassStorageDuctTapeGameTests.TapeDenyProbe(player, h.abs(), mode);
            NeoForge.EVENT_BUS.register(probe);
            try {
                player.gameMode.useItemOn(player, player.level(), player.getItemInHand(InteractionHand.MAIN_HAND),
                        InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(probe.hits == 1, "probe must fire once mode " + mode);
                helper.assertTrue(ItemStack.matches(before, player.getMainHandItem()),
                        "denied tape must leave hand unchanged mode " + mode);
                helper.assertTrue(runtime.mode() == priorMode,
                        "denied tape must not change mode mode " + mode);
                B04MassStorageToolGameTests.require(runtime.wholeCount() == 150, "whole count unchanged");
                B04MassStorageToolGameTests.require(runtime.partialUnits() == 0, "partial unchanged");
                B04MassStorageToolGameTests.require(runtime.filterStack() != null
                        && !runtime.filterStack().isEmpty()
                        && runtime.filterStack().is(Items.IRON_INGOT), "filter unchanged");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore),
                        "NORTH attachment unchanged");
                B04MassStorageToolGameTests.require(
                        h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore),
                        "WEST attachment unchanged");
            } finally {
                NeoForge.EVENT_BUS.unregister(probe);
            }
        }
    } finally {
        if (player != null && helper.getLevel().getServer() != null) {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}

}
