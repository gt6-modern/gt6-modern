// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.inventoryCount;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.takeCover;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.*;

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
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/**
 * NOT_RUN: opt-in acceptance protocol, not execution evidence.
 * Enable -Dgt6modern.robotArmRestartTests=true. Run A, B and C in three distinct JVMs
 * on ONE retained disposable world; save-all flush and stop normally after each phase.
 * A alone creates blocks and seeds all three payloads. B/C verify the actual reloaded
 * inventories and player.dat before any interaction, and never reconstruct or reseed them.
 * Registered cover fixtures are paid through survival placement; this is not a crafting
 * acquisition test and the embedded player is not an independently connected TCP client.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04RobotArmCoverRestartGameTests {
    private static final BlockPos BASE = new BlockPos(18304, 100, 18304), MARKER = BASE.offset(24, 0, 14);
    private static final UUID PLAYER = UUID.fromString("b0412080-1208-4000-8000-000000000089");
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private B04RobotArmCoverRestartGameTests() { }

    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.robotArmRestartTests")) event.register(B04RobotArmCoverRestartGameTests.class);
    }
    private static BlockPos pos(int index) { return BASE.offset(2 + (index % 5) * 4, 0, 2 + (index / 5) * 5); }
    private static boolean outward(int index) { return index % 4 < 2; }
    private static boolean selectedSource(int index) { return index % 2 == 0; }
    private static int rawSelection(int index, int phase) { return selectedSource(index) ? -1 - (3 + phase) : 3 + phase; }
    private static MachineBlockEntity host(ServerLevel level, int index) {
        require(level.getBlockEntity(pos(index)) instanceof MachineBlockEntity, "saved original Drawer owner missing " + index);
        return (MachineBlockEntity) level.getBlockEntity(pos(index));
    }
    private static Container chest(ServerLevel level, int index) { return container(level, pos(index).east()); }
    private static Container source(ServerLevel level, int index) { return outward(index) ? host(level, index).drawer() : chest(level, index); }
    private static Container target(ServerLevel level, int index) { return outward(index) ? chest(level, index) : host(level, index).drawer(); }
    private static ItemStack stack(String run, int index, int phase) { return payload(Items.DIAMOND, 8, "robot-arm-restart:" + run + ":" + index + ":" + phase); }
    private static void retain(ServerLevel level) {
        for (int x = BASE.getX() >> 4; x <= (BASE.getX() + 31) >> 4; x++)
            for (int z = BASE.getZ() >> 4; z <= (BASE.getZ() + 15) >> 4; z++) { level.setChunkForced(x, z, true); level.getChunk(x, z); }
    }
    /** Captures this process's owners and counters before draining holder/entity IO. */
    private static final class OrdinaryHosts {
        private final ServerLevel level;
        private final MachineBlockEntity[] owners = new MachineBlockEntity[10];
        private final long[] baseline = new long[10];
        OrdinaryHosts(ServerLevel level) {
            this.level = level;
            for (int i = 0; i < 10; i++) { owners[i] = host(level, i); baseline[i] = owners[i].observedServerTicks(); }
            level.getChunkSource().save(true);
        }
        void visible() {
            for (int i = 0; i < 10; i++) {
                var p = pos(i); var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
                require(chunk != null && chunk.getBlockEntity(p) == owners[i] && ConveyorCoverHosts.current(level, owners[i])
                    && chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                    && level.isPositionEntityTicking(p), "awaiting same owner and ticking visibility before entity IO drain " + i);
            }
        }
        void ticked() {
            visible();
            for (int i = 0; i < 10; i++) require(level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(pos(i)).toLong())
                && owners[i].observedServerTicks() > baseline[i], "awaiting this process's same-owner natural tick after entity IO drain " + i);
        }
    }
    private static Runnable stoppedAfterCurrentTick(ServerLevel level) {
        var owners = new MachineBlockEntity[10]; var baseline = new long[10];
        for (int i = 0; i < 10; i++) { owners[i] = host(level, i); baseline[i] = owners[i].observedServerTicks(); }
        return () -> {
            for (int i = 0; i < 10; i++) require(ConveyorCoverHosts.current(level, owners[i])
                && owners[i].observedServerTicks() > baseline[i] && owners[i].attachments().hostState().stopped(),
                "awaiting a new same-owner controller-off tick before persisted snapshot " + i);
        };
    }
    private static CompoundTag inventory(Container inventory, ServerLevel level) {
        var tag = new CompoundTag(); tag.putInt("size", inventory.getContainerSize());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) if (!inventory.getItem(slot).isEmpty())
            tag.put("slot_" + slot, inventory.getItem(slot).save(level.registryAccess()));
        return tag;
    }
    private static CompoundTag snapshot(ServerLevel level, int index) {
        var tag = new CompoundTag(); var owner = host(level, index); tag.putString("id", owner.entry().id().toString());
        tag.put("covers", owner.attachments().savePersistent()); tag.put("owned", inventory(owner.drawer(), level)); tag.put("adjacent", inventory(chest(level, index), level));
        return tag;
    }
    private static void remember(ServerLevel level, CompoundTag tag) { for (int i = 0; i < 10; i++) tag.put("tier_" + i, snapshot(level, i)); }
    private static void verify(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 10; i++) require(snapshot(level, i).equals(tag.getCompound("tier_" + i)), "saved exact identity, signed slot, direction, stop, and both full-component inventories " + i);
    }
    private static CompoundTag marker(ServerLevel level) {
        var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "A's persisted Robot Arm marker missing"); return data.copyTag();
    }
    private static void marker(ServerLevel level, CompoundTag tag) {
        var item = new ItemStack(Items.PAPER); item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(level, MARKER).setItem(0, item);
    }
    private static void savePlayer(ServerLevel level, ServerPlayer actor, CompoundTag tag) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); tag.put("player_inventory", actor.getInventory().save(new ListTag()));
        level.getServer().getPlayerList().remove(actor); close(actor);
    }
    private static ServerPlayer loadPlayer(ServerLevel level, CompoundTag tag) {
        var actor = player(level, BASE, PLAYER);
        require(level.getServer().getPlayerList().load(actor).isPresent(), "actual player.dat absent after process boundary");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)), "actual paid tool and returned-cover player.dat changed");
        actor.getInventory().selected = 8; return actor;
    }
    private static void signal(ServerLevel level, boolean on) {
        for (int i = 0; i < 10; i++) level.setBlockAndUpdate(pos(i).above(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
    }
    private static void stopped(ServerLevel level) {
        for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "actual controller refresh must stop original owner before snapshot " + i);
    }
    private static Probe transfer(GameTestHelper helper, String run, int phase) {
        var level = helper.getLevel(); boolean[] opened = {false}; boolean[] moved = new boolean[10];
        return new Probe(helper, 513, tick -> {
            if (!opened[0]) {
                opened[0] = true;
                if (phase == 0) {
                    for (int i = 0; i < 10; i++) for (int seed = 0; seed < 3; seed++)
                        source(level, i).setItem(selectedSource(i) ? 3 + seed : seed, stack(run, i, seed));
                } else signal(level, true);
            }
        }, tick -> {
            for (int i = 0; i < 10; i++) {
                boolean removed = phase == 2 && i == 0;
                if (!removed && Math.floorMod(tick, ARMS.get(i).interval()) == 0) moved[i] = true;
                int expected = phase * 8 + (moved[i] ? 8 : 0);
                require(count(source(level, i)) == 24 - expected && count(target(level, i)) == expected,
                    "phase=" + phase + " tier=" + i + " current global boundary only; no offline catch-up; total24 tick=" + tick);
                if (moved[i]) {
                    int destination = phase == 2 && i == 1 ? 0 : selectedSource(i) ? phase : 3 + phase;
                    require(ItemStack.matches(target(level, i).getItem(destination), stack(run, i, phase)), "original payload reaches exact designated/sided slot " + i);
                }
            }
        });
    }
    private static void log(ServerLevel level, String phase, CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info("B04_ROBOT_ARM_RESTART phase={} pid={} process={} aPid={} bPid={} aProcess={} bProcess={} world={} run={} all10=true originalReloadedOwners=true playerDat=true ordinaryTicks=true acquisition=false independentTcp=false saveAllFlushAndNormalStopRequired=true",
            phase, PID, PROCESS, tag.getLong("a_pid"), tag.getLong("b_pid"), tag.getString("a_process"), tag.getString("b_process"),
            level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath(), tag.getString("run"));
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 850)
    public static void b04robotarm_restart_a_paid_install_three_payloads_and_save(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "A must not overwrite an existing persisted fixture");
        for (int i = 0; i < 10; i++) require(level.isEmptyBlock(pos(i)) && level.isEmptyBlock(pos(i).east()) && level.isEmptyBlock(pos(i).above()), "A reserved fixture region must be empty");
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState()); var actor = player(level, BASE, PLAYER); actor.getInventory().selected = 8;
        var tag = new CompoundTag(); var run = UUID.randomUUID().toString(); tag.putString("run", run); tag.putString("a_process", PROCESS); tag.putLong("a_pid", PID);
        for (int i = 0; i < 10; i++) {
            var owner = machine(level, pos(i), DRAWER); level.setBlockAndUpdate(pos(i).east(), Blocks.CHEST.defaultBlockState());
            installArm(actor, owner, Direction.EAST, cover(ARMS.get(i).meta()), ARMS.get(i).meta()); configure(actor, owner, Direction.EAST, rawSelection(i, 0), outward(i));
        }
        Probe[] p = new Probe[1]; Runnable[] settled = new Runnable[1]; var ready = new OrdinaryHosts(level);
        helper.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> level.save(null, true, false))
            .thenWaitUntil(ready::ticked).thenExecute(() -> {
            for (int i = 0; i < 10; i++) require(count(source(level, i)) == 0 && count(target(level, i)) == 0, "readiness precedes all A payload seeding");
            p[0] = transfer(helper, run, 0);
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            for (int i = 0; i < 10; i++) {
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, pos(i), Direction.UP);
                require(actor.getMainHandItem().isEmpty(), "A real paid stop controller " + i);
                configure(actor, host(level, i), Direction.EAST, rawSelection(i, 1), outward(i));
            }
            actor.getInventory().setItem(0, actor.getMainHandItem().copy()); actor.getInventory().setItem(1, tool("monkey_wrench")); actor.getInventory().setItem(2, tool("crowbar"));
            tag.putString("phase", "a_saved");
            settled[0] = stoppedAfterCurrentTick(level);
        }).thenWaitUntil(() -> settled[0].run()).thenExecute(() -> {
            stopped(level); remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "A_SAVE_ALL_FLUSH_AND_NORMAL_STOP", tag);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 850)
    public static void b04robotarm_restart_b_verify_resume_paid_remove_and_reinstall(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        require(tag.getString("phase").equals("a_saved") && !PROCESS.equals(tag.getString("a_process")) && PID != tag.getLong("a_pid"), "B must read A in a second independent JVM/PID");
        verify(level, tag); var actor = loadPlayer(level, tag); var ready = new OrdinaryHosts(level); Probe[] p = new Probe[1]; Runnable[] settled = new Runnable[1];
        helper.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> level.save(null, true, false))
            .thenWaitUntil(ready::ticked).thenExecute(() -> {
            verify(level, tag); stopped(level); p[0] = transfer(helper, tag.getString("run"), 1);
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            signal(level, false); var crowbar = actor.getInventory().getItem(2).copy();
            for (int i = 0; i < 2; i++) {
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar); var before = crowbar.copy();
                use(actor, pos(i), Direction.EAST); assertWork(before, crowbar, "crowbar", 10000);
                before = crowbar.copy(); use(actor, pos(i), Direction.EAST); actor.closeContainer();
                require(ItemStack.matches(before, crowbar), "B repeated crowbar cannot charge");
                if (i == 1) {
                    installArm(actor, host(level, i), Direction.EAST, takeCover(actor, 12081), 12081);
                    require(selection(host(level, i), Direction.EAST) == 0 && B04ConveyorCoverAcquisitionGameTests.outward(host(level, i), Direction.EAST), "B paid reinstall resets OUT target0");
                }
            }
            actor.getInventory().setItem(2, crowbar);
            require(inventoryCount(actor, cover(12080)) == 1 && inventoryCount(actor, cover(12081)) == 0, "B return/reinstall exact paid count");
            for (int i = 2; i < 10; i++) configure(actor, host(level, i), Direction.EAST, rawSelection(i, 2), outward(i));
            actor.getInventory().setItem(0, actor.getMainHandItem().copy());
            tag.putString("phase", "b_saved"); tag.putString("b_process", PROCESS); tag.putLong("b_pid", PID);
            settled[0] = stoppedAfterCurrentTick(level);
        }).thenWaitUntil(() -> settled[0].run()).thenExecute(() -> {
            stopped(level); remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "B_SAVE_ALL_FLUSH_AND_NORMAL_STOP", tag);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 850)
    public static void b04robotarm_restart_c_verify_original_states_and_exactly_once(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        require(tag.getString("phase").equals("b_saved") && !PROCESS.equals(tag.getString("a_process")) && !PROCESS.equals(tag.getString("b_process"))
            && PID != tag.getLong("a_pid") && PID != tag.getLong("b_pid"), "C requires a third independent JVM/PID");
        verify(level, tag); var actor = loadPlayer(level, tag);
        require(host(level, 0).attachments().attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(actor, cover(12080)) == 1, "removed paid cover must not resurrect/refund after process restart");
        require(selection(host(level, 1), Direction.EAST) == 0 && B04ConveyorCoverAcquisitionGameTests.outward(host(level, 1), Direction.EAST), "reinstalled default configuration survives real save");
        for (int i = 2; i < 10; i++) require(selection(host(level, i), Direction.EAST) == rawSelection(i, 2)
            && B04ConveyorCoverAcquisitionGameTests.outward(host(level, i), Direction.EAST) == outward(i), "signed selection and independent direction survive all process boundaries");
        var ready = new OrdinaryHosts(level); Probe[] p = new Probe[1]; Runnable[] settled = new Runnable[1];
        helper.startSequence().thenWaitUntil(ready::visible).thenExecute(() -> level.save(null, true, false))
            .thenWaitUntil(ready::ticked).thenExecute(() -> {
            verify(level, tag); stopped(level); p[0] = transfer(helper, tag.getString("run"), 2);
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(count(source(level, 0)) == 8 && count(target(level, 0)) == 16 && inventoryCount(actor, cover(12080)) == 1, "removed Arm leaves its original third payload untouched");
            for (int i = 1; i < 10; i++) require(count(source(level, i)) == 0 && count(target(level, i)) == 24, "three originally seeded payloads conserved through real JVMs " + i);
            signal(level, false); tag.putString("phase", "c_complete"); tag.putString("c_process", PROCESS); tag.putLong("c_pid", PID);
            settled[0] = stoppedAfterCurrentTick(level);
        }).thenWaitUntil(() -> settled[0].run()).thenExecute(() -> {
            stopped(level); remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "C_SAVE_ALL_FLUSH_AND_NORMAL_STOP", tag);
        }).thenSucceed();
    }
}
