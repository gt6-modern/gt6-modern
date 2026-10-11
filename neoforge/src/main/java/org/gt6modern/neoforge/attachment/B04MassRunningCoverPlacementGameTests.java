// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassRunningCoverPlacementGameTests {
    private static final BlockPos REL = new BlockPos(3, 2, 3);
    private static final int[] RUNNING_IDS = {
        1002, 1003, 1006, 1009, 1010, 1011, 1012, 1013, 1015, 1016, 1017, 1019
    };

    private B04MassRunningCoverPlacementGameTests() {}

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void massStorage6996RejectsRunningCovers(GameTestHelper helper) {
        runMass(helper, "gt6modern:machine/storage_item/6996");
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void massStorage6000186RejectsRunningCovers(GameTestHelper helper) {
        runMass(helper, "gt6modern:machine/storage_item/6000186");
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void nonMassBasicProcessing20021KeepsRunningCover(GameTestHelper helper) {
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/basic_processing/20021")).get();
        BlockState state = block.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        clearNeighbors(helper);
        helper.setBlock(REL, state);
        try {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(REL)) instanceof MachineBlockEntity machine)
                || machine.massStorage() != null) {
                throw new GameTestAssertException("20021 must be a nonMass MachineBlockEntity fixture");
            }
            ServerPlayer player = player(helper);
            ItemStack cover = cover(1002, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, cover);
            use(helper, player, Direction.NORTH);
            if (cover.getCount() != 1) {
                throw new GameTestAssertException("nonMass 1002 must install (2->1)");
            }
            SideAttachment installed = machine.attachments().attachment(AttachmentSide.NORTH)
                .orElseThrow(() -> new GameTestAssertException("nonMass 1002 install did not register a cover"));
            var expected = Gt6Attachments.CATALOG
                .byItem(NamespacedId.parse("gt6modern:standalone_multi_item_technological_1002"))
                .orElseThrow().id();
            if (!expected.equals(installed.id())) {
                throw new GameTestAssertException("nonMass 1002 installed unexpected identity: " + installed.id());
            }
        } finally {
            clearNeighbors(helper);
            helper.setBlock(REL, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void runMass(GameTestHelper helper, String blockId) {
        Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(blockId)).get();
        BlockState state = block.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        for (int id : RUNNING_IDS) {
            clearNeighbors(helper);
            helper.setBlock(REL, state);
            try {
                MachineBlockEntity machine = mass(helper);
                ServerPlayer player = player(helper);
                ItemStack cover = cover(id, 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, cover);
                use(helper, player, Direction.NORTH);
                if (cover.getCount() != 2) {
                    throw new GameTestAssertException(id + " must be rejected on Mass host");
                }
                if (machine.attachments().attachment(AttachmentSide.NORTH).isPresent()) {
                    throw new GameTestAssertException(id + " must not install a cover");
                }
            } finally {
                clearNeighbors(helper);
                helper.setBlock(REL, Blocks.AIR);
            }
        }
        clearNeighbors(helper);
        helper.setBlock(REL, state);
        try {
            MachineBlockEntity machine = mass(helper);
            ServerPlayer player = player(helper);
            ItemStack rejected = cover(1005, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, rejected);
            use(helper, player, Direction.NORTH);
            if (rejected.getCount() != 2
                || machine.attachments().attachment(AttachmentSide.NORTH).isPresent()) {
                throw new GameTestAssertException("1005 must remain rejected on Mass host");
            }
        } finally {
            clearNeighbors(helper);
            helper.setBlock(REL, Blocks.AIR);
        }
        clearNeighbors(helper);
        helper.setBlock(REL, state);
        try {
            MachineBlockEntity machine = mass(helper);
            ServerPlayer player = player(helper);
            ItemStack accepted = cover(1025, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, accepted);
            use(helper, player, Direction.NORTH);
            if (accepted.getCount() != 1) {
                throw new GameTestAssertException("1025 must install on Mass host (2->1)");
            }
            SideAttachment installed = machine.attachments().attachment(AttachmentSide.NORTH)
                .orElseThrow(() -> new GameTestAssertException("1025 install did not register a cover"));
            var expected = Gt6Attachments.CATALOG
                .byItem(NamespacedId.parse("gt6modern:standalone_multi_item_technological_1025"))
                .orElseThrow().id();
            if (!expected.equals(installed.id())) {
                throw new GameTestAssertException("1025 installed unexpected identity: " + installed.id());
            }
            machine.attachments().refreshHostState(side -> 0);
            if (!machine.attachments().hostState().stopped()) {
                throw new GameTestAssertException("1025 must drive stopped cover control on Mass host");
            }
            machine.attachments().refreshHostState(side -> 15);
            if (machine.attachments().hostState().stopped()) {
                throw new GameTestAssertException("1025 must not be stopped with full signal on Mass host");
            }
        } finally {
            clearNeighbors(helper);
            helper.setBlock(REL, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void clearNeighbors(GameTestHelper helper) {
        for (Direction direction : Direction.values()) {
            helper.setBlock(REL.relative(direction), Blocks.AIR);
        }
    }

    private static MachineBlockEntity mass(GameTestHelper helper) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(REL)) instanceof MachineBlockEntity machine
            && machine.massStorage() != null) {
            return machine;
        }
        throw new GameTestAssertException("expected Mass MachineBlockEntity fixture");
    }

    private static ServerPlayer player(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(REL);
        FakePlayer player = new FakePlayer(helper.getLevel(),
            new GameProfile(UUID.randomUUID(), "b04-mass-running-test"));
        player.setGameMode(GameType.SURVIVAL);
        if (player.isCreative() || player.isSpectator()) {
            throw new GameTestAssertException("fixture must be survival noncreative");
        }
        player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 2.5);
        return player;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, Direction face) {
        BlockPos abs = helper.absolutePos(REL);
        Vec3 hit = new Vec3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ());
        BlockHitResult blockHit = new BlockHitResult(hit, face, abs, false);
        InteractionResult result = player.gameMode.useItemOn(
            player, player.level(), player.getItemInHand(InteractionHand.MAIN_HAND),
            InteractionHand.MAIN_HAND, blockHit
        );
        if (result == InteractionResult.FAIL) {
            throw new GameTestAssertException("placement interaction unexpectedly failed");
        }
    }

    private static ItemStack cover(int suffix, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_technological_" + suffix));
        if (item == null || item == Items.AIR) {
            throw new GameTestAssertException("missing catalog item " + suffix);
        }
        return new ItemStack(item, count);
    }
}
