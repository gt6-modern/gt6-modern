// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.Host;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassStorageDuctTapeGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private B04MassStorageDuctTapeGameTests() {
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

    @GameTest(template = TEMPLATE)
    public static void tapeSealsSixIdsAndChargesOnce(GameTestHelper helper) {
        try {
            int[] suffixes = { 12000, 12001, 12002, 12003, 12008, 12009 };
            int[] capacities = { 10000, 10000, 100000, 100000, 10000000, 10000000 };
            for (int i = 0; i < suffixes.length; i++) {
                int suffix = suffixes[i];
                int capacity = capacities[i];
                boolean sneak = (i & 1) == 1;

                Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);
                ItemStack held = tape(suffix, capacity);
                h.player().setShiftKeyDown(sneak);
                h.player().setItemInHand(InteractionHand.MAIN_HAND, held);
                h.machine().massStorage().setMode(
                        h.machine().massStorage().mode() | MassStorageState.MODE_OVERFLOW);

                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                        Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));

                CatalogMassStorageRuntime runtime = h.machine().massStorage();
                int mode = runtime.mode();
                helper.assertTrue((mode & MassStorageState.MODE_SEALED) != 0,
                        "tape should seal suffix " + suffix);
                helper.assertTrue((mode & MassStorageState.MODE_OVERFLOW) != 0,
                        "tape should retain overflow suffix " + suffix);
                helper.assertTrue(runtime.wholeCount() == 150,
                        "tape should not change whole count suffix " + suffix);

                ItemStack after = h.player().getMainHandItem();
                int expectedRemaining = capacity - 150;
                helper.assertTrue(after.getCount() == 1,
                        "tape should stay one item suffix " + suffix);
                helper.assertTrue(after.get(Gt6DataComponents.TAPE_REMAINING.get())
                                == expectedRemaining,
                        "tape should charge exactly once suffix " + suffix);
                helper.assertTrue(after.get(DataComponents.CUSTOM_NAME) != null,
                        "tape custom name should survive suffix " + suffix);
                int expectedUsedSuffix = (suffix % 2 == 0) ? suffix + 1 : suffix;
                helper.assertTrue(
                        BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                                ResourceLocation.fromNamespaceAndPath(
                                        "gt6modern",
                                        "standalone_multi_item_random_tools_" + expectedUsedSuffix)),
                        "tape should transmute to used suffix " + suffix
                                + " expected " + expectedUsedSuffix);
                helper.assertTrue(
                        Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                        "tape custom name should equal literal tape suffix " + suffix);
            }

            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 1, 0);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12001, 50));
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));

            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            helper.assertTrue((runtime.mode() & MassStorageState.MODE_SEALED) != 0,
                    "short tape should still seal");
            helper.assertTrue(h.player().getMainHandItem().isEmpty(),
                    "exhausted tape should consume the stack");
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

@GameTest(template = TEMPLATE)
    public static void tapeCreativeEmptyFilterAndCover(GameTestHelper helper) {
        try {

            // Case 1: survival, whole 0, filter present (IRON), tape 12001 remaining 50.
            Host h1 = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 0, 0);
            helper.assertTrue(h1.machine().massStorage().filterStack().is(Items.IRON_INGOT), "retained iron filter");
            h1.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12001, 50));
            B04MassStorageToolGameTests.click(h1, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h1));
            CatalogMassStorageRuntime r1 = h1.machine().massStorage();
            helper.assertTrue((r1.mode() & MassStorageState.MODE_SEALED) != 0,
                    "case1 empty machine should seal");
            helper.assertTrue(h1.player().getMainHandItem().isEmpty(),
                    "case1 exhausted tape should consume stack");
            helper.assertTrue(r1.wholeCount() == 0, "case1 whole count unchanged");
            helper.assertTrue(r1.filterStack() != null && !r1.filterStack().isEmpty()
                            && r1.filterStack().is(Items.IRON_INGOT),
                    "case1 filter should still be iron");

            // Case 2: creative, whole 1, tape 12000 full -> used 12001 capacity unchanged.
            Host h2 = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 1, 0);
            h2.player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            h2.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
            B04MassStorageToolGameTests.click(h2, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h2));
            ItemStack after2 = h2.player().getMainHandItem();
            helper.assertTrue((h2.machine().massStorage().mode() & MassStorageState.MODE_SEALED) != 0,
                    "case2 creative should seal");
            helper.assertTrue(
                    BuiltInRegistries.ITEM.getKey(after2.getItem()).equals(
                            ResourceLocation.fromNamespaceAndPath(
                                    "gt6modern", "standalone_multi_item_random_tools_12001")),
                    "case2 should transmute 12000 to used 12001");
            helper.assertTrue(after2.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "case2 creative should leave capacity unchanged");
            helper.assertTrue(h2.machine().massStorage().wholeCount() == 1,
                    "case2 whole count unchanged");

            // Case 3: creative, used 12001 remaining 50 -> sealed, remaining unchanged.
            Host h3 = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 1, 0);
            h3.player().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            h3.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12001, 50));
            B04MassStorageToolGameTests.click(h3, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h3));
            helper.assertTrue((h3.machine().massStorage().mode() & MassStorageState.MODE_SEALED) != 0,
                    "case3 creative should seal");
            helper.assertTrue(h3.player().getMainHandItem().get(Gt6DataComponents.TAPE_REMAINING.get()) == 50,
                    "case3 creative should leave remaining unchanged");
        } finally {
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

@GameTest(template = TEMPLATE)
    public static void tapeFailureConversionAndCover(GameTestHelper helper) {
        Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 5, 0);
        BlockPos target = h.abs().east(2);
        BlockState previous = helper.getLevel().getBlockState(target);
        try {
            CatalogMassStorageRuntime runtime = h.machine().massStorage();

            h.machine().attachments().install(
                    org.gt6modern.core.attachment.AttachmentSide.NORTH,
                    org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
            h.player().gameMode.useItemOn(h.player(), helper.getLevel(),
                    h.player().getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(B04MassStorageToolGameTests.northCenter(h),
                            Direction.NORTH, h.abs(), false));
            helper.assertFalse((runtime.mode() & MassStorageState.MODE_SEALED) != 0,
                    "shutter cover should block sealing");
            ItemStack afterA = h.player().getMainHandItem();
            helper.assertTrue(afterA.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "cover failure should use 12001 (10000 remaining)");
            helper.assertTrue(
                    BuiltInRegistries.ITEM.getKey(afterA.getItem())
                            .equals(ResourceLocation.parse(
                                    "gt6modern:standalone_multi_item_random_tools_12001")),
                    "cover failure should use the 12001 tool item");
            helper.assertTrue(runtime.wholeCount() == 5, "whole should stay 5");
            h.machine().attachments().remove(
                    org.gt6modern.core.attachment.AttachmentSide.NORTH);

            ItemStack full = tape(12000, 10000);
            full.setCount(64);
            ItemStack before = full.copy();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, full);
            h.player().gameMode.useItemOn(h.player(), helper.getLevel(),
                    h.player().getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(B04MassStorageToolGameTests.northCenter(h),
                            Direction.NORTH, h.abs(), false));
            helper.assertTrue(ItemStack.matches(before, h.player().getMainHandItem()),
                    "full stack should be untouched");
            helper.assertFalse((runtime.mode() & MassStorageState.MODE_SEALED) != 0,
                    "full stack should not seal");
            helper.assertTrue(runtime.wholeCount() == 5, "whole should stay 5");

            helper.getLevel().setBlock(target, Blocks.STONE.defaultBlockState(), 2);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(target), Direction.NORTH, target, false);
            h.player().gameMode.useItemOn(h.player(), helper.getLevel(),
                    h.player().getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            helper.assertFalse((runtime.mode() & MassStorageState.MODE_SEALED) != 0,
                    "non-mass target should not seal");
            ItemStack afterNonMass = h.player().getMainHandItem();
            helper.assertTrue(
                    afterNonMass.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "non-mass failure should use tape");
            helper.assertTrue(
                    BuiltInRegistries.ITEM.getKey(afterNonMass.getItem())
                            .equals(ResourceLocation.parse(
                                    "gt6modern:standalone_multi_item_random_tools_12001")),
                    "non-mass failure should use the 12001 tool item");
            helper.assertTrue(runtime.wholeCount() == 5, "whole should stay 5");

            ItemStack explicit = tape(12001, 10000);
            explicit.remove(Gt6DataComponents.TAPE_REMAINING.get());
            h.player().setItemInHand(InteractionHand.MAIN_HAND, explicit);
            h.player().gameMode.useItemOn(h.player(), helper.getLevel(),
                    h.player().getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(h.player().getMainHandItem().isEmpty(),
                    "tape without remaining should be consumed");
        } finally {
            helper.getLevel().setBlock(target, previous, 2);
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

@GameTest(template = TEMPLATE)
    public static void tapeObstructionAndEventRefusal(GameTestHelper helper) {
        Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 5, 0);
        ServerPlayer player = null;
        BlockState saved = null;
        BlockPos neighbor = h.abs().north();
        try {
            player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.setPos(h.player().getX(), h.player().getY(), h.player().getZ());
            helper.assertTrue(!(player instanceof net.neoforged.neoforge.common.util.FakePlayer),
                    "mock player must not be a NeoForge FakePlayer");

            saved = helper.getLevel().getBlockState(neighbor);
            BlockHitResult hit = new BlockHitResult(B04MassStorageToolGameTests.northCenter(h),
                    Direction.NORTH, h.abs(), false);

            ItemStack held = tape(12000, 10000);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.getLevel().setBlock(neighbor, Blocks.STONE.defaultBlockState(), 2);
            player.gameMode.useItemOn(player, player.level(), player.getItemInHand(InteractionHand.MAIN_HAND),
                    InteractionHand.MAIN_HAND, hit);
            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            helper.assertTrue((runtime.mode() & MassStorageState.MODE_SEALED) == 0,
                    "obstructed tape must not seal");
            ItemStack used = player.getMainHandItem();
            helper.assertTrue(used.getItem() == tape(12001, 10000).getItem(),
                    "initialize must run before obstruction");
            helper.assertTrue(used.get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "remaining must be charged exactly once before obstruction");

            held = tape(12000, 10000);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.getLevel().setBlock(neighbor, Blocks.OAK_TRAPDOOR.defaultBlockState(), 2);
            player.gameMode.useItemOn(player, player.level(), player.getItemInHand(InteractionHand.MAIN_HAND),
                    InteractionHand.MAIN_HAND, hit);
            helper.assertTrue((runtime.mode() & MassStorageState.MODE_SEALED) != 0,
                    "clear path must seal");
            helper.assertTrue(player.getMainHandItem().get(Gt6DataComponents.TAPE_REMAINING.get()) == 10000,
                    "creative player must not consume tape further");

            for (int mode = 0; mode <= 1; mode++) {
                runtime.setMode(0);
                ItemStack before = tape(12000, 10000);
                player.setItemInHand(InteractionHand.MAIN_HAND, before.copy());
                TapeDenyProbe probe = new TapeDenyProbe(player, h.abs(), mode);
                NeoForge.EVENT_BUS.register(probe);
                try {
                    player.gameMode.useItemOn(player, player.level(), player.getItemInHand(InteractionHand.MAIN_HAND),
                            InteractionHand.MAIN_HAND, hit);
                    helper.assertTrue(probe.hits == 1, "probe must fire once mode " + mode);
                    helper.assertTrue(ItemStack.matches(before, player.getMainHandItem()),
                            "denied tape must leave hand unchanged mode " + mode);
                    helper.assertTrue((runtime.mode() & MassStorageState.MODE_SEALED) == 0,
                            "denied tape must not seal mode " + mode);
                } finally {
                    NeoForge.EVENT_BUS.unregister(probe);
                }
            }
        } catch (Throwable t) {
            throw new GameTestAssertException("tape obstruction test failed: " + t);
        } finally {
            if (saved != null) {
                helper.getLevel().setBlock(neighbor, saved, 2);
            }
            if (player != null && helper.getLevel().getServer() != null) {
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
            B04MassStorageExtractionToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

public static final class TapeDenyProbe {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final int mode;
    int hits;

    public TapeDenyProbe(ServerPlayer player, BlockPos pos, int mode) {
        this.player = player;
        this.pos = pos;
        this.mode = mode;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void on(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() != player || event.getLevel() != player.level() || !event.getPos().equals(pos)) return;
        hits++;
        if (mode == 0) event.setUseItem(TriState.FALSE);
        else if (mode == 1) event.setCanceled(true);
    }
}
@GameTest(template = TEMPLATE)
public static void tapeDelegatesThroughThreeSourceCovers(GameTestHelper helper) {
    try {
        int[] coverItemSuffixes = { 1029, 1030, 1021 };
        String[] expectedAttachmentNames = {
                "cover_redstone_conductor_in",
                "cover_redstone_conductor_out",
                "redstone_emitter_cover"
        };
        for (int i = 0; i < coverItemSuffixes.length; i++) {
            B04MassStorageExtractionToolGameTests.cleanup(helper);

            Host h = B04MassStorageExtractionToolGameTests.fresh(helper, "pincers", 150, 0);

            ResourceLocation coverId = ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "standalone_multi_item_technological_" + coverItemSuffixes[i]);
            var coverItem = BuiltInRegistries.ITEM.get(coverId);
            helper.assertTrue(coverItem != Items.AIR, "missing cover item " + coverId);
            ItemStack coverStack = new ItemStack(coverItem, 1);
            h.player().setShiftKeyDown(false);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, coverStack);

            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));

            helper.assertTrue(h.player().getMainHandItem().isEmpty(),
                    "cover install should consume one item cover " + coverItemSuffixes[i]);

            org.gt6modern.core.attachment.SideAttachment attached =
                    h.machine().attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow();
            helper.assertTrue(attached != null,
                    "cover should be installed on NORTH cover " + coverItemSuffixes[i]);

            /* snapshot cover for identity comparison after tape */
            helper.assertTrue(attached.id().equals(
                            org.gt6modern.core.attachment.AttachmentId.gt6Modern(expectedAttachmentNames[i])),
                    "installed cover id should be " + expectedAttachmentNames[i]
                            + " was " + attached.id());

            h.machine().massStorage().setMode(
                    h.machine().massStorage().mode() | MassStorageState.MODE_OVERFLOW);

            boolean sneak = (i & 1) == 1;
            h.player().setShiftKeyDown(sneak);
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tape(12000, 10000));

            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                    Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));

            CatalogMassStorageRuntime runtime = h.machine().massStorage();
            int mode = runtime.mode();
            helper.assertTrue((mode & MassStorageState.MODE_SEALED) != 0,
                    "tape should seal through cover " + coverItemSuffixes[i]);
            helper.assertTrue((mode & MassStorageState.MODE_OVERFLOW) != 0,
                    "tape should preserve overflow bit through cover " + coverItemSuffixes[i]);
            helper.assertTrue(runtime.wholeCount() == 150,
                    "tape should not change whole count through cover " + coverItemSuffixes[i]);
            helper.assertTrue(runtime.filterStack() != null
                            && !runtime.filterStack().isEmpty()
                            && runtime.filterStack().is(Items.IRON_INGOT),
                    "tape should not change filter through cover " + coverItemSuffixes[i]);
            helper.assertTrue(runtime.partialUnits() == 0,
                    "tape should not change partial through cover " + coverItemSuffixes[i]);

            ItemStack after = h.player().getMainHandItem();
            helper.assertTrue(after.getCount() == 1,
                    "tape should stay one item through cover " + coverItemSuffixes[i]);
            helper.assertTrue(after.get(Gt6DataComponents.TAPE_REMAINING.get()) == 9850,
                    "tape should charge exactly 150 through cover " + coverItemSuffixes[i]);
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(after.getItem()).equals(
                            ResourceLocation.fromNamespaceAndPath(
                                    "gt6modern", "standalone_multi_item_random_tools_12001")),
                    "tape should transmute to 12001 through cover " + coverItemSuffixes[i]);
            helper.assertTrue(
                    Component.literal("tape").equals(after.get(DataComponents.CUSTOM_NAME)),
                    "tape custom name should survive through cover " + coverItemSuffixes[i]);

            org.gt6modern.core.attachment.SideAttachment afterAttached =
                    h.machine().attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).orElseThrow();
            helper.assertTrue(afterAttached != null,
                    "cover should remain installed after tape " + coverItemSuffixes[i]);
            helper.assertTrue(afterAttached.equals(attached),
                    "cover identity should be unchanged after tape " + coverItemSuffixes[i]);
        }
    } finally {
        B04MassStorageExtractionToolGameTests.cleanup(helper);
    }
    helper.succeed();
}

}
