// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import com.mojang.datafixers.DataFixer;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.nbt.NbtIo;

import org.gt6modern.neoforge.machine.EnderGarbageItemPool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04EnderGarbageRecoveryGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /**
     * Test1: cross-dimension identity sharing on the real running server.
     * Overworld and Nether must hand back the very same pool reference, and a
     * deposit made from the Overworld must be visible / extractable from the
     * Nether pool with the exact same component identity and quantity delta.
     */
    @GameTest(template = TEMPLATE)
    public void poolSharedAcrossDimensionsRoundTripsComponents(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel nether = overworld.getServer().getLevel(Level.NETHER);
        if (nether == null) {
            throw new GameTestAssertException("Nether level not loaded on test server");
        }

        EnderGarbageItemPool fromOverworld = EnderGarbageItemPool.get(overworld);
        EnderGarbageItemPool fromNether = EnderGarbageItemPool.get(nether);
        if (fromOverworld != fromNether) {
            throw new GameTestAssertException(
                    "Pool reference differs across dimensions: overworld=" + fromOverworld
                            + " nether=" + fromNether);
        }

        ItemStack fixture = new ItemStack(Items.DIAMOND);
        fixture.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("B04 pool fixture"));

        int before = totalQuantityFor(fromOverworld, fixture);
        int depositCount = 17;
        boolean deposited = fromOverworld.deposit(fixture, depositCount);
        if (!deposited) {
            throw new GameTestAssertException("deposit of fixture returned false");
        }
        if (fixture.getCount() != 1) {
            throw new GameTestAssertException(
                    "deposit mutated supplied stack count to " + fixture.getCount());
        }

        int afterDeposit = totalQuantityFor(fromNether, fixture);
        if (afterDeposit - before != depositCount) {
            throw new GameTestAssertException("quantity delta after deposit was "
                    + (afterDeposit - before) + " expected " + depositCount);
        }

        ItemStack extracted = extractExact(fromNether, fixture, depositCount);
        if (extracted.getCount() != depositCount) {
            throw new GameTestAssertException(
                    "extracted count " + extracted.getCount() + " expected " + depositCount);
        }
        if (!ItemStack.isSameItemSameComponents(extracted, fixture)) {
            throw new GameTestAssertException(
                    "extracted stack component identity differs from fixture");
        }

        int afterExtract = totalQuantityFor(fromOverworld, fixture);
        if (afterDeposit - afterExtract != depositCount) {
            throw new GameTestAssertException("quantity delta after extract was "
                    + (afterDeposit - afterExtract) + " expected " + depositCount);
        }

        helper.succeed();
    }

    /**
     * Test2: local serialization + official storage reopen round trip.
     * Writes a million-count custom-named element through the official
     * compressed NBT format, reloads it with a fresh DimensionDataStorage, and
     * verifies quantity, component identity and normalized template count.
     * This is a storage reopen, NOT a full JVM server restart.
     */
    @GameTest(template = TEMPLATE)
    public void poolSerializationSurvivesFreshStorageReopen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HolderLookup.Provider registries = level.registryAccess();
        DataFixer fixer = DataFixers.getDataFixer();

        ItemStack fixture = new ItemStack(Items.DIAMOND);
        fixture.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("B04 serialization fixture"));
        CompoundTag fixtureData = new CompoundTag();
        fixtureData.putString("b04", "serialization-payload");
        fixture.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(fixtureData));

        Path dir = null;
        try {
            dir = Files.createTempDirectory("gt6modern_b04_pool_");
            Path dotDat = dir.resolve(EnderGarbageItemPool.DATA_ID + ".dat");

            EnderGarbageItemPool source = new EnderGarbageItemPool();
            if (!source.deposit(fixture, 1_000_000)) {
                throw new GameTestAssertException("source deposit returned false");
            }

            CompoundTag root = new CompoundTag();
            root.put("data", source.save(new CompoundTag(), registries));
            NbtUtils.addCurrentDataVersion(root);
            NbtIo.writeCompressed(root, dotDat);

            DimensionDataStorage storage = new DimensionDataStorage(dir.toFile(), fixer, registries);
            EnderGarbageItemPool reopened = storage.computeIfAbsent(
                    new SavedData.Factory<>(EnderGarbageItemPool::new, EnderGarbageItemPool::load),
                    EnderGarbageItemPool.DATA_ID);

            int found = firstSlotFor(reopened, fixture);
            if (found < 0) {
                throw new GameTestAssertException("reopened pool has no fixture entry");
            }
            if (reopened.getQuantityInSlot(found) != 1_000_000) {
                throw new GameTestAssertException("reopened quantity "
                        + reopened.getQuantityInSlot(found) + " expected 1000000");
            }
            ItemStack slotStack = reopened.getStackInSlot(found);
            if (slotStack.getCount() != 64) {
                throw new GameTestAssertException("reopened handler display count "
                        + slotStack.getCount() + " expected 64");
            }
            if (!ItemStack.isSameItemSameComponents(slotStack, fixture)) {
                throw new GameTestAssertException(
                        "reopened stack component identity differs from fixture");
            }
            ItemStack persistedStack = persistedTemplateFor(root, fixture);
            if (persistedStack.getCount() != 1) {
                throw new GameTestAssertException("reopened persisted template count "
                        + persistedStack.getCount() + " expected 1");
            }
            if (!ItemStack.isSameItemSameComponents(persistedStack, fixture)) {
                throw new GameTestAssertException(
                        "reopened persisted component identity differs from fixture");
            }

            ItemStack simulated = reopened.extractItem(found, 64, true);
            if (simulated.getCount() != 64) {
                throw new GameTestAssertException(
                        "simulated extract count " + simulated.getCount() + " expected 64");
            }
            if (reopened.getQuantityInSlot(found) != 1_000_000) {
                throw new GameTestAssertException("simulated extract mutated quantity to "
                        + reopened.getQuantityInSlot(found));
            }

            ItemStack real = reopened.extractItem(found, 64, false);
            if (real.getCount() != 64) {
                throw new GameTestAssertException(
                        "real extract count " + real.getCount() + " expected 64");
            }
            if (reopened.getQuantityInSlot(found) != 1_000_000 - 64) {
                throw new GameTestAssertException("quantity after real extract "
                        + reopened.getQuantityInSlot(found) + " expected 999936");
            }

            CompoundTag root2 = new CompoundTag();
            root2.put("data", reopened.save(new CompoundTag(), registries));
            NbtUtils.addCurrentDataVersion(root2);
            NbtIo.writeCompressed(root2, dotDat);

            DimensionDataStorage storage2 = new DimensionDataStorage(dir.toFile(), fixer, registries);
            EnderGarbageItemPool reopened2 = storage2.computeIfAbsent(
                    new SavedData.Factory<>(EnderGarbageItemPool::new, EnderGarbageItemPool::load),
                    EnderGarbageItemPool.DATA_ID);

            int found2 = firstSlotFor(reopened2, fixture);
            if (found2 < 0) {
                throw new GameTestAssertException("second reopen has no fixture entry");
            }
            if (reopened2.getQuantityInSlot(found2) != 999_936) {
                throw new GameTestAssertException("second reopen quantity "
                        + reopened2.getQuantityInSlot(found2) + " expected 999936");
            }
            ItemStack slot2 = reopened2.getStackInSlot(found2);
            if (slot2.getCount() != 64) {
                throw new GameTestAssertException("second reopen handler display count "
                        + slot2.getCount() + " expected 64");
            }
            if (!ItemStack.isSameItemSameComponents(slot2, fixture)) {
                throw new GameTestAssertException(
                        "second reopen component identity differs from fixture");
            }
            ItemStack persisted2 = persistedTemplateFor(root2, fixture);
            if (persisted2.getCount() != 1) {
                throw new GameTestAssertException("second reopen persisted template count "
                        + persisted2.getCount() + " expected 1");
            }
            if (!ItemStack.isSameItemSameComponents(persisted2, fixture)) {
                throw new GameTestAssertException(
                        "second reopen persisted component identity differs from fixture");
            }
        } catch (IOException e) {
            throw new AssertionError("pool serialization IO failure", e);
        } finally {
            if (dir != null) {
                deleteRecursively(dir);
            }
        }

        helper.succeed();
    }

    private static int totalQuantityFor(EnderGarbageItemPool pool, ItemStack probe) {
        long total = 0L;
        for (int i = 0; i < pool.getSlots(); i++) {
            ItemStack slotStack = pool.getStackInSlot(i);
            if (!slotStack.isEmpty() && ItemStack.isSameItemSameComponents(slotStack, probe)) {
                total += pool.getQuantityInSlot(i);
            }
        }
        return total >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
    }

    private static ItemStack persistedTemplateFor(CompoundTag root, ItemStack probe) {
        CompoundTag data = root.getCompound("data");
        net.minecraft.nbt.ListTag entries = data.getList("entries", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            var parsed = ItemStack.parse(net.minecraft.core.RegistryAccess.EMPTY, entry.getCompound("item"));
            if (parsed.isPresent() && ItemStack.isSameItemSameComponents(parsed.get(), probe)) {
                return parsed.get();
            }
        }
        throw new GameTestAssertException("persisted root has no fixture entry");
    }

    private static int firstSlotFor(EnderGarbageItemPool pool, ItemStack probe) {
        for (int i = 0; i < pool.getSlots(); i++) {
            ItemStack slotStack = pool.getStackInSlot(i);
            if (!slotStack.isEmpty() && ItemStack.isSameItemSameComponents(slotStack, probe)) {
                return i;
            }
        }
        return -1;
    }

    private static ItemStack extractExact(EnderGarbageItemPool pool, ItemStack probe, int amount) {
        int slot = firstSlotFor(pool, probe);
        if (slot < 0) {
            throw new GameTestAssertException("no pool slot matches probe for extract");
        }
        return pool.extractItem(slot, amount, false);
    }

    private static void deleteRecursively(Path root) {
        try {
            if (!Files.exists(root)) {
                return;
            }
            Files.walk(root)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // best-effort cleanup of created temporary directory only
                        }
                    });
        } catch (IOException ignored) {
            // best-effort cleanup of created temporary directory only
        }
    }
    private void placeFilteredDump(GameTestHelper helper, net.minecraft.core.BlockPos rel, String itemId) {
        net.minecraft.core.BlockPos abs = helper.absolutePos(rel);
        net.minecraft.world.level.block.entity.BlockEntity be = helper.getLevel().getBlockEntity(abs);
        if (!(be instanceof org.gt6modern.neoforge.machine.MachineBlockEntity host)) {
            throw new GameTestAssertException("expected MachineBlockEntity at " + rel);
        }
        host.attachments().install(
            org.gt6modern.core.attachment.AttachmentSide.DOWN,
            org.gt6modern.neoforge.attachment.Gt6Attachments.ITEM_FILTER.interact(
                org.gt6modern.core.attachment.AttachmentSide.DOWN,
                org.gt6modern.neoforge.attachment.Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                org.gt6modern.core.attachment.AttachmentInteraction.configure(
                    org.gt6modern.core.registry.NamespacedId.parse(itemId), 0, 0, false)).attachment());
    }
    @GameTest(template = TEMPLATE)
    public void enderGarbageDumpLifecycle(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos rel = new net.minecraft.core.BlockPos(2, 3, 2);
        net.minecraft.core.BlockPos abs = helper.absolutePos(rel);

        // Build dump host at rel(2,3,2), chest below.
        net.minecraft.world.level.block.Block dumpBlock =
            org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
                .get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/32710")).get();
        helper.setBlock(rel, dumpBlock.defaultBlockState());
        if (!(level.getBlockEntity(abs) instanceof org.gt6modern.neoforge.machine.MachineBlockEntity host)) {
            throw new GameTestAssertException("expected MachineBlockEntity dump host");
        }

        net.minecraft.world.level.block.Block chestBlock = net.minecraft.world.level.block.Blocks.CHEST;
        net.minecraft.core.BlockPos chestRel = new net.minecraft.core.BlockPos(2, 2, 2);
        net.minecraft.core.BlockPos chestAbs = helper.absolutePos(chestRel);
        helper.setBlock(chestRel, chestBlock.defaultBlockState());

        // Install DOWN filter = minecraft:dirt to block fixture.
        placeFilteredDump(helper, rel, "minecraft:dirt");

        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        if (pool == null) {
            throw new GameTestAssertException("null enderGarbageDump pool");
        }

        ItemStack ownedFixture = null;
        Throwable primaryFailure = null;
        try {
            // The real DOWN filter matches item id, not components. A unique name
            // alone cannot isolate this test from earlier entries in the shared pool.
            ItemStack fixture = unusedDumpFixture(pool);
            fixture.set(DataComponents.CUSTOM_NAME, Component.literal("dump-cap-fixture"));
            CompoundTag owned = new CompoundTag();
            owned.putString("test", "enderGarbageDumpLifecycle");
            owned.putLong("position", abs.asLong());
            fixture.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(owned));
            ownedFixture = fixture;
            String fixtureId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(fixture.getItem()).toString();
            // This entire test is synchronous on the server thread: selection,
            // deposit and manual ticks cannot interleave with another GameTest.
            int beforeQuantity = totalQuantityFor(pool, fixture);

            // Deposit 130 fixture into world pool.
            if (!pool.deposit(fixture, 130)) throw new GameTestAssertException("fixture deposit refused: " + fixtureId);
            // World UP capability: non-null, must reject fixture insert.
            net.neoforged.neoforge.items.IItemHandler upCap =
                level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, abs, net.minecraft.core.Direction.UP);
            if (upCap == null) {
                throw new GameTestAssertException("null UP ItemHandler capability");
            }
            ItemStack insertProbe = fixture.copyWithCount(1);
            ItemStack insertRemainder = upCap.insertItem(0, insertProbe, false);
            if (insertRemainder.getCount() != 1 || !ItemStack.isSameItemSameComponents(insertRemainder, fixture)) {
                throw new GameTestAssertException("UP cap accepted filtered fixture insert");
            }

            // Manual host ticks blocked by dirt filter => pool delta130, chest 0.
            host.serverTick(level, abs, host.getBlockState(), host);
            host.serverTick(level, abs, host.getBlockState(), host);
            if (totalQuantityFor(pool, fixture) != beforeQuantity + 130) {
                throw new GameTestAssertException("blocked tick changed pool quantity");
            }
            if (chestCount(level, chestAbs, fixture) != 0) {
                throw new GameTestAssertException("blocked tick inserted into chest");
            }

            // A dirt whitelist may legally move pre-existing shared dirt. Return
            // those exact stacks before reusing the chest; never erase other entries.
            returnChestContentsToPool(level, chestAbs, pool);
            // Switch DOWN filter to the isolated real item: one tick ->64, pool+66.
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
            placeFilteredDump(helper, rel, fixtureId);
            host.serverTick(level, abs, host.getBlockState(), host);
            if (chestCount(level, chestAbs, fixture) != 64) {
                throw new GameTestAssertException("expected 64 fixture in chest item=" + fixtureId
                        + " actual=" + chestCount(level, chestAbs, fixture)
                        + " poolBefore=" + beforeQuantity + " poolNow=" + totalQuantityFor(pool, fixture)
                        + " contents=" + chestContents(level, chestAbs));
            }
            if (totalQuantityFor(pool, fixture) != beforeQuantity + 66) {
                throw new GameTestAssertException("expected pool baseline+66 after one tick");
            }

            // Fill chest with 27 full incompatible dirt slots, tick => pool unchanged, no air item entity.
            net.minecraft.world.Container chest = (net.minecraft.world.Container) level.getBlockEntity(chestAbs);
            ItemStack dirtFull = new ItemStack(Items.DIRT, 64);
            for (int i = 0; i < chest.getContainerSize(); i++) {
                chest.setItem(i, dirtFull.copy());
            }
            int poolBeforeFull = totalQuantityFor(pool, fixture);
            host.serverTick(level, abs, host.getBlockState(), host);
            if (totalQuantityFor(pool, fixture) != poolBeforeFull) {
                throw new GameTestAssertException("full chest changed pool quantity");
            }
            if (!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(chestAbs).inflate(1),
                    e -> ItemStack.isSameItemSameComponents(e.getItem(), fixture)).isEmpty()) {
                throw new GameTestAssertException("fixture item entity spawned");
            }

            // Use source pool slot firstSlotFor.
            int slot = firstSlotFor(pool, fixture);
            if (slot < 0) {
                throw new GameTestAssertException("fixture slot not found in pool");
            }

            // Cached UP cap: host onChunkUnloaded must extract empty.
            net.neoforged.neoforge.items.IItemHandler cached = upCap;
            host.onChunkUnloaded();
            ItemStack staleExtract = cached.extractItem(slot, 1, false);
            if (!staleExtract.isEmpty()) {
                throw new GameTestAssertException("cached cap extracted after unload");
            }

            // Reload host cache.
            host.clearRemoved();
            host.onLoad();

            // Same cache may now extract 1 -> same fixture, pool baseline+65.
            ItemStack extracted = cached.extractItem(slot, 1, false);
            if (extracted.isEmpty() || !ItemStack.isSameItemSameComponents(extracted, fixture)) {
                throw new GameTestAssertException("reload extract mismatch");
            }
            if (totalQuantityFor(pool, fixture) != beforeQuantity + 65) {
                throw new GameTestAssertException("expected pool baseline+65 after reload extract");
            }

            // Remove host DOWN cover before destroying so the fixture does not drop a cover item.
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
            // Dispose host.
            level.destroyBlock(abs, true);
            if (totalQuantityFor(pool, fixture) != beforeQuantity + 65) {
                throw new GameTestAssertException("pool quantity changed on dispose");
            }
            if (!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(abs).inflate(2),
                    e -> e.getItem().is(dumpBlock.asItem())).isEmpty()) {
                throw new GameTestAssertException("dump carrier item spawned on dispose");
            }
            ItemStack afterDispose = cached.extractItem(slot, 1, false);
            if (!afterDispose.isEmpty()) {
                throw new GameTestAssertException("old cached cap extracted after dispose");
            }

            // Clear created chest and its location to air.
            chest.clearContent();
            level.setBlockAndUpdate(chestAbs, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());

            helper.succeed();
        } catch (RuntimeException | Error failure) {
            primaryFailure = failure;
            throw failure;
        } finally {
            try {
                // Stop only this fixture's owner before reclaiming its tagged pool data.
                if (level.getBlockEntity(abs) == host) host.onChunkUnloaded();
                for (int i = 0; ownedFixture != null && i < pool.getSlots(); i++) {
                    if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(i), ownedFixture)) {
                        while (pool.getQuantityInSlot(i) > 0) {
                            if (pool.extractItem(i, Integer.MAX_VALUE, false).isEmpty())
                                throw new GameTestAssertException("owned fixture cleanup made no progress at slot " + i);
                        }
                    }
                }
            } catch (RuntimeException | Error cleanupFailure) {
                if (primaryFailure != null) primaryFailure.addSuppressed(cleanupFailure);
                else throw cleanupFailure;
            }
        }
    }

    private static ItemStack unusedDumpFixture(EnderGarbageItemPool pool) {
        for (var item : List.of(Items.STONE, Items.COBBLESTONE, Items.GRANITE, Items.DIORITE,
                Items.ANDESITE, Items.POLISHED_GRANITE, Items.POLISHED_DIORITE, Items.POLISHED_ANDESITE,
                Items.BRICKS, Items.STONE_BRICKS, Items.END_STONE, Items.END_STONE_BRICKS)) {
            boolean present = false;
            for (int i = 0; i < pool.getSlots(); i++) {
                if (pool.getQuantityInSlot(i) > 0 && pool.getStackInSlot(i).is(item)) { present = true; break; }
            }
            if (!present) return new ItemStack(item);
        }
        throw new GameTestAssertException("all twelve ordinary max64 fixture item ids already occur in shared pool");
    }

    private static void returnChestContentsToPool(ServerLevel level, BlockPos pos, EnderGarbageItemPool pool) {
        Container chest = (Container) level.getBlockEntity(pos);
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) {
                int count = stack.getCount();
                if (pool.depositAccepted(stack, count, true) != count)
                    throw new GameTestAssertException("cannot fully restore shared item; chest retained at slot " + i);
                int accepted = pool.depositAccepted(stack, count, false);
                if (accepted != count) {
                    // Retain the uncredited remainder if the checked contract changes.
                    if (accepted > 0) chest.setItem(i, stack.copyWithCount(count - accepted));
                    throw new GameTestAssertException("partial shared-item restore slot=" + i
                            + " offered=" + count + " accepted=" + accepted);
                }
                chest.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static String chestContents(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Container chest)) return "missing chest at " + pos;
        var contents = new java.util.ArrayList<String>();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) contents.add(i + "=" + stack + " components=" + stack.getComponents());
        }
        return contents.toString();
    }

    private int chestCount(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos abs, ItemStack fixture) {
        if (!(level.getBlockEntity(abs) instanceof net.minecraft.world.Container container)) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, fixture)) {
                total += s.getCount();
            }
        }
        return total;
    }
    @GameTest(template = TEMPLATE)
    public void max1Air64VersusInventory1MassTarget(GameTestHelper helper) {
        net.minecraft.resources.ResourceLocation dumpId = net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/32710");
        net.minecraft.resources.ResourceLocation boxId = net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/6996");

        net.minecraft.world.level.block.Block dump = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(dumpId).get();
        net.minecraft.world.level.block.Block box = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(boxId).get();

        net.minecraft.core.BlockPos rel = new net.minecraft.core.BlockPos(2, 3, 2);
        helper.setBlock(rel, dump);
        helper.setBlock(rel.below(), net.minecraft.world.level.block.Blocks.AIR);

        org.gt6modern.neoforge.machine.MachineBlockEntity be =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) helper.getBlockEntity(rel);
        if (be == null) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("registered Dump block entity missing at (2,3,2)");
        }

        net.minecraft.world.item.ItemStack fixture = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        fixture.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("dump-air-pickaxe"));
        if (fixture.getMaxStackSize() != 1) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("fixture nativeMax expected 1 but was " + fixture.getMaxStackSize());
        }

        placeFilteredDump(helper, rel, "minecraft:iron_pickaxe");

        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        org.gt6modern.neoforge.machine.EnderGarbageItemPool pool = org.gt6modern.neoforge.machine.EnderGarbageItemPool.get(level);
        long baseline = totalQuantityFor(pool, fixture);

        pool.deposit(fixture, 130);

        net.minecraft.core.BlockPos abs = helper.absolutePos(rel);
        net.neoforged.neoforge.items.IItemHandler cap = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, abs, net.minecraft.core.Direction.UP);
        if (cap == null) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("UP item capability missing");
        }

        int slot = firstSlotFor(pool, fixture);
        net.minecraft.world.item.ItemStack extracted = cap.extractItem(slot, 64, true);
        if (extracted.getCount() != 1) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("simulated UP extract expected 1 got " + extracted.getCount());
        }
        if (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(extracted, fixture)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("simulated UP extract identity mismatch");
        }
        if (totalQuantityFor(pool, fixture) != baseline + 130) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("pool changed during simulated extract");
        }

        be.serverTick(level, abs, be.getBlockState(), be);

        net.minecraft.world.phys.AABB belowAabb = new net.minecraft.world.phys.AABB(abs.below()).inflate(0.5);
        java.util.List<net.minecraft.world.entity.item.ItemEntity> below =
                helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, belowAabb);
        below.removeIf(e -> !net.minecraft.world.item.ItemStack.isSameItemSameComponents(e.getItem(), fixture));
        if (below.size() != 1) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("expected exactly one item entity below, got " + below.size());
        }
        net.minecraft.world.entity.item.ItemEntity dropped = below.get(0);
        if (dropped.getItem().getCount() != 64) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("dropped count expected 64 got " + dropped.getItem().getCount());
        }
        if (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(dropped.getItem(), fixture)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("dropped identity mismatch");
        }
        if (totalQuantityFor(pool, fixture) != baseline + 66) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("pool expected baseline+66 got " + totalQuantityFor(pool, fixture));
        }
        dropped.discard();

        net.minecraft.core.BlockPos relBox = new net.minecraft.core.BlockPos(2, 2, 2);
        helper.setBlock(relBox, box);
        org.gt6modern.neoforge.machine.MachineBlockEntity boxBe =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) helper.getBlockEntity(relBox);
        if (boxBe == null || boxBe.massStorage() == null) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Mass Box massStorage missing");
        }
        be.serverTick(level, abs, be.getBlockState(), be);
        if (boxBe.massStorage().wholeCount() != 1) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Mass wholeCount expected 1 got " + boxBe.massStorage().wholeCount());
        }
        if (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(boxBe.massStorage().filterStack(), fixture)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Mass filterStack identity mismatch");
        }
        if (totalQuantityFor(pool, fixture) != baseline + 65) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("pool expected baseline+65 got " + totalQuantityFor(pool, fixture));
        }
        net.minecraft.world.phys.AABB boxBelowAabb = belowAabb.inflate(0.5);
        java.util.List<net.minecraft.world.entity.item.ItemEntity> leftover =
                helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, boxBelowAabb);
        leftover.removeIf(e -> !net.minecraft.world.item.ItemStack.isSameItemSameComponents(e.getItem(), fixture));
        if (!leftover.isEmpty()) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("unexpected leftover item entity below, got " + leftover.size());
        }
        // Remove BE DOWN cover and extract known-owned item from its mass storage.
        be.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
        boxBe.massStorage().extract(1, false);
        // Clear own block and the block below to air.
        level.setBlockAndUpdate(abs, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());

        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = TEMPLATE)
    public void entityJoinEventCancelAndDumpCachedCapReentry(net.minecraft.gametest.framework.GameTestHelper helper) {
        net.minecraft.core.BlockPos firstAbs = helper.absolutePos(new net.minecraft.core.BlockPos(2, 3, 2));
        net.minecraft.core.BlockPos secondAbs = helper.absolutePos(new net.minecraft.core.BlockPos(5, 3, 2));
        net.minecraft.core.Direction up = net.minecraft.core.Direction.UP;
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.world.item.ItemStack emerald = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD);
        net.minecraft.world.item.ItemStack fixture = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD);
        fixture.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("dump-reentry"));

        level.setBlockAndUpdate(firstAbs.below(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(secondAbs.below(), Blocks.STONE.defaultBlockState());
        net.minecraft.world.level.block.Block dumpBlock =
                org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/32710")).get();
        level.setBlockAndUpdate(firstAbs, dumpBlock.defaultBlockState());
        level.setBlockAndUpdate(secondAbs, dumpBlock.defaultBlockState());
        org.gt6modern.neoforge.machine.MachineBlockEntity firstHost =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) level.getBlockEntity(firstAbs);
        org.gt6modern.neoforge.machine.MachineBlockEntity secondHost =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) level.getBlockEntity(secondAbs);
        placeFilteredDump(helper, new net.minecraft.core.BlockPos(2, 3, 2), "minecraft:emerald");

        org.gt6modern.neoforge.machine.EnderGarbageItemPool pool = org.gt6modern.neoforge.machine.EnderGarbageItemPool.get(level);
        long baseline = totalQuantityFor(pool, fixture);
        pool.deposit(fixture, 130);

        net.neoforged.neoforge.items.IItemHandler cachedSecond = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, secondAbs, up);
        if (cachedSecond == null) {
            throw new AssertionError("cachedSecond capability is null");
        }
        int slot = firstSlotFor(pool, fixture);
        if (slot < 0) {
            throw new AssertionError("slot not found");
        }

        final int[] calls = {0};
        final boolean[] cancel = {true};
        Probe probe = new Probe(calls, cancel, cachedSecond, slot, fixture, level);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(probe);
        try {
            firstHost.serverTick(level, firstAbs, firstHost.getBlockState(), firstHost);
            if (totalQuantityFor(pool, fixture) != baseline + 130) {
                throw new AssertionError("pool changed on cancelled join: " + totalQuantityFor(pool, fixture));
            }
            if (calls[0] != 1) {
                throw new AssertionError("calls=" + calls[0]);
            }
            net.minecraft.world.phys.AABB scope = new net.minecraft.world.phys.AABB(firstAbs.below()).inflate(0.5);
            java.util.List<net.minecraft.world.entity.Entity> matching =
                    level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, scope,
                            e -> e instanceof net.minecraft.world.entity.item.ItemEntity ie
                                    && net.minecraft.world.item.ItemStack.isSameItemSameComponents(ie.getItem(), fixture));
            if (!matching.isEmpty()) {
                throw new AssertionError("matching entities=" + matching.size());
            }

            cancel[0] = false;
            firstHost.serverTick(level, firstAbs, firstHost.getBlockState(), firstHost);
            if (calls[0] != 2) {
                throw new AssertionError("calls=" + calls[0]);
            }
            matching = level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, scope,
                    e -> e instanceof net.minecraft.world.entity.item.ItemEntity ie
                            && net.minecraft.world.item.ItemStack.isSameItemSameComponents(ie.getItem(), fixture));
            if (matching.size() != 1) {
                throw new AssertionError("matching entities=" + matching.size());
            }
            net.minecraft.world.entity.item.ItemEntity joined =
                    (net.minecraft.world.entity.item.ItemEntity) matching.get(0);
            if (joined.getItem().getCount() != 64) {
                throw new AssertionError("joined count=" + joined.getItem().getCount());
            }
            if (totalQuantityFor(pool, fixture) != baseline + 66) {
                throw new AssertionError("pool after join=" + totalQuantityFor(pool, fixture));
            }

            net.minecraft.world.item.ItemStack outside = cachedSecond.extractItem(slot, 1, false);
            if (outside.getCount() != 1
                    || !net.minecraft.world.item.ItemStack.isSameItemSameComponents(outside, fixture)) {
                throw new AssertionError("outside extract failed");
            }
            if (totalQuantityFor(pool, fixture) != baseline + 65) {
                throw new AssertionError("pool after outside extract=" + totalQuantityFor(pool, fixture));
            }
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(probe);
            net.minecraft.world.phys.AABB cleanupScope = new net.minecraft.world.phys.AABB(firstAbs.below()).inflate(0.5);
            for (net.minecraft.world.entity.Entity entity : java.util.List.copyOf(level.getEntitiesOfClass(
                    net.minecraft.world.entity.Entity.class, cleanupScope,
                    e -> e instanceof net.minecraft.world.entity.item.ItemEntity ie
                            && net.minecraft.world.item.ItemStack.isSameItemSameComponents(ie.getItem(), fixture)))) {
                entity.discard();
            }
            if (firstHost != null) {
                firstHost.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
            }
            level.setBlockAndUpdate(firstAbs, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(secondAbs, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(secondAbs.below(), Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    public static final class Probe {
        private final int[] calls;
        private final boolean[] cancel;
        private final net.neoforged.neoforge.items.IItemHandler cachedSecond;
        private final int slot;
        private final net.minecraft.world.item.ItemStack fixture;
        private final net.minecraft.server.level.ServerLevel level;

        Probe(int[] calls, boolean[] cancel, net.neoforged.neoforge.items.IItemHandler cachedSecond,
              int slot, net.minecraft.world.item.ItemStack fixture, net.minecraft.server.level.ServerLevel level) {
            this.calls = calls;
            this.cancel = cancel;
            this.cachedSecond = cachedSecond;
            this.slot = slot;
            this.fixture = fixture;
            this.level = level;
        }

        @net.neoforged.bus.api.SubscribeEvent
        public void onEvent(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
            if (event.getLevel() != level) {
                return;
            }
            if (!(event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity ie)) {
                return;
            }
            if (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(ie.getItem(), fixture)) {
                return;
            }
            calls[0]++;
            net.minecraft.world.item.ItemStack callback = cachedSecond.extractItem(slot, 64, false);
            if (!callback.isEmpty()) {
                throw new AssertionError("cached cap extract during callback not EMPTY: " + callback);
            }
            if (cancel[0]) {
                event.setCanceled(true);
            }
        }
    }

    @GameTest(template = TEMPLATE)
    public void dumpNoOutputTargetGuards(GameTestHelper helper) {
        BlockPos relHost = new BlockPos(2, 3, 2);
        BlockPos relBelow = relHost.below();
        BlockPos relSupport = relBelow.below();
        BlockPos absHost = helper.absolutePos(relHost);
        BlockPos absBelow = helper.absolutePos(relBelow);
        ServerLevel level = helper.getLevel();

        String dumpId = "gt6modern:machine/storage_item/32710";
        ResourceLocation dumpRl = ResourceLocation.parse(dumpId);
        Block dumpBlock = Gt6Blocks.machineBlocks().get(dumpRl).get();
        String binId = "gt6modern:machine/storage_item/32709";
        ResourceLocation binRl = ResourceLocation.parse(binId);
        Block binBlock = Gt6Blocks.machineBlocks().get(binRl).get();

        String fixture = "dump-guards";
        boolean assertionsPassed = false;
        boolean hostPlaced = false;
        try {
            helper.setBlock(relSupport, Blocks.STONE);
            helper.setBlock(relHost, dumpBlock);
            hostPlaced = true;

            MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(absHost);
            if (host == null) {
                throw new GameTestAssertException("missing dump host at " + absHost);
            }

            ItemStack fixtureStack = new ItemStack(Items.LAPIS_LAZULI, 32);
            fixtureStack.set(DataComponents.CUSTOM_NAME, Component.literal(fixture));

            EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
            int poolBaseline = totalQuantityFor(pool, fixtureStack);
            pool.deposit(fixtureStack.copy(), 32);

            placeFilteredDump(helper, relHost, "minecraft:lapis_lazuli");

            Block[] guards = {Blocks.STONE, Blocks.RAIL, Blocks.FIRE, Blocks.LAVA, binBlock};
            for (Block guard : guards) {
                level.setBlockAndUpdate(absBelow, guard.defaultBlockState());
                host.serverTick(level, absHost, host.getBlockState(), host);

                if (guard == binBlock) {
                    BlockEntity below = level.getBlockEntity(absBelow);
                    if (!(below instanceof MachineBlockEntity)
                            || !((MachineBlockEntity) below).getBlockState().is(binBlock)) {
                        throw new GameTestAssertException(
                                "bin guard below host not a MachineBlockEntity entry leg 32709");
                    }
                }

                int qty = totalQuantityFor(pool, fixtureStack);
                if (qty != poolBaseline + 32) {
                    throw new GameTestAssertException(
                            "guard " + guard + " released output: expected " + (poolBaseline + 32) + " got " + qty);
                }
                List<ItemEntity> guardEntities = level.getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(absBelow).inflate(0.5),
                        e -> ItemStack.isSameItemSameComponents(e.getItem(), fixtureStack));
                if (!guardEntities.isEmpty()) {
                    throw new GameTestAssertException(
                            "guard " + guard + " spawned " + guardEntities.size() + " fixture entities near host");
                }
            }

            level.setBlockAndUpdate(absBelow, Blocks.AIR.defaultBlockState());
            host.serverTick(level, absHost, host.getBlockState(), host);

            List<ItemEntity> matches = level.getEntitiesOfClass(
                    ItemEntity.class,
                    new AABB(absBelow).inflate(0.5),
                    e -> ItemStack.isSameItemSameComponents(e.getItem(), fixtureStack));
            if (matches.size() != 1) {
                throw new GameTestAssertException(
                        "expected exactly 1 recovered fixture entity, got " + matches.size());
            }
            ItemEntity recovered = matches.get(0);
            if (recovered.getItem().getCount() != 32) {
                throw new GameTestAssertException(
                        "recovered fixture count expected 32 got " + recovered.getItem().getCount());
            }
            String recoveredName = recovered.getItem().get(DataComponents.CUSTOM_NAME) == null
                    ? null
                    : recovered.getItem().get(DataComponents.CUSTOM_NAME).getString();
            if (recoveredName == null || !recoveredName.equals(fixture)) {
                throw new GameTestAssertException("recovered fixture name mismatch: " + recoveredName);
            }
            int afterRecovery = totalQuantityFor(pool, fixtureStack);
            if (afterRecovery != poolBaseline) {
                throw new GameTestAssertException(
                        "pool not restored after recovery: expected " + poolBaseline + " got " + afterRecovery);
            }

            BlockEntity below = level.getBlockEntity(absBelow);
            if (below != null) {
                throw new GameTestAssertException("guard block below host should be AIR after recovery");
            }

            assertionsPassed = true;
        } finally {
            ItemStack cleanupFixture = new ItemStack(Items.LAPIS_LAZULI, 1);
            cleanupFixture.set(DataComponents.CUSTOM_NAME, Component.literal(fixture));
            List<ItemEntity> owned = level.getEntitiesOfClass(
                    ItemEntity.class,
                    new AABB(absBelow).inflate(0.5),
                    e -> ItemStack.isSameItemSameComponents(e.getItem(), cleanupFixture));
            for (ItemEntity e : owned) {
                e.discard();
            }
            if (hostPlaced) {
                BlockEntity belowBound = level.getBlockEntity(absBelow);
                if (belowBound != null) {
                    level.setBlockAndUpdate(absBelow, Blocks.AIR.defaultBlockState());
                }
            }
            if (level.getBlockEntity(absHost) instanceof org.gt6modern.neoforge.machine.MachineBlockEntity be) {
                be.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
            }

            level.setBlockAndUpdate(absHost, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(absBelow, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(helper.absolutePos(relSupport), Blocks.AIR.defaultBlockState());
        }

        if (assertionsPassed) {
            helper.succeed();
        }
    }

@GameTest(template = TEMPLATE)
public void massMillionRemovalGarbagePoolDumpChestRecovery(GameTestHelper helper) {
    BlockPos massRel = new BlockPos(2, 3, 2);
    BlockPos dumpRel = new BlockPos(5, 3, 2);
    BlockPos chestRel = new BlockPos(5, 2, 2);
    ResourceLocation massId = ResourceLocation.parse("gt6modern:machine/storage_item/6000186");
    ResourceLocation dumpId = ResourceLocation.parse("gt6modern:machine/storage_item/32710");
    String fixtureName = "dump-million";
    ItemStack fixture = new ItemStack(Items.GOLD_INGOT);
    fixture.set(DataComponents.CUSTOM_NAME, Component.literal(fixtureName));
    ItemStack probe = fixture.copy();

    MachineBlockEntity host = null;
    net.neoforged.neoforge.items.IItemHandler cachedMassCap = null;
    java.util.List<ItemEntity> owned = new java.util.ArrayList<>();
    long baseline = -1L;
    ServerLevel level = helper.getLevel();
    boolean filterInstalled = false;
    try {
        helper.setBlock(massRel, Gt6Blocks.machineBlocks().get(massId).get());
        helper.setBlock(dumpRel, Gt6Blocks.machineBlocks().get(dumpId).get());
        helper.setBlock(chestRel, Blocks.CHEST);
        placeFilteredDump(helper, dumpRel, "minecraft:gold_ingot");
        filterInstalled = true;

        BlockPos massAbs = helper.absolutePos(massRel);
        BlockPos dumpAbs = helper.absolutePos(dumpRel);
        BlockPos chestAbs = helper.absolutePos(chestRel);

        MachineBlockEntity mass = (MachineBlockEntity) level.getBlockEntity(massAbs);
        MachineBlockEntity dump = (MachineBlockEntity) level.getBlockEntity(dumpAbs);
        host = dump;

        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        baseline = totalQuantityFor(pool, probe);
        long poolAt = baseline;

        mass.massStorage().insert(fixture, false);
        CompoundTag tag = mass.massStorage().save(level.registryAccess());
        tag.putInt("whole", 1000000);
        mass.massStorage().load(tag, level.registryAccess());
        helper.assertTrue(mass.massStorage().wholeCount() == 1000000, "mass whole");

        cachedMassCap = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, massAbs, Direction.UP);
        helper.assertTrue(cachedMassCap != null, "mass cap cached");
        helper.assertTrue(!cachedMassCap.extractItem(1, 64, true).isEmpty(), "mass cap has content");

        level.destroyBlock(massAbs, true);

        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(massAbs).inflate(1), e -> ItemStack.isSameItemSameComponents(e.getItem(), probe));
        owned.addAll(dropped);
        int stackCount = 0;
        int totalCount = 0;
        for (ItemEntity e : dropped) {
            ItemStack s = e.getItem();
            helper.assertTrue(ItemStack.isSameItemSameComponents(s, probe), "identity");
            helper.assertTrue(s.getCount() == 64, "stack 64");
            stackCount++;
            totalCount += s.getCount();
        }
        helper.assertTrue(stackCount == 512, "512 stacks");
        helper.assertTrue(totalCount == 32768, "32768 total");
        helper.assertTrue(totalQuantityFor(pool, probe) - baseline == 967232, "pool after removal");

        level.destroyBlock(massAbs, true);
        helper.assertTrue(totalQuantityFor(pool, probe) - baseline == 967232, "no extra pool on repeat");
        List<ItemEntity> dropped2 = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(massAbs).inflate(1), e -> ItemStack.isSameItemSameComponents(e.getItem(), probe));
        helper.assertTrue(dropped2.size() == 512, "still 512 stacks");
        int totalCount2 = 0;
        for (ItemEntity e : dropped2) {
            totalCount2 += e.getItem().getCount();
        }
        helper.assertTrue(totalCount2 == 32768, "still 32768 total");
        ItemStack stale = cachedMassCap.extractItem(1, 64, false);
        helper.assertTrue(stale.isEmpty(), "stale mass cap empty");

        dump.serverTick(level, dumpAbs, dump.getBlockState(), dump);

        Container chest = (Container) level.getBlockEntity(chestAbs);
        int recovered = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack s = chest.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, probe)) {
                recovered += s.getCount();
            }
        }
        helper.assertTrue(recovered == 64, "chest recovered 64");
        long poolRecovered = totalQuantityFor(pool, probe) - baseline;
        helper.assertTrue(poolRecovered == 967168, "pool after dump");
        helper.assertTrue(totalCount + recovered + poolRecovered == 1000000, "conservation");
    } catch (GameTestAssertException e) {
        throw e;
    } catch (Exception e) {
        throw new GameTestAssertException("massMillion test failed: " + e.getMessage());
    } finally {
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        for (ItemEntity e : owned) {
            if (e.isAlive()) {
                e.discard();
            }
        }
        if (host != null) {
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.DOWN);
        }
        BlockPos chestAbs = helper.absolutePos(chestRel);
        Container cleanupChest = (Container) level.getBlockEntity(chestAbs);
        if (cleanupChest != null) {
            for (int i = 0; i < cleanupChest.getContainerSize(); i++) {
                cleanupChest.setItem(i, ItemStack.EMPTY);
            }
        }
        if (filterInstalled) {
            helper.setBlock(dumpRel, Blocks.AIR);
        }
        helper.setBlock(chestRel, Blocks.AIR);
        if (host != null) {
            helper.setBlock(massRel, Blocks.AIR);
        }
        helper.setBlock(dumpRel, Blocks.AIR);
        BlockPos massAbs = helper.absolutePos(massRel);
        BlockPos dumpAbs = helper.absolutePos(dumpRel);
        java.util.List<ItemEntity> leftovers = new java.util.ArrayList<>();
        leftovers.addAll(level.getEntitiesOfClass(ItemEntity.class,
                new AABB(massAbs).inflate(1), e -> ItemStack.isSameItemSameComponents(e.getItem(), probe)));
        leftovers.addAll(level.getEntitiesOfClass(ItemEntity.class,
                new AABB(dumpAbs).inflate(1), e -> ItemStack.isSameItemSameComponents(e.getItem(), probe)));
        for (ItemEntity e : leftovers) {
            e.discard();
        }
        for (net.minecraft.world.entity.item.ItemEntity e : level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new AABB(massAbs).inflate(1),
                e -> e.getItem().is(Gt6Blocks.machineBlocks().get(massId).get().asItem()))) {
            if (e.isAlive()) {
                e.discard();
            }
        }
    }
    helper.succeed();
}

}
