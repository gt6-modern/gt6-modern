// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverWorldGameTests.*;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/**
 * Opt-in P1 -> P2 -> P3 in three distinct JVMs and one disposable persisted world.
 * Run exactly one manual method per process, then save-all flush and stop normally.
 * P2/P3 read existing blocks/player.dat before changing anything; they never rebuild fixtures.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04ConveyorCoverRestartGameTests {
    private static final UUID PLAYER = UUID.fromString("b0412040-1204-4000-8000-000000000049");
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private static final BlockPos BASE = new BlockPos(15616, 100, 15616);
    private static final BlockPos TABLE = BASE.south(10), MARKER = BASE.south(12), GARBAGE = BASE.east(3).south(10), DUMP = BASE.east(8).south(12);
    private static final BlockPos UNSUPPORTED = BASE.east(12).south(12), EXPLODED = BASE.east(6).south(10);
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private B04ConveyorCoverRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.conveyorRestartTests")) event.register(B04ConveyorCoverRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.east(i % 5 * 3).south(i / 5 * 4); }
    private static MachineBlockEntity host(ServerLevel level, int i) { require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "saved host missing " + i); return (MachineBlockEntity) level.getBlockEntity(pos(i)); }
    private static Container chest(ServerLevel level, int i) { return container(level, pos(i).east()); }
    private static void retain(ServerLevel level) { level.setChunkForced(CHUNK.x, CHUNK.z, true); level.getChunk(CHUNK.x, CHUNK.z); }
    private static void awaitOrdinaryHosts(ServerLevel level) {
        for (int i = 0; i < 10; i++) require(host(level, i).observedServerTicks() > 0, "waiting actual first host tick " + i);
        require(level.getBlockEntity(GARBAGE) instanceof MachineBlockEntity garbageHost && garbageHost.observedServerTicks() > 0,
            "waiting actual first garbage host tick");
    }
    private static ItemStack payload(String run, int i, boolean second) { return named(second ? Items.DIAMOND_BOOTS : Items.DIAMOND_HELMET, 1, "conveyor-restart:" + run + ":" + i + ":" + second); }
    private static ItemStack garbage(String run) { return named(Items.DIAMOND, 7, "conveyor-restart-pool:" + run); }
    private static CompoundTag marker(ServerLevel level) { var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "P1 saved marker missing"); return data.copyTag(); }
    private static void marker(ServerLevel level, CompoundTag tag) { var stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(level, MARKER).setItem(0, stack); }
    private static CompoundTag inventory(Container inventory, ServerLevel level) {
        var tag = new CompoundTag(); tag.putInt("size", inventory.getContainerSize());
        for (int i = 0; i < inventory.getContainerSize(); i++) if (!inventory.getItem(i).isEmpty()) tag.put("slot_" + i, inventory.getItem(i).save(level.registryAccess())); return tag;
    }
    private static MachineBlockEntity unsupported(ServerLevel level) {
        require(level.getBlockEntity(UNSUPPORTED) instanceof MachineBlockEntity, "saved unsupported historical host missing");
        return (MachineBlockEntity) level.getBlockEntity(UNSUPPORTED);
    }
    private static void historicalRemainsInactive(ServerLevel level, CompoundTag tag) {
        var host = unsupported(level);
        require(!ConveyorCoverHosts.supports(host) && host.attachments().attachment(AttachmentSide.EAST).isPresent(), "historical paid cover must stay recovery-only");
        require(ItemStack.matches(host.basicProcessing().inventory().getStackInSlot(12), named(Items.DIAMOND, 11, "unsupported:" + tag.getString("run")))
            && count(container(level, UNSUPPORTED.east())) == 0, "unsupported restored cover must never activate on ordinary ticks");
    }
    private static void remember(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 10; i++) {
            var snapshot = new CompoundTag(); var host = host(level, i);
            snapshot.putString("id", host.entry().id().toString()); snapshot.put("covers", host.attachments().savePersistent());
            snapshot.put("owned", inventory(host.locker(), level)); snapshot.put("adjacent", inventory(chest(level, i), level)); tag.put("tier_" + i, snapshot);
        }
        tag.put("unsupported_covers", unsupported(level).attachments().savePersistent());
        tag.put("unsupported_inventory", unsupported(level).basicProcessing().inventory().serializeNBT(level.registryAccess()));
        tag.put("unsupported_target", inventory(container(level, UNSUPPORTED.east()), level));
        tag.putBoolean("exploded_absent", level.isEmptyBlock(EXPLODED));
        tag.putInt("pool_quantity", pooled(EnderGarbageItemPool.get(level), garbage(tag.getString("run"))));
        if (level.getBlockEntity(DUMP.below()) instanceof Container output) tag.put("dump_output", inventory(output, level));
    }
    private static void verify(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 10; i++) {
            var expected = tag.getCompound("tier_" + i); var host = host(level, i);
            require(host.entry().id().toString().equals(expected.getString("id")) && host.attachments().savePersistent().equals(expected.getCompound("covers")), "persisted tier identity/direction/stopped configuration " + i);
            require(inventory(host.locker(), level).equals(expected.getCompound("owned")) && inventory(chest(level, i), level).equals(expected.getCompound("adjacent")), "saved source/target full components " + i);
        }
        require(unsupported(level).attachments().savePersistent().equals(tag.getCompound("unsupported_covers"))
            && unsupported(level).basicProcessing().inventory().serializeNBT(level.registryAccess()).equals(tag.getCompound("unsupported_inventory"))
            && inventory(container(level, UNSUPPORTED.east()), level).equals(tag.getCompound("unsupported_target")), "unsupported paid cover and source/target must survive real JVM save unchanged");
        require(level.isEmptyBlock(EXPLODED) == tag.getBoolean("exploded_absent"), "exploded host persisted removal");
        if (!tag.getBoolean("exploded_absent")) require(level.getBlockEntity(EXPLODED) instanceof MachineBlockEntity host
            && host.attachments().attachment(AttachmentSide.EAST).orElseThrow().id().equals(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_conveyor_12047")), "P1 saved explosion fixture cover");
        require(pooled(EnderGarbageItemPool.get(level), garbage(tag.getString("run"))) == tag.getInt("pool_quantity"), "saved shared pool debit");
        if (tag.contains("dump_output")) require(inventory(container(level, DUMP.below()), level).equals(tag.getCompound("dump_output")), "saved real Dump output");
    }
    private static void rememberPlayer(ServerPlayer actor, CompoundTag tag) { tag.put("player_inventory", actor.getInventory().save(new ListTag())); }
    private static ServerPlayer loadPlayer(ServerLevel level, CompoundTag tag) {
        var actor = player(level, BASE, PLAYER);
        require(level.getServer().getPlayerList().load(actor).isPresent(), "actual player.dat absent after JVM boundary");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)), "paid tool/returned-cover player.dat contents changed");
        actor.getInventory().selected = 8; return actor;
    }
    private static void savePlayer(ServerLevel level, ServerPlayer actor, CompoundTag tag) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); rememberPlayer(actor, tag);
        level.getServer().getPlayerList().remove(actor); close(actor);
    }
    private static void setSignal(ServerLevel level, boolean on) { for (int i = 0; i < 10; i++) level.setBlockAndUpdate(pos(i).above(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState()); }
    private static void log(ServerLevel level, String phase, CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_RESTART phase={} pid={} process={} p1Pid={} p2Pid={} p1Process={} p2Process={} world={} run={} all10=true playerDat=true ordinaryTicks=true independentTcp=false saveAllFlushAndNormalStopRequired=true",
            phase, PID, PROCESS, tag.getLong("p1_pid"), tag.getLong("p2_pid"), tag.getString("p1_process"), tag.getString("p2_process"), level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath(), tag.getString("run"));
        for (int i = 0; i < 10; i++) com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_RESTART_TIER phase={} meta={} source={} target={} installed={}", phase, TIERS.get(i).meta(), count(host(level, i).locker()), count(chest(level, i)), host(level, i).attachments().attachment(AttachmentSide.EAST).isPresent());
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 750)
    public static void b04conveyor_restart_p1_craft_seed_and_save(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "P1 requires fresh disposable world and must never overwrite previous fixture");
        for (int i = 0; i < 10; i++) require(level.isEmptyBlock(pos(i)) && level.isEmptyBlock(pos(i).east()), "P1 fixture occupied " + i);
        for (BlockPos p : java.util.List.of(TABLE, MARKER, GARBAGE, GARBAGE.east(), DUMP, DUMP.below(), UNSUPPORTED, UNSUPPORTED.east(), EXPLODED)) require(level.isEmptyBlock(p), "P1 reserved block occupied " + p);
        level.setBlockAndUpdate(TABLE, Blocks.CRAFTING_TABLE.defaultBlockState()); level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var actor = player(level, BASE, PLAYER); actor.getInventory().selected = 8;
        var tag = new CompoundTag(); String run = UUID.randomUUID().toString(); tag.putString("run", run); tag.putString("p1_process", PROCESS); tag.putLong("p1_pid", PID);
        ItemStack screwdriver = tool("screwdriver");
        for (int i = 0; i < 10; i++) {
            machine(level, pos(i), LOCKER); level.setBlockAndUpdate(pos(i).east(), Blocks.CHEST.defaultBlockState());
            var tier = TIERS.get(i); var crafted = craft(actor, TABLE, tier, tier.conductor(), true); install(actor, host(level, i), Direction.EAST, crafted, tier.meta());
            if (i % 2 == 1) { actor.setItemInHand(InteractionHand.MAIN_HAND, screwdriver); var before = screwdriver.copy(); use(actor, pos(i), Direction.EAST); assertWork(before, screwdriver, "screwdriver", 1000); }
        }
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); actor.getInventory().setItem(0, screwdriver); actor.getInventory().setItem(1, tool("crowbar"));
        var garbageHost = machine(level, GARBAGE, DRAWER); var extra = craft(actor, TABLE, TIERS.get(9), TIERS.get(9).conductor(), false); install(actor, garbageHost, Direction.EAST, extra, 12049);
        level.setBlockAndUpdate(GARBAGE.east().below(), Blocks.NETHERRACK.defaultBlockState()); level.setBlockAndUpdate(GARBAGE.east(), Blocks.FIRE.defaultBlockState());
        machine(level, DUMP, "gt6modern:machine/storage_item/32710"); level.setBlockAndUpdate(DUMP.below(), Blocks.STONE.defaultBlockState());
        var historical = machine(level, UNSUPPORTED, "gt6modern:machine/basic_processing/20021");
        level.setBlockAndUpdate(UNSUPPORTED.east(), Blocks.CHEST.defaultBlockState());
        historical.basicProcessing().inventory().setStackInSlot(12, named(Items.DIAMOND, 11, "unsupported:" + run));
        // A historical persisted attachment is fixture input; new installation here remains forbidden.
        var paid = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        paid.install(AttachmentSide.EAST, Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_conveyor_12048")).defaultAttachment());
        var saved = historical.saveWithFullMetadata(level.registryAccess()); saved.getCompound("gt6modern_machine").put("covers", paid.savePersistent());
        var restored = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(UNSUPPORTED, historical.getBlockState(), saved, level.registryAccess());
        require(restored instanceof MachineBlockEntity, "historical fixture decoded"); level.removeBlockEntity(UNSUPPORTED); level.setBlockEntity(restored); restored.setChanged();
        var explosionHost = machine(level, EXPLODED, LOCKER); var explosionCover = craft(actor, TABLE, TIERS.get(7), TIERS.get(7).conductor(), false);
        install(actor, explosionHost, Direction.EAST, explosionCover, 12047);
        boolean[] seeded = {false}; boolean[] moved = new boolean[10];
        Probe[] p = new Probe[1];
        helper.startSequence().thenWaitUntil(() -> awaitOrdinaryHosts(level)).thenExecute(() -> {
            for (int i = 0; i < 10; i++) require(count(host(level, i).locker()) == 0 && count(chest(level, i)) == 0, "P1 readiness precedes all transfer input seeding");
            require(count(garbageHost.drawer()) == 0 && pooled(EnderGarbageItemPool.get(level), garbage(run)) == 0, "P1 readiness cannot hide a garbage transfer");
            historicalRemainsInactive(level, tag);
            p[0] = new Probe(helper, 513, tick -> {
            if (seeded[0]) return; seeded[0] = true;
            for (int i = 0; i < 10; i++) { if (i % 2 == 0) host(level, i).locker().setItem(3, payload(run, i, false)); else chest(level, i).setItem(0, payload(run, i, false)); }
            garbageHost.drawer().setItem(0, garbage(run));
        }, tick -> {
            historicalRemainsInactive(level, tag);
            for (int i = 0; i < 10; i++) {
                if (Math.floorMod(tick, TIERS.get(i).interval()) == 0) moved[i] = true;
                int owned = i % 2 == 0 ? moved[i] ? 0 : 1 : moved[i] ? 1 : 0;
                require(count(host(level, i).locker()) == owned && count(chest(level, i)) == 1 - owned, "P1 ordinary global phase all10 " + i + " tick=" + tick + " hostTicks=" + host(level, i).observedServerTicks() + " source=" + count(host(level, i).locker()) + " target=" + count(chest(level, i)) + " expectedSource=" + owned);
            }
        });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            for (int i = 0; i < 10; i++) {
                require(moved[i], "P1 tier did not naturally move " + i); actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 1));
                actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, pos(i), Direction.UP); require(actor.getMainHandItem().isEmpty(), "P1 real stopped cover payment " + i);
                if (i % 2 == 0) host(level, i).locker().setItem(0, payload(run, i, true)); else chest(level, i).setItem(1, payload(run, i, true));
            }
            require(pooled(EnderGarbageItemPool.get(level), garbage(run)) == 7, "P1 natural Conveyor shared pool credit");
            level.setBlockAndUpdate(GARBAGE.east(), Blocks.STONE.defaultBlockState()); tag.putString("phase", "p1_saved");
        }).thenIdle(2).thenExecute(() -> {
            for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "P1 actual stop refresh " + i);
            historicalRemainsInactive(level, tag);
            remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "P1_SAVE_ALL_FLUSH_AND_STOP", tag);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 780)
    public static void b04conveyor_restart_p2_verify_resume_remove_reinstall(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        require(tag.getString("phase").equals("p1_saved") && !PROCESS.equals(tag.getString("p1_process")) && PID != tag.getLong("p1_pid"), "P2 must load P1 from a second real JVM/PID");
        verify(level, tag); var actor = loadPlayer(level, tag); boolean[] opened = {false}; int[] moved = new int[10];
        Probe[] p = new Probe[1];
        helper.startSequence().thenWaitUntil(() -> awaitOrdinaryHosts(level)).thenExecute(() -> {
            verify(level, tag);
            for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "P2 saved cover control remains stopped during readiness");
            p[0] = new Probe(helper, 513, tick -> {
            if (!opened[0]) { opened[0] = true; setSignal(level, true); level.setBlockAndUpdate(DUMP.below(), Blocks.CHEST.defaultBlockState());
                Container output = container(level, DUMP.below());
                for (int slot = 0; slot < output.getContainerSize(); slot++) output.setItem(slot, new ItemStack(Items.DIRT, 64));
                output.setItem(0, garbage(tag.getString("run")).copyWithCount(57)); }
        }, tick -> {
            historicalRemainsInactive(level, tag);
            for (int i = 0; i < 10; i++) {
                if (Math.floorMod(tick, TIERS.get(i).interval()) == 0) moved[i] = 1;
                int owned = i % 2 == 0 ? 1 - moved[i] : 1 + moved[i];
                require(count(host(level, i).locker()) == owned && count(chest(level, i)) == 2 - owned, "P2 first legal global boundary/no catch-up " + i);
            }
        });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            setSignal(level, false);
            require(pooled(EnderGarbageItemPool.get(level), garbage(tag.getString("run"))) == 0 && matching(container(level, DUMP.below()), garbage(tag.getString("run"))) - 57 == 7, "P2 actual Dump recovered persisted shared pool exactly once");
            ItemStack crowbar = actor.getInventory().getItem(1).copy();
            for (int i = 0; i < 2; i++) {
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 1)); actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar); var before = crowbar.copy(); use(actor, pos(i), Direction.EAST); assertWork(before, crowbar, "crowbar", 10000);
                before = crowbar.copy(); use(actor, pos(i), Direction.EAST); require(ItemStack.matches(before, crowbar), "P2 duplicate removal must not charge");
                if (i == 1) { var returned = takeCover(actor, 12041); install(actor, host(level, i), Direction.EAST, returned, 12041); require(outward(host(level, i), Direction.EAST), "P2 reinstall resets ordinary default OUT"); }
            }
            actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); actor.getInventory().setItem(1, crowbar);
            require(inventoryCount(actor, cover(12040)) == 1 && inventoryCount(actor, cover(12041)) == 0, "P2 returned paid items exactly once");
            var blastState = level.getBlockState(EXPLODED); var center = Vec3.atCenterOf(EXPLODED);
            var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
            blastState.onExplosionHit(level, EXPLODED, explosion, (stack, where) -> { });
            require(level.isEmptyBlock(EXPLODED) && droppedCover(level, EXPLODED, 12047) == 1, "P2 real explosion returns paid cover once");
            blastState.getBlock().onBlockExploded(blastState, level, EXPLODED, explosion);
            require(droppedCover(level, EXPLODED, 12047) == 1, "P2 duplicate explosion callback must not return cover twice");
            for (var entity : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(EXPLODED).inflate(2))) {
                if (entity.getItem().is(cover(12047).getItem())) { require(actor.addItem(entity.getItem().copy()), "returned explosion cover fits saved player inventory"); entity.discard(); }
            }
            require(inventoryCount(actor, cover(12047)) == 1, "P2 explosion return persisted to real player.dat");
            // Put the next registered equipment input into the remaining direction's source without replacing any host.
            for (int i = 2; i < 10; i++) { if (i % 2 == 0) host(level, i).locker().setItem(1, named(Items.DIAMOND_LEGGINGS, 1, "p3:" + tag.getString("run") + ":" + i)); else chest(level, i).setItem(2, named(Items.DIAMOND_LEGGINGS, 1, "p3:" + tag.getString("run") + ":" + i)); }
            tag.putString("phase", "p2_saved"); tag.putString("p2_process", PROCESS); tag.putLong("p2_pid", PID);
        }).thenIdle(2).thenExecute(() -> {
            // Let the actual controller refresh persist stopped=true before recording expected facts.
            for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "P2 actual stop refresh " + i);
            remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "P2_SAVE_ALL_FLUSH_AND_STOP", tag);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 780)
    public static void b04conveyor_restart_p3_verify_exactly_once_and_natural_ticks(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        require(tag.getString("phase").equals("p2_saved") && !PROCESS.equals(tag.getString("p1_process")) && !PROCESS.equals(tag.getString("p2_process")) && PID != tag.getLong("p1_pid") && PID != tag.getLong("p2_pid"), "P3 requires third independent JVM/PID");
        verify(level, tag); var actor = loadPlayer(level, tag);
        require(host(level, 0).attachments().attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(actor, cover(12040)) == 1, "P3 removed cover resurrected or returned twice");
        require(level.isEmptyBlock(EXPLODED) && inventoryCount(actor, cover(12047)) == 1 && droppedCover(level, EXPLODED, 12047) == 0, "P3 exploded host and returned item must not replay across JVM");
        historicalRemainsInactive(level, tag);
        require(outward(host(level, 1), Direction.EAST), "P3 reinstalled default direction lost");
        for (int i = 2; i < 10; i++) require(outward(host(level, i), Direction.EAST) == (i % 2 == 0), "P3 retained direction " + i);
        boolean[] active = {false}; int[] moved = new int[10];
        Probe[] p = new Probe[1];
        helper.startSequence().thenWaitUntil(() -> awaitOrdinaryHosts(level)).thenExecute(() -> {
            verify(level, tag);
            for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "P3 saved cover control remains stopped during readiness");
            p[0] = new Probe(helper, 513, tick -> { if (!active[0]) { active[0] = true; setSignal(level, true); } }, tick -> {
            historicalRemainsInactive(level, tag);
            for (int i = 1; i < 10; i++) {
                if (Math.floorMod(tick, TIERS.get(i).interval()) == 0) moved[i] = Math.min(i == 1 ? 2 : 1, moved[i] + 1);
                int owned = i == 1 ? 2 - moved[i] : i % 2 == 0 ? 1 - moved[i] : 2 + moved[i];
                int total = i == 1 ? 2 : 3;
                require(count(host(level, i).locker()) == owned && count(chest(level, i)) == total - owned, "P3 actual normal tick per-tier conservation " + i);
            }
            require(host(level, 0).attachments().attachment(AttachmentSide.EAST).isEmpty() && count(chest(level, 0)) == 2, "P3 removed cover must remain absent");
        });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(matching(container(level, DUMP.below()), garbage(tag.getString("run"))) - 57 == 7 && pooled(EnderGarbageItemPool.get(level), garbage(tag.getString("run"))) == 0, "P3 shared pool/Dump did not replay");
            actor.setPos(Vec3.atCenterOf(UNSUPPORTED).add(0, 0, 1));
            var crowbar = actor.getInventory().getItem(1).copy(); actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar); var before = crowbar.copy();
            use(actor, UNSUPPORTED, Direction.EAST); assertWork(before, crowbar, "crowbar", 10000);
            before = crowbar.copy(); use(actor, UNSUPPORTED, Direction.EAST);
            require(ItemStack.matches(before, crowbar) && unsupported(level).attachments().attachment(AttachmentSide.EAST).isEmpty()
                && inventoryCount(actor, cover(12048)) == 1, "P3 unsupported historical cover recovered once, second use unpaid");
            actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); actor.getInventory().setItem(1, crowbar);
            var blastState = state(LOCKER); var center = Vec3.atCenterOf(EXPLODED);
            var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
            blastState.getBlock().onBlockExploded(blastState, level, EXPLODED, explosion);
            require(level.isEmptyBlock(EXPLODED) && inventoryCount(actor, cover(12047)) == 1 && droppedCover(level, EXPLODED, 12047) == 0, "P3 repeated stale explosion callback remains idempotent");
            com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_RESTART_RECOVERY phase=P3 unsupportedRecoveredOnce=true unsupportedOrdinaryTicksInactive=true explosionReturnedOnce=true explosionSurvivedJvm=true sourceRemaining={}", count(unsupported(level).basicProcessing().inventory()));
            setSignal(level, false); tag.putString("phase", "p3_verified"); tag.putString("p3_process", PROCESS); tag.putLong("p3_pid", PID);
        }).thenIdle(2).thenExecute(() -> {
            for (int i = 0; i < 10; i++) require(host(level, i).attachments().hostState().stopped(), "P3 actual stop refresh " + i);
            remember(level, tag); savePlayer(level, actor, tag); marker(level, tag); log(level, "P3_VERIFIED_SAVE_ALL_FLUSH_AND_STOP", tag);
        }).thenSucceed();
    }
}
