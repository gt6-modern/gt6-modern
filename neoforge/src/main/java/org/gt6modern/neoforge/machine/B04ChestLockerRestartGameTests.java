// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ChestLockerGameTests.*;
import static org.gt6modern.neoforge.machine.B04ChestLockerLifecycleGameTests.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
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
public final class B04ChestLockerRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final UUID PLAYER = UUID.fromString("b0413213-8000-4000-8000-000000000064");
    private static final BlockPos BASE = new BlockPos(13312, 100, 13312), MARKER = BASE.south(8);
    private static final List<BlockPos> RECOVERED = List.of(BASE.south(10), BASE.south(10).east(2));
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_chest_locker_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(10, 3, 4).inflate(2);
    private B04ChestLockerRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.chestLockerRestartTests")) event.register(B04ChestLockerRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.east(i % 6 * 2).south(i / 6 * 4); }
    private static Direction facing(int i) {
        return i < 6 ? new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[i % 4] : Direction.values()[i - 6];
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
            for (int i = 0; i < 2; i++) {
                var expected = item(i == 0 ? LEAD_CHEST : LEAD_LOCKER).copyWithCount(64);
                require(ItemStack.matches(expected, actor.getInventory().getItem(i)), "player.dat trimmed published64 inventory stack");
                require(ItemStack.matches(expected, actor.getEnderChestInventory().getItem(i)), "player.dat trimmed published64 EnderChest stack");
            }
        } finally { close(actor); }
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void prepareChestLockerForRestart(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "fresh disposable restart world required");
        String run = UUID.randomUUID().toString(); level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        for (var destination : RECOVERED) { require(level.isEmptyBlock(destination), "recovery container occupied"); level.setBlockAndUpdate(destination, Blocks.CHEST.defaultBlockState()); }
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            require(level.isEmptyBlock(pos(i)), "restart fixture occupied"); var host = place(level, pos(i), entries.get(i), facing(i));
            if (entries.get(i).id().toString().equals(LEAD_CHEST) || entries.get(i).id().toString().equals(LEAD_LOCKER)) host = loadOldCovers(level, pos(i), host);
            fill(host, run); host.setChanged();
        }
        var actor = persistentPlayer(level);
        for (int i = 0; i < 2; i++) {
            var stack = item(i == 0 ? LEAD_CHEST : LEAD_LOCKER).copyWithCount(64);
            actor.getInventory().setItem(i, stack.copy()); actor.getEnderChestInventory().setItem(i, stack.copy());
        }
        savePlayer(level, actor);
        var tag = new CompoundTag(); tag.putString("run", run); tag.putString("prepare_process", PROCESS); tag.putString("phase", "prepared"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyHosts(level, run); verifyPlayerFile(level);
            com.mojang.logging.LogUtils.getLogger().info("B04_CHEST_LOCKER_RESTART_PREPARED process={} run={} chests=6 lockers=6 paidCovers=3 playerAndEnder64=true; save-all flush and stop required", PROCESS, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifyFirstRestartAndRemoveChestLockerExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run"), previous = tag.getString("prepare_process");
        require(tag.getString("phase").equals("prepared") && !run.isEmpty(), "missing prepared phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous), "first verification requires distinct process token");
        verifyHosts(level, run); verifyPlayerFile(level);
        for (int i = 0; i < representatives().size(); i++) {
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i)); var stale = host.itemHandler(Direction.DOWN);
            require(stale != null, "missing restarted native capability"); level.destroyBlock(pos(i), true);
            if (host.isMaterialChest()) { require(host.chest().takeContentsForRemoval().isEmpty(), "Chest replayed contents"); host.dropChestLegacyCovers(level, pos(i)); }
            else require(host.locker().takeContentsForRemoval().isEmpty(), "Locker replayed contents");
            require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty(), "restart removal left stale capability active");
        }
        int slot = 0;
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, AREA)) {
            require(slot < 54, "excess recovered drops"); container(level, RECOVERED.get(slot / 27)).setItem(slot % 27, entity.getItem().copy()); entity.discard(); slot++;
        }
        verifyRecovered(level, run); tag.putString("remove_process", PROCESS); tag.putString("phase", "removed"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "delayed teardown replayed drops"); verifyRecovered(level, run);
            com.mojang.logging.LogUtils.getLogger().info("B04_CHEST_LOCKER_RESTART_REMOVED process={} previousProcess={} run={} shells=12 paidCovers=3; save-all flush and stop required", PROCESS, previous, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifySecondRestartKeepsPlayerStacksAndNeverReplaysChestLockerDrops(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run"), previous = tag.getString("remove_process");
        require(tag.getString("phase").equals("removed") && !run.isEmpty(), "missing removed phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous) && !PROCESS.equals(tag.getString("prepare_process")), "second verification requires third process token");
        verifyPlayerFile(level);
        helper.startSequence().thenExecuteFor(20, () -> {
            for (int i = 0; i < representatives().size(); i++) require(level.isEmptyBlock(pos(i)), "removed furniture reappeared");
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "saved removal replayed loose drops"); verifyRecovered(level, run);
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info("B04_CHEST_LOCKER_RESTART_VERIFIED process={} previousProcess={} prepareProcess={} run={} shells=12 paidCovers=3 playerAndEnder64=true duplicateDrops=false", PROCESS, previous, tag.getString("prepare_process"), run)).thenSucceed();
    }
    private static void verifyHosts(ServerLevel level, String run) {
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i); require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "persisted host missing");
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            require(host.entry().id().equals(entry.id()) && host.facing() == facing(i), "restart changed material/facing");
            var first = named(chest(entry) ? Items.DIAMOND : Items.DIAMOND_BOOTS, chest(entry) ? 7 : 1, run + entry.materialId());
            var last = named(chest(entry) ? Items.EMERALD : Items.DIAMOND_HELMET, chest(entry) ? 11 : 1, run + "last" + entry.materialId());
            require(ItemStack.matches(first, inventory(host).getItem(0)) && ItemStack.matches(last, inventory(host).getItem(chest(entry) ? 53 : 3)), "restart lost inner-schema1 components");
            require(host.materialChestOpenerCount() == 0 && contentState(level, host).getInt("schema_version") == 1, "restart persisted lid or changed inner schema");
            if (entry.id().toString().equals(LEAD_CHEST)) assertInactiveChestCovers(level, host);
            if (entry.id().toString().equals(LEAD_LOCKER)) require(!host.supportsMachineControl() && host.attachments().savePersistent().equals(paidLockerController()), "restart changed paid legacy controller");
            if (!chest(entry)) require(host.lockerRunningPossible() && host.lockerRunningPassively() && host.lockerRunningActively() && host.lockerRunningSuccessfully(), "restart lost running source contract");
        }
    }
    private static void verifyRecovered(ServerLevel level, String run) {
        List<ItemStack> stacks = new ArrayList<>(); for (var pos : RECOVERED) for (int slot = 0; slot < 27; slot++) stacks.add(container(level, pos).getItem(slot));
        require(stacks.stream().mapToInt(ItemStack::getCount).sum() == 135, "recovered total must preserve12 shells+120 content+3 covers");
        for (var entry : representatives()) {
            var shell = item(entry.id().toString());
            require(stacks.stream().filter(s -> ItemStack.isSameItemSameComponents(shell, s)).mapToInt(ItemStack::getCount).sum() == 1, "clean shell count/components changed");
            var first = named(chest(entry) ? Items.DIAMOND : Items.DIAMOND_BOOTS, chest(entry) ? 7 : 1, run + entry.materialId());
            var last = named(chest(entry) ? Items.EMERALD : Items.DIAMOND_HELMET, chest(entry) ? 11 : 1, run + "last" + entry.materialId());
            for (var expected : List.of(first, last)) require(stacks.stream().filter(s -> ItemStack.isSameItemSameComponents(expected, s)).mapToInt(ItemStack::getCount).sum() == expected.getCount(), "recovered components/count changed");
        }
        for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get(), item("gt6modern:standalone_multi_item_technological_1005").getItem())) require(stacks.stream().filter(s -> s.is(cover)).mapToInt(ItemStack::getCount).sum() == 1, "paid cover lost/duplicated across process");
    }
}
