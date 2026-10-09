// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnderGarbageItemPoolTest {

    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final String TOOL_A = "gt6modern:standalone_multi_item_random_tools_9001";
    private static final String TOOL_B = "gt6modern:standalone_multi_item_random_tools_9998";
    private static final String TOOL_C = "gt6modern:standalone_multi_item_random_tools_9999";
    private static final String DUMP_ID = "gt6modern:machine/storage_item/32710";
    private static final String BIN_ID = "gt6modern:machine/storage_item/32709";

    private static Item resolveItem(String id) {
        ResourceLocation rl = ResourceLocation.parse(id);
        Item item = BuiltInRegistries.ITEM.get(rl);
        assertNotEquals(Items.AIR, item, "item must be registered: " + id);
        assertSame(item, BuiltInRegistries.ITEM.get(rl), "registry lookup stable: " + id);
        return item;
    }

    private static CompoundTag save(EnderGarbageItemPool pool) {
        return pool.save(new CompoundTag(), REGISTRIES);
    }

    private static EnderGarbageItemPool load(CompoundTag tag) {
        return EnderGarbageItemPool.load(tag, REGISTRIES);
    }

    // (1) million compact deposit, repeated same full components merge, different
    // CUSTOM_NAME/CUSTOM_DATA stay separate; mutate supply and getter copies prove pool stable.
    @Test
    void millionDepositMergesOnFullComponentsAndSeparatesOnComponents() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        // ordinary accepted fixture (not blacklisted)
        ItemStack plain = new ItemStack(Items.DIAMOND);
        assertTrue(pool.deposit(plain, 1_000_000));
        assertEquals(1_000_000, pool.getQuantityInSlot(0));

        // idempotent full-components merge into same slot
        assertTrue(pool.deposit(new ItemStack(Items.DIAMOND), 250_000));
        assertEquals(1, pool.getSlots());
        assertEquals(1_250_000, pool.getQuantityInSlot(0));

        // mutate originally deposited input: pool must retain exact original identity
        plain.set(DataComponents.CUSTOM_NAME, Component.literal("input-mutated"));
        assertEquals(1, pool.getSlots());
        assertEquals(1_250_000, pool.getQuantityInSlot(0));

        // mutate getter-returned stack: pool template stable
        ItemStack firstRead = pool.getStackInSlot(0);
        firstRead.set(DataComponents.CUSTOM_NAME, Component.literal("read-mutated"));
        firstRead.setCount(1);
        assertEquals(1_250_000, pool.getQuantityInSlot(0));
        assertEquals(1, pool.getSlots());

        // distinct CUSTOM_NAME stays separate
        ItemStack named = new ItemStack(Items.DIAMOND);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("custom-name"));
        assertTrue(pool.deposit(named.copy(), 5));
        assertEquals(2, pool.getSlots());
        assertEquals(5, pool.getQuantityInSlot(1));

        // distinct CUSTOM_DATA stays separate (real key/value)
        ItemStack dataTag = new ItemStack(Items.DIAMOND);
        CompoundTag payload = new CompoundTag();
        payload.putString("k", "v");
        dataTag.set(DataComponents.CUSTOM_DATA, CustomData.of(payload));
        assertTrue(pool.deposit(dataTag.copy(), 7));
        assertEquals(3, pool.getSlots());
        assertEquals(7, pool.getQuantityInSlot(2));

        // supply not mutated by deposit
        ItemStack supply = new ItemStack(Items.DIAMOND);
        ItemStack before = supply.copy();
        assertTrue(pool.deposit(supply, 10));
        assertTrue(ItemStack.matches(before, supply), "deposit must not mutate supplied stack");
        assertEquals(1_250_010, pool.getQuantityInSlot(0));
        assertEquals(3, pool.getSlots());

        // per-slot templates decode with expected identity after save
        CompoundTag saved = save(pool);
        ListTag list = saved.getList("entries", Tag.TAG_COMPOUND);
        assertEquals(3, list.size());
        ItemStack slot0 = ItemStack.parseOptional(REGISTRIES, list.getCompound(0).getCompound("item"));
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.DIAMOND), slot0));
        MaterialIdentity.assertNamed(REGISTRIES, list.getCompound(1).getCompound("item"), "custom-name");
        assertTrue(ItemStack.isSameItemSameComponents(
                dataTag,
                ItemStack.parseOptional(REGISTRIES, list.getCompound(2).getCompound("item"))));
    }

    // (2) INT_MAX saturation via long arithmetic, no wrap, dirty only on accepted mutation;
    // save/getters pure.
    @Test
    void quantitySaturatesAtIntMaxWithoutWrapAndDirtyOnlyOnAcceptedMutation() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        assertTrue(pool.deposit(new ItemStack(Items.EMERALD), Integer.MAX_VALUE - 1));
        assertTrue(pool.isDirty());
        assertEquals(Integer.MAX_VALUE - 1, pool.getQuantityInSlot(0));

        // save is pure w.r.t. dirty
        CompoundTag saved = save(pool);
        assertTrue(saved.contains("version", Tag.TAG_INT));
        assertEquals(EnderGarbageItemPool.SCHEMA_VERSION, saved.getInt("version"));
        assertTrue(pool.isDirty(), "save must not clear dirty flag");

        pool.setDirty(false);
        pool.getSlots();
        pool.getQuantityInSlot(0);
        pool.getStackInSlot(0);
        pool.getSlotLimit(0);
        pool.isItemValid(0, new ItemStack(Items.EMERALD));
        assertFalse(pool.isDirty(), "pure getters must not set dirty");

        assertFalse(pool.deposit(new ItemStack(Items.EMERALD), 0));
        assertFalse(pool.isDirty(), "zero count must not dirty");

        // cross-boundary merge: +2 onto MAX-1 saturates at INT_MAX, accepted once
        assertTrue(pool.deposit(new ItemStack(Items.EMERALD), 2));
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
        assertTrue(pool.isDirty());

        pool.setDirty(false);
        assertFalse(pool.deposit(new ItemStack(Items.EMERALD), 5), "already saturated: no accept");
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
        assertFalse(pool.isDirty(), "saturated no-op must not dirty");

        pool.setDirty(false);
        assertFalse(pool.deposit(new ItemStack(Items.EMERALD), Integer.MAX_VALUE),
                "saturating add must not wrap negative");
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
        assertFalse(pool.isDirty());
    }

    // (3) version1 NBT roundtrip million + custom components; template encoded count1,
    // quantity separate; zero slot retained stable; identities + quantities compared per slot.
    @Test
    void version1RoundtripPreservesIdentityQuantitiesAndZeroSlots() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        assertTrue(pool.deposit(new ItemStack(Items.DIAMOND), 1_000_000));

        ItemStack named = new ItemStack(Items.EMERALD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("roundtrip-name"));
        assertTrue(pool.deposit(named.copy(), 42));

        // naturally create a zero slot via full extract (template retained)
        assertTrue(pool.deposit(new ItemStack(Items.IRON_INGOT), 4));
        assertTrue(pool.extractItem(2, 4, false).getCount() == 4);
        assertEquals(0, pool.getQuantityInSlot(2));

        // runtime retains the naturally exhausted zero slot for stable indexes
        assertEquals(3, pool.getSlots());
        assertEquals(0, pool.getQuantityInSlot(2));

        EnderGarbageItemPool reloaded = load(save(pool));
        assertEquals(2, reloaded.getSlots(), "reload compacts away zero-count entries");

        assertEquals(1_000_000, reloaded.getQuantityInSlot(0));
        assertEquals(42, reloaded.getQuantityInSlot(1));

        ItemStack slot0 = reloaded.getStackInSlot(0);
        assertFalse(slot0.isEmpty());
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.DIAMOND), slot0));
        assertEquals(64, slot0.getCount());

        ItemStack slot1 = reloaded.getStackInSlot(1);
        assertFalse(slot1.isEmpty());
        assertTrue(ItemStack.isSameItemSameComponents(named, slot1));
        assertEquals(42, slot1.getCount());
        assertEquals(Component.literal("roundtrip-name"), slot1.get(DataComponents.CUSTOM_NAME));

        // template count==1 and quantity stored separately for every persisted slot
        CompoundTag roundtrip = save(reloaded);
        ListTag entries = roundtrip.getList("entries", Tag.TAG_COMPOUND);
        assertEquals(2, entries.size());
        assertEquals(EnderGarbageItemPool.SCHEMA_VERSION, roundtrip.getInt("version"));
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag e = entries.getCompound(i);
            ItemStack parsed = ItemStack.parseOptional(REGISTRIES, e.getCompound("item"));
            assertEquals(1, parsed.getCount(), "template entry count must be 1 at slot " + i);
            assertTrue(e.contains("quantity", Tag.TAG_INT), "quantity stored separately");
        }
        assertEquals(1_000_000, entries.getCompound(0).getInt("quantity"));
        assertEquals(42, entries.getCompound(1).getInt("quantity"));
    }

    // (4) extract simulation pure, bounded by native max16 egg, insert rejected with
    // components intact, empty/zero slots stable.
    @Test
    void extractIsBoundedPureAndInsertRejectedIntact() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        ItemStack egg = new ItemStack(Items.EGG);
        assertEquals(16, egg.getMaxStackSize(), "vanilla egg native max is 16");
        assertTrue(pool.deposit(egg.copy(), 100));
        assertEquals(1, pool.getSlots());
        assertEquals(100, pool.getQuantityInSlot(0));

        ItemStack sim = pool.extractItem(0, 16, true);
        assertFalse(sim.isEmpty());
        assertEquals(16, sim.getCount());
        assertSame(Items.EGG, sim.getItem());
        assertEquals(100, pool.getQuantityInSlot(0), "simulate must not mutate quantity");

        assertEquals(16, pool.extractItem(0, 64, true).getCount());
        assertEquals(100, pool.getQuantityInSlot(0));

        pool.setDirty(false);
        ItemStack taken = pool.extractItem(0, 64, false);
        assertEquals(16, taken.getCount());
        assertSame(Items.EGG, taken.getItem());
        assertEquals(84, pool.getQuantityInSlot(0));
        assertTrue(pool.isDirty());

        ItemStack rest = pool.extractItem(0, 1000, false);
        assertEquals(16, rest.getCount());
        assertEquals(68, pool.getQuantityInSlot(0));

        ItemStack insert = new ItemStack(Items.EGG, 3);
        insert.set(DataComponents.CUSTOM_NAME, Component.literal("insert-keep"));
        ItemStack rejected = pool.insertItem(0, insert, true);
        assertTrue(ItemStack.matches(insert, rejected), "insert must be rejected with components intact");
        assertEquals(3, rejected.getCount());
        assertEquals(Component.literal("insert-keep"), rejected.get(DataComponents.CUSTOM_NAME));
        assertEquals(68, pool.getQuantityInSlot(0), "rejected insert must not change quantity");
        assertFalse(pool.isItemValid(0, insert), "insertItem side is never valid");

        // zero slot becomes empty, template retained; drain exactly 4
        EnderGarbageItemPool zero = new EnderGarbageItemPool();
        assertTrue(zero.deposit(new ItemStack(Items.EGG), 4));
        assertEquals(4, zero.getQuantityInSlot(0));
        ItemStack drained = zero.extractItem(0, 4, false);
        assertEquals(4, drained.getCount());
        assertEquals(0, zero.getQuantityInSlot(0));
        assertTrue(zero.extractItem(0, 1, false).isEmpty(), "empty slot extract yields EMPTY");
        assertTrue(zero.getStackInSlot(0).isEmpty(), "zero quantity slot yields EMPTY");
        assertTrue(zero.extractItem(5, 1, false).isEmpty());
        assertEquals(0, zero.getSlotLimit(5));
        assertTrue(zero.getStackInSlot(99).isEmpty());
    }

    // (5) exact four debug blacklist IDs reject without dirty; ordinary vanilla/tool/bin allowed.
    @Test
    void exactDebugBlacklistIdsRejectWithoutDirtyAndOrdinaryItemsAllowed() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        String[] blocked = new String[] {
                TOOL_A,
                TOOL_B,
                TOOL_C,
                DUMP_ID
        };

        for (String id : blocked) {
            ItemStack stack = new ItemStack(resolveItem(id));
            assertTrue(EnderGarbageItemPool.isSourceDebugItem(stack), "blacklisted: " + id);
            pool.setDirty(false);
            assertFalse(pool.deposit(stack, 10), "deposit must reject blacklisted: " + id);
            assertFalse(pool.isDirty(), "blacklisted deposit must not dirty: " + id);
        }
        assertEquals(0, pool.getSlots(), "no blacklisted entry may enter the pool");

        // Bin is not blacklisted.
        ItemStack bin = new ItemStack(resolveItem(BIN_ID));
        assertFalse(EnderGarbageItemPool.isSourceDebugItem(bin), "bin is not blacklisted");
        assertTrue(pool.deposit(bin, 3));
        assertEquals(3, pool.getQuantityInSlot(0));

        // ordinary vanilla tool allowed: not all tools rejected
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        assertFalse(EnderGarbageItemPool.isSourceDebugItem(pickaxe));
        assertTrue(pool.deposit(pickaxe, 2));
        assertEquals(2, pool.getQuantityInSlot(1));

        // ordinary vanilla item allowed
        assertTrue(pool.deposit(new ItemStack(Items.DIRT), 5));
        assertEquals(5, pool.getQuantityInSlot(2));

        assertFalse(EnderGarbageItemPool.isSourceDebugItem(ItemStack.EMPTY));
        assertFalse(EnderGarbageItemPool.isSourceDebugItem(null));
    }

    // (6) load skips exactly the four source debug-blacklist IDs; ordinary identities/quantities preserved with index compaction.
    @Test
    void loadSkipsBlacklistedIdsAndPreservesOrdinaryEntries() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", EnderGarbageItemPool.SCHEMA_VERSION);
        ListTag entries = new ListTag();

        String[] blocked = new String[] { TOOL_A, TOOL_B, TOOL_C, DUMP_ID };
        for (String id : blocked) {
            ItemStack blockedStack = new ItemStack(resolveItem(id));
            assertNotEquals(Items.AIR, blockedStack.getItem(), "blocked item must be registered: " + id);
        }

        // blocked entry helper
        entries.add(entry(resolveItem(TOOL_A), 17));
        entries.add(entry(Items.DIAMOND, 23, "load-named"));
        entries.add(entry(resolveItem(TOOL_B), 17));
        entries.add(entry(resolveItem(TOOL_C), 17));
        entries.add(entry(resolveItem(DUMP_ID), 17));
        entries.add(entry(resolveItem(BIN_ID), 29));
        tag.put("entries", entries);

        EnderGarbageItemPool loaded = load(tag);
        assertEquals(2, loaded.getSlots(), "exactly four blacklisted entries skipped, two accepted remain");

        assertEquals(23, loaded.getQuantityInSlot(0));
        ItemStack slot0 = loaded.getStackInSlot(0);
        assertFalse(slot0.isEmpty());
        ItemStack expectedNamed = new ItemStack(Items.DIAMOND);
        expectedNamed.set(DataComponents.CUSTOM_NAME, Component.literal("load-named"));
        assertTrue(ItemStack.isSameItemSameComponents(expectedNamed, slot0));
        assertEquals(Component.literal("load-named"), slot0.get(DataComponents.CUSTOM_NAME));

        assertEquals(29, loaded.getQuantityInSlot(1));
        ItemStack slot1 = loaded.getStackInSlot(1);
        assertFalse(slot1.isEmpty());
        assertSame(resolveItem(BIN_ID), slot1.getItem());
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(resolveItem(BIN_ID)), slot1));
    }

    private static CompoundTag entry(Item item, int quantity) {
        return entry(item, quantity, null);
    }

    private static CompoundTag entry(Item item, int quantity, String customName) {
        ItemStack template = new ItemStack(item);
        if (customName != null) {
            template.set(DataComponents.CUSTOM_NAME, Component.literal(customName));
        }
        CompoundTag entryTag = new CompoundTag();
        entryTag.put("item", template.copyWithCount(1).saveOptional(REGISTRIES));
        entryTag.putInt("quantity", quantity);
        return entryTag;
    }

    private static final class MaterialIdentity {
        private static void assertNamed(HolderLookup.Provider registries, CompoundTag itemTag, String name) {
            ItemStack parsed = ItemStack.parseOptional(registries, itemTag);
            assertEquals(Component.literal(name), parsed.get(DataComponents.CUSTOM_NAME));
        }
    }
    // (7) nextNonEmptySlot bit-tracking over 2048 zero-quantity retained slots:
    // no false positives after drain, targeted revival restores exact ascending set,
    // simulate/real/transfer rejection keep the bitmap consistent.
    @Test
    void nextNonEmptySlotTracksRevivedSlotsOverRetainedZeroEntries() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        for (int i = 0; i < 2048; i++) {
            ItemStack stone = new ItemStack(Items.STONE);
            stone.set(DataComponents.CUSTOM_NAME, Component.literal("stk-" + i));
            assertTrue(pool.deposit(stone.copy(), 1), "distinct identity deposit: " + i);
            assertEquals(i, pool.getSlots() - 1);
            ItemStack taken = pool.extractItem(i, 1, false);
            assertEquals(1, taken.getCount());
            assertEquals("stk-" + i, taken.get(DataComponents.CUSTOM_NAME).getString());
        }
        assertEquals(2048, pool.getSlots(), "zero-quantity slots are retained for stable indexes");
        assertEquals(-1, pool.nextNonEmptySlot(0), "no positive quantity anywhere");

        int[] revive = new int[] { 17, 1024, 2047 };
        for (int idx : revive) {
            ItemStack stone = new ItemStack(Items.STONE);
            stone.set(DataComponents.CUSTOM_NAME, Component.literal("stk-" + idx));
            assertTrue(pool.deposit(stone, 3), "revive slot " + idx);
        }

        java.util.List<Integer> visited = new java.util.ArrayList<>();
        for (int s = pool.nextNonEmptySlot(0); s != -1; s = pool.nextNonEmptySlot(s + 1)) {
            visited.add(s);
        }
        assertEquals(java.util.List.of(17, 1024, 2047), visited,
                "ascending nextNonEmptySlot visits exactly the revived slots");

        // simulated extract must not touch bit or quantity
        assertEquals(3, pool.extractItem(17, 3, true).getCount());
        assertEquals(3, pool.getQuantityInSlot(17));
        assertEquals(17, pool.nextNonEmptySlot(0));

        // real drain clears the first bit only
        assertEquals(3, pool.extractItem(17, 3, false).getCount());
        assertEquals(1024, pool.nextNonEmptySlot(0), "drained slot no longer reported");
        assertEquals(0, pool.getQuantityInSlot(17));

        // rejected transfer (accept 0) leaves next bit unchanged
        assertEquals(0, pool.transfer(1024, 5, offered -> 0), "zero accept means no debit");
        assertEquals(1024, pool.nextNonEmptySlot(0));
        assertEquals(3, pool.getQuantityInSlot(1024));
    }

    // (8) transfer arithmetic decoupled from external extract, reentrancy guard,
    // callback deposit during offer, and callback exception rollback of the offer.
    @Test
    void transferArithmeticReentrancyAndExceptionIsolation() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        ItemStack stone = new ItemStack(Items.STONE);
        assertTrue(pool.deposit(stone.copy(), 10));
        assertEquals(0, pool.nextNonEmptySlot(0));

        // PART 1: partial accept debits exactly the accepted count.
        assertEquals(4, pool.transfer(0, 10, offered -> {
            assertEquals(10, offered.getCount(), "offer count equals requested");
            assertSame(Items.STONE, offered.getItem());
            return 4;
        }));
        assertEquals(6, pool.getQuantityInSlot(0));

        // PART 2: callback legitimately deposits same identity before accepting.
        assertEquals(6, pool.transfer(0, 6, offered -> {
            assertTrue(pool.deposit(new ItemStack(Items.STONE), 7), "legit deposit inside callback");
            return offered.getCount();
        }));
        assertEquals(7, pool.getQuantityInSlot(0), "10-4+7-6 == 7");
        assertEquals(0, pool.nextNonEmptySlot(0), "slot stays live");
        assertEquals(1, pool.getSlots(), "callback deposit merged into existing slot");

        // PART 3: reentrancy guard - external extract is EMPTY while transferring.
        ItemStack diamond = new ItemStack(Items.DIAMOND);
        assertEquals(7, pool.transfer(0, 7, offered -> {
            assertTrue(pool.extractItem(0, 4, true).isEmpty(), "simulated extract busy");
            assertTrue(pool.extractItem(0, 4, false).isEmpty(), "actual extract busy");
            assertTrue(pool.deposit(diamond, 3), "new diamond identity lands in slot 1");
            assertEquals(1, pool.getSlots() - 1);
            return offered.getCount();
        }));
        assertEquals(0, pool.getQuantityInSlot(0), "stone fully drained");
        assertEquals(1, pool.nextNonEmptySlot(0), "inclusive search skips drained slot 0 to live diamond slot 1");
        assertEquals(1, pool.nextNonEmptySlot(1), "diamond slot is the sole live bit");
        assertEquals(3, pool.getQuantityInSlot(1));

        // PART 4: callback throws - offer never debited, prior deposit persists.
        assertEquals(3, pool.getQuantityInSlot(1));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                pool.transfer(1, 3, offered -> {
                    assertTrue(pool.deposit(new ItemStack(Items.STONE), 5), "legit deposit before throw");
                    throw new IllegalStateException("boom");
                }));
        assertEquals(3, pool.getQuantityInSlot(1), "thrown callback must not debit diamond");
        assertEquals(5, pool.getQuantityInSlot(0), "stone deposit persists despite throw");
        assertEquals(0, pool.nextNonEmptySlot(0), "revived stone slot 0 bit set");
        assertEquals(1, pool.nextNonEmptySlot(1), "diamond bit retained");

        // no production claim of sub-linear behavior when all slots are live
        assertEquals(2, pool.getSlots());
    }

    // (9) save/load compaction of runtime zero-count slots only; positive entries
    // preserve identity + quantity with ordered index compaction.
    @Test
    void saveLoadCompactsZeroSlotsAndPreservesOrderedPositiveEntries() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();

        ItemStack namedA = new ItemStack(Items.STONE);
        namedA.set(DataComponents.CUSTOM_NAME, Component.literal("namedA"));
        assertTrue(pool.deposit(namedA.copy(), 1));

        ItemStack namedB = new ItemStack(Items.STONE);
        namedB.set(DataComponents.CUSTOM_NAME, Component.literal("namedB"));
        assertTrue(pool.deposit(namedB.copy(), 3));

        ItemStack namedC = new ItemStack(Items.STONE);
        namedC.set(DataComponents.CUSTOM_NAME, Component.literal("namedC"));
        assertTrue(pool.deposit(namedC.copy(), 1));

        ItemStack namedD = new ItemStack(Items.STONE);
        namedD.set(DataComponents.CUSTOM_NAME, Component.literal("namedD"));
        assertTrue(pool.deposit(namedD.copy(), 5));

        assertEquals(4, pool.getSlots());
        assertEquals(1, pool.extractItem(0, 1, false).getCount(), "drain namedA");
        assertEquals(1, pool.extractItem(2, 1, false).getCount(), "drain namedC");
        assertEquals(4, pool.getSlots(), "runtime retains exhausted slots");

        CompoundTag saved = save(pool);
        assertEquals(java.util.Set.of("version", "entries"), saved.getAllKeys(),
                "save root has exactly version and entries, no persistent index");
        assertEquals(EnderGarbageItemPool.SCHEMA_VERSION, saved.getInt("version"));
        assertEquals(4, saved.getList("entries", Tag.TAG_COMPOUND).size(),
                "save serializes all runtime entries including zero quantity");

        EnderGarbageItemPool reloaded = load(saved);
        assertEquals(2, reloaded.getSlots(), "reload compacts away zero-count entries");
        assertEquals(3, reloaded.getQuantityInSlot(0));
        assertEquals(5, reloaded.getQuantityInSlot(1));

        ItemStack slot0 = reloaded.getStackInSlot(0);
        assertFalse(slot0.isEmpty());
        assertTrue(ItemStack.isSameItemSameComponents(namedB, slot0), "slot0 is namedB");
        assertEquals(Component.literal("namedB"), slot0.get(DataComponents.CUSTOM_NAME));

        ItemStack slot1 = reloaded.getStackInSlot(1);
        assertFalse(slot1.isEmpty());
        assertTrue(ItemStack.isSameItemSameComponents(namedD, slot1), "slot1 is namedD");
        assertEquals(Component.literal("namedD"), slot1.get(DataComponents.CUSTOM_NAME));

        assertEquals(0, reloaded.nextNonEmptySlot(0));
        assertEquals(1, reloaded.nextNonEmptySlot(1));
        assertEquals(3, reloaded.extractItem(0, 3, false).getCount());
        assertEquals(5, reloaded.extractItem(1, 5, false).getCount());
        assertEquals(-1, reloaded.nextNonEmptySlot(0), "both positive entries drained");
    }


}
