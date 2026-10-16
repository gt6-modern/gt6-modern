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
                require(ItemStack.matches(first, inventory(host).getItem(0))
                    && ItemStack.matches(last, inventory(host).getItem(chest(entry) ? 53 : 3)), "foreign material envelope changed live inventory");
                if (chest(entry)) {
                    require(host.hasUnreadableChestSnapshot()
                        && foreign.get("gt6modern_machine").equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                        "foreign Chest owner was not retained whole");
                    require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty(), "foreign Chest owner exposes old contents");
                    require(!own.getCompound("gt6modern_machine").contains("covers"), "fresh Chest fixture unexpectedly has covers");
                    var normalizedOwn = own.copy();
                    normalizedOwn.getCompound("gt6modern_machine").put("covers",
                        new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {}).savePersistent());
                    host.loadWithComponents(own, level.registryAccess());
                    require(!host.hasUnreadableChestSnapshot() && normalizedOwn.equals(host.saveWithFullMetadata(level.registryAccess())),
                        "supported Chest owner failed complete recovery before removal");
                    for (var side : AttachmentSide.values()) require(!host.hasChestLegacyCover(side)
                        && host.attachments().attachment(side).isEmpty(), "coverless recovery installed or retained a cover");
                } else {
                    require(host.hasUnreadableB04StorageSnapshot()
                        && foreign.get("gt6modern_machine").equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                        "foreign Locker owner was not retained whole");
                    require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty()
                        && ItemStack.matches(first, stale.insertItem(0, first.copy(), false)),
                        "foreign Locker owner exposes or accepts cached contents");
                    host.loadWithComponents(own, level.registryAccess());
                    require(!host.hasUnreadableB04StorageSnapshot() && own.equals(host.saveWithFullMetadata(level.registryAccess())),
                        "supported Locker owner failed complete recovery before removal");
                }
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
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_chest_locker_lifecycle")
    public static void opaquePaidChestSnapshotBlocksCachedAccessToolsAndDestructionUntilWholeRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int mode = 0; mode < 6; mode++) {
                clear(level, pos);
                for (var dropped : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) dropped.discard();
                var host = place(level, pos, entry(true, "lead"), Direction.NORTH);
                host.chest().setItem(0, named(Items.COAL, 3, "prior owner"));
                var prior = host.saveWithFullMetadata(level.registryAccess());
                prior.getCompound("gt6modern_machine").put("covers", paidCovers());
                host.loadAdditional(prior, level.registryAccess());
                var cached = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
                require(cached != null && cached.getStackInSlot(0).getCount() == 3, "live cached fixture unavailable");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); click(actor, pos, Direction.NORTH);
                var oldMenu = actor.containerMenu;
                require(oldMenu != actor.inventoryMenu, "Chest menu did not open before rejection");
                var supported = prior.copy();
                var donor = new CatalogChestRuntime(() -> {}, player -> false);
                donor.setItem(0, named(Items.DIAMOND, 7, "incoming paid owner"));
                supported.getCompound("gt6modern_machine").put("catalog_chest", donor.save(level.registryAccess()));
                var incoming = supported.copy(); var machine = incoming.getCompound("gt6modern_machine");
                switch (mode) {
                    case 0 -> machine.getCompound("covers").putInt("schema_version", 99);
                    case 1 -> machine.getCompound("covers").getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putString("id", "missing:paid_cover");
                    case 2 -> machine.putString("covers", "opaque paid covers");
                    case 3 -> machine.getCompound("covers").putString("sides", "malformed list");
                    case 4 -> machine.putString("catalog_chest", "opaque inventory");
                    case 5 -> incoming.putString("gt6modern_machine", "opaque owner");
                    default -> throw new AssertionError(mode);
                }
                var expected = incoming.get("gt6modern_machine").copy();
                host.loadAdditional(incoming, level.registryAccess());
                require(host.hasUnreadableChestSnapshot() && !oldMenu.stillValid(actor), "opaque Chest kept old menu authority");
                actor.closeContainer();
                require(cached.getStackInSlot(0).isEmpty() && cached.extractItem(0, 64, false).isEmpty(), "cached handler exposes old owner");
                var offered = named(Items.EMERALD, 2, "blocked insert");
                require(ItemStack.matches(offered, cached.insertItem(0, offered, false)), "opaque Chest accepts cached insertion");
                require(!cached.isItemValid(0, offered) && !host.canOpenChest(actor), "opaque Chest access remains enabled");
                for (String role : new String[]{"wrench", "pincers", "crowbar"}) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool(role)); var before = actor.getMainHandItem().copy();
                    click(actor, pos, Direction.NORTH);
                    require(ItemStack.matches(before, actor.getMainHandItem()), "opaque Chest charged " + role);
                }
                require(host.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.NORTH,
                    "opaque Chest rotated");
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                var beforeMining = host.getBlockState();
                require(!beforeMining.canHarvestBlock(level, pos, actor), "opaque Chest remains harvestable");
                // NeoForge's game-mode wrapper returns true even when removeBlock is denied.
                // Observe the actual owner/state/data and drops after the real player call.
                actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && level.getBlockState(pos).equals(beforeMining)
                    && expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                    "opaque Chest mining changed block or paid owner");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "opaque Chest mining emitted drops");
                for (var interaction : new Explosion.BlockInteraction[]{Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos); var shells = new ArrayList<ItemStack>();
                    var explosion = new Explosion(level, null, center.x, center.y, center.z, 1, false, interaction);
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shells.isEmpty(), "opaque Chest pre-loot explosion lost owner");
                    host.getBlockState().getBlock().onBlockExploded(host.getBlockState(), level, pos, explosion);
                    require(level.getBlockEntity(pos) == host, "opaque Chest direct explosion lost owner");
                }
                require(!host.getBlockState().getBlock().canEntityDestroy(host.getBlockState(), level, pos, actor), "opaque Chest permits entity destruction");
                require(host.getBlockState().getBlock().getFlammability(host.getBlockState(), level, pos, Direction.UP) == 0
                    && host.getBlockState().getBlock().getFireSpreadSpeed(host.getBlockState(), level, pos, Direction.UP) == 0, "opaque Chest fire protection missing");
                host.dropChestLegacyCovers(level, pos);
                host.applyChestLockerExplosion(RandomSource.create(42), new EnderGarbageItemPool());
                require(host.chest().getItem(0).is(Items.COAL) && host.chest().getItem(0).getCount() == 3, "opaque Chest consumed previous inventory");
                host.loadAdditional(new CompoundTag(), level.registryAccess());
                var saved = host.saveWithFullMetadata(level.registryAccess());
                require(expected.equals(saved.get("gt6modern_machine")), "partial update or save altered rejected owner");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "opaque Chest emitted stale refunds");
                var decoded = BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
                require(decoded instanceof MachineBlockEntity, "opaque Chest failed native reload");
                level.removeBlockEntity(pos); level.setBlockEntity(decoded); host = (MachineBlockEntity) decoded;
                require(host.hasUnreadableChestSnapshot() && expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                    "native reload normalized opaque owner");
                require(cached.extractItem(0, 64, false).isEmpty(), "replaced old owner cached handler became usable");
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableChestSnapshot() && ItemStack.matches(donor.getItem(0), host.chest().getItem(0)), "complete recovery failed");
                assertInactiveChestCovers(level, host);
                require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "repaired Chest remains unbreakable");
                host.dropChestLegacyCovers(level, pos); host.dropChestLegacyCovers(level, pos);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get())) {
                    require(drops.stream().filter(e -> e.getItem().is(cover)).mapToInt(e -> e.getItem().getCount()).sum() == 1,
                        "recovery lost or duplicated paid cover");
                }
                require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(e.getItem(), donor.getItem(0)))
                    .mapToInt(e -> e.getItem().getCount()).sum() == 7, "recovery lost or duplicated paid inventory");
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker_lifecycle")
    public static void completeCoverlessChestRecoveryNeverReplaysPreviousPaidOwner(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (int schema : new int[]{1, 2}) for (boolean genericShell : new boolean[]{false, true}) {
                clear(level, pos);
                for (var dropped : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) dropped.discard();
                var host = loadOldCovers(level, pos, place(level, pos, entry(true, "lead"), Direction.NORTH));
                host.chest().setItem(0, named(Items.DIAMOND, 7, "old paid owner"));
                var saved = host.saveWithFullMetadata(level.registryAccess());
                var broken = saved.copy(); broken.getCompound("gt6modern_machine").putString("covers", "unreadable");
                host.loadAdditional(broken, level.registryAccess());
                var replacement = saved.copy(); var machine = replacement.getCompound("gt6modern_machine");
                machine.putInt("schema_version", schema); machine.remove("covers");
                if (genericShell) machine.remove("catalog_chest");
                else machine.put("catalog_chest", new CatalogChestRuntime(() -> {}, player -> false).save(level.registryAccess()));
                host.loadAdditional(replacement, level.registryAccess());
                require(!host.hasUnreadableChestSnapshot() && host.chest().isEmpty(), "complete empty recovery retained prior owner");
                var reloaded = BlockEntity.loadStatic(pos, host.getBlockState(), host.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
                require(reloaded instanceof MachineBlockEntity, "empty recovery native reload failed");
                level.removeBlockEntity(pos); level.setBlockEntity(reloaded); host = (MachineBlockEntity) reloaded;
                level.destroyBlock(pos, true); host.dropChestLegacyCovers(level, pos);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                require(drops.size() == 1 && drops.getFirst().getItem().is(item(host.entry().id().toString()).getItem()),
                    "coverless recovery replayed old paid covers or inventory");
            }
        } finally { clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_chest_locker_lifecycle")
    public static void opaqueChestRefreshesRealComparatorAndLampOnEntryAndCompleteRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var comparator = pos.east(); var lamp = pos.east(2);
        var host = place(level, pos, entry(true, "lead"), Direction.NORTH);
        var cleanup = new Runnable() {
            private boolean done;
            @Override public void run() {
                if (done) return; done = true;
                clear(level, lamp); clear(level, comparator); clear(level, comparator.below()); clear(level, pos);
            }
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.setBlockAndUpdate(comparator.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(comparator, Blocks.COMPARATOR.defaultBlockState()
            .setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        // Real inventory callbacks drive the initial comparator; no manual neighbour updates.
        for (int slot = 0; slot < 54; slot++) host.chest().setItem(slot, new ItemStack(Items.DIAMOND, 64));
        var supported = host.saveWithFullMetadata(level.registryAccess());
        supported.getCompound("gt6modern_machine").put("covers", paidCovers());
        host.loadAdditional(supported, level.registryAccess());
        var sequence = helper.startSequence().thenIdle(8);
        for (int mode = 0; mode < 2; mode++) {
            final int corrupt = mode;
            var rejected = supported.copy();
            if (corrupt == 0) rejected.getCompound("gt6modern_machine").putString("covers", "unreadable paid cover");
            else rejected.getCompound("gt6modern_machine").putString("catalog_chest", "unreadable paid inventory");
            var expected = rejected.get("gt6modern_machine").copy();
            sequence.thenExecute(() -> {
                require(level.getBlockEntity(comparator) instanceof net.minecraft.world.level.block.entity.ComparatorBlockEntity,
                    "real comparator fixture is absent");
                require(((net.minecraft.world.level.block.entity.ComparatorBlockEntity) level.getBlockEntity(comparator)).getOutputSignal() == 15
                    && level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "readable Chest did not power real consumer");
                host.loadAdditional(rejected, level.registryAccess());
                require(host.hasUnreadableChestSnapshot() && host.getBlockState().getAnalogOutputSignal(level, pos) == 0,
                    "opaque Chest exposes previous inventory fullness");
                require(expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")), "comparator transition changed opaque owner");
            }).thenIdle(8).thenExecute(() -> {
                require(((net.minecraft.world.level.block.entity.ComparatorBlockEntity) level.getBlockEntity(comparator)).getOutputSignal() == 0
                    && !level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "entering isolation did not refresh comparator and lamp");
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableChestSnapshot() && host.getBlockState().getAnalogOutputSignal(level, pos) == 15,
                    "complete recovery did not restore readable fullness");
            }).thenIdle(8).thenExecute(() -> {
                require(((net.minecraft.world.level.block.entity.ComparatorBlockEntity) level.getBlockEntity(comparator)).getOutputSignal() == 15
                    && level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "leaving isolation did not refresh comparator and lamp");
                require(host.chest().getItem(0).getCount() == 64 && host.chest().getItem(53).getCount() == 64,
                    "comparator isolation consumed inventory");
                assertInactiveChestCovers(level, host);
            });
        }
        sequence.thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_chest_locker_lifecycle")
    public static void rejectedLockerCoversSurviveInitialLoadSaveAndCompleteRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int mode = 0; mode < 9; mode++) {
                clear(level, pos);
                for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) drop.discard();
                var host = place(level, pos, entry(false, "lead"), Direction.NORTH);
                fill(host, "retained Locker owner");
                var first = host.locker().getItem(0).copy(); var last = host.locker().getItem(3).copy();
                var supported = host.saveWithFullMetadata(level.registryAccess());
                supported.getCompound("gt6modern_machine").put("covers", paidLockerController());
                var incoming = supported.copy(); var machine = incoming.getCompound("gt6modern_machine");
                switch (mode) {
                    case 0 -> machine.getCompound("covers").getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND)
                        .getCompound(0).putString("id", "missing:paid_cover");
                    case 1 -> machine.putString("covers", "opaque paid covers");
                    case 2 -> machine.getCompound("covers").putInt("schema_version", 99);
                    case 3 -> incoming.putString("gt6modern_machine", "opaque complete Locker owner");
                    case 4 -> machine.putInt("schema_version", 99);
                    case 5 -> machine.remove("machine_id");
                    case 6 -> machine.putInt("machine_id", 123);
                    case 7 -> machine.putString("machine_id", entry(false, "gold").id().toString());
                    case 8 -> machine.remove("schema_version");
                    default -> throw new AssertionError(mode);
                }
                var expected = incoming.get("gt6modern_machine").copy();
                // This is a fresh native host, not an update retaining already loaded equipment.
                var decoded = BlockEntity.loadStatic(pos, host.getBlockState(), incoming, level.registryAccess());
                require(decoded instanceof MachineBlockEntity, "rejected Locker native decode failed");
                level.removeBlockEntity(pos); level.setBlockEntity(decoded); host = (MachineBlockEntity) decoded;
                require(host.hasUnreadableB04StorageSnapshot() && host.locker().isEmpty(), "initial rejected owner entered live inventory");
                var saved = host.saveWithFullMetadata(level.registryAccess());
                require(expected.equals(saved.get("gt6modern_machine")), "initial Locker save discarded equipment or paid cover");
                host.loadAdditional(new CompoundTag(), level.registryAccess());
                var partial = supported.copy(); partial.getCompound("gt6modern_machine").remove("catalog_locker");
                host.loadAdditional(partial, level.registryAccess());
                require(expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")), "partial update retired opaque owner");
                decoded = BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
                require(decoded instanceof MachineBlockEntity, "opaque Locker second native decode failed");
                level.removeBlockEntity(pos); level.setBlockEntity(decoded); host = (MachineBlockEntity) decoded;
                var cached = host.itemHandler(Direction.NORTH); var offered = named(Items.DIAMOND_BOOTS, 1, "blocked insert");
                require(cached != null && !cached.isItemValid(0, offered), "opaque Locker advertises writable slot");
                for (boolean simulate : new boolean[]{true, false}) require(ItemStack.matches(offered, cached.insertItem(0, offered, simulate)),
                    "opaque Locker accepted equipment that cannot be persisted");
                actor.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                require(!host.locker().stillValid(actor) && !host.locker().swapWith(actor), "opaque Locker allowed equipment swap");
                for (String role : new String[]{"wrench", "pincers", "crowbar"}) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool(role)); var before = actor.getMainHandItem().copy();
                    click(actor, pos, Direction.NORTH);
                    require(ItemStack.matches(before, actor.getMainHandItem()), "opaque Locker charged " + role);
                }
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                var state = host.getBlockState();
                require(!state.canHarvestBlock(level, pos, actor), "opaque Locker remains harvestable");
                actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && level.getBlockState(pos).equals(state), "mining removed opaque Locker");
                for (var interaction : new Explosion.BlockInteraction[]{Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos); var shells = new ArrayList<ItemStack>();
                    var explosion = new Explosion(level, null, center.x, center.y, center.z, 1, false, interaction);
                    state.onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                    state.getBlock().onBlockExploded(state, level, pos, explosion);
                    require(level.getBlockEntity(pos) == host && shells.isEmpty(), "explosion discarded opaque Locker owner");
                }
                require(!state.getBlock().canEntityDestroy(state, level, pos, actor), "entity can destroy opaque Locker");
                require(expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine"))
                    && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "blocked operations changed owner or emitted drops");
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableB04StorageSnapshot() && ItemStack.matches(first, host.locker().getItem(0))
                    && ItemStack.matches(last, host.locker().getItem(3)), "complete recovery lost equipment components");
                require(host.attachments().savePersistent().equals(paidLockerController()) && !cached.extractItem(0, 1, true).isEmpty(),
                    "complete recovery did not restore paid cover or automation");
                require(host.canUseStorage(actor) && host.locker().stillValid(actor), "complete recovery did not reopen player access");
                level.destroyBlock(pos, true);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                for (var expectedItem : List.of(first, last, item("gt6modern:standalone_multi_item_technological_1005"))) {
                    require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(e.getItem(), expectedItem))
                        .mapToInt(e -> e.getItem().getCount()).sum() == expectedItem.getCount(), "recovered Locker lost or duplicated equipment/cover");
                }
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker_lifecycle")
    public static void rejectedLockerOwnerDisablesPreviouslyCachedEquipmentAndCoverPolicies(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = loadOldCovers(level, pos, place(level, pos, entry(false, "lead"), Direction.NORTH));
            fill(host, "cached Locker owner");
            var cached = host.itemHandler(null); var runtime = host.locker();
            require(cached != null && !cached.getStackInSlot(3).isEmpty(), "cached Locker fixture was never live");
            var supported = host.saveWithFullMetadata(level.registryAccess());
            var before = runtime.save(level.registryAccess());
            var bad = supported.copy(); bad.getCompound("gt6modern_machine").putString("covers", "opaque paid record");
            host.loadAdditional(bad, level.registryAccess());
            require(host.attachments().currentVisuals().isEmpty() && host.attachments().attachment(AttachmentSide.NORTH).isEmpty(),
                "rejected Locker retained previous live cover policy");
            for (boolean simulate : new boolean[]{true, false}) {
                var boots = new ItemStack(Items.DIAMOND_BOOTS);
                require(cached.getStackInSlot(3).isEmpty() && cached.extractItem(3, 1, simulate).isEmpty()
                    && ItemStack.matches(boots, cached.insertItem(0, boots, simulate)), "cached handler bypassed opaque owner");
            }
            require(!runtime.stillValid(actor) && !runtime.swapWith(actor) && !host.lockerRunning(), "cached player or detector route bypassed opaque owner");
            require(before.equals(runtime.save(level.registryAccess())) && bad.get("gt6modern_machine").equals(
                host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")), "rejection changed live inventory or saved owner");
            host.loadAdditional(supported, level.registryAccess());
            require(!host.hasUnreadableB04StorageSnapshot() && runtime.stillValid(actor) && !cached.getStackInSlot(3).isEmpty()
                && host.attachments().savePersistent().equals(paidLockerController()), "complete recovery did not reopen cached routes");
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_chest_locker_lifecycle")
    public static void lockerRecoveryNotifiesStableDetectorThroughConductorToRealLamp(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var conductor = pos.east(); var lamp = pos.east(2);
        var host = place(level, pos, entry(false, "gold"), Direction.UP);
        Runnable cleanup = () -> { clear(level, lamp); clear(level, conductor); clear(level, pos); };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        host.locker().setItem(0, named(Items.DIAMOND_BOOTS, 1, "stable restored detector"));
        host.attachments().install(AttachmentSide.EAST, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(
            org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_detector_running_possible")).defaultAttachment());
        host.attachments().refreshLockerRunningDetectors(true);
        level.setBlockAndUpdate(conductor, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        host.attachments().configureLockerRunningDetector(AttachmentSide.EAST, "cutter");
        // Save the already-correct detector state. Recovery must notify consumers itself,
        // without depending on a later tick changing that state or a manual neighbour update.
        var supported = host.saveWithFullMetadata(level.registryAccess());
        var savedCovers = supported.getCompound("gt6modern_machine").getCompound("covers").copy();
        var sequence = helper.startSequence().thenIdle(8);
        for (int mode = 0; mode < 2; mode++) {
            var rejected = supported.copy();
            if (mode == 0) rejected.getCompound("gt6modern_machine").putString("covers", "opaque cover");
            else rejected.putString("gt6modern_machine", "opaque whole Locker");
            sequence.thenExecute(() -> {
                require(level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "readable detector did not power real lamp behind conductor");
                host.loadAdditional(rejected, level.registryAccess());
                require(host.hasUnreadableB04StorageSnapshot(), "rejection did not isolate Locker");
            }).thenIdle(8).thenExecute(() -> {
                require(!level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "opaque Locker did not extinguish real lamp behind conductor");
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableB04StorageSnapshot() && savedCovers.equals(host.attachments().savePersistent())
                    && host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 15,
                    "recovery did not restore stable detector state");
            }).thenIdle(8).thenExecute(() -> {
                require(level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "complete recovery failed to notify real lamp behind conductor");
                require(savedCovers.equals(host.attachments().savePersistent()),
                    "recovery depended on a detector state transition instead of notifying restored output");
            });
        }
        sequence.thenSucceed();
    }

}
