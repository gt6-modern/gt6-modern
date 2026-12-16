// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04SelectorTagInteractionGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_selector_wire", timeoutTicks = 200)
    public void selectorTagInteractionAllConfigs(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 3, 3);
        helper.setBlock(rel, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/redstone_wire/27000")));
        BlockPos abs = helper.absolutePos(rel);
        CatalogTransportBlockEntity wire = (CatalogTransportBlockEntity) helper.getBlockEntity(rel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0, -0.5), Direction.NORTH, abs, false);

        var seq = helper.startSequence();

        for (int config = 0; config <= 15; config++) {
            final int cfg = config;
            seq.thenExecute(() -> {
                wire.setAttachmentMode((cfg + 1) & 15);
                var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                try {
                    player.setGameMode(GameType.SURVIVAL);
                    player.setPos(abs.getX() + 2, abs.getY(), abs.getZ());
                    player.setShiftKeyDown(false);
                    player.getInventory().clearContent();
                    ItemStack stack = new ItemStack(Gt6Items.SELECTOR_TAG.get());
                    stack.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), cfg);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    SideAttachmentInteractions.useItemOn(stack, helper.getLevel(), abs, player, hit);
                    helper.assertTrue(stack.getCount() == 0, "stack not consumed for config " + cfg);
                    helper.assertTrue(wire.attachmentMode() == cfg, "mode mismatch after install config " + cfg);
                    SideAttachment installed = GameTestAssertions.present(wire.attachments().attachment(AttachmentSide.NORTH), "B04SelectorTagInteractionGameTests.java:53: wire.attachments().attachment(AttachmentSide.NORTH)");
                    helper.assertTrue(Integer.parseInt(installed.state().require("mode")) == cfg, "installed mode mismatch config " + cfg);
                } finally {
                    player.discard();
                }
            });
            seq.thenIdle(2);
            seq.thenExecute(() -> helper.assertTrue(wire.attachmentMode() == cfg, "mode not stable config " + cfg));
            seq.thenExecute(() -> {
                var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                try {
                    player.setGameMode(GameType.SURVIVAL);
                    player.setPos(abs.getX() + 2, abs.getY(), abs.getZ());
                    player.setShiftKeyDown(true);
                    player.getInventory().clearContent();
                    SideAttachmentInteractions.useWithoutItem(helper.getLevel(), abs, player, hit);
                    ItemStack hand = player.getInventory().getItem(0);
                    helper.assertTrue(!hand.isEmpty(), "no removal result for config " + cfg);
                    helper.assertTrue(hand.getCount() == 1, "removal count != 1 for config " + cfg);
                    helper.assertTrue(hand.is(Gt6Items.SELECTOR_TAG.get()), "removal wrong item for config " + cfg);
                    helper.assertTrue(Integer.valueOf(cfg).equals(hand.get(Gt6DataComponents.SELECTOR_CONFIGURATION.get())), "removal config mismatch for config " + cfg);
                    helper.assertTrue(!wire.attachments().attachment(AttachmentSide.NORTH).isPresent(), "face not empty after removal config " + cfg);
                    helper.assertTrue(wire.attachmentMode() == 0, "mode not 0 after removal config " + cfg);
                } finally {
                    player.discard();
                }
            });
        }

        for (int bad = 16; bad <= 24; bad++) {
            final int cfg = bad;
            seq.thenExecute(() -> {
                wire.setAttachmentMode(7);
                var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                try {
                    player.setGameMode(GameType.SURVIVAL);
                    player.setPos(abs.getX() + 2, abs.getY(), abs.getZ());
                    player.setShiftKeyDown(false);
                    player.getInventory().clearContent();
                    ItemStack stack = new ItemStack(Gt6Items.SELECTOR_TAG.get());
                    stack.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), cfg);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    SideAttachmentInteractions.useItemOn(stack, helper.getLevel(), abs, player, hit);
                    helper.assertTrue(stack.getCount() == 1, "bad config stack count changed for config " + cfg);
                    helper.assertTrue(!wire.attachments().attachment(AttachmentSide.NORTH).isPresent(), "face attached for bad config " + cfg);
                    helper.assertTrue(wire.attachmentMode() == 7, "mode changed for bad config " + cfg);
                } finally {
                    player.discard();
                }
            });
        }

        seq.thenSucceed();
    }
}
