// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;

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
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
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
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CraftingCoverState;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/**
 * Opt in with -Dgt6modern.craftingCoverRestartTests=true. Run A, B and C in three
 * independent JVMs on one retained disposable world; externally stop normally
 * after each successful phase. Each phase flushes ordinary world/player saves.
 * Only A creates owners, historical cover records, contents and tools. B/C load
 * those original records, never reconstruct them. Embedded players are not TCP
 * multiplayer evidence. Authored source is not evidence these tests have run.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04CraftingCoverRestartGameTests {
    private static final BlockPos BASE = new BlockPos(22792, 180, 22792);
    private static final BlockPos MARKER = BASE.south(4), FAR = BASE.east(512);
    private static final UUID PLAYER = UUID.fromString("b0401001-2026-4000-8000-000000001001");
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final long PID = ProcessHandle.current().pid();
    private static final TicketType<ChunkPos> TICKET = TicketType.create(
        "b04_crafting_cover_restart", Comparator.comparingLong(ChunkPos::toLong));

    private B04CraftingCoverRestartGameTests() { }

    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.craftingCoverRestartTests")) event.register(B04CraftingCoverRestartGameTests.class);
    }

    private static BlockPos pos(int index) { return index == 0 ? BASE : FAR; }

    private static void retain(ServerLevel level, BlockPos position) {
        var chunk = new ChunkPos(position);
        require(!level.getForcedChunks().contains(chunk.toLong()), "fixture must not inherit a persistent forced chunk");
        level.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);
        level.getChunk(chunk.x, chunk.z);
    }

    private static void releaseFar(ServerLevel level) {
        var chunk = new ChunkPos(FAR);
        level.getChunkSource().removeRegionTicket(TICKET, chunk, 2, chunk);
    }

    private static boolean farUnloaded(ServerLevel level) {
        var chunk = new ChunkPos(FAR);
        return !level.getForcedChunks().contains(chunk.toLong())
            && level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null;
    }

    private static MachineBlockEntity host(ServerLevel level, int index) {
        var owner = level.getBlockEntity(pos(index));
        require(owner instanceof MachineBlockEntity machine && machine.drawer() != null,
            "original saved drawer owner required " + index);
        return (MachineBlockEntity) owner;
    }

    private static B04VentCoverWorldGameTests.Readiness readiness(ServerLevel level) {
        return new B04VentCoverWorldGameTests.Readiness(List.of(host(level, 0), host(level, 1)));
    }

    private static SideAttachment installed(MachineBlockEntity owner) {
        var cover = owner.attachments().attachment(AttachmentSide.EAST).orElseThrow();
        require(CraftingCoverState.ID.equals(cover.id()), "exact1001 installed identity");
        return cover;
    }

    private static SideAttachment historical(SideAttachment original) {
        // Previously legal numeric strings must remain byte-for-byte unchanged until paid chisel use.
        return original.withConfiguration(original.configuration().with("inverted", "1").with("outward", "0"))
            .withState(original.state().with("mode", "015").with("signal", "+11").with("slot", "+0007"));
    }

    private static void installCrafting(ServerPlayer actor, MachineBlockEntity owner, ItemStack supplied) {
        require(supplied.is(cover(1001).getItem()) && supplied.getCount() == 1, "one original exact1001 item required");
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5));
        actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
        require(use(actor, owner.getBlockPos(), Direction.EAST).consumesAction(), "real block route accepts Crafting Cover");
        require(actor.getMainHandItem().isEmpty(), "survival installation debits the original item");
        installed(owner);
    }

    private static CompoundTag snapshot(ServerLevel level, int index) {
        var owner = host(level, index); var tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(owner.getBlockState()));
        tag.put("owner", owner.saveWithoutMetadata(level.registryAccess()));
        return tag;
    }

    private static void remember(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 2; i++) tag.put("host_" + i, snapshot(level, i));
    }

    private static void originalContents(ServerLevel level, CompoundTag tag) {
        for (int i = 0; i < 2; i++) {
            var owner = host(level, i);
            require(owner.drawer().save(level.registryAccess()).equals(tag.getCompound("original_contents_" + i))
                && count(owner.drawer()) == 30, "original nonempty inventory/components survive unchanged " + i);
            require(owner.attachments().attachment(AttachmentSide.UP).orElseThrow()
                .equals(Gt6Attachments.COVER_CONTROLLER.defaultAttachment()), "original other cover survives " + i);
        }
        require(installed(host(level, 0)).equals(historical(Gt6Attachments.REGISTRY.require(CraftingCoverState.ID).defaultAttachment())),
            "untouched original mode15/signal/slot/config remain exact across all JVMs");
    }

    private static void verify(ServerLevel level, CompoundTag tag) {
        require(tag.getString("world").equals(world(level)), "same original world path required");
        for (int i = 0; i < 2; i++) require(snapshot(level, i).equals(tag.getCompound("host_" + i)),
            "disk owner identity, contents and complete attachment state " + i);
        originalContents(level, tag);
    }

    private static String world(ServerLevel level) {
        return level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString();
    }

    private static CompoundTag marker(ServerLevel level) {
        var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "previous original-world phase marker required");
        var tag = data.copyTag();
        require(tag.getString("world").equals(world(level)), "phase must load original world path");
        return tag;
    }

    private static void marker(ServerLevel level, CompoundTag tag) {
        var paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        container(level, MARKER).setItem(0, paper);
    }

    private static int owned(ServerPlayer actor, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < actor.getInventory().getContainerSize(); slot++) {
            var stack = actor.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void equipOriginal(ServerPlayer actor, int slot) {
        require(actor.getMainHandItem().isEmpty(), "selected hand must be empty before selecting original tool");
        actor.getInventory().selected = slot;
        require(!actor.getMainHandItem().isEmpty(), "original player.dat tool must exist");
        actor.setPos(Vec3.atCenterOf(FAR).add(0, 0, 1.5));
    }

    private static void stowOriginal(ServerPlayer actor, int slot) {
        require(actor.getInventory().selected == slot && !actor.getMainHandItem().isEmpty(), "original tool remains in its saved slot");
        actor.getInventory().selected = 8;
        require(actor.getMainHandItem().isEmpty(), "ordinary fixture hand remains empty");
    }

    private static void cycleOriginal(ServerPlayer actor, MachineBlockEntity owner, String nextMode) {
        equipOriginal(actor, 0);
        var before = actor.getMainHandItem().copy(); var attachment = installed(owner);
        require(use(actor, FAR, Direction.EAST).consumesAction(), "original paid chisel uses actual block route");
        assertWork(before, actor.getMainHandItem(), "chisel", 100);
        require(installed(owner).equals(attachment.withState(attachment.state().with("mode", nextMode))),
            "paid chisel changes only mode, retaining all original nondefault fields");
        stowOriginal(actor, 0);
    }

    private static void assertAbsentUseUnpaid(ServerPlayer actor, MachineBlockEntity owner) {
        var before = actor.getMainHandItem().copy(); int returned = owned(actor, cover(1001).getItem());
        use(actor, FAR, Direction.EAST); actor.closeContainer();
        require(owner.attachments().attachment(AttachmentSide.EAST).isEmpty()
            && ItemStack.matches(before, actor.getMainHandItem()) && owned(actor, cover(1001).getItem()) == returned,
            "absent removal cannot resurrect, refund or charge twice");
    }

    private static ServerPlayer loadPlayer(ServerLevel level, CompoundTag tag) {
        var actor = player(level, BASE, PLAYER);
        require(level.getServer().getPlayerList().load(actor).isPresent(), "real player.dat required after process boundary");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory", Tag.TAG_COMPOUND)),
            "original paid tools, crafting result and exactly-once refund survive player.dat");
        actor.getInventory().selected = 8;
        return actor;
    }

    private static void savePlayer(ServerLevel level, ServerPlayer actor, CompoundTag tag) {
        actor.closeContainer();
        require(actor.getMainHandItem().isEmpty(), "all original tools/items must be stowed before ordinary logout");
        actor.setPos(Vec3.atCenterOf(BASE).add(0, 0, 1.5));
        tag.put("player_inventory", actor.getInventory().save(new ListTag()));
        // Vanilla logout writes PlayerDataStorage before the embedded listener is disposed.
        level.getServer().getPlayerList().remove(actor); close(actor);
    }

    private static void log(String phase, CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info(
            "B04_CRAFTING_COVER_RESTART phase={} pid={} process={} aPid={} bPid={} aProcess={} bProcess={} world={} run={} aFarUnloaded={} bFarUnloaded={} originalContents=true playerDat=true independentTcp=false normalSaveFlushStopRequired=true",
            phase, PID, PROCESS, tag.getLong("a_pid"), tag.getLong("b_pid"), tag.getString("a_process"), tag.getString("b_process"),
            tag.getString("world"), tag.getString("run"), tag.getBoolean("a_far_unloaded"), tag.getBoolean("b_far_unloaded"));
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 1800)
    public static void b04crafting_restart_a_original_config_contents_physical_unload_save(GameTestHelper h) {
        var level = h.getLevel(); retain(level, BASE); retain(level, FAR);
        require(level.isEmptyBlock(MARKER), "A refuses to overwrite an existing original-world marker");
        var tag = new CompoundTag(); tag.putString("run", UUID.randomUUID().toString());
        tag.putString("world", world(level)); tag.putString("phase", "a"); tag.putString("a_process", PROCESS); tag.putLong("a_pid", PID);
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var actor = player(level, BASE, PLAYER); actor.getInventory().selected = 8;
        for (int i = 0; i < 2; i++) {
            require(level.isEmptyBlock(pos(i)) && level.isEmptyBlock(pos(i).above()), "A reserved fixture must be empty");
            var owner = machine(level, pos(i), DRAWER);
            installCrafting(actor, owner, cover(1001));
            actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, pos(i), Direction.UP);
            require(actor.getMainHandItem().isEmpty(), "other cover installation is paid");
            owner.drawer().setItem(0, named(Items.DIAMOND, 13, "original:" + tag.getString("run") + ":" + i));
            owner.drawer().setItem(143, named(Items.EMERALD, 17, "last-slot:" + tag.getString("run") + ":" + i));
            owner.drawer().setSidedAccess(true);
            // A alone represents a supported pre-runtime saved record. Decode it through a
            // fresh real owner, keeping the paid identities and original nonempty contents.
            var configured = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            configured.install(AttachmentSide.EAST, historical(installed(owner)));
            configured.install(AttachmentSide.UP, owner.attachments().attachment(AttachmentSide.UP).orElseThrow());
            var saved = owner.saveWithFullMetadata(level.registryAccess());
            saved.getCompound("gt6modern_machine").put("covers", configured.savePersistent());
            var fresh = BlockEntity.loadStatic(pos(i), owner.getBlockState(), saved, level.registryAccess());
            require(fresh instanceof MachineBlockEntity, "A historical record loads into a fresh owner");
            level.removeBlockEntity(pos(i)); level.setBlockEntity(fresh); fresh.setChanged();
            tag.put("original_contents_" + i, host(level, i).drawer().save(level.registryAccess()));
        }
        actor.getInventory().setItem(0, tool("chisel")); actor.getInventory().setItem(1, tool("crowbar"));
        actor.getInventory().setItem(2, new ItemStack(Items.OAK_LOG));
        var ready = readiness(level); var farOwner = host(level, 1);
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked)
            .thenExecute(() -> { originalContents(level, tag); remember(level, tag); })
            .thenExecuteFor(21, () -> verify(level, tag))
            .thenExecute(() -> {
                require(!farOwner.isRemoved(), "A original remote owner is live before ticket release");
                savePlayer(level, actor, tag); level.save(null, true, false); releaseFar(level);
            })
            .thenWaitUntil(() -> require(farUnloaded(level) && farOwner.isRemoved(),
                "A must physically evict original remote owner, not just demote FULL"))
            .thenExecute(() -> {
                tag.putBoolean("a_far_unloaded", true); marker(level, tag); level.save(null, true, false);
                require(farUnloaded(level) && farOwner.isRemoved(), "A marker save cannot reload remote fixture");
                log("A_SAVE_FLUSH_NORMAL_STOP", tag);
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 1800)
    public static void b04crafting_restart_b_original_disk_menu_paid_change_refund_unload_save(GameTestHelper h) {
        var level = h.getLevel(); retain(level, BASE); var tag = marker(level);
        require(tag.getString("phase").equals("a") && !PROCESS.equals(tag.getString("a_process")) && PID != tag.getLong("a_pid"),
            "B requires a distinct JVM/PID after A normal stop");
        require(tag.getBoolean("a_far_unloaded") && farUnloaded(level), "B begins with original remote fixture physically unloaded");
        B04VentCoverWorldGameTests.Readiness[] ready = new B04VentCoverWorldGameTests.Readiness[1];
        ServerPlayer[] actor = new ServerPlayer[1];
        MachineBlockEntity[] farOwner = new MachineBlockEntity[1];
        h.startSequence().thenExecuteFor(21, () -> require(farUnloaded(level), "B observes without loading original remote chunk"))
            .thenExecute(() -> { retain(level, FAR); ready[0] = readiness(level); })
            .thenWaitUntil(() -> ready[0].visible()).thenExecute(() -> ready[0].drainEntityIo()).thenWaitUntil(() -> ready[0].ticked())
            .thenExecute(() -> { verify(level, tag); actor[0] = loadPlayer(level, tag); })
            .thenExecuteFor(21, () -> verify(level, tag))
            .thenExecute(() -> {
                var p = actor[0]; var owner = host(level, 1); farOwner[0] = owner;
                require(owned(p, cover(1001).getItem()) == 0, "A installed both paid covers, no spare refund");
                p.setPos(Vec3.atCenterOf(FAR).add(0, 0, 1.5));
                require(use(p, FAR, Direction.EAST).consumesAction() && p.containerMenu instanceof CraftingMenu,
                    "original disk cover opens actual player-owned crafting menu");
                var menu = (CraftingMenu) p.containerMenu;
                var originalLog = p.getInventory().removeItemNoUpdate(2);
                require(originalLog.is(Items.OAK_LOG) && originalLog.getCount() == 1, "craft only the original A player.dat input");
                menu.getSlot(1).set(originalLog);
                // WoodNativeRecipeProvider preserves GT6 hand yield: one original oak log -> two planks.
                require(menu.getSlot(0).getItem().is(Items.OAK_PLANKS) && menu.getSlot(0).getItem().getCount() == 2,
                    "registered GT6 crafting result in vanilla menu after restart");
                menu.clicked(0, 0, ClickType.PICKUP, p);
                var result = menu.getCarried(); menu.setCarried(ItemStack.EMPTY);
                require(result.is(Items.OAK_PLANKS) && result.getCount() == 2 && p.addItem(result), "take actual result into saved player inventory");
                for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "original recipe input consumed exactly once");
                p.closeContainer(); verify(level, tag);
                cycleOriginal(p, owner, "4");
                equipOriginal(p, 1); var before = p.getMainHandItem().copy();
                require(use(p, FAR, Direction.EAST).consumesAction(), "paid crowbar uses actual block route");
                assertWork(before, p.getMainHandItem(), "crowbar", 10000);
                require(owner.attachments().attachment(AttachmentSide.EAST).isEmpty() && owned(p, cover(1001).getItem()) == 1,
                    "one actual removal returns exactly one paid original cover");
                assertAbsentUseUnpaid(p, owner); stowOriginal(p, 1); originalContents(level, tag);
                tag.putString("phase", "b"); tag.putString("b_process", PROCESS); tag.putLong("b_pid", PID);
                remember(level, tag); savePlayer(level, p, tag); level.save(null, true, false);
                require(!farOwner[0].isRemoved(), "B original remote owner is live before ticket release"); releaseFar(level);
            }).thenWaitUntil(() -> require(farUnloaded(level) && farOwner[0].isRemoved(),
                "B must physically evict original remote owner after paid removal"))
            .thenExecute(() -> {
                tag.putBoolean("b_far_unloaded", true); marker(level, tag); level.save(null, true, false);
                require(farUnloaded(level) && farOwner[0].isRemoved(), "B marker save cannot reload remote fixture");
                log("B_SAVE_FLUSH_NORMAL_STOP", tag);
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 900)
    public static void b04crafting_restart_c_original_refund_tool_reinstall_no_replay(GameTestHelper h) {
        var level = h.getLevel(); retain(level, BASE); var tag = marker(level);
        require(tag.getString("phase").equals("b") && !PROCESS.equals(tag.getString("a_process")) && !PROCESS.equals(tag.getString("b_process"))
            && PID != tag.getLong("a_pid") && PID != tag.getLong("b_pid"), "C requires third distinct JVM/PID");
        require(tag.getBoolean("b_far_unloaded") && farUnloaded(level), "C loads B physically unloaded remote fixture");
        B04VentCoverWorldGameTests.Readiness[] ready = new B04VentCoverWorldGameTests.Readiness[1];
        ServerPlayer[] actor = new ServerPlayer[1];
        h.startSequence().thenExecuteFor(21, () -> require(farUnloaded(level), "C begins without force-loading original remote owner"))
            .thenExecute(() -> { retain(level, FAR); ready[0] = readiness(level); })
            .thenWaitUntil(() -> ready[0].visible()).thenExecute(() -> ready[0].drainEntityIo()).thenWaitUntil(() -> ready[0].ticked())
            .thenExecute(() -> { verify(level, tag); actor[0] = loadPlayer(level, tag); })
            .thenExecuteFor(21, () -> verify(level, tag))
            .thenExecute(() -> {
                var p = actor[0]; var owner = host(level, 1);
                require(owner.attachments().attachment(AttachmentSide.EAST).isEmpty() && owned(p, cover(1001).getItem()) == 1,
                    "real player.dat refund persists once and removed cover stays absent");
                require(owned(p, Items.OAK_LOG) == 0 && owned(p, Items.OAK_PLANKS) == 2, "original B craft cannot replay across restart");
                equipOriginal(p, 1); assertAbsentUseUnpaid(p, owner); stowOriginal(p, 1);
                ItemStack returned = ItemStack.EMPTY;
                for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
                    if (p.getInventory().getItem(slot).is(cover(1001).getItem())) {
                        returned = p.getInventory().getItem(slot).split(1); break;
                    }
                }
                require(!returned.isEmpty(), "reinstall uses only original refund loaded from player.dat");
                installCrafting(p, owner, returned);
                require(owned(p, cover(1001).getItem()) == 0 && installed(owner)
                    .equals(Gt6Attachments.REGISTRY.require(CraftingCoverState.ID).defaultAttachment()), "original refund consumed once into default reinstalled cover");
                cycleOriginal(p, owner, "1");
                originalContents(level, tag); remember(level, tag);
            }).thenExecuteFor(21, () -> verify(level, tag))
            .thenExecute(() -> {
                tag.putString("phase", "c_verified"); tag.putString("c_process", PROCESS); tag.putLong("c_pid", PID);
                savePlayer(level, actor[0], tag); marker(level, tag); level.save(null, true, false);
                log("C_VERIFIED_SAVE_FLUSH_NORMAL_STOP", tag);
            }).thenSucceed();
    }
}
