// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyEndpointCoverRemovalGameTests {

    private static final BlockPos SUPPORT = new BlockPos(3, 1, 3);
    private static final BlockPos POS = SUPPORT.above();
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final Direction[] SIDES = {
        Direction.NORTH, Direction.SOUTH, Direction.EAST,
        Direction.WEST, Direction.UP, Direction.DOWN
    };

    @GameTest(template = TEMPLATE)
    public void batteryBoxConservesInstalledCoversAndContentsOnce(GameTestHelper helper) {
        var catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.getByLegacyId(10080).getFirst();
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse(entry.id().toString())).get();
        require(block instanceof BatteryBoxBlock, "battery box block expected");

        helper.setBlock(SUPPORT, Blocks.STONE);
        BlockState state = block.defaultBlockState();
        helper.setBlock(POS, state);
        require(helper.getBlockEntity(POS) instanceof BatteryBoxBlockEntity,
            "battery box BE expected");
        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(POS);

        IItemHandler handler = box.itemHandler(null);
        require(handler != null, "box handler present");
        List<ItemStack> expectedInventory = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/battery_box/14000")).get());
            stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                new BatteryItemEnergy(slot + 1, 16_000L));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("slot-" + slot));
            expectedInventory.add(stack.copy());
            require(handler.insertItem(slot, stack.copy(), false).isEmpty(),
                "box slot " + slot + " accept");
        }

        ServerPlayer player = survivalPlayer(helper);
        try {
            List<ItemStack> expectedCovers = new ArrayList<>();
            installSixCovers(helper, player, expectedCovers);

            // same-block FACING change must retain BE, all slots and all covers, no drops
            AABB area = new AABB(helper.absolutePos(POS)).inflate(2.0D);
            helper.setBlock(POS, state.setValue(BlockStateProperties.FACING, Direction.SOUTH));
            require(helper.getBlockEntity(POS) == box, "FACING change kept BE");
            require(installedCount(box.attachments()) == 6, "FACING change dropped covers");
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                require(ItemStack.isSameItemSameComponents(
                    handler.getStackInSlot(slot), expectedInventory.get(slot)),
                    "FACING change altered slot " + slot);
            }
            require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "no drops before removal");

            List<ItemStack> expected = new ArrayList<>(expectedCovers);
            expected.addAll(expectedInventory);

            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            assertWorldMultiset(helper, area, expected);
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                require(handler.getStackInSlot(slot).isEmpty(), "battery slot " + slot + " cleared");
            }
            require(installedCount(box.attachments()) == 0, "battery covers cleared");

            SideAttachmentComponent stale = box.attachments();
            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            SideAttachmentInteractions.dropCovers(helper.getLevel(), helper.absolutePos(POS), stale);
            assertWorldMultiset(helper, area, expected);
            require(installedCount(stale) == 0, "stale covers empty");

            discardItems(helper, area);
            helper.succeed();
        } finally {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            player.closeContainer();
            player.getInventory().clearContent();
            player.connection.getConnection().disconnect(Component.literal("Cover removal fixture finished"));
            player.discard();
        }
    }

    @GameTest(template = TEMPLATE)
    public void converterConservesInstalledCoversOnce(GameTestHelper helper) {
        Block block = blockForLegacyId(10040);
        require(block instanceof EnergyConverterBlock, "converter block expected");

        helper.setBlock(SUPPORT, Blocks.STONE);
        BlockState state = block.defaultBlockState();
        helper.setBlock(POS, state);
        require(helper.getBlockEntity(POS) instanceof EnergyConverterBlockEntity,
            "converter BE expected");
        EnergyConverterBlockEntity converter = (EnergyConverterBlockEntity) helper.getBlockEntity(POS);

        ServerPlayer player = survivalPlayer(helper);
        try {
            List<ItemStack> expected = new ArrayList<>();
            installSixCovers(helper, player, expected);

            AABB area = new AABB(helper.absolutePos(POS)).inflate(2.0D);
            helper.setBlock(POS, state.setValue(BlockStateProperties.FACING, Direction.SOUTH));
            require(helper.getBlockEntity(POS) == converter, "FACING change kept BE");
            require(installedCount(converter.attachments()) == 6, "FACING change dropped covers");
            require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "no drops before removal");

            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            assertWorldMultiset(helper, area, expected);
            require(installedCount(converter.attachments()) == 0, "converter covers cleared");

            SideAttachmentComponent stale = converter.attachments();
            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            SideAttachmentInteractions.dropCovers(helper.getLevel(), helper.absolutePos(POS), stale);
            assertWorldMultiset(helper, area, expected);
            require(installedCount(stale) == 0, "stale covers empty");

            discardItems(helper, area);
            helper.succeed();
        } finally {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            player.closeContainer();
            player.getInventory().clearContent();
            player.connection.getConnection().disconnect(Component.literal("Cover removal fixture finished"));
            player.discard();
        }
    }

    @GameTest(template = TEMPLATE)
    public void genericMachineConservesCoversAndRespectsManualRemoval(GameTestHelper helper) {
        Block block = blockForLegacyId(20021);
        require(block instanceof MachineBlock, "generic machine block expected");

        helper.setBlock(SUPPORT, Blocks.STONE);
        BlockState state = block.defaultBlockState();
        helper.setBlock(POS, state);
        require(helper.getBlockEntity(POS) instanceof MachineBlockEntity,
            "generic machine BE expected");
        MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(POS);

        ServerPlayer player = survivalPlayer(helper);
        try {
            List<ItemStack> expected = new ArrayList<>();
            installSixCovers(helper, player, expected);

            AABB area = new AABB(helper.absolutePos(POS)).inflate(2.0D);
            helper.setBlock(POS, state.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
            require(helper.getBlockEntity(POS) == machine, "FACING change kept BE");
            require(installedCount(machine.attachments()) == 6, "FACING change dropped covers");
            require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "no drops before removal");

            // Crafting1001 follows the source paid crowbar path, never empty-hand removal.
            ItemStack catalogCover = expected.remove(expected.size() - 1);
            ItemStack crowbar = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:standalone_tool_crowbar")));
            ToolItemStateAdapter.write(crowbar, new ToolItemState(1,
                MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
                100_000, 5_000, 0, 0, 0, "default"));
            ItemStack expectedPaid = crowbar.copy();
            ToolItemStateAdapter.write(expectedPaid, ToolItemStateAdapter.prepareUse(
                expectedPaid, "crowbar", 10000L, RandomSource.create(42)).orElseThrow());
            player.setItemInHand(InteractionHand.MAIN_HAND, crowbar);
            ItemInteractionResult removal = SideAttachmentInteractions.useItemOn(
                player.getMainHandItem(), helper.getLevel(), helper.absolutePos(POS),
                player, hitFor(helper, Direction.DOWN));
            require(removal == ItemInteractionResult.SUCCESS, "paid manual removal handled");
            require(ItemStack.matches(expectedPaid, player.getMainHandItem()),
                "manual removal charges exact crowbar work10000 once");
            require(countInInventory(player, catalogCover) == catalogCover.getCount(),
                "manual removal returned catalog cover");
            require(installedCount(machine.attachments()) == 5, "one cover removed manually");
            require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "no drops from manual removal");

            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            assertWorldMultiset(helper, area, expected);
            require(countInInventory(player, catalogCover) == catalogCover.getCount(),
                "manual cover not re-dropped on break");
            require(installedCount(machine.attachments()) == 0, "generic covers cleared");

            SideAttachmentComponent stale = machine.attachments();
            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            SideAttachmentInteractions.dropCovers(helper.getLevel(), helper.absolutePos(POS), stale);
            assertWorldMultiset(helper, area, expected);
            require(installedCount(stale) == 0, "stale covers empty");

            discardItems(helper, area);
            helper.succeed();
        } finally {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            player.closeContainer();
            player.getInventory().clearContent();
            player.connection.getConnection().disconnect(Component.literal("Cover removal fixture finished"));
            player.discard();
        }
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(
            new GameProfile(UUID.randomUUID(), "cover-removal"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
            cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)).add(0, 0, 1.5));
        return player;
    }

    private static void installSixCovers(GameTestHelper helper, Player player, List<ItemStack> installed) {
        for (int index = 0; index < SIDES.length; index++) {
            ItemStack cover = index == SIDES.length - 1 ? catalogCover() : starterCover(index);
            installed.add(cover.copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, cover.copy());
            BlockHitResult hit = hitFor(helper, SIDES[index]);
            InteractionHand hand = InteractionHand.MAIN_HAND;
            int before = player.getItemInHand(hand).getCount();
            ItemInteractionResult used = SideAttachmentInteractions.useItemOn(
                player.getItemInHand(hand), helper.getLevel(), helper.absolutePos(POS), player, hit);
            require(used == ItemInteractionResult.SUCCESS,
                "cover install handled on " + SIDES[index]);
            require(player.getItemInHand(hand).getCount() == before - 1,
                "cover consumed on " + SIDES[index]);
            SideAttachmentHost host = (SideAttachmentHost) helper.getBlockEntity(POS);
            var installedSide = org.gt6modern.neoforge.attachment.AttachmentDirections
                .attachmentSide(SIDES[index]);
            require(host.attachments().attachment(installedSide).isPresent(),
                "cover present on " + SIDES[index]);
        }
        SideAttachmentHost host = (SideAttachmentHost) helper.getBlockEntity(POS);
        require(installedCount(host.attachments()) == 6, "six covers installed");
    }

    private static ItemStack starterCover(int index) {
        return switch (index) {
            case 0, 3 -> new ItemStack(Gt6Items.SHUTTER_COVER.get());
            case 1, 4 -> new ItemStack(Gt6Items.COVER_CONTROLLER.get());
            default -> new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        };
    }

    private static ItemStack catalogCover() {
        return new ItemStack(Gt6Items.catalogStandaloneItems()
            .get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1001"))
            .get());
    }

    private static BlockHitResult hitFor(GameTestHelper helper, Direction direction) {
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
        Vec3 hitPos = center.add(
            direction.getStepX() * 0.5D,
            direction.getStepY() * 0.5D,
            direction.getStepZ() * 0.5D);
        return new BlockHitResult(hitPos, direction, helper.absolutePos(POS), false);
    }

    private static int installedCount(SideAttachmentComponent component) {
        int count = 0;
        for (AttachmentSide side : AttachmentSide.values()) {
            if (component.attachment(side).isPresent()) {
                count++;
            }
        }
        return count;
    }

    private static int countInInventory(Player player, ItemStack wanted) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (ItemStack.isSameItemSameComponents(stack, wanted)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void assertWorldMultiset(
        GameTestHelper helper, AABB area, List<ItemStack> expected
    ) {
        List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        int totalExpected = 0;
        for (ItemStack stack : expected) {
            totalExpected += stack.getCount();
        }
        int totalActual = 0;
        for (ItemEntity entity : entities) {
            totalActual += entity.getItem().getCount();
        }
        require(totalActual == totalExpected,
            "world item total expected " + totalExpected + " got " + totalActual);
        for (ItemStack wanted : expected) {
            int expectedCount = 0;
            for (ItemStack stack : expected) {
                if (ItemStack.isSameItemSameComponents(stack, wanted)) {
                    expectedCount += stack.getCount();
                }
            }
            int actualCount = 0;
            for (ItemEntity entity : entities) {
                if (ItemStack.isSameItemSameComponents(entity.getItem(), wanted)) {
                    actualCount += entity.getItem().getCount();
                }
            }
            require(actualCount == expectedCount,
                "world item count for " + wanted.getHoverName().getString()
                    + " expected " + expectedCount + " got " + actualCount);
        }
    }

    private static void discardItems(GameTestHelper helper, AABB area) {
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
            entity.discard();
        }
    }

    private static Block blockForLegacyId(int legacyId) {
        var catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.getByLegacyId(legacyId).getFirst();
        return Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse(entry.id().toString())).get();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
