// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.takeCover;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.amount;
import static org.gt6modern.neoforge.attachment.B04DrainCoverWorldGameTests.*;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.attachments;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.tank;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.ticks;

import java.util.Comparator;
import java.util.List;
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
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * NOT_RUN. Opt in with -Dgt6modern.drainRestartTests=true. Execute A, B and C in
 * three independent JVMs on one retained disposable world, with save-all flush
 * and normal stop after each phase. Only A places fixtures. Water is first acquired
 * from the actual registered riverwater block, never seeded. B/C read original blocks/player.dat.
 * Embedded survival players do not prove TCP multiplayer or natural acquisition.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04DrainCoverRestartGameTests {
    private static final BlockPos BASE = new BlockPos(23120, 100, 23120), MARKER = BASE.offset(12, 0, 12);
    private static final UUID PLAYER = UUID.fromString("b0401020-1020-4000-8000-000000001020");
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_drain_restart", Comparator.comparingLong(ChunkPos::toLong));
    private B04DrainCoverRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.drainRestartTests")) event.register(B04DrainCoverRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.offset(3 + i * 4, 0, 3); }
    private static BlockEntity host(ServerLevel l, int i) {
        var owner = l.getBlockEntity(pos(i)); require(owner != null && DrainCoverHosts.supports(owner), "original persisted Drain owner missing " + i); return owner;
    }
    private static List<BlockEntity> hosts(ServerLevel l) { return List.of(host(l, 0), host(l, 1)); }
    private static void retain(GameTestHelper h) {
        var l = h.getLevel(); var chunk = new ChunkPos(BASE);
        require(!l.getForcedChunks().contains(chunk.toLong()), "restart fixture uses no persistent forced chunk");
        l.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk); l.getChunk(chunk.x, chunk.z);
        cleanup(h, () -> l.getChunkSource().removeRegionTicket(TICKET, chunk, 2, chunk));
    }
    private static CompoundTag snapshot(ServerLevel l, int i) {
        var owner = host(l, i); var tag = new CompoundTag();
        tag.putString("block", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(owner.getBlockState().getBlock()).toString());
        tag.put("covers", attachments(owner).savePersistent());
        tag.putString("source", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(l.getBlockState(pos(i).east()).getBlock()).toString()); var fluids = tank(owner); tag.putInt("tanks", fluids.getTanks());
        for (int slot = 0; slot < fluids.getTanks(); slot++) if (!fluids.getFluidInTank(slot).isEmpty()) tag.put("tank_" + slot, fluids.getFluidInTank(slot).save(l.registryAccess()));
        return tag;
    }
    private static void remember(ServerLevel l, CompoundTag tag) { for (int i = 0; i < 2; i++) tag.put("family_" + i, snapshot(l, i)); }
    private static void verify(ServerLevel l, CompoundTag tag) {
        for (int i = 0; i < 2; i++) {
            require(snapshot(l, i).equals(tag.getCompound("family_" + i)), "original saved cover/water balance family=" + i);
            require(l.getBlockState(pos(i).east()).equals(state("gt6modern:riverwater")), "original inexhaustible source survives process boundary");
            require(amount(tank(host(l, i))) > 0, "original environment-derived water survived process boundary"); identity(host(l, i), "water");
        }
    }
    private static CompoundTag marker(ServerLevel l) {
        var data = container(l, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "previous process world marker missing"); var tag = data.copyTag();
        require(tag.getString("world").equals(l.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString()), "must use the exact original world path"); return tag;
    }
    private static void marker(ServerLevel l, CompoundTag tag) {
        var stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(l, MARKER).setItem(0, stack);
    }
    private static ServerPlayer loadPlayer(ServerLevel l, CompoundTag tag) {
        var actor = player(l, BASE, PLAYER); require(l.getServer().getPlayerList().load(actor).isPresent(), "actual player.dat missing");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)), "same UUID player.dat preserves paid tools and returned cover");
        actor.getInventory().selected = 8; return actor;
    }
    private static void save(ServerLevel l, ServerPlayer actor, CompoundTag tag, String phase) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); tag.put("player_inventory", actor.getInventory().save(new ListTag()));
        l.getServer().getPlayerList().remove(actor); close(actor); remember(l, tag); tag.putString("phase", phase); marker(l, tag); l.save(null, true, false);
        com.mojang.logging.LogUtils.getLogger().info("B04_DRAIN_RESTART phase={} pid={} process={} world={} run={} originalWater=true playerDat=true naturalTicks=true forcedChunk=false SAVE_ALL_FLUSH_AND_NORMAL_STOP_REQUIRED",
            phase, PID, PROCESS, tag.getString("world"), tag.getString("run"));
    }
    private static Runnable stop(ServerLevel l) {
        long[] before = new long[2];
        for (int i = 0; i < 2; i++) { var owner = host(l, i); signal(l, owner, Direction.UP, false); before[i] = ticks(owner); }
        return () -> { for (int i = 0; i < 2; i++) require(ticks(host(l, i)) > before[i] && attachments(host(l, i)).hostState().stopped(), "fresh stopped natural tick before saving"); };
    }
    private static Probe collect(GameTestHelper h, CompoundTag tag, boolean withdraw) {
        var l = h.getLevel(); long[] expected = new long[2]; boolean[] opened = {false}; int[] phases = {0}, observed = {0};
        for (int i = 0; i < 2; i++) {
            var owner = host(l, i); require(attachments(owner).hostState().stopped(), "controlled stopped source before resume");
            if (withdraw) {
                // This withdrawal is original collected water, not a new seed.
                int removed = tank(owner).drain(123, IFluidHandler.FluidAction.EXECUTE).getAmount(); require(removed == 123, "withdraw original water through existing handler");
                tag.putLong("withdrawn_" + i, tag.getLong("withdrawn_" + i) + removed);
            }
            expected[i] = amount(tank(owner));
        }
        return new Probe(h, 41, tick -> {
            for (int i = 0; i < 2; i++) {
                var owner = host(l, i); if (!opened[0]) signal(l, owner, Direction.UP, true);
                if (!opened[0] || tick % 20 == 5) {
                    int accepted = tank(owner).fill(fluid("water", 16000), IFluidHandler.FluidAction.SIMULATE);
                    expected[i] += accepted; tag.putLong("collected_" + i, tag.getLong("collected_" + i) + accepted);
                }
            }
            if (!opened[0] || tick % 20 == 5) phases[0]++;
            opened[0] = true;
        }, tick -> {
            for (int i = 0; i < 2; i++) {
                require(amount(tank(host(l, i))) == expected[i], "real pending update or global20/5 produces resumed water " + i + " tick=" + tick);
                require(expected[i] + tag.getLong("withdrawn_" + i) == tag.getLong("collected_" + i), "environmental receipts minus actual withdrawals equal retained balance " + i);
            }
            if (phases[0] > 0) for (int i = 0; i < 2; i++) require(expected[i] > 0, "actual due phase was reached");
            // Close in the final observed Post, before GameTest sequences can leave a gap.
            if (++observed[0] == 41) for (int i = 0; i < 2; i++) signal(l, host(l, i), Direction.UP, false);
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 1000)
    public static void b04drain_restart_a_collect_original_water_and_save(GameTestHelper h) {
        var l = h.getLevel(); retain(h); require(l.isEmptyBlock(MARKER), "A cannot overwrite an existing world marker");
        for (int i = 0; i < 2; i++) {
            require(l.isEmptyBlock(pos(i)), "A owner must be empty before any marker/world mutation");
            for (Direction side : Direction.values()) require(l.isEmptyBlock(pos(i).relative(side)), "A all adjacent blocks must be empty");
        }
        var actor = player(l, BASE, PLAYER); actor.getInventory().selected = 8; var tag = new CompoundTag();
        tag.putString("run", UUID.randomUUID().toString()); tag.putString("world", l.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString());
        tag.putString("a_process", PROCESS); tag.putLong("a_pid", PID); l.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var types = List.of(BRONZE, CATALOG);
        for (int i = 0; i < 2; i++) {
            require(l.isEmptyBlock(pos(i)) && l.isEmptyBlock(pos(i).east()) && l.isEmptyBlock(pos(i).above()), "A reserved fixture must be empty");
            l.setBlockAndUpdate(pos(i), state(types.get(i))); installDrain(actor, host(l, i), Direction.EAST, cover(1020)); installStop(actor, host(l, i), Direction.UP);
            l.setBlockAndUpdate(pos(i).east(), state("gt6modern:riverwater"));
            require(amount(tank(host(l, i))) == 0, "A has no seed water");
        }
        var ready = new Readiness(hosts(l)); Probe[] p = new Probe[1]; Runnable[] stopped = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked)
            .thenExecute(() -> p[0] = collect(h, tag, false)).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                for (int i = 0; i < 2; i++) {
                    require(l.getBlockState(pos(i).east()).equals(state("gt6modern:riverwater")), "original inexhaustible source survives process boundary");
                    require(amount(tank(host(l, i))) > 0, "A actual environment collection");
                }
                actor.getInventory().setItem(0, tool("crowbar")); stopped[0] = stop(l);
            }).thenWaitUntil(() -> stopped[0].run()).thenExecute(() -> save(l, actor, tag, "a_saved")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 1000)
    public static void b04drain_restart_b_read_original_paid_remove_reinstall_and_resume(GameTestHelper h) {
        var l = h.getLevel(); retain(h); var tag = marker(l);
        require(tag.getString("phase").equals("a_saved") && !PROCESS.equals(tag.getString("a_process")) && PID != tag.getLong("a_pid"), "B requires a second independent JVM");
        verify(l, tag); var actor = loadPlayer(l, tag); var ready = new Readiness(hosts(l)); Probe[] p = new Probe[1]; Runnable[] stopped = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> {
            verify(l, tag); var crowbar = actor.getInventory().getItem(0).copy(); require(!crowbar.isEmpty(), "original A paid-tool player.dat");
            for (int i = 0; i < 2; i++) {
                var owner = host(l, i); actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar);
                var before = crowbar.copy(); click(actor, pos(i), Direction.EAST); assertWork(before, actor.getMainHandItem(), "crowbar", 10000); crowbar = actor.getMainHandItem().copy();
                require(B04PumpCoverLifecycleGameTests.owned(actor, cover(1020)) == 1, "original paid cover returns once");
                before = crowbar.copy(); click(actor, pos(i), Direction.EAST); actor.closeContainer();
                require(ItemStack.matches(before, actor.getMainHandItem()) && B04PumpCoverLifecycleGameTests.owned(actor, cover(1020)) == 1, "repeat removal cannot refund or charge twice");
                installDrain(actor, owner, Direction.EAST, takeCover(actor, 1020));
            }
            actor.getInventory().setItem(0, crowbar); tag.putString("b_process", PROCESS); tag.putLong("b_pid", PID); p[0] = collect(h, tag, true);
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> stopped[0] = stop(l)).thenWaitUntil(() -> stopped[0].run())
            .thenExecute(() -> save(l, actor, tag, "b_saved")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 1000)
    public static void b04drain_restart_c_verify_original_world_player_and_water_balance(GameTestHelper h) {
        var l = h.getLevel(); retain(h); var tag = marker(l);
        require(tag.getString("phase").equals("b_saved") && !PROCESS.equals(tag.getString("a_process")) && !PROCESS.equals(tag.getString("b_process"))
            && PID != tag.getLong("a_pid") && PID != tag.getLong("b_pid"), "C requires a third independent JVM");
        verify(l, tag); var actor = loadPlayer(l, tag); var ready = new Readiness(hosts(l)); Probe[] p = new Probe[1]; Runnable[] stopped = new Runnable[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> { verify(l, tag); p[0] = collect(h, tag, true); })
            .thenWaitUntil(() -> p[0].await()).thenExecute(() -> { stopped[0] = stop(l); tag.putString("c_process", PROCESS); tag.putLong("c_pid", PID); })
            .thenWaitUntil(() -> stopped[0].run()).thenExecute(() -> save(l, actor, tag, "c_complete")).thenSucceed();
    }
}
