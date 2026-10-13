// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class CatalogKeyLockedSafeRuntimeTest {
    private static final long KEY = -772441276L;
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogKeyLockedSafeRuntime runtime() {
        return new CatalogKeyLockedSafeRuntime(() -> {}, player -> true);
    }

    @Test void fifteenSlotsAcceptOrdinaryItemsAndRespectComponentLimits() {
        var runtime = runtime();
        assertEquals(15, runtime.getContainerSize());
        for (int slot = 0; slot < 15; slot++) runtime.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
        assertEquals(15, runtime.getItem(14).getCount());
        ItemStack dynamic = new ItemStack(Items.DIAMOND, 2);
        dynamic.set(DataComponents.MAX_STACK_SIZE, 2);
        runtime.setItem(0, dynamic);
        assertEquals(2, runtime.getMaxStackSize(dynamic));
        assertThrows(IllegalArgumentException.class, () -> runtime.setItem(0, dynamic.copyWithCount(3)));
        assertEquals(2, runtime.getItem(0).getCount());
        assertThrows(IllegalArgumentException.class, () -> runtime.setItem(0, new ItemStack(Items.DIAMOND, 65)));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.getItem(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> runtime.getItem(15));
    }

    @Test void setterOwnsTheStackAndRemovalHasNoDuplicateOrNegativeAmountPath() {
        var runtime = runtime();
        ItemStack input = new ItemStack(Items.DIAMOND, 19);
        runtime.setItem(0, input);
        assertNotSame(input, runtime.getItem(0));
        input.setCount(1);
        assertEquals(19, runtime.getItem(0).getCount());
        assertTrue(runtime.removeItem(0, -1).isEmpty());
        assertEquals(19, runtime.getItem(0).getCount());
        assertEquals(7, runtime.removeItem(0, 7).getCount());
        assertEquals(12, runtime.removeItemNoUpdate(0).getCount());
        assertTrue(runtime.removeItemNoUpdate(0).isEmpty());
        assertTrue(runtime.isEmpty());
    }

    @Test void nullPlayerCannotOpenOrBindEvenWhenHostPredicateReturnsTrue() {
        var runtime = runtime();
        assertFalse(runtime.allowInteraction(null));
        assertFalse(runtime.stillValid(null));
        assertFalse(runtime.useKey(null, ItemStack.EMPTY, () -> KEY));
        assertEquals(0, runtime.keyId());
        assertFalse(runtime.opened());
    }

    @Test void keyedSelectorDoesNotClaimMechanicalSafeOrUnrelatedStorage() {
        assertFalse(CatalogKeyLockedSafeRuntime.handles(null));
        for (var entry : MachineCatalog.loadDefault().entries()) {
            boolean expected = entry.legacyClass().equals("MultiTileEntitySafeKeyLocked");
            assertEquals(expected, CatalogKeyLockedSafeRuntime.handles(entry), entry.id().toString());
            if (expected) {
                assertEquals(entry.legacyId() == 3000 ? 64 : 16,
                    CatalogKeyLockedSafeRuntime.maxItemStack(entry));
            }
        }
    }

    @Test void runtimeHasNoAutomationInterfaceOrPublicHandlerFactory() {
        assertFalse(IItemHandler.class.isAssignableFrom(CatalogKeyLockedSafeRuntime.class));
        assertTrue(Arrays.stream(CatalogKeyLockedSafeRuntime.class.getMethods())
            .noneMatch(method -> IItemHandler.class.isAssignableFrom(method.getReturnType())));
    }

    @Test void lockAndAllFifteenSlotsRoundTripWithComponents() {
        var source = runtime();
        for (int slot = 0; slot < 15; slot++) {
            ItemStack stack = new ItemStack(Items.PAPER, slot + 1);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("safe slot " + slot));
            CompoundTag custom = new CompoundTag();
            custom.putInt("page", slot);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            source.setItem(slot, stack);
        }
        CompoundTag saved = source.save(REGISTRIES);
        saved.putLong("key_id", KEY); saved.putBoolean("opened", true);
        var restored = runtime();
        restored.load(saved, REGISTRIES);
        assertEquals(KEY, restored.keyId()); assertTrue(restored.opened());
        for (int slot = 0; slot < 15; slot++) assertTrue(ItemStack.matches(source.getItem(slot), restored.getItem(slot)));
        assertEquals(saved, restored.save(REGISTRIES));
    }

    @Test void emptySavedSafeIsExplicitlyClosedAndUnbound() {
        CompoundTag tag = runtime().save(REGISTRIES);
        assertFalse(tag.contains("owner"));
        assertEquals(1, tag.getInt("schema_version"));
        assertEquals(15, tag.getInt("size"));
        assertTrue(tag.getList("Items", 10).isEmpty());
        var restored = runtime();
        restored.load(tag, REGISTRIES);
        assertEquals(0, restored.keyId()); assertFalse(restored.opened());
        assertTrue(restored.isEmpty());
    }

    @Test void malformedLockCannotUnlockOrPartiallyReplaceAnExistingSafe() {
        assertRejectedAtomically(tag -> tag.putString("key_id", Long.toString(KEY)));
        assertRejectedAtomically(tag -> tag.putLong("opened", 1));
        assertRejectedAtomically(tag -> tag.remove("key_id"));
        assertRejectedAtomically(tag -> tag.remove("opened"));
        assertRejectedAtomically(tag -> tag.putInt("schema_version", 2));
        assertRejectedAtomically(tag -> tag.putInt("size", 16));
        assertRejectedAtomically(tag -> tag.remove("Items"));
        assertRejectedAtomically(tag -> {
            ListTag wrong = new ListTag();
            wrong.add(StringTag.valueOf("bad inventory"));
            tag.put("Items", wrong);
        });
    }

    @Test void badOrDuplicateSlotRejectsTheCompleteDraftIncludingItsLock() {
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putInt("Slot", 15));
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).remove("Slot"));
        assertRejectedAtomically(tag -> {
            ListTag items = tag.getList("Items", 10);
            items.add(items.getCompound(0).copy());
        });
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putInt("count", 65));
    }

    @Test void removalScattersEverySlotExactlyOnceWithoutExportingLockState() {
        var runtime = runtime();
        for (int slot = 0; slot < 15; slot++) runtime.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
        CompoundTag tag = runtime.save(REGISTRIES);
        tag.putLong("key_id", KEY); tag.putBoolean("opened", true);
        runtime.load(tag, REGISTRIES);
        var removed = runtime.takeContentsForRemoval();
        assertEquals(15, removed.size());
        assertEquals(120, removed.stream().mapToInt(ItemStack::getCount).sum());
        assertTrue(runtime.isEmpty());
        assertTrue(runtime.takeContentsForRemoval().isEmpty());
        assertEquals(KEY, runtime.keyId()); assertFalse(runtime.stillValid(null));
        assertTrue(runtime.save(REGISTRIES).getList("Items", 10).isEmpty());
    }

    private static void assertRejectedAtomically(Consumer<CompoundTag> corruption) {
        AtomicInteger dirty = new AtomicInteger();
        var live = new CatalogKeyLockedSafeRuntime(dirty::incrementAndGet, player -> true);
        live.setItem(14, new ItemStack(Items.EMERALD, 23));
        CompoundTag initial = live.save(REGISTRIES);
        initial.putLong("key_id", KEY); initial.putBoolean("opened", true);
        live.load(initial, REGISTRIES);
        int before = dirty.get();
        var donor = runtime();
        donor.setItem(0, new ItemStack(Items.DIAMOND, 7));
        CompoundTag broken = donor.save(REGISTRIES);
        corruption.accept(broken);
        assertThrows(IllegalArgumentException.class, () -> live.load(broken, REGISTRIES));
        assertEquals(initial, live.save(REGISTRIES));
        assertEquals(before, dirty.get());
    }
}
