// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.items.IItemHandler;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.junit.jupiter.api.Test;

class CatalogLockerRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogLockerRuntime runtime(AtomicInteger dirty) {
        return new CatalogLockerRuntime(dirty::incrementAndGet, player -> true, () -> true);
    }

    private static CatalogLockerRuntime runtime() {
        return runtime(new AtomicInteger());
    }

    @Test
    void everyArmorSlotAcceptsOnlyItsEquipment() {
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogLockerRuntime runtime = new CatalogLockerRuntime(() -> {}, p -> true, active::get);
        IItemHandler handler = runtime.itemHandler();
        Item[] armor = {Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_HELMET};
        assertEquals(4, handler.getSlots());
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                assertEquals(i == j, handler.isItemValid(i, new ItemStack(armor[j])));
            }
            assertFalse(handler.isItemValid(i, new ItemStack(Items.STICK)));
        }
        for (int i = 0; i < 4; i++) {
            ItemStack matching = new ItemStack(armor[i]);
            ItemStack remainder = handler.insertItem(i, matching, true);
            assertTrue(remainder.isEmpty());
            assertTrue(handler.getStackInSlot(i).isEmpty());
            remainder = handler.insertItem(i, matching, false);
            assertTrue(remainder.isEmpty());
            assertEquals(1, handler.getStackInSlot(i).getCount());
            ItemStack extracted = handler.extractItem(i, 64, false);
            assertEquals(armor[i], extracted.getItem());
            assertEquals(1, extracted.getCount());
        }
    }

    @Test
    void staleCachedViewKeepsArmor() {
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogLockerRuntime runtime = new CatalogLockerRuntime(() -> {}, p -> true, active::get);
        IItemHandler handler = runtime.itemHandler();
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("Boots"));
        assertTrue(handler.insertItem(0, boots, false).isEmpty());
        IItemHandler cached = handler;
        active.set(false);
        for (boolean simulate : new boolean[]{true, false}) {
            assertTrue(cached.extractItem(0, 64, simulate).isEmpty());
            assertEquals(1, cached.insertItem(1, new ItemStack(Items.DIAMOND_LEGGINGS), simulate).getCount());
        }
        assertTrue(cached.getStackInSlot(0).isEmpty());
        assertFalse(cached.isItemValid(0, new ItemStack(Items.DIAMOND_BOOTS)));
        ItemStack stored = runtime.getItem(0);
        assertFalse(stored.isEmpty());
        assertEquals(Component.literal("Boots"), stored.get(DataComponents.CUSTOM_NAME));
        assertTrue(runtime.getItem(1).isEmpty());
        active.set(true);
        assertEquals(1, handler.getStackInSlot(0).getCount());
    }

    @Test
    void copiesAndRemovals() {
        AtomicBoolean active = new AtomicBoolean(true);
        CatalogLockerRuntime runtime = new CatalogLockerRuntime(() -> {}, p -> true, active::get);
        IItemHandler handler = runtime.itemHandler();
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("Original"));
        handler.insertItem(0, boots, false);
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("Mutated"));
        ItemStack stored = runtime.getItem(0);
        assertEquals(Component.literal("Original"), stored.get(DataComponents.CUSTOM_NAME));
        List<ItemStack> removed = runtime.takeContentsForRemoval();
        assertEquals(1, removed.size());
        assertEquals(Items.DIAMOND_BOOTS, removed.get(0).getItem());
        assertTrue(runtime.getItem(0).isEmpty());
        assertTrue(runtime.takeContentsForRemoval().isEmpty());
    }

    @Test
    void emptyRoundTrips() {
        CatalogLockerRuntime original = runtime();
        CompoundTag tag = original.save(REGISTRIES);

        CatalogLockerRuntime restored = runtime();
        restored.load(tag, REGISTRIES);
        assertTrue(restored.isEmpty());
        assertEquals(4, restored.getContainerSize());
    }

    @Test
    void sparseSlotsAndComponentsRoundTripToNewRuntime() {
        CatalogLockerRuntime original = runtime();
        original.setItem(0, new ItemStack(Items.IRON_INGOT, 10));

        CompoundTag data = new CompoundTag();
        data.putString("payload", "roundtrip");
        ItemStack named = new ItemStack(Items.DIAMOND, 4);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Sparse"));
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        original.setItem(2, named);
        original.setItem(3, new ItemStack(Items.ENDER_PEARL, 7));

        CompoundTag tag = original.save(REGISTRIES);
        CatalogLockerRuntime restored = runtime();
        restored.load(tag, REGISTRIES);

        assertEquals(10, restored.getItem(0).getCount());
        assertEquals(4, restored.getItem(2).getCount());
        assertEquals(Component.literal("Sparse"), restored.getItem(2).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), restored.getItem(2).get(DataComponents.CUSTOM_DATA));
        assertEquals(7, restored.getItem(3).getCount());
        assertEquals(ItemStack.EMPTY, restored.getItem(1));
    }

    @Test
    void corruptSchemaCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 42);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertThrows(IllegalArgumentException.class, () -> runtime.load(null, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void corruptSizeCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = new CompoundTag();
        bad.putInt("schema_version", 1);
        bad.putInt("size", 9);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void nonCompoundElementListCannotCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogLockerRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag stringList = new ListTag();
        stringList.add(StringTag.valueOf("boom"));
        bad.put("Items", stringList);

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void corruptSlotIndexCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 99);
        bad.getList("Items", Tag.TAG_COMPOUND).add(new ItemStack(Items.STONE, 1).save(REGISTRIES, entry));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void lateInvalidAfterValidPrefixCannotPartiallyCommit() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogLockerRuntime runtime = runtime(dirty);
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        int dirtyBefore = dirty.get();

        CompoundTag bad = validTag();
        ListTag items = bad.getList("Items", Tag.TAG_COMPOUND);
        items.add(entry(0, new ItemStack(Items.STONE, 1)));
        // Valid-prefix entry then an out-of-range slot to force late failure.
        CompoundTag lateBad = new CompoundTag();
        lateBad.putInt("Slot", 999);
        items.add(new ItemStack(Items.DIRT, 1).save(REGISTRIES, lateBad));

        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(7, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
        assertTrue(runtime.getItem(1).isEmpty());
        assertEquals(dirtyBefore, dirty.get());
    }

    @Test
    void duplicateSlotCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.STONE, 1)));
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.DIRT, 1)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.IRON_INGOT));
    }

    @Test
    void oversizedStackCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry(0, new ItemStack(Items.IRON_INGOT, 65)));
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void invalidItemCannotPartiallyCommit() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        CompoundTag bad = validTag();
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 0);
        entry.putString("id", "gt6modern:not_a_registered_item");
        entry.putInt("count", 1);
        bad.getList("Items", Tag.TAG_COMPOUND).add(entry);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(bad, REGISTRIES));
        assertEquals(1, runtime.getItem(0).getCount());
    }

    @Test
    void takeContentsConservesStacksAndClears() {
        CatalogLockerRuntime runtime = runtime();
        CompoundTag data = new CompoundTag();
        data.putInt("handoff", 7);
        ItemStack diamond = new ItemStack(Items.DIAMOND, 2);
        diamond.set(DataComponents.CUSTOM_NAME, Component.literal("Handoff"));
        diamond.set(DataComponents.CUSTOM_DATA, CustomData.of(data));

        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        runtime.setItem(2, diamond);

        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(2, taken.size());
        assertEquals(5, taken.get(0).getCount());
        assertTrue(taken.get(0).is(Items.IRON_INGOT));
        assertEquals(2, taken.get(1).getCount());
        assertTrue(taken.get(1).is(Items.DIAMOND));
        assertEquals(Component.literal("Handoff"), taken.get(1).get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), taken.get(1).get(DataComponents.CUSTOM_DATA));
        assertTrue(runtime.isEmpty());
    }

    @Test
    void repeatedTakeContentsIsEmptyAndLaterSaveIsEmpty() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(3, new ItemStack(Items.GOLD_INGOT, 9));
        runtime.takeContentsForRemoval();

        List<ItemStack> second = runtime.takeContentsForRemoval();
        assertTrue(second.isEmpty());

        CatalogLockerRuntime restored = runtime();
        restored.load(runtime.save(REGISTRIES), REGISTRIES);
        assertTrue(restored.isEmpty());
    }

    @Test
    void takeContentsTransfersOwnershipWithoutAliasingLiveInventory() {
        CatalogLockerRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        List<ItemStack> taken = runtime.takeContentsForRemoval();
        assertEquals(1, taken.size());
        assertEquals(3, taken.get(0).getCount());
        taken.get(0).setCount(1);
        assertTrue(runtime.isEmpty());
    }

    private static CompoundTag validTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("size", 4);
        tag.put("Items", new ListTag());
        return tag;
    }

    private static CompoundTag entry(int slot, ItemStack stack) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", slot);
        return (CompoundTag) stack.save(REGISTRIES, entry);
    }
}
