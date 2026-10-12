// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-process connected survival players exercise vanilla authority; these are not TCP-client tests. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04EnderGarbageBinMenuGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_ender_garbage_bin_menu";
    private static final BlockPos BIN = new BlockPos(1, 2, 1);

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sourceGridNormalClicksTwoPlayersAndRepeatedVanillaStateRequests(GameTestHelper helper) {
        MachineBlockEntity host = place(helper);
        ServerPlayer a = player(helper, host), b = player(helper, host);
        ItemStack fixture = fixture("authority");
        try {
            EnderGarbageBinMenu first = open(helper, host, a), second = open(helper, host, b);
            require(first.slots.size() == 45, "expected9 machine and36 player slots");
            for (int i = 0; i < 9; i++) {
                require(first.getSlot(i).x == 62 + (i % 3) * 18 && first.getSlot(i).y == 17 + (i / 3) * 18,
                    "source3x3 coordinates differ at slot" + i);
            }
            a.getInventory().setItem(0, fixture.copyWithCount(64));
            first.clicked(36, 0, ClickType.PICKUP, a);
            require(first.getCarried().getCount() == 64 && a.getInventory().getItem(0).isEmpty(), "player-to-cursor transfer differs");
            first.clicked(0, 1, ClickType.PICKUP, a);
            first.clicked(1, 0, ClickType.PICKUP, a);
            require(first.getCarried().isEmpty(), "cursor did not empty into two slots");
            require(host.enderGarbageBin().getItem(0).getCount() == 1 && host.enderGarbageBin().getItem(1).getCount() == 63,
                "normal left/right clicks changed quantity");
            second.quickMoveStack(b, 1);
            require(count(b, fixture) == 63 && first.getSlot(1).getItem().isEmpty(), "shared-menu extraction diverged");
            Int2ObjectOpenHashMap<ItemStack> forgedPrediction = new Int2ObjectOpenHashMap<>();
            forgedPrediction.put(0, fixture.copyWithCount(64));
            ServerboundContainerClickPacket request = new ServerboundContainerClickPacket(first.containerId,
                first.getStateId(), 0, 0, ClickType.QUICK_MOVE, fixture.copyWithCount(64), forgedPrediction);
            a.connection.handleContainerClick(request);
            a.connection.handleContainerClick(request); // Same state-id/request again sees the now-empty server slot.
            require(first.getCarried().isEmpty(), "client-carried prediction authored the server cursor");
            require(host.enderGarbageBin().isEmpty(), "forged client slot prediction authored bin storage");
            require(count(a, fixture) == 1 && count(b, fixture) == 63, "replayed request duplicated or lost items");
            a.connection.handleContainerClick(new ServerboundContainerClickPacket(first.containerId,
                first.getStateId(), 90, 0, ClickType.PICKUP, fixture.copy(), new Int2ObjectOpenHashMap<>()));
            require(count(a, fixture) + count(b, fixture) == 64, "invalid slot request changed inventory");
        } finally { remove(helper, a); remove(helper, b); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void fullInventoryShiftRejectsAndCloseReturnsOrDropsOnlyCursor(GameTestHelper helper) {
        MachineBlockEntity host = place(helper);
        ServerPlayer player = player(helper, host);
        ItemStack fixture = fixture("close");
        try {
            host.enderGarbageBin().setItem(0, fixture.copyWithCount(6));
            host.enderGarbageBin().setItem(1, fixture.copyWithCount(3));
            EnderGarbageBinMenu menu = open(helper, host, player);
            for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
            require(menu.quickMoveStack(player, 0).isEmpty(), "full inventory accepted shift-click");
            require(host.enderGarbageBin().getItem(0).getCount() == 6, "rejected shift-click consumed items");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().getCount() == 6, "GUI could not take pending items");
            player.closeContainer();
            require(menu.getCarried().isEmpty(), "close retained authoritative cursor");
            require(dropped(helper, host, fixture) == 6, "full-inventory close did not drop cursor exactly once");
            require(host.enderGarbageBin().getItem(1).getCount() == 3, "close cleared another machine slot");
            clearDrops(helper, host, fixture);
            player.getInventory().clearContent();
            EnderGarbageBinMenu reopened = open(helper, host, player);
            reopened.clicked(1, 0, ClickType.PICKUP, player);
            player.closeContainer();
            require(count(player, fixture) == 3 && dropped(helper, host, fixture) == 0, "normal close failed to return cursor to inventory");
        } finally { remove(helper, player); clearDrops(helper, host, fixture); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void distanceLevelAndReplacedHostRejectStaleMenuClicks(GameTestHelper helper) {
        MachineBlockEntity host = place(helper);
        ServerPlayer player = player(helper, host);
        ItemStack fixture = fixture("validity");
        try {
            host.enderGarbageBin().setItem(0, fixture.copyWithCount(4));
            EnderGarbageBinMenu menu = open(helper, host, player);
            BlockPos pos = host.getBlockPos();
            player.setPos(pos.getX() + 8.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            require(menu.stillValid(player), "exact distance8 should remain valid");
            player.setPos(pos.getX() + 8.51, pos.getY() + 0.5, pos.getZ() + 0.5);
            require(!menu.stillValid(player), "distance above8 should be invalid");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && host.enderGarbageBin().getItem(0).getCount() == 4,
                "far player mutated pending inventory");
            var otherLevel = helper.getLevel().getServer().getLevel(Level.NETHER);
            require(otherLevel != null, "Nether not available");
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bin-other-level"), false);
            ServerPlayer other = new ServerPlayer(helper.getLevel().getServer(), otherLevel, cookie.gameProfile(), cookie.clientInformation());
            other.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            require(!menu.stillValid(other), "same coordinates in another level accepted");
            player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            helper.setBlock(BIN, Blocks.AIR);
            MachineBlockEntity replacement = place(helper);
            replacement.enderGarbageBin().setItem(0, fixture.copyWithCount(2));
            require(!menu.stillValid(player), "replaced host kept old menu valid");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && replacement.enderGarbageBin().getItem(0).getCount() == 2,
                "old menu mutated replacement");
        } finally { remove(helper, player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void actualServerDisconnectDropsCursorOnceAndRetainsPausedHost(GameTestHelper helper) {
        MachineBlockEntity host = place(helper);
        ServerPlayer player = player(helper, host);
        ItemStack fixture = fixture("disconnect");
        try {
            host.enderGarbageBin().setItem(0, fixture.copyWithCount(13));
            host.enderGarbageBin().setItem(1, fixture.copyWithCount(2));
            EnderGarbageBinMenu menu = open(helper, host, player);
            menu.clicked(0, 0, ClickType.PICKUP, player);
            player.connection.onDisconnect(new DisconnectionDetails(Component.literal("B04 menu fixture disconnect")));
            require(player.hasDisconnected(), "server disconnect flag not set");
            require(menu.getCarried().isEmpty(), "disconnected cursor not released");
            require(dropped(helper, host, fixture) == 13, "disconnect cursor drop was not exactly13");
            require(host.enderGarbageBin().getItem(1).getCount() == 2, "disconnect changed pending host contents");
            require(!menu.stillValid(player), "disconnected player can still use menu");
            menu.removed(player);
            require(dropped(helper, host, fixture) == 13, "repeated close duplicated disconnected cursor");
        } finally { remove(helper, player); clearDrops(helper, host, fixture); }
        helper.succeed();
    }

    private static MachineBlockEntity place(GameTestHelper helper) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/storage_item/32709"));
        require(block != Blocks.AIR, "Bin block missing");
        helper.setBlock(BIN.east(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(BIN, block);
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(BIN));
        require(be instanceof MachineBlockEntity host && host.enderGarbageBin() != null, "Bin runtime missing");
        return (MachineBlockEntity) be;
    }
    private static ServerPlayer player(GameTestHelper helper, MachineBlockEntity host) {
        // The vanilla GameTest helper hardcodes creative=true; use a real survival ServerPlayer instead.
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bin-menu-player"), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = host.getBlockPos();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        require(!player.isCreative() && !player.isSpectator(), "fixture is not survival");
        return player;
    }
    private static EnderGarbageBinMenu open(GameTestHelper helper, MachineBlockEntity host, ServerPlayer player) {
        BlockPos pos = host.getBlockPos();
        host.getBlockState().useWithoutItem(helper.getLevel(), player,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        require(player.containerMenu instanceof EnderGarbageBinMenu, "ordinary block use did not open Bin menu");
        return (EnderGarbageBinMenu) player.containerMenu;
    }
    private static ItemStack fixture(String name) {
        ItemStack stack = new ItemStack(Items.DIAMOND);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("b04-menu-" + name + "-" + UUID.randomUUID()));
        return stack;
    }
    private static int count(ServerPlayer player, ItemStack fixture) {
        int result = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, fixture)) result += stack.getCount();
        }
        return result;
    }
    private static int dropped(GameTestHelper helper, MachineBlockEntity host, ItemStack fixture) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(host.getBlockPos()).inflate(5),
            entity -> ItemStack.isSameItemSameComponents(entity.getItem(), fixture)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }
    private static void clearDrops(GameTestHelper helper, MachineBlockEntity host, ItemStack fixture) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(host.getBlockPos()).inflate(5),
            entity -> ItemStack.isSameItemSameComponents(entity.getItem(), fixture)).forEach(ItemEntity::discard);
    }
    private static void remove(GameTestHelper helper, ServerPlayer player) {
        if (player.hasDisconnected()) return;
        player.closeContainer();
        helper.getLevel().getServer().getPlayerList().remove(player);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
