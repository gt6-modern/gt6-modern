// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ChestLockerGameTests.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Loose drops, deterministic source explosion garbage recovery, recovery-only covers and physical chunk lifetime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ChestLockerLifecycleGameTests {
    private B04ChestLockerLifecycleGameTests() { }
    static CompoundTag paidCovers() { return B04MaterialStorageLifecycleGameTests.paidCovers(); }
    static CompoundTag paidLockerController() {
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        var definition = org.gt6modern.neoforge.attachment.Gt6Attachments.CATALOG.byItem(org.gt6modern.core.registry.NamespacedId.parse("gt6modern:standalone_multi_item_technological_1005")).orElseThrow();
        covers.install(AttachmentSide.NORTH, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(definition.id()).defaultAttachment());
        return covers.savePersistent();
    }
    static MachineBlockEntity loadOldCovers(ServerLevel level, BlockPos pos, MachineBlockEntity original) {
        var saved = original.saveWithFullMetadata(level.registryAccess()); saved.getCompound("gt6modern_machine").put("covers", original.isMaterialChest() ? paidCovers() : paidLockerController());
        var restored = BlockEntity.loadStatic(pos, original.getBlockState(), saved, level.registryAccess());
        require(restored instanceof MachineBlockEntity, "legacy Chest failed native decode");
        level.removeBlockEntity(pos); level.setBlockEntity(restored); return (MachineBlockEntity) restored;
    }
    static void assertInactiveChestCovers(ServerLevel level, MachineBlockEntity host) {
        require(Arrays.stream(AttachmentSide.values()).allMatch(side -> host.attachments().attachment(side).isEmpty()), "paid recovery covers entered public component");
        require(host.attachments().currentVisuals().isEmpty(), "paid recovery covers became visible");
        for (Direction side : Direction.values()) {
            require(!host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side)), "metal Chest accepts new cover");
            require(host.getBlockState().getSignal(level, host.getBlockPos(), side) == 0 && host.getBlockState().getDirectSignal(level, host.getBlockPos(), side) == 0, "old emitter activated");
            require(host.itemHandler(side) != null, "old shutter gates Chest automation");
        }
        require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(paidCovers()), "private cover configuration lost");
    }
    static CompoundTag contentState(ServerLevel level, MachineBlockEntity host) {
        return host.isMaterialChest() ? host.chest().save(level.registryAccess()) : host.locker().save(level.registryAccess());
    }
    static void fill(MachineBlockEntity host, String run) {
        inventory(host).setItem(0, named(host.isMaterialChest() ? Items.DIAMOND : Items.DIAMOND_BOOTS, host.isMaterialChest() ? 7 : 1, run + host.entry().materialId()));
        inventory(host).setItem(host.isMaterialChest() ? 53 : 3, named(host.isMaterialChest() ? Items.EMERALD : Items.DIAMOND_HELMET, host.isMaterialChest() ? 11 : 1, run + "last" + host.entry().materialId()));
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker_lifecycle")
    public static void paidLeadCoversRejectNewInstallationSurviveSaveAndCrowbarOrBreakReturnsOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = loadOldCovers(level, pos, place(level, pos, entry(true, "lead"), Direction.NORTH));
            assertInactiveChestCovers(level, host);
            for (Direction side : Direction.values()) {
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get(), 2)); click(actor, pos, side); actor.closeContainer();
                require(actor.getMainHandItem().getCount() == 2 && host.attachments().currentVisuals().isEmpty(), "new cover charged/installed on Chest");
            }
            actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); var before = actor.getMainHandItem().copy();
            require(click(actor, pos, Direction.NORTH).consumesAction(), "recovery crowbar failed"); assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
            require(!host.hasChestLegacyCover(AttachmentSide.NORTH), "paid emitter remained after crowbar");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); actor.closeContainer();
            require(ItemStack.matches(before, actor.getMainHandItem()), "empty recovery retry charged tool");
            int recovered = 0; for (int slot = 0; slot < 36; slot++) if (actor.getInventory().getItem(slot).is(Gt6Items.REDSTONE_EMITTER_COVER.get())) recovered += actor.getInventory().getItem(slot).getCount();
            require(recovered == 1, "crowbar duplicated/lost paid emitter");
            level.destroyBlock(pos, true); host.dropChestLegacyCovers(level, pos); host.dropChestLegacyCovers(level, pos);
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            require(drops.stream().filter(e -> e.getItem().is(Gt6Items.SHUTTER_COVER.get())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "break duplicated/lost paid shutter");
            require(drops.stream().noneMatch(e -> e.getItem().is(Gt6Items.REDSTONE_EMITTER_COVER.get())), "break replayed crowbar recovery");
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker_lifecycle")
    public static void lockerRejectsNewMachineControllersAndReturnsPaidLegacyControllerOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = place(level, pos, entry(false, "lead"), Direction.NORTH);
            for (int id : new int[] {1003, 1005, 1006, 1009}) {
                var cover = item("gt6modern:standalone_multi_item_technological_" + id); actor.setItemInHand(InteractionHand.MAIN_HAND, cover.copy()); click(actor, pos, Direction.NORTH);
                require(ItemStack.matches(cover, actor.getMainHandItem()) && host.attachments().attachment(AttachmentSide.NORTH).isEmpty(), "Locker accepted incompatible controller " + id);
            }
            host = loadOldCovers(level, pos, host); require(!host.supportsMachineControl(), "RUNNING_STATE invented machine control");
            actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH);
            require(ItemStack.matches(before, actor.getMainHandItem()) && host.attachments().savePersistent().equals(paidLockerController()), "legacy incompatible controller became configurable");
            actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
            require(host.attachments().attachment(AttachmentSide.NORTH).isEmpty(), "crowbar retained controller");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); require(ItemStack.matches(before, actor.getMainHandItem()), "empty controller recovery charged twice");
            require(actor.getInventory().countItem(item("gt6modern:standalone_multi_item_technological_1005").getItem()) == 1, "paid controller lost/duplicated");
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_chest_locker_lifecycle")
    public static void representativeRemovalScattersExactComponentsOnceAndRejectsForeignMaterialPayload(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (var entry : representatives()) {
                var host = place(level, pos, entry, Direction.SOUTH); fill(host, "removed");
                var first = inventory(host).getItem(0).copy(); var last = inventory(host).getItem(chest(entry) ? 53 : 3).copy();
                var stale = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN); require(stale != null, "missing native capability");
                var own = host.saveWithFullMetadata(level.registryAccess()); var foreign = own.copy();
                foreign.getCompound("gt6modern_machine").putString("machine_id", entry(chest(entry), entry.materialId().equals("gt6modern:lead") ? "gold" : "lead").id().toString());
                foreign.getCompound("gt6modern_machine").remove(chest(entry) ? "catalog_chest" : "catalog_locker");
                host.loadWithComponents(foreign, level.registryAccess());
                require(own.equals(host.saveWithFullMetadata(level.registryAccess())), "foreign material envelope changed host");
                var state = host.getBlockState(); level.destroyBlock(pos, true);
                if (chest(entry)) require(host.chest().takeContentsForRemoval().isEmpty(), "Chest teardown replayed contents");
                else require(host.locker().takeContentsForRemoval().isEmpty(), "Locker teardown replayed contents");
                state.onRemove(level, pos, Blocks.AIR.defaultBlockState(), false);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
                // Vanilla scatter may split a stack. Sum exact item+components instead of requiring one entity.
                for (var expected : List.of(first, last)) require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(expected, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == expected.getCount(), "loose component count lost/duplicated");
                var shells = drops.stream().filter(e -> e.getItem().is(item(entry.id().toString()).getItem())).toList();
                require(shells.stream().mapToInt(e -> e.getItem().getCount()).sum() == 1 && shells.stream().allMatch(e -> ItemStack.isSameItemSameComponents(e.getItem(), item(entry.id().toString()))), "shell gained inventory carrier or wrong identity");
                require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty() && stale.insertItem(0, first.copy(), false).getCount() == first.getCount(), "removed cap retained authority");
                var fresh = place(level, pos, entry, Direction.SOUTH); host.clearRemoved();
                require(stale.extractItem(0, 64, false).isEmpty() && inventory(fresh).isEmpty(), "old host regained authority after replacement"); host.setRemoved(); clear(level, pos);
            }
        } finally { clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker_lifecycle")
    public static void sourceExplosionCallbackDestroysWholeSlotsAndSettlesSurvivorsOnlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var pool = EnderGarbageItemPool.get(level);
        var owned = new ArrayList<ItemStack>(); String run = java.util.UUID.randomUUID().toString();
        try {
            for (boolean chest : new boolean[] {true, false}) {
                var host = place(level, pos, entry(chest, "gold"), Direction.NORTH); var container = inventory(host);
                int slots = container.getContainerSize(); RandomSource expected = RandomSource.create(781);
                int total = 0, survivors = 0; int[] survivingSlots = new int[slots]; var originals = new ArrayList<ItemStack>();
                for (int slot = 0; slot < slots; slot++) {
                    int quantity = chest ? slot + 1 : 1; var stack = named(chest ? Items.DIAMOND : Items.DIAMOND_BOOTS, quantity, run + host.entry().id() + ":slot-" + slot);
                    originals.add(stack.copy()); owned.add(stack.copy()); container.setItem(slot, stack);
                    total += quantity; if (expected.nextInt(3) == 0) { survivors += quantity; survivingSlots[slot] = quantity; }
                }
                var state = host.getBlockState(); var center = Vec3.atCenterOf(pos);
                var explosion = new Explosion(level, null, center.x, center.y, center.z, 1.0F, false, Explosion.BlockInteraction.DESTROY);
                // Base05 sends each selected whole slot to the actual world garbage pool before teardown.
                level.random.setSeed(781); state.getBlock().onBlockExploded(state, level, pos, explosion);
                require(level.isEmptyBlock(pos) && inventory(host).isEmpty(), "real explosion callback did not empty/remove host");
                require(survivors > 0 && survivors < total, "fixture must exercise world drops and garbage recovery");
                for (int pass = 0; pass < 2; pass++) {
                    if (pass == 1) { host.applyChestLockerExplosion(RandomSource.create(99)); state.getBlock().onBlockExploded(state, level, pos, explosion); }
                    var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                    require(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == survivors, "explosion replay duplicated/re-rolled survivors");
                    int recovered = 0;
                    for (int slot = 0; slot < slots; slot++) {
                        var original = originals.get(slot); int pooled = explosionPoolQuantity(pool, original);
                        int loose = drops.stream().filter(e -> ItemStack.isSameItemSameComponents(original, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum();
                        require(loose == survivingSlots[slot] && pooled == original.getCount() - survivingSlots[slot], "source whole-slot world/pool selection or components changed");
                        require(loose + pooled == original.getCount() && (loose == 0 || pooled == 0), "explosion loss/duplicate recovery");
                        recovered += pooled;
                    }
                    require(recovered + survivors == total, "source world+garbage recovery accounting");
                }
                clear(level, pos);
                // Also execute Minecraft's full hit entry, including shell loot and pool settlement.
                host = place(level, pos, entry(chest, "lead"), Direction.NORTH); fill(host, run + ":hit:" + owned.size()); state = host.getBlockState();
                var hitOriginals = new ArrayList<ItemStack>();
                for (int slot = 0; slot < inventory(host).getContainerSize(); slot++) if (!inventory(host).getItem(slot).isEmpty()) {
                    var stack = inventory(host).getItem(slot).copy(); hitOriginals.add(stack); owned.add(stack);
                }
                List<ItemStack> shellDrops = new ArrayList<>(); state.onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                require(level.isEmptyBlock(pos) && inventory(host).isEmpty(), "full explosion hit bypassed teardown");
                String shellId = host.entry().id().toString();
                require(shellDrops.stream().mapToInt(ItemStack::getCount).sum() == 1 && shellDrops.stream().allMatch(s -> ItemStack.isSameItemSameComponents(s, item(shellId))), "full explosion altered shell loot");
                for (int pass = 0; pass < 2; pass++) {
                    if (pass == 1) { host.applyChestLockerExplosion(RandomSource.create(99)); state.getBlock().onBlockExploded(state, level, pos, explosion); }
                    var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                    int recovered = 0;
                    for (var original : hitOriginals) {
                        int pooled = explosionPoolQuantity(pool, original);
                        int loose = drops.stream().filter(e -> ItemStack.isSameItemSameComponents(original, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum();
                        require(loose + pooled == original.getCount() && (loose == 0 || pooled == 0), "full explosion/retry lost or replayed components between world and pool");
                        recovered += pooled;
                    }
                    require(drops.stream().mapToInt(e -> e.getItem().getCount()).sum() + recovered == hitOriginals.stream().mapToInt(ItemStack::getCount).sum(), "full explosion created untracked contents");
                }
                clear(level, pos);
            }
        } finally { clear(level, pos); recoverOwnExplosionPoolContents(pool, owned); }
        com.mojang.logging.LogUtils.getLogger().info("B04_CHEST_LOCKER_CASE_PASSED class={} method={}", B04ChestLockerLifecycleGameTests.class.getName(), "sourceExplosionCallbackDestroysWholeSlotsAndSettlesSurvivorsOnlyOnce");
        helper.succeed();
    }

    private static int explosionPoolQuantity(EnderGarbageItemPool pool, ItemStack original) {
        int quantity = 0;
        for (int slot = 0; slot < pool.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(original, pool.getStackInSlot(slot))) quantity += pool.getQuantityInSlot(slot);
        return quantity;
    }
    private static void recoverOwnExplosionPoolContents(EnderGarbageItemPool pool, List<ItemStack> owned) {
        for (int slot = 0; slot < pool.getSlots(); slot++) {
            var stack = pool.getStackInSlot(slot);
            if (owned.stream().anyMatch(original -> ItemStack.isSameItemSameComponents(original, stack))) {
                while (pool.getQuantityInSlot(slot) > 0) require(!pool.extractItem(slot, Integer.MAX_VALUE, false).isEmpty(), "cannot recover own explosion fixture");
            }
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_chest_locker_lifecycle")
    public static void physicalChunkReloadPreservesTwelveMaterialsPaidCoversAndInvalidatesEveryOldCap(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new BlockPos(927008, 200, 927008); var chunk = new ChunkPos(base);
        TicketType<ChunkPos> ticket = TicketType.create("b04_chest_locker_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); level.getChunk(chunk.x, chunk.z);
        var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        List<BlockPos> positions = new ArrayList<>(); List<MachineBlockEntity> old = new ArrayList<>(); List<IItemHandler> stale = new ArrayList<>(); List<CompoundTag> expected = new ArrayList<>();
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            var pos = base.east(i % 6 * 2).south(i / 6 * 4); positions.add(pos);
            var host = place(level, pos, entries.get(i), chest(entries.get(i)) ? Direction.SOUTH : Direction.DOWN);
            if (entries.get(i).id().toString().equals(LEAD_CHEST) || entries.get(i).id().toString().equals(LEAD_LOCKER)) host = loadOldCovers(level, pos, host);
            fill(host, "unload"); expected.add(contentState(level, host)); old.add(host);
            var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(handler != null, "missing lifecycle capability"); stale.add(handler);
        }
        Runnable cleanup = () -> {
            level.getChunk(chunk.x, chunk.z); positions.forEach(pos -> clear(level, pos));
            if (retained[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        helper.startSequence().thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.stream().allMatch(MachineBlockEntity::isRemoved), "waiting for physical Chest/Locker chunk eviction"))
        .thenExecuteFor(30, () -> {
            for (int i = 0; i < stale.size(); i++) {
                var offered = new ItemStack(chest(entries.get(i)) ? Items.DIAMOND : Items.DIAMOND_BOOTS);
                require(stale.get(i).getStackInSlot(0).isEmpty() && stale.get(i).extractItem(0, 64, false).isEmpty() && stale.get(i).insertItem(0, offered, false).getCount() == 1, "unloaded capability remained live");
            }
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "old cap forced chunk load");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z);
        }).thenWaitUntil(() -> {
            var freshChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z); require(freshChunk != null && freshChunk != oldChunk, "reload reused LevelChunk");
            for (int i = 0; i < positions.size(); i++) require(freshChunk.getBlockEntities().get(positions.get(i)) instanceof MachineBlockEntity fresh && fresh != old.get(i), "waiting for new host identity");
        }).thenExecute(() -> {
            for (int i = 0; i < positions.size(); i++) {
                var fresh = (MachineBlockEntity) level.getBlockEntity(positions.get(i));
                require(fresh.entry().id().equals(entries.get(i).id()) && fresh.facing() == (chest(entries.get(i)) ? Direction.SOUTH : Direction.DOWN), "physical reload changed material/facing");
                require(expected.get(i).equals(contentState(level, fresh)), "physical reload changed components/state");
                require(fresh.materialChestOpenerCount() == 0, "transient menu count persisted");
                if (entries.get(i).id().toString().equals(LEAD_CHEST)) assertInactiveChestCovers(level, fresh);
                if (entries.get(i).id().toString().equals(LEAD_LOCKER)) require(!fresh.supportsMachineControl() && fresh.attachments().savePersistent().equals(paidLockerController()), "legacy Locker controller state/qualification changed on unload");
                old.get(i).clearRemoved(); require(stale.get(i).extractItem(0, 64, false).isEmpty(), "detached old host regained authority"); old.get(i).setRemoved();
                require(!fresh.itemHandler(Direction.UP).extractItem(0, 1, true).isEmpty(), "fresh native capability missing");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(positions.get(i)).inflate(1)).isEmpty(), "unload manufactured drops");
            }
        }).thenSucceed();
    }
}
