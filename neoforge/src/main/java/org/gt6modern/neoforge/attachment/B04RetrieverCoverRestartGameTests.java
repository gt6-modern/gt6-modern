// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.inventoryCount;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.takeCover;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.paidTool;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.payload;
import static org.gt6modern.neoforge.attachment.B04RetrieverCoverWorldGameTests.*;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * NOT_RUN. Opt in with -Dgt6modern.retrieverRestartTests=true; run A/B/C in three
 * independent JVMs on ONE retained disposable world. After EACH phase execute
 * save-all flush and stop normally. Never copy NBT into a newly constructed B/C
 * fixture. Only A seeds items. The survival player uses an embedded connection,
 * not an independent TCP client. No acquisition or old-network-session claim.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04RetrieverCoverRestartGameTests {
    private static final BlockPos BASE = new BlockPos(20480, 100, 20480), MARKER = BASE.offset(12, 0, 12);
    private static final UUID PLAYER = UUID.fromString("b0401031-1031-4000-8000-000000001031");
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private B04RetrieverCoverRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.retrieverRestartTests")) event.register(B04RetrieverCoverRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.offset(3 + i * 6, 0, 3); }
    private static BlockEntity host(ServerLevel level, int i) { var owner = level.getBlockEntity(pos(i)); require(owner != null && ConveyorCoverHosts.isItemPipe(owner), "original saved pipe absent " + i); return owner; }
    private static Container source(ServerLevel l, int i) { return container(l, pos(i).west(2)); }
    private static Container target(ServerLevel l, int i) { return container(l, pos(i).east()); }
    private static void retain(ServerLevel l) { l.setChunkForced(BASE.getX() >> 4, BASE.getZ() >> 4, true); l.getChunk(BASE); }
    private static CompoundTag inventory(Container c, ServerLevel l) {
        var tag = new CompoundTag(); tag.putInt("size", c.getContainerSize());
        for (int slot = 0; slot < c.getContainerSize(); slot++) if (!c.getItem(slot).isEmpty()) tag.put("slot_" + slot, c.getItem(slot).save(l.registryAccess()));
        return tag;
    }
    private static CompoundTag snapshot(ServerLevel l, int i) {
        var tag = new CompoundTag(); var owner = host(l, i);
        tag.putString("block", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(owner.getBlockState().getBlock()).toString());
        tag.put("covers", attachments(owner).savePersistent()); tag.put("source", inventory(source(l, i), l)); tag.put("target", inventory(target(l, i), l));
        require(pipeCount(owner) == 0 && pipeCount(l.getBlockEntity(pos(i).west())) == 0, "neither original pipe stages payload"); return tag;
    }
    private static void remember(ServerLevel l, CompoundTag tag) { for (int i = 0; i < 2; i++) tag.put("family_" + i, snapshot(l, i)); }
    private static void verify(ServerLevel l, CompoundTag tag) { for (int i = 0; i < 2; i++) require(snapshot(l, i).equals(tag.getCompound("family_" + i)), "actual saved identity/sample/inversion/pending/inventories family=" + i); }
    private static CompoundTag marker(ServerLevel l) { var data = container(l, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "persisted A marker missing"); return data.copyTag(); }
    private static void marker(ServerLevel l, CompoundTag tag) { var item = new ItemStack(Items.PAPER); item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(l, MARKER).setItem(0, item); }
    private static void signal(ServerLevel l, int i, boolean on) { l.setBlockAndUpdate(pos(i).above(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState()); }
    private static ServerPlayer loadPlayer(ServerLevel l, CompoundTag tag) {
        var actor = player(l, BASE, PLAYER); require(l.getServer().getPlayerList().load(actor).isPresent(), "actual saved player.dat missing");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)), "paid tools/returned cover survive player.dat"); actor.getInventory().selected = 8; return actor;
    }
    private static void save(ServerLevel l, ServerPlayer actor, CompoundTag tag, String phase) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); tag.put("player_inventory", actor.getInventory().save(new ListTag()));
        l.getServer().getPlayerList().remove(actor); close(actor); remember(l, tag); tag.putString("phase", phase); marker(l, tag);
        com.mojang.logging.LogUtils.getLogger().info("B04_RETRIEVER_RESTART phase={} pid={} process={} world={} run={} originalOwners=true playerDat=true naturalTicks=true NOT_A_RESTART_UNTIL_SAVE_ALL_FLUSH_AND_NORMAL_STOP",
            phase, PID, PROCESS, l.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath(), tag.getString("run"));
    }
    private static final class Readiness {
        final ServerLevel level; final BlockEntity[] owners = new BlockEntity[4]; final long[] before = new long[4];
        Readiness(ServerLevel l) { level = l; for (int i = 0; i < 2; i++) { owners[i * 2] = host(l, i); owners[i * 2 + 1] = l.getBlockEntity(pos(i).west()); }
            for (int i = 0; i < 4; i++) before[i] = ticks(owners[i]); l.getChunkSource().save(true); }
        void visible() { for (var o : owners) { var p = o.getBlockPos(); var c = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            require(c != null && c.getBlockEntity(p) == o && ConveyorCoverHosts.current(level, o) && c.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && level.isPositionEntityTicking(p), "await original process owner visibility before entity IO drain"); } }
        void ticked() { visible(); for (int i = 0; i < 4; i++) require(level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(owners[i].getBlockPos()).toLong()) && ticks(owners[i]) > before[i], "await new natural owner tick after entity IO drain"); }
    }
    private static Runnable stopped(ServerLevel l) {
        long[] before = {ticks(host(l, 0)), ticks(host(l, 1))};
        return () -> { for (int i = 0; i < 2; i++) require(ticks(host(l, i)) > before[i] && attachments(host(l, i)).hostState().stopped(), "await fresh stopped natural tick before snapshot"); };
    }
    private static Probe transfer(GameTestHelper h, int phase) {
        var l = h.getLevel(); boolean[] opened = {false};
        return new Probe(h, 22, tick -> { if (!opened[0]) { opened[0] = true; for (int i = 0; i < 2; i++) signal(l, i, true); } }, tick -> {
            for (int i = 0; i < 2; i++) {
                // Resume enters immediately, independent of the global modulo phase.
                signal(l, i, false);
                require(count(source(l, i)) == 24 - (phase + 1) * 8 && count(target(l, i)) == (phase + 1) * 8, "one original source pair per resume, total24 family=" + i);
                require(ItemStack.matches(target(l, i).getItem(phase), payload(Items.DIAMOND, 8, "retriever-restart:" + marker(l).getString("run") + ":" + i + ":" + phase)), "original full-component payload survives real process boundary");
            }
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 650)
    public static void b04retriever_restart_a_paid_original_fixture_and_save(GameTestHelper h) {
        var l = h.getLevel(); retain(l); require(l.isEmptyBlock(MARKER), "A must not overwrite retained marker");
        var actor = player(l, BASE, PLAYER); actor.getInventory().selected = 8; var tag = new CompoundTag(); var run = UUID.randomUUID().toString();
        tag.putString("run", run); tag.putString("a_process", PROCESS); tag.putLong("a_pid", PID);
        l.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState()); marker(l, tag);
        for (int i = 0; i < 2; i++) {
            for (var p : java.util.List.of(pos(i), pos(i).west(), pos(i).west(2), pos(i).east(), pos(i).above())) require(l.isEmptyBlock(p), "A fixture region must be empty");
            var state = i == 0 ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(FAMILIES.get(i));
            l.setBlockAndUpdate(pos(i), state); l.setBlockAndUpdate(pos(i).west(), state); l.setBlockAndUpdate(pos(i).west(2), Blocks.CHEST.defaultBlockState()); l.setBlockAndUpdate(pos(i).east(), Blocks.CHEST.defaultBlockState());
            installRetriever(actor, host(l, i), Direction.EAST, cover(1031)); capture(actor, host(l, i), payload(Items.DIAMOND, 31, "persistent ghost"));
            actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, pos(i), Direction.UP); require(actor.getMainHandItem().isEmpty(), "paid stop controller");
        }
        var ready = new Readiness(l); Probe[] p = new Probe[1]; Runnable[] stop = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> l.save(null, true, false)).thenWaitUntil(ready::ticked).thenExecute(() -> {
            for (int i = 0; i < 2; i++) { require(attachments(host(l, i)).hostState().stopped(), "ready and stopped before seeding"); for (int phase = 0; phase < 3; phase++) source(l, i).setItem(phase, payload(Items.DIAMOND, 8, "retriever-restart:" + run + ":" + i + ":" + phase)); }
            p[0] = transfer(h, 0);
        }).thenWaitUntil(() -> { require(p[0] != null, "prior fixture setup did not create a natural-tick probe"); p[0].await(); }).thenExecute(() -> { stop[0] = stopped(l); actor.getInventory().setItem(0, tool("crowbar")); })
            .thenWaitUntil(() -> stop[0].run()).thenExecute(() -> save(l, actor, tag, "a_saved")).thenSucceed();
    }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 650)
    public static void b04retriever_restart_b_verify_original_and_paid_reinstall(GameTestHelper h) {
        var l = h.getLevel(); retain(l); var tag = marker(l);
        require(tag.getString("phase").equals("a_saved") && !PROCESS.equals(tag.getString("a_process")) && PID != tag.getLong("a_pid"), "B needs second independent process before any mutation");
        verify(l, tag); var actor = loadPlayer(l, tag); var ready = new Readiness(l); Probe[] p = new Probe[1]; Runnable[] stop = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> l.save(null, true, false)).thenWaitUntil(ready::ticked).thenExecute(() -> { verify(l, tag); p[0] = transfer(h, 1); })
            .thenWaitUntil(() -> { require(p[0] != null, "prior fixture setup did not create a natural-tick probe"); p[0].await(); }).thenExecute(() -> {
                var crowbar = actor.getInventory().getItem(0).copy(); require(!crowbar.isEmpty(), "original A player.dat crowbar must exist");
                for (int i = 0; i < 2; i++) {
                    actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos(i)).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar);
                    var before = crowbar.copy(); use(actor, pos(i), Direction.EAST); assertWork(before, actor.getMainHandItem(), "crowbar", 10000); crowbar = actor.getMainHandItem().copy();
                    before = crowbar.copy(); use(actor, pos(i), Direction.EAST); require(ItemStack.matches(before, actor.getMainHandItem()), "repeated B removal never charges original tool twice");
                    require(inventoryCount(actor, cover(1031)) == 1, "paid cover returned once"); installRetriever(actor, host(l, i), Direction.EAST, takeCover(actor, 1031));
                }
                actor.getInventory().setItem(0, crowbar); tag.putString("b_process", PROCESS); tag.putLong("b_pid", PID); stop[0] = stopped(l);
            }).thenWaitUntil(() -> stop[0].run()).thenExecute(() -> save(l, actor, tag, "b_saved")).thenSucceed();
    }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 650)
    public static void b04retriever_restart_c_verify_reinstalled_and_original_conservation(GameTestHelper h) {
        var l = h.getLevel(); retain(l); var tag = marker(l);
        require(tag.getString("phase").equals("b_saved") && !PROCESS.equals(tag.getString("a_process")) && !PROCESS.equals(tag.getString("b_process")) && PID != tag.getLong("a_pid") && PID != tag.getLong("b_pid"), "C needs third independent process before any mutation");
        verify(l, tag); var actor = loadPlayer(l, tag); var ready = new Readiness(l); Probe[] p = new Probe[1]; Runnable[] stop = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> l.save(null, true, false)).thenWaitUntil(ready::ticked).thenExecute(() -> { verify(l, tag); p[0] = transfer(h, 2); })
            .thenWaitUntil(() -> { require(p[0] != null, "prior fixture setup did not create a natural-tick probe"); p[0].await(); }).thenExecute(() -> { for (int i = 0; i < 2; i++) require(count(source(l, i)) == 0 && count(target(l, i)) == 24, "all A payloads conserved, B/C never seed"); tag.putString("c_process", PROCESS); tag.putLong("c_pid", PID); stop[0] = stopped(l); })
            .thenWaitUntil(() -> stop[0].run()).thenExecute(() -> save(l, actor, tag, "c_complete")).thenSucceed();
    }
}
