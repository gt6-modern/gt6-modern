// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import static org.gt6modern.neoforge.machine.B04DrawerMassLifecycleGameTests.*;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Opt-in A→B→C, three actual JVM processes using one disposable world and real player.dat. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04DrawerMassRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private static final UUID PLAYER = UUID.fromString("b0414014-1000-4000-8000-000000000064");
    private static final BlockPos BASE = new BlockPos(14336, 100, 14336), MARKER = BASE.south(8);
    private static final BlockPos EXPLODED = BASE.east(12), DUMP = BASE.east(12).south(4), GARBAGE_RECOVERED = BASE.east(8).south(10);
    private static final List<BlockPos> RECOVERED = List.of(BASE.south(10), BASE.south(10).east(2), BASE.south(10).east(4), BASE.south(10).east(6));
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_drawer_mass_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(12, 3, 12).inflate(2);
    private static final Direction[] DRAWER_FACING = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN};
    private B04DrawerMassRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.drawerMassRestartTests")) event.register(B04DrawerMassRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.east(i % 6 * 2).south(i / 6 * 4); }
    private static Direction facing(int i) { return i < 6 ? DRAWER_FACING[i] : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[i % 4]; }
    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart fixture cannot share forced chunk");
        level.getChunkSource().addRegionTicket(TICKET, CHUNK, 0, CHUNK); level.getChunk(CHUNK.x, CHUNK.z);
    }
    private static Container container(ServerLevel level, BlockPos pos) { require(level.getBlockEntity(pos) instanceof Container, "restart container missing " + pos); return (Container) level.getBlockEntity(pos); }
    private static void marker(ServerLevel level, CompoundTag tag) { var paper = new ItemStack(Items.PAPER); paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(level, MARKER).setItem(0, paper); }
    private static CompoundTag marker(ServerLevel level) { var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "restart phase marker missing"); return data.copyTag(); }
    private static ServerPlayer persistentPlayer(ServerLevel level) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(PLAYER, "b04-drawer-mass"), false);
        var actor = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection); new ServerGamePacketListenerImpl(level.getServer(), connection, actor, cookie);
        actor.setGameMode(GameType.SURVIVAL); actor.getInventory().selected = 8; actor.setPos(Vec3.atCenterOf(BASE).add(0, 0, 2)); return actor;
    }
    private static void savePlayer(ServerLevel level, ServerPlayer actor) {
        // Vanilla logout owns the actual PlayerDataStorage.save; close only afterwards.
        level.getServer().getPlayerList().remove(actor); close(actor);
    }
    private static void verifyPlayer(ServerLevel level, boolean consumed, String run) {
        var actor = persistentPlayer(level);
        try {
            require(level.getServer().getPlayerList().load(actor).isPresent(), "real player.dat did not survive process boundary");
            for (int i = 0; i < 2; i++) {
                var expected = item(i == 0 ? LEAD_DRAWER : LEAD_STANDARD).copyWithCount(64);
                require(ItemStack.matches(expected, actor.getInventory().getItem(i)) && ItemStack.matches(expected, actor.getEnderChestInventory().getItem(i)), "published64 inventory/EnderChest trimmed by player.dat");
            }
            for (int i = 0; i < 12; i++) {
                var stack = actor.getInventory().getItem(9 + i);
                if (!consumed) require(stack.isEmpty(), "A unexpectedly contains consumed item");
                else {
                    var expected = i < 6 ? named(Items.DIAMOND, 1, run + ":" + representatives().get(i).id() + ":0") : form("nugget", 1);
                    require(ItemStack.matches(expected, stack), "player.dat consumed contents lost/replayed at " + i);
                }
            }
        } finally { close(actor); }
    }
    private static CompoundTag hostSnapshot(ServerLevel level, MachineBlockEntity host) {
        var result = new CompoundTag(); result.putString("machine_id", host.entry().id().toString()); result.putString("facing", host.facing().getName());
        result.put("contents", contentState(level, host)); result.put("covers", host.attachments().savePersistent()); return result;
    }
    private static void rememberHosts(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 12; i++) tag.put("host_" + i, hostSnapshot(level, (MachineBlockEntity) level.getBlockEntity(pos(i))));
    }
    private static void verifyHosts(ServerLevel level, CompoundTag tag, boolean consumed) {
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "restart material host missing " + i);
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            require(host.entry().id().equals(entries.get(i).id()) && tag.getCompound("host_" + i).equals(hostSnapshot(level, host)), "restart identity/facing/components/mode/filter/partial/paid cover " + entries.get(i).id());
            if (!consumed) {
                require(host.facing() == facing(i), "A facing source contract");
                if (i < 6) require(host.drawer().isSidedAccess() && host.drawer().getContainerSize() == 144, "A Drawer4x36+sided");
                else require(host.massStorage().wholeCount() == 3 && host.massStorage().partialUnits() == org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36, "A Standard partial seed");
                long coverCount = java.util.Arrays.stream(AttachmentSide.values()).filter(side -> host.attachments().attachment(side).isPresent()).count(); require(coverCount == 1, "A paid cover absent");
            } else {
                require(host.attachments().currentVisuals().isEmpty(), "B recovered cover resurrected");
                if (i < 6) require(host.drawer().isEmpty(), "B empty re-placed Drawer replayed consumed inventory");
                else require(host.massStorage().wholeCount() == (i % 2 == 0 ? 2 : 0) && host.massStorage().partialUnits() == org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36, "B portable whole/partial did not survive restart");
            }
        }
    }
    private static void storeRecovered(ServerLevel level, ItemStack stack) {
        require(!stack.isEmpty(), "cannot recover empty item");
        for (var destination : RECOVERED) {
            var output = container(level, destination);
            for (int slot = 0; slot < output.getContainerSize(); slot++) if (output.getItem(slot).isEmpty()) { output.setItem(slot, stack.copy()); return; }
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("restart recovered containers full");
    }
    private static CompoundTag recoveredSnapshot(ServerLevel level) {
        var tag = new CompoundTag();
        for (int i = 0; i < RECOVERED.size(); i++) {
            var output = container(level, RECOVERED.get(i));
            for (int slot = 0; slot < output.getContainerSize(); slot++) if (!output.getItem(slot).isEmpty()) tag.put(i + "_" + slot, output.getItem(slot).save(level.registryAccess()));
        }
        return tag;
    }
    private static void verifyRecovered(ServerLevel level, CompoundTag tag) {
        require(tag.getCompound("recovered").equals(recoveredSnapshot(level)), "B recovered items/components changed/replayed");
        int covers = 0, diamonds = 0, emeralds = 0, nuggets = 0, other = 0;
        for (var destination : RECOVERED) for (int slot = 0; slot < 27; slot++) {
            var stack = container(level, destination).getItem(slot); if (stack.isEmpty()) continue;
            if (stack.is(Gt6Items.SHUTTER_COVER.get())) covers += stack.getCount();
            else if (stack.is(Items.DIAMOND)) diamonds += stack.getCount();
            else if (stack.is(Items.EMERALD)) emeralds += stack.getCount();
            else if (ItemStack.isSameItemSameComponents(stack, form("nugget", 1))) nuggets += stack.getCount();
            else other += stack.getCount();
        }
        require(covers == 12 && diamonds == 54 && emeralds == 84 && nuggets == 6 && other == 0, "restart exact recovery:12 paid covers+138 Drawer contents+6 loose Standard whole");
    }
    private static ItemStack explosionStack(String run) {
        var stack = named(Items.AMETHYST_SHARD, 37, run + ":explosion-selected-garbage");
        var data = new CompoundTag(); data.putString("run", run); data.putInt("source_drawer", 4000185); data.putShort("typed", (short) 37);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data)); return stack;
    }
    private static void seedExplosionGarbage(ServerLevel level, CompoundTag tag) {
        require(level.isEmptyBlock(EXPLODED) && level.isEmptyBlock(DUMP) && level.isEmptyBlock(GARBAGE_RECOVERED), "A explosion/Dump fixture needs fresh world");
        placeDump(level, DUMP); level.setBlockAndUpdate(GARBAGE_RECOVERED, Blocks.CHEST.defaultBlockState());
        var expected = explosionStack(tag.getString("run")); var pool = EnderGarbageItemPool.get(level);
        require(pooled(pool, expected) == 0, "A unique explosion garbage already exists");
        var random = RandomSource.create(781); int selected = 0; while (random.nextInt(3) == 0) selected++;
        require(selected < 144, "A needs an RNG-selected physical Drawer slot"); tag.putInt("explosion_selected_slot", selected);
        var host = place(level, EXPLODED, entry(true, "lead"), Direction.NORTH); host.drawer().setItem(selected, expected.copy()); var state = host.getBlockState();
        var blast = explosion(level, EXPLODED, Explosion.BlockInteraction.DESTROY, 1); level.random.setSeed(781);
        state.getBlock().onBlockExploded(state, level, EXPLODED, blast);
        require(level.isEmptyBlock(EXPLODED) && host.drawer().isEmpty() && dropped(level, EXPLODED, expected) == 0 && pooled(pool, expected) == 37, "A real Drawer explosion did not move selected full-component stack into world pool");
        var after = pool.save(new CompoundTag(), level.registryAccess()); state.getBlock().onBlockExploded(state, level, EXPLODED, blast);
        require(after.equals(pool.save(new CompoundTag(), level.registryAccess())), "A repeated explosion callback recredited world garbage");
        verifyExplosionGarbage(level, tag.getString("run"), false);
    }
    private static void verifyExplosionGarbage(ServerLevel level, String run, boolean consumed) {
        var expected = explosionStack(run); var pool = EnderGarbageItemPool.get(level); var dump = dumpCapability(level, DUMP);
        require(level.isEmptyBlock(EXPLODED) && level.getBlockState(DUMP.below()).is(Blocks.RAIL), "restart resurrected exploded host or lost Dump rail");
        require(pooled(pool, expected) == (consumed ? 0 : 37), "restart explosion garbage pool quantity/components lost or replayed");
        int visible = 0;
        for (int slot = 0; slot < dump.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(expected, dump.getStackInSlot(slot))) visible += dump.getStackInSlot(slot).getCount();
        require(visible == (consumed ? 0 : 37), "actual restarted Dump capability lost/replayed explosion garbage");
        var recovered = container(level, GARBAGE_RECOVERED);
        for (int slot = 0; slot < recovered.getContainerSize(); slot++) {
            if (consumed && slot == 0) require(ItemStack.matches(expected, recovered.getItem(slot)), "restart recovered explosion stack count/full components changed");
            else require(recovered.getItem(slot).isEmpty(), "restart replayed garbage into recovery chest");
        }
        require(dropped(level, EXPLODED, expected) == 0 && dropped(level, DUMP, expected) == 0, "restart explosion/Dump replayed loose garbage");
    }
    private static void recoverExplosionGarbage(ServerLevel level, String run) {
        var expected = explosionStack(run); var pool = EnderGarbageItemPool.get(level); var dump = dumpCapability(level, DUMP); int slot = poolSlot(pool, expected);
        int before = pooled(pool, expected); require(before == 37, "B missing saved explosion-selected stack");
        require(ItemStack.matches(expected, dump.extractItem(slot, 64, true)) && pooled(pool, expected) == before, "B actual Dump simulation mutated saved world pool");
        var recovered = dump.extractItem(slot, 64, false);
        require(ItemStack.matches(expected, recovered) && pooled(pool, expected) == before - recovered.getCount(), "B actual Dump failed exact components/count/debit");
        container(level, GARBAGE_RECOVERED).setItem(0, recovered);
        require(dump.extractItem(slot, 64, false).isEmpty() && pooled(pool, expected) == 0, "B actual Dump replayed consumed explosion garbage");
        verifyExplosionGarbage(level, run, true);
    }
    private static void log(ServerLevel level, String phase, CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info("B04_DRAWER_MASS_RESTART phase={} pid={} process={} preparePid={} recoverPid={} prepareProcess={} recoverProcess={} run={} world={} drawers=6 standard=6 actualPlayerDat=true published64=true explosionGarbage=37 actualDump=32710",
            phase, PID, PROCESS, tag.getLong("prepare_pid"), tag.getLong("recover_pid"), tag.getString("prepare_process"), tag.getString("recover_process"), tag.getString("run"), level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath());
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void b04DrawerMassRestartASeed(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "restart A needs fresh disposable world");
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState()); for (var destination : RECOVERED) { require(level.isEmptyBlock(destination), "restart output already occupied"); level.setBlockAndUpdate(destination, Blocks.CHEST.defaultBlockState()); }
        var tag = new CompoundTag(); String run = UUID.randomUUID().toString(); tag.putString("run", run); tag.putString("prepare_process", PROCESS); tag.putLong("prepare_pid", PID); tag.putString("phase", "seeded");
        seedExplosionGarbage(level, tag);
        var actor = persistentPlayer(level);
        try {
            for (int i = 0; i < 12; i++) {
                require(level.isEmptyBlock(pos(i)), "restart host occupied"); level.setBlockAndUpdate(pos(i).below(), Blocks.STONE.defaultBlockState());
                var host = place(level, pos(i), representatives().get(i), facing(i)); fill(host, run, i);
                if (i == 0) host = loadHistoricalFrontCover(level, pos(i), host);
                else {
                    var side = i < 6 ? host.facing().getOpposite() : Direction.UP;
                    actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 2)); actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get())); click(actor, pos(i), side); actor.closeContainer();
                    require(actor.getMainHandItem().isEmpty() && host.attachments().attachment(AttachmentDirections.attachmentSide(side)).isPresent(), "A actual cover payment " + i);
                }
            }
            actor.getInventory().clearContent(); for (int i = 0; i < 2; i++) { var stack = item(i == 0 ? LEAD_DRAWER : LEAD_STANDARD).copyWithCount(64); actor.getInventory().setItem(i, stack.copy()); actor.getEnderChestInventory().setItem(i, stack.copy()); }
            rememberHosts(level, tag); marker(level, tag); savePlayer(level, actor);
        } catch (RuntimeException exception) { close(actor); throw exception; }
        helper.startSequence().thenIdle(15).thenExecute(() -> { verifyHosts(level, tag, false); verifyPlayer(level, false, run); verifyExplosionGarbage(level, run, false); passed(B04DrawerMassRestartGameTests.class, "b04DrawerMassRestartASeed"); log(level, "A_SEEDED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED", tag); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void b04DrawerMassRestartBRecoverAndConsume(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run");
        require(tag.getString("phase").equals("seeded") && !run.isEmpty(), "restart B missing phase A");
        require(!PROCESS.equals(tag.getString("prepare_process")) && PID != tag.getLong("prepare_pid"), "restart B must use a second JVM/PID");
        verifyHosts(level, tag, false); verifyPlayer(level, false, run); verifyExplosionGarbage(level, run, false);
        var actor = persistentPlayer(level); require(level.getServer().getPlayerList().load(actor).isPresent(), "B actual player.dat missing"); actor.getInventory().selected = 8;
        try {
            for (int i = 0; i < 12; i++) {
                var host = (MachineBlockEntity) level.getBlockEntity(pos(i)); var entry = host.entry(); var cap = host.itemHandler(null); actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 2));
                if (i == 0) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); var before = actor.getMainHandItem().copy(); click(actor, pos(i), Direction.NORTH); assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
                    before = actor.getMainHandItem().copy(); click(actor, pos(i), Direction.NORTH); actor.closeContainer(); require(ItemStack.matches(before, actor.getMainHandItem()), "B legacy cover retry charged again");
                    require(host.attachments().attachment(AttachmentSide.NORTH).isEmpty(), "B historical front cover unrecovered");
                    int recovered = 0; for (int slot = 0; slot < 36; slot++) if (actor.getInventory().getItem(slot).is(Gt6Items.SHUTTER_COVER.get())) { var stack = actor.getInventory().getItem(slot); recovered += stack.getCount(); storeRecovered(level, stack); actor.getInventory().setItem(slot, ItemStack.EMPTY); }
                    require(recovered == 1, "B historical paid cover once-only");
                }
                boolean sealed = i >= 6 && (host.massStorage().mode() & MassStorageState.MODE_SEALED) != 0;
                if (sealed) { actor.setItemInHand(InteractionHand.MAIN_HAND, tool("knife")); var before = actor.getMainHandItem().copy(); click(actor, pos(i), host.facing()); assertWork(before, actor.getMainHandItem(), "knife", 1000); require((host.massStorage().mode() & MassStorageState.MODE_SEALED) == 0, "B native unseal"); }
                var consumed = cap.extractItem(i < 6 ? 0 : 1, 1, false); require(consumed.getCount() == 1, "B actual restarted native extraction " + i); actor.getInventory().setItem(9 + i, consumed);
                if (sealed) {
                    var tape = item("gt6modern:standalone_multi_item_random_tools_12000"); tape.set(Gt6DataComponents.TAPE_REMAINING.get(), 10_000);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tape); click(actor, pos(i), host.facing()); require((host.massStorage().mode() & MassStorageState.MODE_SEALED) != 0, "B native reseal for portable");
                }
                level.destroyBlock(pos(i), true); require(cap.extractItem(i < 6 ? 0 : 1, 64, false).isEmpty(), "B removed cap still active");
                ItemStack shell = ItemStack.EMPTY; int shellCount = 0;
                for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos(i)).inflate(1.5))) {
                    var stack = drop.getItem().copy(); if (stack.is(item(entry.id().toString()).getItem())) { shell = stack; shellCount += stack.getCount(); }
                    else storeRecovered(level, stack); drop.discard();
                }
                require(shellCount == 1, "B exact one actual shell " + entry.id());
                if (i >= 6) { var portable = MassStoragePortable.read(shell, shell.getItem(), entry, level.registryAccess()).orElseThrow(); require(portable.getInt("whole") == (sealed ? 2 : 0) && portable.getLong("partial") == org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36, "B native portable carry"); }
                actor.setItemInHand(InteractionHand.MAIN_HAND, shell); actor.setXRot(0); actor.setYRot(180);
                require(click(actor, pos(i).below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "B real recovered BlockItem replacement");
                host.clearRemoved(); require(cap.extractItem(i < 6 ? 0 : 1, 64, false).isEmpty(), "B old host reclaimed replacement"); host.setRemoved();
            }
            recoverExplosionGarbage(level, run); actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); savePlayer(level, actor);
        } catch (RuntimeException exception) { close(actor); throw exception; }
        tag.putString("recover_process", PROCESS); tag.putLong("recover_pid", PID); tag.putString("phase", "recovered"); rememberHosts(level, tag); tag.put("recovered", recoveredSnapshot(level)); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> { verifyHosts(level, tag, true); verifyRecovered(level, tag); verifyPlayer(level, true, run); verifyExplosionGarbage(level, run, true); require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "B delayed duplicate drops"); passed(B04DrawerMassRestartGameTests.class, "b04DrawerMassRestartBRecoverAndConsume"); log(level, "B_RECOVERED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED", tag); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void b04DrawerMassRestartCVerifyNoReplay(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level); String run = tag.getString("run");
        require(tag.getString("phase").equals("recovered") && !run.isEmpty(), "restart C missing phase B");
        require(!PROCESS.equals(tag.getString("prepare_process")) && !PROCESS.equals(tag.getString("recover_process")) && PID != tag.getLong("prepare_pid") && PID != tag.getLong("recover_pid"), "restart C must use a third JVM/PID");
        verifyPlayer(level, true, run);
        helper.startSequence().thenExecuteFor(20, () -> {
            verifyHosts(level, tag, true); verifyRecovered(level, tag); verifyExplosionGarbage(level, run, true); require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "C saved teardown replayed loose items/covers");
        }).thenExecute(() -> { passed(B04DrawerMassRestartGameTests.class, "b04DrawerMassRestartCVerifyNoReplay"); log(level, "C_VERIFIED_NO_REPLAY", tag); }).thenSucceed();
    }
}
