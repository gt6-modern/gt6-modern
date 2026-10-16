// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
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
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Source explosion routes selected Drawer stacks to garbage; ordinary teardown scatters contents once. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04DrawerMassLifecycleGameTests {
    private B04DrawerMassLifecycleGameTests() { }
    static CompoundTag contentState(ServerLevel level, MachineBlockEntity host) { return host.drawer() != null ? host.drawer().save(level.registryAccess()) : host.massStorage().save(level.registryAccess()); }
    static MachineBlockEntity loadHistoricalFrontCover(ServerLevel level, BlockPos pos, MachineBlockEntity original) {
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        covers.install(AttachmentSide.NORTH, Gt6Attachments.SHUTTER.defaultAttachment());
        var saved = original.saveWithFullMetadata(level.registryAccess()); saved.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
        var restored = BlockEntity.loadStatic(pos, original.getBlockState(), saved, level.registryAccess());
        require(restored instanceof MachineBlockEntity, "historical paid front cover native decode");
        level.removeBlockEntity(pos); level.setBlockEntity(restored); var host = (MachineBlockEntity) restored;
        require(host.attachments().attachment(AttachmentSide.NORTH).isPresent(), "historical paid front cover silently erased"); return host;
    }
    static void fill(MachineBlockEntity host, String run, int index) {
        if (host.drawer() != null) {
            for (int q = 0; q < 4; q++) {
                host.drawer().setItem(q * 36, named(Items.DIAMOND, q + 1, run + ":" + host.entry().id() + ":" + q));
                host.drawer().setItem(q * 36 + 35, named(Items.EMERALD, q + 2, run + ":last:" + host.entry().id() + ":" + q));
            }
            host.drawer().setSidedAccess(true);
        } else {
            require(host.massStorage().insert(form("nugget", 1), false).isEmpty() && host.massStorage().insert(form("chunk_gt", 1), false).isEmpty(), "lifecycle partial seed");
            host.massStorage().setMode(MassStorageState.MODE_AUTO_OUTPUT | (index % 2 == 0 ? MassStorageState.MODE_SEALED : MassStorageState.MODE_OVERFLOW));
        }
        host.setChanged();
    }
    static Explosion explosion(ServerLevel level, BlockPos pos, Explosion.BlockInteraction mode, float radius) {
        var center = Vec3.atCenterOf(pos); return new Explosion(level, null, center.x, center.y, center.z, radius, false, mode);
    }
    static int dropped(ServerLevel level, BlockPos pos, ItemStack expected) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().filter(e -> ItemStack.isSameItemSameComponents(expected, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum();
    }

    static int poolSlot(EnderGarbageItemPool pool, ItemStack expected) {
        for (int slot = 0; slot < pool.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(expected, pool.getStackInSlot(slot))) return slot;
        return -1;
    }
    static int pooled(EnderGarbageItemPool pool, ItemStack expected) { return pool.getQuantityInSlot(poolSlot(pool, expected)); }
    static IItemHandler dumpCapability(ServerLevel level, BlockPos pos) {
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.entry().legacyId() == 32710, "actual Ender Garbage Dump host missing");
        var capability = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        require(capability != null, "actual Ender Garbage Dump sided capability missing"); return capability;
    }
    static IItemHandler placeDump(ServerLevel level, BlockPos pos) {
        // A rail suppresses automatic downward output without replacing the real Dump capability.
        level.setBlockAndUpdate(pos.below(2), Blocks.STONE.defaultBlockState()); level.setBlockAndUpdate(pos.below(), Blocks.RAIL.defaultBlockState());
        var block = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/32710")).get();
        level.setBlockAndUpdate(pos, block.defaultBlockState()); return dumpCapability(level, pos);
    }
    private static void drainOwnedPool(EnderGarbageItemPool pool, List<ItemStack> owned) {
        for (var expected : owned) {
            int slot = poolSlot(pool, expected);
            while (pool.getQuantityInSlot(slot) > 0) {
                var removed = pool.extractItem(slot, Integer.MAX_VALUE, false);
                require(!removed.isEmpty() && ItemStack.isSameItemSameComponents(expected, removed), "test pool cleanup failed to debit its own components");
            }
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_drawer_mass_lifecycle")
    public static void b04DrawerMassDrawerSourceExplosionAndRemoval(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var pool = EnderGarbageItemPool.get(level);
        var dumpPos = pos.east(2); var ownedPoolItems = new ArrayList<ItemStack>(); String run = "drawer-explosion-" + java.util.UUID.randomUUID();
        try {
            var dump = placeDump(level, dumpPos);
            for (String material : MATERIALS) {
                var host = place(level, pos, entry(true, material), Direction.UP); var stale = host.itemHandler(Direction.SOUTH);
                var expectedRng = RandomSource.create(781); var expected = new int[144]; var original = new ArrayList<ItemStack>(); int total = 0, surviving = 0;
                for (int slot = 0; slot < 144; slot++) {
                    int amount = slot % 64 + 1; var stack = named(Items.DIAMOND, amount, run + ":" + material + ":" + slot);
                    var components = new CompoundTag(); components.putString("run", run); components.putInt("source_slot", slot); components.putShort("typed", (short) (slot + 1));
                    stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(components));
                    host.drawer().setItem(slot, stack.copy()); original.add(stack.copy()); ownedPoolItems.add(stack.copyWithCount(1)); total += amount;
                    expected[slot] = expectedRng.nextInt(3) == 0 ? amount : 0; surviving += expected[slot];
                }
                var state = host.getBlockState(); var blast = explosion(level, pos, Explosion.BlockInteraction.DESTROY, 1);
                level.random.setSeed(781); state.getBlock().onBlockExploded(state, level, pos, blast);
                require(level.isEmptyBlock(pos) && host.drawer().isEmpty() && surviving > 0 && surviving < total, "source explosion world removal " + material);
                int recovered = 0;
                for (int slot = 0; slot < 144; slot++) {
                    var stack = original.get(slot); int garbage = stack.getCount() - expected[slot];
                    require(dropped(level, pos, stack) == expected[slot], "whole-slot RNG entity survivor/components " + material + ":" + slot);
                    require(pooled(pool, stack) == garbage, "source GarbageGT.trash whole-slot pool/components " + material + ":" + slot); recovered += garbage;
                }
                require(recovered + surviving == total, "source explosion entity+garbage conservation " + material);
                require(stale.extractItem(0, 64, false).isEmpty() && stale.insertItem(0, new ItemStack(Items.DIAMOND), false).getCount() == 1, "explosion stale Drawer capability");
                var settledPool = pool.save(new CompoundTag(), level.registryAccess());
                host.drawer().applyExplosionLoss(RandomSource.create(99), pool); state.getBlock().onBlockExploded(state, level, pos, blast);
                require(host.drawer().takeContentsForRemoval().isEmpty() && settledPool.equals(pool.save(new CompoundTag(), level.registryAccess())), "explosion replay recredited source garbage");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().mapToInt(e -> e.getItem().getCount()).sum() == surviving, "source explosion rolled/dropped twice");
                int selected = 0; while (expected[selected] != 0) selected++;
                var selectedStack = original.get(selected); int garbageSlot = poolSlot(pool, selectedStack), beforeDump = pooled(pool, selectedStack);
                require(ItemStack.matches(selectedStack, dump.extractItem(garbageSlot, 64, true)) && pooled(pool, selectedStack) == beforeDump, "real Dump simulation changed selected explosion garbage " + material);
                var recoveredStack = dump.extractItem(garbageSlot, 64, false);
                require(ItemStack.matches(selectedStack, recoveredStack) && pooled(pool, selectedStack) == beforeDump - recoveredStack.getCount(), "real Dump lost selected stack components/count or failed to debit world pool " + material);
                require(dump.extractItem(garbageSlot, 64, false).isEmpty() && pooled(pool, selectedStack) == 0, "real Dump replayed selected explosion stack " + material); clear(level, pos);
                host = place(level, pos, entry(true, material), Direction.DOWN); fill(host, run + ":ordinary", 0); original.clear();
                for (int slot = 0; slot < 144; slot++) if (!host.drawer().getItem(slot).isEmpty()) original.add(host.drawer().getItem(slot).copy());
                var ordinaryPool = pool.save(new CompoundTag(), level.registryAccess());
                state = host.getBlockState(); level.destroyBlock(pos, true); state.onRemove(level, pos, Blocks.AIR.defaultBlockState(), false);
                require(host.drawer().takeContentsForRemoval().isEmpty(), "ordinary removal replay");
                for (var stack : original) require(dropped(level, pos, stack) == stack.getCount(), "ordinary Drawer lost/replayed components " + material);
                require(ordinaryPool.equals(pool.save(new CompoundTag(), level.registryAccess())), "ordinary complete scatter unexpectedly credited garbage");
                require(dropped(level, pos, item(host.entry().id().toString())) == 1, "ordinary Drawer shell identity/count"); clear(level, pos);
                host = place(level, pos, entry(true, material), Direction.NORTH); fill(host, run + ":hit", 0); state = host.getBlockState(); var shells = new ArrayList<ItemStack>(); original.clear();
                for (int slot = 0; slot < 144; slot++) if (!host.drawer().getItem(slot).isEmpty()) { var stack = host.drawer().getItem(slot).copy(); original.add(stack); ownedPoolItems.add(stack.copyWithCount(1)); }
                state.onExplosionHit(level, pos, blast, (stack, where) -> shells.add(stack.copy()));
                require(level.isEmptyBlock(pos) && shells.size() == 1 && ItemStack.matches(shells.getFirst(), item(host.entry().id().toString())), "full Drawer explosion entry shell " + material);
                for (var stack : original) require(dropped(level, pos, stack) + pooled(pool, stack) == stack.getCount(), "full hit entity+garbage exact components " + material);
                clear(level, pos);
            }
            // GarbageGT's exact blacklist rejects the selected stack even though the source clears its slot.
            int selectedSlot = 0; var selection = RandomSource.create(781); while (selection.nextInt(3) == 0) selectedSlot++;
            require(selectedSlot < 144, "blacklist fixture needs an RNG-selected physical slot");
            for (String id : List.of("gt6modern:standalone_multi_item_random_tools_9001", "gt6modern:standalone_multi_item_random_tools_9998", "gt6modern:standalone_multi_item_random_tools_9999", "gt6modern:machine/storage_item/32710")) {
                var blocked = item(id); blocked.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(run + ":blacklist:" + id));
                require(EnderGarbageItemPool.isSourceDebugItem(blocked), "source blacklist identity " + id); ownedPoolItems.add(blocked.copyWithCount(1));
                var host = place(level, pos, entry(true, "lead"), Direction.NORTH); host.drawer().setItem(selectedSlot, blocked.copy()); var state = host.getBlockState();
                var before = pool.save(new CompoundTag(), level.registryAccess()); level.random.setSeed(781);
                state.getBlock().onBlockExploded(state, level, pos, explosion(level, pos, Explosion.BlockInteraction.DESTROY, 1));
                require(level.isEmptyBlock(pos) && host.drawer().isEmpty() && dropped(level, pos, blocked) == 0 && pooled(pool, blocked) == 0,
                    "selected source-blacklisted stack survived/entered garbage " + id);
                require(before.equals(pool.save(new CompoundTag(), level.registryAccess())), "blacklist changed shared garbage pool " + id); clear(level, pos);
            }
        } finally {
            clear(level, pos); clear(level, dumpPos); clear(level, dumpPos.below()); clear(level, dumpPos.below(2)); drainOwnedPool(pool, ownedPoolItems);
            // Stable empty slots belong to the existing pool API; never replace another test's shared SavedData.
            for (var stack : ownedPoolItems) require(pooled(pool, stack) == 0, "test left recoverable garbage behind");
        }
        passed(B04DrawerMassLifecycleGameTests.class, "b04DrawerMassDrawerSourceExplosionAndRemoval");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "b04_drawer_mass_lifecycle")
    public static void b04DrawerMassStandardSourceExplosionAndPortable(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var pool = EnderGarbageItemPool.get(level);
        try {
            for (String material : MATERIALS) for (boolean sealed : new boolean[] {false, true}) for (int route = 0; route < 3; route++) {
                var host = place(level, pos, entry(false, material), Direction.WEST); var runtime = host.massStorage();
                require(runtime.insert(form("nugget", 1), false).isEmpty() && runtime.insert(form("chunk_gt", 1), false).isEmpty(), "explosion partial fixture");
                if (sealed) runtime.setMode(MassStorageState.MODE_SEALED);
                var stale = host.itemHandler(Direction.UP); var state = host.getBlockState(); var poolBefore = pool.save(new CompoundTag(), level.registryAccess()); var shells = new ArrayList<ItemStack>();
                // route0: vanilla pre-removal shell loot; route1: loot's explosion-survival condition rejects;
                // route2: direct NeoForge callback has no preceding shell loot and must not invent a carrier.
                var blast = explosion(level, pos, route == 1 ? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY, route == 1 ? Float.POSITIVE_INFINITY : 1);
                level.random.setSeed(781);
                if (route == 2) state.getBlock().onBlockExploded(state, level, pos, blast);
                else state.onExplosionHit(level, pos, blast, (stack, where) -> shells.add(stack.copy()));
                require(level.isEmptyBlock(pos) && runtime.wholeCount() == 0 && runtime.partialUnits() == 0 && runtime.filterStack().isEmpty(), "explosion world state not destroyed " + material);
                require(!host.massStorageExplosionContext() && host.massStorageRemoval().removed(), "explosion removal owner/context");
                require(poolBefore.equals(pool.save(new CompoundTag(), level.registryAccess())), "explosion wrongly credited garbage surplus");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "explosion manufactured loose content/carrier");
                require(shells.size() == (route == 0 ? 1 : 0), "actual shell loot route " + route + " " + material);
                if (route == 0) {
                    var shell = shells.getFirst(); var portable = MassStoragePortable.read(shell, shell.getItem(), host.entry(), level.registryAccess()).orElseThrow();
                    require(portable.getInt("whole") == (sealed ? 3 : 0) && portable.getLong("partial") == 0, "preloot sealed whole / destroyed partial ordering");
                    require(shell.getMaxStackSize() == (sealed ? 1 : item(host.entry().id().toString()).getMaxStackSize()), "explosion portable stack contract");
                }
                require(stale.extractItem(1, 64, false).isEmpty() && stale.insertItem(0, form("nugget", 1), false).getCount() == 1, "exploded Standard cap still active");
                require(host.massStorageRemoval().takeDropsForRemoval(level.registryAccess(), true).isEmpty(), "explosion replayed content"); clear(level, pos);
            }
            for (String material : MATERIALS) for (boolean sealed : new boolean[] {false, true}) {
                var entry = entry(false, material); var host = place(level, pos, entry, Direction.SOUTH); var runtime = host.massStorage();
                runtime.insert(form("nugget", 1), false); runtime.insert(form("chunk_gt", 1), false); if (sealed) runtime.setMode(MassStorageState.MODE_SEALED);
                level.destroyBlock(pos, true); var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                var shellEntity = drops.stream().filter(e -> e.getItem().is(item(entry.id().toString()).getItem())).findFirst().orElseThrow(); var shell = shellEntity.getItem().copy(); shellEntity.discard();
                var portable = MassStoragePortable.read(shell, shell.getItem(), entry, level.registryAccess()).orElseThrow();
                require(portable.getInt("whole") == (sealed ? 3 : 0) && portable.getLong("partial") == MaterialAmount.UNITS_PER_WHOLE / 36, "normal unrepresentable remainder carrier " + material);
                require(dropped(level, pos, form("nugget", 1)) == (sealed ? 0 : 3), "normal whole duplicate/loss " + material);
                require(shell.getMaxStackSize() == 1, "nonempty portable max1"); clear(level, pos);
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState()); actor.setItemInHand(InteractionHand.MAIN_HAND, shell);
                require(click(actor, pos.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "actual portable BlockItem place");
                var replaced = (MachineBlockEntity) level.getBlockEntity(pos); require(replaced.entry().id().equals(entry.id()) && replaced.massStorage().wholeCount() == (sealed ? 3 : 0) && replaced.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36, "portable identity/components/remainder restore"); clear(level, pos);
                // U/9 is expressible as a physical copper nugget, unlike the preceding U/36.
                host = place(level, pos, entry, Direction.NORTH); host.massStorage().insert(form("ingot", 1), false); host.massStorage().insert(form("nugget", 1), false); level.destroyBlock(pos, true);
                require(dropped(level, pos, form("ingot", 1)) == 1 && dropped(level, pos, form("nugget", 1)) == 1, "expressible partial form removal " + material); clear(level, pos);
            }
            var host = place(level, pos, entry(false, "infinity"), Direction.NORTH); var supplied = named(Items.STONE, 512 * 64 + 29, "b04-drawer-mass-surplus-" + java.util.UUID.randomUUID());
            host.massStorage().insert(supplied, false); var state = host.getBlockState(); level.destroyBlock(pos, true);
            require(dropped(level, pos, supplied) == 512 * 64, "normal Standard source512 native stack bound");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)); require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(supplied, e.getItem())).count() == 512, "512 native stack entities");
            int poolSlot = -1; for (int i = 0; i < pool.getSlots(); i++) if (ItemStack.isSameItemSameComponents(supplied, pool.getStackInSlot(i))) poolSlot = i;
            require(poolSlot >= 0 && pool.getQuantityInSlot(poolSlot) == 29, "surplus29 credited once"); state.onRemove(level, pos, Blocks.AIR.defaultBlockState(), false);
            require(host.massStorageRemoval().takeDropsForRemoval(level.registryAccess(), false, pool::deposit).isEmpty() && pool.getQuantityInSlot(poolSlot) == 29, "surplus replay");
            require(pool.extractItem(poolSlot, 29, false).getCount() == 29, "test surplus recovery");
        } finally { close(actor); clear(level, pos); clear(level, pos.below()); }
        passed(B04DrawerMassLifecycleGameTests.class, "b04DrawerMassStandardSourceExplosionAndPortable");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_drawer_mass_lifecycle")
    public static void b04DrawerMassPhysicalUnloadRetainsIdentity(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new BlockPos(928000, 200, 928000); var chunk = new ChunkPos(base);
        TicketType<ChunkPos> ticket = TicketType.create("b04_drawer_mass_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); level.getChunk(chunk.x, chunk.z); var originalChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        var positions = new ArrayList<BlockPos>(); var old = new ArrayList<MachineBlockEntity>(); var stale = new ArrayList<IItemHandler>(); var expected = new ArrayList<CompoundTag>(); var covers = new ArrayList<CompoundTag>(); var entries = representatives();
        var actor = player(level, base); ChestMenu[] oldMenu = {null};
        cleanupWhenFinished(helper, () -> { close(actor); level.getChunk(chunk.x, chunk.z); positions.forEach(p -> clear(level, p)); if (retained[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false; });
        for (int i = 0; i < entries.size(); i++) {
            var pos = base.east(i % 6 * 2).south(i / 6 * 4); positions.add(pos); var host = place(level, pos, entries.get(i), i < 6 ? Direction.values()[i] : Direction.WEST);
            fill(host, "unload", i); host.attachments().install(AttachmentSide.EAST, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            expected.add(contentState(level, host)); covers.add(host.attachments().savePersistent()); old.add(host);
            var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(cap != null, "unload native cap"); stale.add(cap);
            if (i == 0) { openQuadrant(actor, pos, Direction.DOWN, .25, .25); require(actor.containerMenu instanceof ChestMenu, "old physical-unload menu"); oldMenu[0] = (ChestMenu) actor.containerMenu; }
        }
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        helper.startSequence().thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.stream().allMatch(MachineBlockEntity::isRemoved), "waiting physical Drawer/Standard chunk eviction"))
            .thenExecuteFor(30, () -> {
                require(!oldMenu[0].stillValid(actor), "physically unloaded menu remains valid");
                for (int i = 0; i < stale.size(); i++) require(stale.get(i).getStackInSlot(0).isEmpty() && stale.get(i).extractItem(drawer(entries.get(i)) ? 0 : 1, 64, false).isEmpty() && stale.get(i).insertItem(0, new ItemStack(Items.DIAMOND), false).getCount() == 1, "unloaded handler still owns content");
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale capability forced chunk load");
            }).thenExecute(() -> { level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z); })
            .thenWaitUntil(() -> {
                var fresh = level.getChunkSource().getChunkNow(chunk.x, chunk.z); require(fresh != null && fresh != originalChunk, "physical reload reused LevelChunk");
                for (int i = 0; i < positions.size(); i++) require(fresh.getBlockEntities().get(positions.get(i)) instanceof MachineBlockEntity host && host != old.get(i), "waiting distinct reloaded world host");
            }).thenExecute(() -> {
                for (int i = 0; i < positions.size(); i++) {
                    var host = (MachineBlockEntity) level.getBlockEntity(positions.get(i)); require(host.entry().id().equals(entries.get(i).id()) && host.facing() == (i < 6 ? Direction.values()[i] : Direction.WEST), "physical unload material/facing");
                    require(expected.get(i).equals(contentState(level, host)) && covers.get(i).equals(host.attachments().savePersistent()), "physical unload state/components/paid cover");
                    old.get(i).clearRemoved(); require(stale.get(i).extractItem(drawer(entries.get(i)) ? 0 : 1, 64, false).isEmpty(), "detached old host resurrected capability"); old.get(i).setRemoved();
                    require(level.getEntitiesOfClass(ItemEntity.class, new AABB(positions.get(i)).inflate(1)).isEmpty(), "physical unload fabricated drops");
                }
            }).thenExecute(() -> passed(B04DrawerMassLifecycleGameTests.class, "b04DrawerMassPhysicalUnloadRetainsIdentity")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_drawer_mass_lifecycle")
    public static void b04DrawerMassOld64InventoryAndEnderRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var mirror = player(level, pos);
        try {
            for (int i = 0; i < 2; i++) { var stack = item(i == 0 ? LEAD_DRAWER : LEAD_STANDARD).copyWithCount(64); actor.getInventory().setItem(i, stack.copy()); actor.getEnderChestInventory().setItem(i, stack.copy()); }
            var tag = actor.saveWithoutId(new CompoundTag()); mirror.load(tag);
            for (int i = 0; i < 2; i++) {
                var expected = item(i == 0 ? LEAD_DRAWER : LEAD_STANDARD).copyWithCount(64);
                require(ItemStack.matches(expected, mirror.getInventory().getItem(i)) && ItemStack.matches(expected, mirror.getEnderChestInventory().getItem(i)), "published64 trimmed by current player codec");
            }
            var host = loadHistoricalFrontCover(level, pos, place(level, pos, entry(true, "lead"), Direction.NORTH)); var coverState = host.attachments().savePersistent();
            var saved = host.saveWithFullMetadata(level.registryAccess()); var restored = (MachineBlockEntity) BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
            require(restored != null && coverState.equals(restored.attachments().savePersistent()), "historical paid front cover load/save lost value");
            actor.getInventory().clearContent(); actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); click(actor, pos, Direction.NORTH); click(actor, pos, Direction.NORTH); actor.closeContainer();
            require(actor.getInventory().countItem(Gt6Items.SHUTTER_COVER.get()) == 1, "old paid front cover recover-once");
        } finally { close(actor); close(mirror); clear(level, pos); }
        passed(B04DrawerMassLifecycleGameTests.class, "b04DrawerMassOld64InventoryAndEnderRecovery");
        helper.succeed();
    }
}
