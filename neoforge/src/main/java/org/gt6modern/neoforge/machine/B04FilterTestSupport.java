// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Shared registered-world fixtures; players are ordinary, in-process server players, not TCP clients. */
final class B04FilterTestSupport {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private B04FilterTestSupport() { }

    static Block machineBlock(int legacyId) {
        var entries = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        require(entries.size() == 1, "ambiguous/missing machine " + legacyId);
        var holder = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entries.getFirst().id().toString()));
        require(holder != null, "unregistered machine " + legacyId);
        return holder.get();
    }

    static Block transportBlock(String kind, int legacyId) {
        var holder = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(
            "gt6modern:transport/" + kind + "/" + legacyId));
        require(holder != null, "unregistered " + kind + " " + legacyId);
        return holder.get();
    }

    static MachineBlockEntity placeMachine(GameTestHelper helper, BlockPos absolute, int legacyId, Direction facing) {
        require(helper.getLevel().getBlockState(absolute).isAir(), "fixture position occupied " + absolute);
        var state = machineBlock(legacyId).defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            require(facing.getAxis().isHorizontal(), "initial blockstate facing must be horizontal");
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        }
        helper.getLevel().setBlockAndUpdate(absolute, state);
        require(helper.getLevel().getBlockEntity(absolute) instanceof MachineBlockEntity,
            "missing machine block entity " + legacyId);
        return (MachineBlockEntity) helper.getLevel().getBlockEntity(absolute);
    }

    static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-filter-test"), false);
        var player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
            cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(near.getX() + 0.5, near.getY() + 0.5, near.getZ() + 2.5);
        require(!player.isCreative() && !player.isSpectator() && player.connection != null,
            "ordinary survival ServerPlayer required");
        return player;
    }

    static void closePlayer(ServerPlayer player) {
        if (player == null) return;
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.getInventory().clearContent();
        player.closeContainer();
        player.getServer().getPlayerList().remove(player);
        player.connection.getConnection().disconnect(net.minecraft.network.chat.Component.literal("Filter test finished"));
    }

    static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face) {
        return click(player, pos, face, Vec3.atCenterOf(pos).add(
            face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5));
    }

    static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face, Vec3 absoluteHit) {
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(),
            InteractionHand.MAIN_HAND, new BlockHitResult(absoluteHit, face, pos, false));
    }

    static FilterMenu openMenu(ServerPlayer player, MachineBlockEntity host) {
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(click(player, host.getBlockPos(), Direction.NORTH).consumesAction(), "Filter GUI click not handled");
        require(player.containerMenu instanceof FilterMenu, "real interaction did not open FilterMenu");
        return (FilterMenu) player.containerMenu;
    }

    static void ghost(ServerPlayer player, FilterMenu menu, int slot, ItemStack sample) {
        ItemStack original = sample.copy();
        menu.setCarried(sample.copy());
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(ItemStack.matches(menu.getCarried(), original), "ghost click consumed or changed cursor sample");
        require(ItemStack.matches(sample, original), "ghost click changed source sample");
        menu.setCarried(ItemStack.EMPTY);
    }

    static void fluidGhost(ServerPlayer player, FilterMenu menu, int slot) {
        ghost(player, menu, slot, new ItemStack(Items.WATER_BUCKET));
        if (menu.profile() == FilterProfile.BOTH) menu.clicked(slot, 1, ClickType.PICKUP, player);
    }

    static ItemStack tool(String suffix) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix));
        require(item != Items.AIR, "unregistered source tool " + suffix);
        ItemStack stack = new ItemStack(item);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 10000L, 0L, 0L, 0L, 0L, "default"));
        return stack;
    }

    static void assertWear(ItemStack before, ItemStack after, long delta) {
        ItemStack expected = before.copy();
        ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(before).orElseThrow().use(delta, true).orElseThrow());
        require(ItemStack.matches(expected, after), "source tool wear mismatch, expected " + delta);
    }

    static void cleanup(GameTestHelper helper, BlockPos... positions) {
        for (BlockPos pos : positions) {
            if (helper.getLevel().getBlockEntity(pos) instanceof Container container) container.clearContent();
            helper.getLevel().removeBlock(pos, false);
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
