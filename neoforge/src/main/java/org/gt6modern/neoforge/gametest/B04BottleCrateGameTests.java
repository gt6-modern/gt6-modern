// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BottleCrateGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_bottle_crate")
    public static void bottleCrateSixWoodsNineClicksFourFacingsAndFullStackWithdrawal(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (var wood : BottleCrateState.WOODS) for (Direction facing : Direction.Plane.HORIZONTAL) {
                MachineBlockEntity host = f.crate(f.anchor, wood.machineId(), facing);
                for (int slot = 0; slot < 9; slot++) {
                    ItemStack bottle = named(slot + 2, wood.name() + "-" + slot);
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, bottle);
                    require(clickCell(f.actor, f.anchor, slot).consumesAction(), "bottle insertion click not consumed");
                    require(f.actor.getMainHandItem().isEmpty(), "click must insert entire held stack");
                    require(host.bottleCrate().getItem(slot).getCount() == slot + 2, "world-aligned slot changed with facing");
                    require(f.actor.containerMenu == f.actor.inventoryMenu, "Bottle Crate opened an unexpected GUI");
                    require(clickCell(f.actor, f.anchor, slot).consumesAction(), "withdraw click not consumed");
                    require(ItemStack.matches(bottle, f.actor.getMainHandItem()), "full stack or components lost on withdrawal");
                    require(host.bottleCrate().getItem(slot).isEmpty(), "withdraw did not clear selected slot");
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                for (AttachmentSide side : AttachmentSide.values()) require(!host.canInstallAttachment(side), "crate admitted cover " + side);
                for (Direction side : Direction.values()) {
                    var state = f.level.getBlockState(f.anchor);
                    require(!state.isFaceSturdy(f.level, f.anchor, side), "crate incorrectly supports a block on " + side);
                    require(state.getFlammability(f.level, f.anchor, side) == 150, "source flammability changed");
                    require(state.getFireSpreadSpeed(f.level, f.anchor, side) == 150, "source fire spread changed");
                }
                require(f.level.getBlockState(f.anchor).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE),
                    "source wooden crate axe efficiency tag missing");
                require(f.level.getBlockState(f.anchor).getSoundType() == net.minecraft.world.level.block.SoundType.WOOD,
                    "source wooden crate sound changed");
                require(f.level.getBlockState(f.anchor).getLightBlock(f.level, f.anchor) == 0, "crate blocks light");
                require(f.level.getBlockState(f.anchor).getShape(f.level, f.anchor).bounds().maxY == 6.0 / 16,
                    "source selection height changed");
                require(f.level.getBlockState(f.anchor).getCollisionShape(f.level, f.anchor).bounds().maxY == 10.0 / 16,
                    "source collision height changed");
                f.set(f.anchor, Blocks.AIR.defaultBlockState());
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_bottle_crate")
    public static void bottleCrateNoOpMainHandPassesToOffhandButOccupiedCellConsumesOnce(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.crate(f.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.NORTH);
            BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(f.anchor).add(3.0 / 16, 6.0 / 16, 3.0 / 16),
                Direction.UP, f.anchor, false);
            for (ItemStack main : new ItemStack[]{ItemStack.EMPTY, new ItemStack(Items.STICK)}) {
                f.actor.getInventory().clearContent();
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, main);
                ItemStack offered = named(13, "offhand only");
                f.actor.setItemInHand(InteractionHand.OFF_HAND, offered.copy());
                InteractionResult first = f.actor.gameMode.useItemOn(f.actor, f.level, f.actor.getMainHandItem(),
                    InteractionHand.MAIN_HAND, hit);
                require(first == InteractionResult.PASS && host.bottleCrate().isEmpty(), "no-op main hand blocked the offhand");
                InteractionResult second = f.actor.gameMode.useItemOn(f.actor, f.level, f.actor.getOffhandItem(),
                    InteractionHand.OFF_HAND, hit);
                require(second.consumesAction() && f.actor.getOffhandItem().isEmpty()
                    && ItemStack.matches(offered, host.bottleCrate().getItem(0)), "native offhand request did not insert the entire stack");
                f.actor.setItemInHand(InteractionHand.OFF_HAND, named(5, "must not be used"));
                require(f.actor.gameMode.useItemOn(f.actor, f.level, f.actor.getMainHandItem(), InteractionHand.MAIN_HAND, hit)
                    .consumesAction(), "successful withdrawal did not stop normal hand evaluation");
                require(host.bottleCrate().isEmpty() && f.actor.getOffhandItem().getCount() == 5, "withdrawal changed the offhand");
            }
            for (int slot = 0; slot < 36; slot++) f.actor.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            host.bottleCrate().setItem(0, named(7, "full inventory refusal"));
            require(f.actor.gameMode.useItemOn(f.actor, f.level, f.actor.getMainHandItem(), InteractionHand.MAIN_HAND, hit)
                .consumesAction(), "failed whole withdrawal must still consume this occupied-cell click");
            require(host.bottleCrate().getItem(0).getCount() == 7 && f.actor.getOffhandItem().getCount() == 5,
                "failed full withdrawal lost contents or touched the offhand");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_bottle_crate")
    public static void bottleCrateWrenchUsesHorizontalSourceTargetAndWorkWithoutMovingContents(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.crate(f.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.NORTH);
            host.bottleCrate().setItem(4, named(23, "fixed cell"));
            ItemStack wrench = item("gt6modern:standalone_tool_wrench");
            org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(wrench,
                new org.gt6modern.core.machine.tool.ToolItemState(1,
                    org.gt6modern.core.material.MaterialId.gt6Modern("steel"),
                    org.gt6modern.core.material.MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                long before = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage();
                long expected = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter
                    .prepareUse(wrench, "wrench", 10000L, f.level.random).orElseThrow().damage();
                require(click(f.actor, f.anchor, side, new Vec3(.5, .5, .5)).consumesAction(), "wrench click failed");
                require(host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == side, "wrench target changed");
                require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage() == expected
                    && expected > before, "wrench did not charge source 10000 work");
                require(host.bottleCrate().getItem(4).getCount() == 23, "wrench withdrew or rotated bottle cells");
            }
            long before = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage();
            click(f.actor, f.anchor, Direction.UP, new Vec3(.5, 1, .5));
            require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage() == before,
                "invalid vertical facing charged wear");
            f.actor.setGameMode(GameType.ADVENTURE);
            click(f.actor, f.anchor, Direction.WEST, new Vec3(.5, .5, .5));
            require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage() == before,
                "permission-denied wrench action charged wear");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_bottle_crate")
    public static void bottleCrateFullInventoryCannotPartiallyTakeOrDuplicateStoredStack(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.crate(f.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.NORTH);
            host.bottleCrate().setItem(0, new ItemStack(Items.GLASS_BOTTLE, 4));
            for (int slot = 0; slot < 36; slot++) f.actor.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            f.actor.getInventory().setItem(10, new ItemStack(Items.GLASS_BOTTLE, 61));
            f.actor.getInventory().setItem(11, new ItemStack(Items.GLASS_BOTTLE, 61));
            clickCell(f.actor, f.anchor, 0);
            require(host.bottleCrate().getItem(0).getCount() == 4, "source forbids splitting a withdrawal across two nearly-full slots");
            require(f.actor.getInventory().getItem(10).getCount() == 61 && f.actor.getInventory().getItem(11).getCount() == 61,
                "failed withdrawal mutated player inventory");
            f.actor.getInventory().getItem(10).setCount(60);
            clickCell(f.actor, f.anchor, 0);
            require(host.bottleCrate().getItem(0).isEmpty() && f.actor.getInventory().getItem(10).getCount() == 64,
                "whole-stack destination was not used");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_bottle_crate")
    public static void bottleCrateAllSidedCapabilitiesPreserveComponentsAndRefuseNonBottles(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.crate(f.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.EAST);
            for (Direction side : Direction.values()) {
                IItemHandler handler = f.level.getCapability(Capabilities.ItemHandler.BLOCK, f.anchor, side);
                require(handler != null && handler.getSlots() == 9, "missing all-side nine-slot capability " + side);
                ItemStack payload = named(16, "side-" + side);
                require(handler.insertItem(8, payload, true).isEmpty() && handler.getStackInSlot(8).isEmpty(), "insert simulation mutated state");
                require(handler.insertItem(8, new ItemStack(Items.DIAMOND), false).getCount() == 1, "non-bottle accepted");
                require(handler.insertItem(8, payload, false).isEmpty(), "bottle rejected");
                require(ItemStack.matches(handler.extractItem(8, 16, true), payload), "simulate output mismatch");
                require(ItemStack.matches(handler.extractItem(8, 16, false), payload), "actual output mismatch");
                require(host.bottleCrate().isEmpty() && payload.getCount() == 16, "caller alias or inventory loss");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_bottle_crate")
    public static void bottleCrateReceivesRealHopperThroughCatalogPipeThenBottomHopperExtracts(GameTestHelper helper) {
        BlockPos crate = new BlockPos(5, 3, 3), pipe = crate.west(), input = pipe.west();
        helper.setBlock(crate, block(BottleCrateState.WOODS.getFirst().machineId()));
        helper.setBlock(pipe, Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/item_pipe/25002")).get().defaultBlockState());
        helper.setBlock(input, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        ((Container) helper.getBlockEntity(input)).setItem(0, named(12, "pipe-bottles"));
        helper.startSequence().thenWaitUntil(() -> {
            require(count(helper.getLevel(), helper.absolutePos(crate)) == 12, "waiting for real hopper→catalog pipe→Bottle Crate");
        }).thenExecute(() -> {
            require(count(helper.getLevel(), helper.absolutePos(input)) == 0 && count(helper.getLevel(), helper.absolutePos(pipe)) == 0,
                "input or pipe retained duplicate bottles");
            helper.setBlock(crate.below(2), Blocks.CHEST.defaultBlockState());
            helper.setBlock(crate.below(), Blocks.HOPPER.defaultBlockState());
        }).thenWaitUntil(() -> {
            require(count(helper.getLevel(), helper.absolutePos(crate.below(2))) == 12, "waiting for bottom hopper extraction");
        }).thenExecute(() -> {
            require(count(helper.getLevel(), helper.absolutePos(crate)) == 0 && count(helper.getLevel(), helper.absolutePos(crate.below())) == 0,
                "extraction duplicated bottles");
        }).thenSucceed();
    }

    static int count(ServerLevel level, BlockPos pos) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        require(handler != null, "missing item handler " + pos);
        int count = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) count += handler.getStackInSlot(slot).getCount();
        return count;
    }
    static BlockState block(String id) {
        var entry = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        require(entry != null, "missing crate identity " + id);
        return entry.get().defaultBlockState();
    }
    static ItemStack named(int count, String name) {
        ItemStack stack = new ItemStack(Items.GLASS_BOTTLE, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing item " + id);
        return stack;
    }
    static InteractionResult clickCell(ServerPlayer actor, BlockPos pos, int slot) {
        return click(actor, pos, Direction.UP, new Vec3((3 + 5 * (slot % 3)) / 16.0, 6.0 / 16, (3 + 5 * (slot / 3)) / 16.0));
    }
    static InteractionResult click(ServerPlayer actor, BlockPos pos, Direction side, Vec3 local) {
        return actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(pos).add(local), side, pos, false));
    }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }

    static final class Fixture implements AutoCloseable {
        final ServerLevel level;
        final BlockPos anchor;
        final ServerPlayer actor;
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        Fixture(GameTestHelper helper) {
            level = helper.getLevel();
            anchor = helper.absolutePos(new BlockPos(3, 2, 3));
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-bottle-crate"), false);
            actor = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            new ServerGamePacketListenerImpl(level.getServer(), connection, actor, cookie);
            actor.setGameMode(GameType.SURVIVAL);
            actor.setPos(Vec3.atCenterOf(anchor).add(0, 0, 2));
        }
        void set(BlockPos pos, BlockState state) {
            original.putIfAbsent(pos.immutable(), level.getBlockState(pos));
            level.setBlockAndUpdate(pos, state);
        }
        MachineBlockEntity crate(BlockPos pos, String id, Direction facing) {
            set(pos, block(id).setValue(HorizontalDirectionalBlock.FACING, facing));
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing crate host");
            var host = (MachineBlockEntity) level.getBlockEntity(pos);
            require(host.bottleCrate() != null, "missing Bottle Crate runtime");
            return host;
        }
        @Override public void close() {
            actor.containerMenu.setCarried(ItemStack.EMPTY);
            if (actor.containerMenu != actor.inventoryMenu) actor.closeContainer();
            actor.getInventory().clearContent();
            actor.connection.getConnection().disconnect(Component.literal("Bottle Crate fixture complete"));
            actor.discard();
            var touched = new ArrayList<>(original.keySet());
            for (BlockPos pos : touched) if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.bottleCrate() != null) host.bottleCrate().clearContent();
            for (int i = touched.size() - 1; i >= 0; i--) level.setBlockAndUpdate(touched.get(i), original.get(touched.get(i)));
        }
    }
}
