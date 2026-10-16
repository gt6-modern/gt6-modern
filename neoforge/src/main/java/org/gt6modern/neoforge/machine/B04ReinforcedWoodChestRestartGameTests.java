// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ReinforcedWoodChestGameTests.*;
import static org.gt6modern.neoforge.machine.B04ReinforcedWoodChestLifecycleGameTests.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Three opt-in processes in one disposable world. Uses actual player.dat plus world chunks. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04ReinforcedWoodChestRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final UUID PLAYER = UUID.fromString("b0413300-8000-4000-8000-000000000064");
    private static final BlockPos BASE = new BlockPos(14336, 100, 14336), MARKER = BASE.south(10);
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_reinforced_wood_chest_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(7, 3, 7).inflate(2);
    private B04ReinforcedWoodChestRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.reinforcedWoodChestRestartTests")) event.register(B04ReinforcedWoodChestRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.east(i % 8).south(i / 8); }
    private static Direction facing(int i) {
        return new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[i % 4];
    }
    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart fixture must not share forced chunk");
        level.getChunkSource().addRegionTicket(TICKET, CHUNK, 0, CHUNK); level.getChunk(CHUNK.x, CHUNK.z);
    }
    private static Container container(ServerLevel level, BlockPos pos) {
        require(level.getBlockEntity(pos) instanceof Container, "missing restart container " + pos); return (Container) level.getBlockEntity(pos);
    }
    private static void marker(ServerLevel level, CompoundTag tag) {
        var stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(level, MARKER).setItem(0, stack);
    }
    private static CompoundTag marker(ServerLevel level) {
        var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "missing restart marker"); return data.copyTag();
    }
    private static ServerPlayer persistentPlayer(ServerLevel level) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(PLAYER, "b04-chest-user"), false);
        var actor = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, actor, cookie); actor.setGameMode(GameType.SURVIVAL); return actor;
    }
    private static void savePlayer(ServerLevel level, ServerPlayer actor) {
        // Public logout path calls PlayerDataStorage.save before removing the owned fixture.
        level.getServer().getPlayerList().remove(actor); close(actor);
    }
    private static void verifyPlayerFile(ServerLevel level) {
        var actor = persistentPlayer(level);
        try {
            require(level.getServer().getPlayerList().load(actor).isPresent(), "actual player.dat missing across process");
            for (int i = 0; i < 1; i++) {
                var expected = item(LEAD_CHEST).copyWithCount(64);
                require(ItemStack.matches(expected, actor.getInventory().getItem(i)), "player.dat trimmed published64 inventory stack");
                require(ItemStack.matches(expected, actor.getEnderChestInventory().getItem(i)), "player.dat trimmed published64 EnderChest stack");
            }
        } finally { close(actor); }
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void prepareReinforcedWoodChestsForRestart(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "fresh disposable restart world required");
        String run = UUID.randomUUID().toString(); level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            require(level.isEmptyBlock(pos(i)), "restart fixture occupied"); var host = place(level, pos(i), entries.get(i), facing(i));
            if (entries.get(i).id().toString().equals(LEAD_CHEST)) host = loadOldCovers(level, pos(i), host);
            fill(host, run); host.setChanged();
        }
        var actor = persistentPlayer(level);
        for (int i = 0; i < 1; i++) {
            var stack = item(LEAD_CHEST).copyWithCount(64);
            actor.getInventory().setItem(i, stack.copy()); actor.getEnderChestInventory().setItem(i, stack.copy());
        }
        savePlayer(level, actor);
        var tag = new CompoundTag(); tag.putString("run", run); tag.putString("prepare_process", PROCESS); tag.putString("phase", "prepared"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyHosts(level, run); verifyPlayerFile(level);
            com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_RESTART_PREPARED process={} run={} chests=60 paidCovers=2 playerAndEnder64=true; save-all flush and stop required", PROCESS, run);
        }).thenExecute(() -> { com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestRestartGameTests.class.getName(), "prepareReinforcedWoodChestsForRestart"); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifyFirstRestartRecoverOneCoverAndChangeInventory(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run"), previous = tag.getString("prepare_process");
        require(tag.getString("phase").equals("prepared") && !run.isEmpty(), "missing prepared phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous), "first verification requires distinct process token");
        verifyHosts(level, run); verifyPlayerFile(level);
        var actor = persistentPlayer(level);
        try {
            require(level.getServer().getPlayerList().load(actor).isPresent(), "missing player.dat");
            actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos(0)).add(0, 0, 2));
            actor.getInventory().selected = 8; actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool("crowbar"));
            var host = (MachineBlockEntity) level.getBlockEntity(pos(0));
            var before = actor.getMainHandItem().copy(); click(actor, pos(0), Direction.NORTH);
            assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
            require(!host.hasChestLegacyCover(org.gt6modern.core.attachment.AttachmentSide.NORTH)
                && host.hasChestLegacyCover(org.gt6modern.core.attachment.AttachmentSide.UP), "first cover recovery lost remaining cover");
            require(actor.getInventory().countItem(Gt6Items.REDSTONE_EMITTER_COVER.get()) == 1, "first recovery did not pay exactly once");
            host.chest().setItem(0, named(Items.DIAMOND, 9, run + host.entry().materialId())); host.setChanged();
            savePlayer(level, actor);
        } finally { close(actor); }
        tag.putString("change_process", PROCESS); tag.putString("phase", "changed"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyHosts(level, run); verifyPlayerFile(level);
            com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_RESTART_CHANGED process={} previousProcess={} run={} products=60 recoveredCovers=1; save-all flush and stop required", PROCESS, previous, run);
        }).thenExecute(() -> { com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestRestartGameTests.class.getName(), "verifyFirstRestartRecoverOneCoverAndChangeInventory"); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifySecondRestartPreservesChangesAndBreaksExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run"), previous = tag.getString("change_process");
        require(tag.getString("phase").equals("changed") && !run.isEmpty(), "missing changed phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous) && !PROCESS.equals(tag.getString("prepare_process")), "second verification requires third process token");
        verifyHosts(level, run); verifyPlayerFile(level);
        var actor = persistentPlayer(level);
        try {
            require(level.getServer().getPlayerList().load(actor).isPresent(), "missing player.dat");
            require(actor.getInventory().countItem(Gt6Items.REDSTONE_EMITTER_COVER.get()) == 1, "recovered cover missing from player.dat");
        } finally { close(actor); }
        for (int i = 0; i < entries().size(); i++) {
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i)); var state = host.getBlockState(); var stale = host.itemHandler(Direction.DOWN);
            level.destroyBlock(pos(i), true); host.dropChestLegacyCovers(level, pos(i)); host.dropChestLegacyCovers(level, pos(i));
            require(host.chest().takeContentsForRemoval().isEmpty(), "restart teardown replayed contents");
            state.onRemove(level, pos(i), Blocks.AIR.defaultBlockState(), false);
            require(stale != null && stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty(), "stale capability remained live");
        }
        helper.startSequence().thenExecuteFor(20, () -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, AREA);
            for (var entry : entries()) {
                var shell = item(entry.id().toString());
                require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(shell, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "restart shell duplicate/loss");
                var first = named(Items.DIAMOND, entry.legacyId() == 500 ? 9 : 7, run + entry.materialId());
                var last = named(Items.EMERALD, 11, run + "last" + entry.materialId());
                for (var expected : List.of(first, last)) require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(expected, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == expected.getCount(), "restart content components/count changed");
            }
            require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(complexItem(run), e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 60, "restart complex components lost");
            require(drops.stream().filter(e -> e.getItem().is(Gt6Items.SHUTTER_COVER.get())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "remaining cover did not recover once");
            require(drops.stream().noneMatch(e -> e.getItem().is(Gt6Items.REDSTONE_EMITTER_COVER.get())), "already paid cover replayed");
            require(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 1203, "unexpected restart drops");
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_RESTART_VERIFIED process={} previousProcess={} prepareProcess={} run={} products=60 playerAndEnder64=true duplicateDrops=false", PROCESS, previous, tag.getString("prepare_process"), run)).thenExecute(() -> { com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestRestartGameTests.class.getName(), "verifySecondRestartPreservesChangesAndBreaksExactlyOnce"); }).thenSucceed();
    }
    private static void verifyHosts(ServerLevel level, String run) {
        var entries = entries(); require(entries.size() == 60, "all60 restart fixture required");
        boolean changed = marker(level).getString("phase").equals("changed");
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i); require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "persisted host missing");
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            require(host.entry().id().equals(entry.id()) && host.facing() == facing(i), "restart changed material/facing");
            var first = named(Items.DIAMOND, changed && i == 0 ? 9 : 7, run + entry.materialId());
            var last = named(Items.EMERALD, 11, run + "last" + entry.materialId());
            require(ItemStack.matches(first, host.chest().getItem(0)) && ItemStack.matches(last, host.chest().getItem(53))
                && ItemStack.matches(complexItem(run), host.chest().getItem(26)), "restart lost schema1 full components or B mutation");
            require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getInt("schema_version") == 2
                && host.materialChestOpenerCount() == 0 && contentState(level, host).getInt("schema_version") == 1, "restart persisted lid or changed inner schema");
            if (i == 0) {
                if (!changed) assertInactiveChestCovers(level, host);
                else {
                    require(!host.hasChestLegacyCover(org.gt6modern.core.attachment.AttachmentSide.NORTH)
                        && host.hasChestLegacyCover(org.gt6modern.core.attachment.AttachmentSide.UP), "cover recovery state did not persist");
                    var remaining = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
                    remaining.loadPersistent(paidCovers()); remaining.remove(org.gt6modern.core.attachment.AttachmentSide.NORTH);
                    require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(remaining.savePersistent()), "remaining paid cover configuration changed");
                    for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) require(host.attachments().attachment(side).isEmpty(), "recovery cover became public after restart");
                }
            }
        }
    }
}
