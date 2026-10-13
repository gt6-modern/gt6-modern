// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class CatalogBottleCrateRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static CatalogBottleCrateRuntime runtime() { return new CatalogBottleCrateRuntime(() -> {}, p -> true, () -> true); }

    @Test void acceptsPotionFamilyAndGlassRemaindersButRejectsBucketsAndUnrelatedItems() {
        for (var item : new net.minecraft.world.item.Item[]{Items.GLASS_BOTTLE, Items.POTION, Items.SPLASH_POTION,
                Items.LINGERING_POTION, Items.EXPERIENCE_BOTTLE, Items.HONEY_BOTTLE}) {
            assertTrue(CatalogBottleCrateRuntime.accepts(new ItemStack(item)));
        }
        for (var item : new net.minecraft.world.item.Item[]{Items.BUCKET, Items.WATER_BUCKET, Items.STICK, Items.DIAMOND}) {
            assertFalse(CatalogBottleCrateRuntime.accepts(new ItemStack(item)));
        }
        assertFalse(CatalogBottleCrateRuntime.accepts(ItemStack.EMPTY));
    }

    @Test void wholeStackClickPreflightRejectsNoOpHandsAndOverstackedBottles() {
        assertFalse(CatalogBottleCrateRuntime.canInsertWholeStack(ItemStack.EMPTY));
        assertFalse(CatalogBottleCrateRuntime.canInsertWholeStack(new ItemStack(Items.STICK)));
        assertFalse(CatalogBottleCrateRuntime.canInsertWholeStack(new ItemStack(Items.GLASS_BOTTLE, 65)));
        assertFalse(CatalogBottleCrateRuntime.canInsertWholeStack(new ItemStack(Items.POTION, 2)));
        assertTrue(CatalogBottleCrateRuntime.canInsertWholeStack(new ItemStack(Items.GLASS_BOTTLE, 64)));
        assertTrue(CatalogBottleCrateRuntime.canInsertWholeStack(new ItemStack(Items.POTION)));
    }

    @Test void allNineSlotsHoldFullStacksAndSimulationIsPure() {
        var runtime = runtime();
        var handler = runtime.itemHandler();
        assertEquals(9, handler.getSlots());
        for (int slot = 0; slot < 9; slot++) {
            var offered = new ItemStack(Items.GLASS_BOTTLE, 64);
            assertTrue(handler.insertItem(slot, offered, true).isEmpty());
            assertTrue(handler.getStackInSlot(slot).isEmpty());
            assertTrue(handler.insertItem(slot, offered, false).isEmpty());
            assertEquals(64, offered.getCount());
            assertEquals(64, handler.extractItem(slot, 64, true).getCount());
            assertEquals(64, handler.getStackInSlot(slot).getCount());
            assertEquals(64, handler.extractItem(slot, 64, false).getCount());
            assertTrue(handler.getStackInSlot(slot).isEmpty());
        }
    }

    @Test void insertionAndReadsNeverAliasAndComponentsStayDistinct() {
        var runtime = runtime();
        var original = new ItemStack(Items.GLASS_BOTTLE, 60);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("A"));
        runtime.itemHandler().insertItem(0, original, false);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("Changed"));
        var offered = new ItemStack(Items.GLASS_BOTTLE, 8);
        offered.set(DataComponents.CUSTOM_NAME, Component.literal("A"));
        assertEquals(4, runtime.itemHandler().insertItem(0, offered, false).getCount());
        assertEquals(8, offered.getCount());
        var read = runtime.itemHandler().getStackInSlot(0);
        read.setCount(1);
        assertEquals(64, runtime.getItem(0).getCount());
        assertEquals(Component.literal("A"), runtime.getItem(0).get(DataComponents.CUSTOM_NAME));
        assertEquals(60, runtime.itemHandler().insertItem(0, original, false).getCount());
    }

    @Test void cachedAutomationViewCannotAccessUnloadedOrReplacedHost() {
        AtomicBoolean active = new AtomicBoolean(true);
        var runtime = new CatalogBottleCrateRuntime(() -> {}, p -> true, active::get);
        var handler = runtime.itemHandler();
        handler.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 23), false);
        active.set(false);
        for (boolean simulate : new boolean[]{true, false}) {
            assertTrue(handler.extractItem(0, 64, simulate).isEmpty());
            assertEquals(4, handler.insertItem(1, new ItemStack(Items.GLASS_BOTTLE, 4), simulate).getCount());
        }
        assertTrue(handler.getStackInSlot(0).isEmpty());
        assertFalse(handler.isItemValid(0, new ItemStack(Items.GLASS_BOTTLE)));
        assertEquals(23, runtime.getItem(0).getCount());
        active.set(true);
        assertEquals(23, handler.extractItem(0, 64, false).getCount());
    }

    @Test void versionedSparseSavePreservesCountAndAllComponents() {
        var original = runtime();
        var named = new ItemStack(Items.GLASS_BOTTLE, 17);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Stored bottle"));
        original.setItem(8, named);
        original.setItem(2, new ItemStack(Items.POTION));
        var restored = runtime();
        restored.load(original.save(REGISTRIES), REGISTRIES);
        assertEquals(17, restored.getItem(8).getCount());
        assertEquals(Component.literal("Stored bottle"), restored.getItem(8).get(DataComponents.CUSTOM_NAME));
        assertTrue(restored.getItem(2).is(Items.POTION));
        assertTrue(restored.getItem(0).isEmpty());
        restored.removeItem(8, 5);
        assertEquals(17, original.getItem(8).getCount());
    }

    @Test void invalidAndDuplicatePayloadsDoNotPartiallyCommit() {
        var original = runtime();
        original.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 7));
        CompoundTag bad = original.save(REGISTRIES);
        ListTag entries = bad.getList("Items", Tag.TAG_COMPOUND);
        entries.add(entries.getCompound(0).copy());
        assertThrows(IllegalArgumentException.class, () -> original.load(bad, REGISTRIES));
        assertEquals(7, original.getItem(0).getCount());
        bad.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> original.load(bad, REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> original.setItem(1, new ItemStack(Items.DIAMOND)));
        assertThrows(IllegalArgumentException.class, () -> original.setItem(1, new ItemStack(Items.POTION, 2)));
    }
    @Test void materialCratesJoinTheExistingNineCellRuntimeOnly() {
        int accepted = 0;
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            assertEquals(!variant.bookshelf(), CatalogBottleCrateRuntime.handles(variant.entry()));
            if (!variant.bookshelf()) accepted++;
        }
        assertEquals(60, accepted);
    }

}
