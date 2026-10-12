// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Registered-world cover interactions through ordinary in-process server players, not TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelineCoverGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SOURCE = new BlockPos(1, 2, 2);
    private static final BlockPos TARGET = new BlockPos(3, 2, 2);
    private static final BlockPos CHEST = new BlockPos(4, 2, 2);

    @GameTest(template = TEMPLATE)
    public static void heldFacadeHonorsLateFilterConfigurationAndRemoval(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            var held = source.itemHandler(Direction.NORTH);
            require(held.getSlots() == 27, "one-segment chest route missing");
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get()));
            require(player.getMainHandItem().isEmpty(), "install did not consume filter");
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Items.IRON_INGOT));
            require(player.getMainHandItem().getCount() == 1, "filter configuration consumed sample");
            require(held == source.itemHandler(Direction.NORTH), "cover change replaced stable facade");
            require(held.insertItem(0, new ItemStack(Items.GOLD_INGOT, 3), false).getCount() == 3, "held facade bypassed late filter");
            require(held.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), true).isEmpty(), "allowed simulation rejected");
            require(chest(helper).getItem(0).isEmpty(), "simulation changed remote chest");
            require(held.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty(), "allowed insert failed");
            require(held.extractItem(0, 3, false).isEmpty() && chest(helper).getItem(0).getCount() == 3, "pipeline allowed extraction");
            require(source.itemHandler(null).insertItem(1, new ItemStack(Items.GOLD_INGOT), false).isEmpty(), "unknown-side access changed existing cover rule");
            player.setShiftKeyDown(true);
            putAndClick(player, source.getBlockPos(), Direction.NORTH, ItemStack.EMPTY);
            player.setShiftKeyDown(false);
            require(source.attachments().attachment(AttachmentSide.NORTH).isEmpty(), "sneak removal left filter installed");
            require(count(player, Gt6Items.ITEM_FILTER_COVER.get()) == 1, "filter was not returned once");
            require(held.insertItem(2, new ItemStack(Items.GOLD_INGOT), false).isEmpty(), "held facade failed to reopen after removal");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void shutterUpdatesHeldFacadeAndReceiverStopDoesNotGateIncomingItems(GameTestHelper helper) {
        var source = line(helper);
        var target = (LongDistanceItemPipelineBlockEntity) helper.getBlockEntity(TARGET);
        var player = player(helper, source.getBlockPos());
        try {
            var held = source.itemHandler(Direction.UP);
            require(held.getSlots() == 27, "route missing");
            putAndClick(player, source.getBlockPos(), Direction.UP, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
            require(held.insertItem(0, new ItemStack(Items.STONE), false).isEmpty(), "normal shutter on running host should allow");
            putAndClick(player, source.getBlockPos(), Direction.UP, ItemStack.EMPTY);
            require(held.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1, "inverted shutter did not gate held facade");
            putAndClick(player, target.getBlockPos(), Direction.WEST, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
            putAndClick(player, target.getBlockPos(), Direction.WEST, ItemStack.EMPTY);
            target.setStopped(true);
            require(source.itemHandler(Direction.SOUTH).insertItem(1, new ItemStack(Items.IRON_INGOT), false).isEmpty(), "receiver stop/cover incorrectly became incoming gate");
            require(chest(helper).getItem(1).is(Items.IRON_INGOT), "receiver destination not reached");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actual1005InstallNeighbourSignalInvertAndRemoveControlSource(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            Item switchItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1005"));
            require(switchItem != Items.AIR, "missing actual1005 item");
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(switchItem));
            require(source.stopped(), "unpowered installed1005 did not stop source immediately");
            require(source.itemHandler(Direction.SOUTH).insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1, "stopped source transferred");
            helper.getLevel().setBlockAndUpdate(source.getBlockPos().north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            require(!source.stopped(), "neighbour power did not start source");
            require(source.itemHandler(Direction.SOUTH).insertItem(0, new ItemStack(Items.STONE), false).isEmpty(), "powered source rejected");
            ItemStack screwdriver = tool("screwdriver");
            putAndClick(player, source.getBlockPos(), Direction.NORTH, screwdriver);
            require(source.stopped(), "inverted powered1005 did not stop source");
            require(ToolItemStateAdapter.read(screwdriver).orElseThrow().damage() == 10, "1005 screwdriver did not pay source1000");
            helper.getLevel().setBlockAndUpdate(source.getBlockPos().north(), Blocks.AIR.defaultBlockState());
            require(!source.stopped(), "inverted unpowered1005 did not start source");
            helper.getLevel().setBlockAndUpdate(source.getBlockPos().north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            require(source.stopped(), "second signal transition failed");
            player.setShiftKeyDown(true);
            putAndClick(player, source.getBlockPos(), Direction.NORTH, ItemStack.EMPTY);
            player.setShiftKeyDown(false);
            require(!source.stopped(), "controller removal did not force ON");
            require(count(player, switchItem) == 1, "controller not returned exactly once");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actualBreakCarriesOnlyCoversAndNeverDropsOrClonesRemoteContents(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get()));
            source.itemHandler(Direction.UP).insertItem(0, new ItemStack(Items.DIAMOND, 17), false);
            source.setStopped(true);
            var expectedCovers = source.attachments().attachment(AttachmentSide.NORTH);
            var heldFacade = source.itemHandler(Direction.UP);
            player.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench"));
            require(player.gameMode.destroyBlock(source.getBlockPos()), "actual survival break failed");
            require(chest(helper).getItem(0).getCount() == 17, "breaking endpoint changed remote contents");
            require(heldFacade.getSlots() == 0, "removed endpoint facade stayed live");
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(source.getBlockPos()).inflate(1));
            require(drops.size() == 1 && drops.getFirst().getItem().is(endpointBlock().asItem()), "break must drop exactly one portable endpoint, no remote items or loose cover");
            ItemStack portable = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            var covers = ItemPipelineState.readPortable(portable, endpointBlock().asItem()).orElseThrow();
            require(!portable.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag()
                .getCompound(ItemPipelineState.PORTABLE_KEY).contains("stopped"), "portable leaked stopped flag");
            BlockPos anchor = helper.absolutePos(new BlockPos(1, 1, 4));
            helper.getLevel().setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
            // The original player position occupies anchor.above(); move clear before real BlockItem placement.
            player.setPos(anchor.getX() + 0.5, anchor.getY() + 1.0, anchor.getZ() - 2.5);
            player.setXRot(65);
            putAndClick(player, anchor, Direction.UP, portable);
            var placed = (LongDistanceItemPipelineBlockEntity) helper.getLevel().getBlockEntity(anchor.above());
            require(placed != null && !placed.stopped() && placed.targetHint().isEmpty(), "portable retained world stop/target");
            require(placed.attachments().attachment(AttachmentSide.NORTH).equals(expectedCovers), "portable lost cover");
            require(covers.equals(placed.attachments().savePersistent()), "portable cover state changed");
            require(chest(helper).getItem(0).getCount() == 17, "placement cloned or changed remote items");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void oldGenericSaveIdMigratesThroughActualLoadStaticAndResavesDedicatedIdentity(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get()));
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Items.GOLD_INGOT));
            var old = new net.minecraft.nbt.CompoundTag(); old.putString("id", "gt6modern:machine_storage_item");
            var machine = new net.minecraft.nbt.CompoundTag(); machine.putInt("schema_version", 2);
            machine.putString("machine_id", ItemPipelineState.MACHINE_ID); machine.put("covers", source.attachments().savePersistent());
            old.put("gt6modern_machine", machine);
            var restored = BlockEntity.loadStatic(source.getBlockPos(), source.getBlockState(), old, helper.getLevel().registryAccess());
            require(restored instanceof LongDistanceItemPipelineBlockEntity, "old generic id did not dispatch10060 dedicated BE");
            var endpoint = (LongDistanceItemPipelineBlockEntity) restored;
            require(endpoint.attachments().savePersistent().equals(source.attachments().savePersistent()), "old generic cover configuration was lost");
            var saved = endpoint.saveWithFullMetadata(helper.getLevel().registryAccess());
            require(saved.getString("id").equals("gt6modern:long_distance_item_pipeline") && saved.contains(ItemPipelineState.WORLD_KEY), "migrated BE did not save dedicated identity/schema");
            require(!saved.contains("gt6modern_machine"), "old generic envelope retained");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void freshWorldStateRestoresStopHintAndFilterWithoutRevivingOldFacade(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get()));
            putAndClick(player, source.getBlockPos(), Direction.NORTH, new ItemStack(Items.IRON_INGOT));
            var held = source.itemHandler(Direction.NORTH);
            require(held.insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty(), "initial route missing");
            source.setStopped(true);
            var saved = source.saveWithFullMetadata(helper.getLevel().registryAccess());
            var state = source.getBlockState();
            helper.getLevel().setBlockAndUpdate(source.getBlockPos(), Blocks.AIR.defaultBlockState());
            helper.setBlock(SOURCE, state);
            var fresh = (LongDistanceItemPipelineBlockEntity) helper.getBlockEntity(SOURCE);
            fresh.loadWithComponents(saved, helper.getLevel().registryAccess());
            require(source.isRemoved() && fresh != source && held.getSlots() == 0, "old source facade survived replacement");
            require(fresh.stopped() && fresh.targetHint().orElseThrow().equals(helper.absolutePos(TARGET)), "world stop/hint was lost");
            var restored = fresh.itemHandler(Direction.NORTH);
            require(restored.insertItem(0, new ItemStack(Items.IRON_INGOT), false).getCount() == 1, "loaded stopped source transferred");
            fresh.setStopped(false);
            require(restored.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).getCount() == 1, "loaded filter was lost");
            require(restored.insertItem(0, new ItemStack(Items.IRON_INGOT), false).isEmpty(), "fresh loaded source did not reconstruct route");
            require(chest(helper).getItem(0).getCount() == 3, "save/load duplicated or lost remote contents");
            // Generate the real live-Level packet, then exercise NeoForge's client packet entry.
            var client = new LongDistanceItemPipelineBlockEntity(fresh.getBlockPos(), fresh.getBlockState());
            client.onDataPacket(null, fresh.getUpdatePacket(), helper.getLevel().registryAccess());
            require(!client.attachments().visibleVisuals(true).isEmpty()
                && client.attachments().visibleVisuals(true).equals(fresh.attachments().currentVisuals()),
                "actual install packet did not synchronize cover visuals");
            player.setShiftKeyDown(true);
            putAndClick(player, fresh.getBlockPos(), Direction.NORTH, ItemStack.EMPTY);
            player.setShiftKeyDown(false);
            client.onDataPacket(null, fresh.getUpdatePacket(), helper.getLevel().registryAccess());
            require(client.attachments().visibleVisuals(true).isEmpty()
                && fresh.attachments().currentVisuals().isEmpty(), "actual removal packet left a stale cover visual");
            require(chest(helper).getItem(0).getCount() == 3, "cover packet/removal changed remote contents");
        } finally { close(player); }
        helper.succeed();
    }

    private static LongDistanceItemPipelineBlockEntity line(GameTestHelper helper) {
        var state = endpointBlock().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        helper.setBlock(SOURCE, state); helper.setBlock(TARGET, state);
        helper.setBlock(new BlockPos(2, 2, 2), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:longdistpipe_01")));
        helper.setBlock(CHEST, Blocks.CHEST);
        return (LongDistanceItemPipelineBlockEntity) helper.getBlockEntity(SOURCE);
    }
    private static Block endpointBlock() { return Gt6Blocks.machineBlocks().get(ResourceLocation.parse(ItemPipelineState.MACHINE_ID)).get(); }
    private static ChestBlockEntity chest(GameTestHelper helper) { return (ChestBlockEntity) helper.getBlockEntity(CHEST); }
    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-item-covers"), false);
        var player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(near.getX() + 0.5, near.getY() + 0.5, near.getZ() + 2.5);
        return player;
    }
    private static void close(ServerPlayer player) {
        player.getInventory().clearContent(); player.closeContainer();
        player.getServer().getPlayerList().remove(player);
        player.connection.getConnection().disconnect(net.minecraft.network.chat.Component.literal("Item pipeline cover test finished"));
    }
    private static void putAndClick(ServerPlayer player, BlockPos pos, Direction side, ItemStack item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5), side, pos, false);
        require(player.gameMode.useItemOn(player, player.level(), item, InteractionHand.MAIN_HAND, hit).consumesAction(), "cover/item interaction was not handled");
    }
    private static ItemStack tool(String suffix) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 10000, 0, 0, 0, 0, "default"));
        return stack;
    }
    private static int count(ServerPlayer player, Item item) {
        int count = 0; for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(item)) count += player.getInventory().getItem(i).getCount(); return count;
    }
    private static void require(boolean value, String message) { if (!value) throw new GameTestAssertException(message); }
}
