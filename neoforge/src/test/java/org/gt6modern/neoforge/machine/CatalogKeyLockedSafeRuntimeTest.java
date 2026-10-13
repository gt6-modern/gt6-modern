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
        assertRejectedAtomically(tag -> { tag.putLong("key_id", 0); tag.putBoolean("opened", true); });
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
        for (int count : new int[] {0, -1, 100, Integer.MAX_VALUE}) {
            assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putInt("count", count));
        }
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putString("count", "7"));
        for (String component : new String[] {"gt6modern:unavailable_safe_component", "minecraft:damage"}) {
            assertRejectedAtomically(tag -> {
                var patch = new CompoundTag(); patch.putString(component, "invalid component payload");
                tag.getList("Items", 10).getCompound(0).put("components", patch);
            });
        }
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

    @Test void unreadableMainStateRetainsOriginalTagAndCanRecoverOnlyThroughReadableReload() {
        for (boolean opened : new boolean[] {false, true}) {
            var source = runtime(); source.setItem(14, new ItemStack(Items.DIAMOND, 7));
            var valid = source.save(REGISTRIES); valid.putLong("key_id", KEY); valid.putBoolean("opened", opened);
            var future = valid.copy(); future.putInt("schema_version", Integer.MAX_VALUE);
            var brokenInventory = valid.copy(); brokenInventory.putString("Items", "opaque inventory");
            var badCount = valid.copy(); badCount.getList("Items", 10).getCompound(0).putInt("count", 100);
            var badComponent = valid.copy(); var patch = new CompoundTag(); patch.putString("minecraft:damage", "not a number");
            badComponent.getList("Items", 10).getCompound(0).put("components", patch);
            for (net.minecraft.nbt.Tag raw : java.util.List.of(future, brokenInventory, badCount, badComponent, StringTag.valueOf("opaque safe"))) {
                var live = runtime(); live.load(valid, REGISTRIES);
                live.restoreWorldState(raw, REGISTRIES);
                assertTrue(live.hasUnreadableWorldState());
                assertEquals(valid, live.save(REGISTRIES), "failed decode partially replaced live lock or inventory");
                assertEquals(raw, live.saveWorldState(REGISTRIES));
                var reloaded = runtime(); reloaded.restoreWorldState(live.saveWorldState(REGISTRIES), REGISTRIES);
                assertTrue(reloaded.hasUnreadableWorldState());
                assertEquals(raw, reloaded.saveWorldState(REGISTRIES));
                reloaded.restoreWorldState(valid, REGISTRIES);
                assertFalse(reloaded.hasUnreadableWorldState());
                assertEquals(KEY, reloaded.keyId()); assertEquals(opened, reloaded.opened());
                assertEquals(valid, reloaded.saveWorldState(REGISTRIES));
            }
        }
    }

    @Test void absentItemCountKeepsMinecraftDefaultOne() {
        var source = runtime(); source.setItem(14, new ItemStack(Items.DIAMOND));
        var saved = source.save(REGISTRIES); saved.getList("Items", 10).getCompound(0).remove("count");
        var restored = runtime(); restored.load(saved, REGISTRIES);
        assertEquals(1, restored.getItem(14).getCount());
        assertFalse(restored.hasUnreadableWorldState());
    }

    @Test void zeroKeyOpenedPayloadIsOpaqueRatherThanSilentlyUnlockedOrRewritten() {
        var donor = runtime(); donor.setItem(14, new ItemStack(Items.DIAMOND, 7));
        var broken = donor.save(REGISTRIES); broken.putBoolean("opened", true);
        var restored = runtime(); restored.restoreWorldState(broken, REGISTRIES);
        assertTrue(restored.hasUnreadableWorldState());
        assertEquals(0, restored.keyId()); assertFalse(restored.opened()); assertTrue(restored.isEmpty());
        assertEquals(broken, restored.saveWorldState(REGISTRIES));
        var again = runtime(); again.restoreWorldState(restored.saveWorldState(REGISTRIES), REGISTRIES);
        assertTrue(again.hasUnreadableWorldState()); assertEquals(broken, again.saveWorldState(REGISTRIES));
        var validUnbound = donor.save(REGISTRIES); again.restoreWorldState(validUnbound, REGISTRIES);
        assertFalse(again.hasUnreadableWorldState()); assertEquals(validUnbound, again.saveWorldState(REGISTRIES));
    }

    @Test void absentLegacyPayloadExplicitlyReplacesFreshLiveAndOpaqueRuntimeState() {
        for (int previous = 0; previous < 3; previous++) {
            var live = runtime();
            if (previous != 0) {
                live.setItem(14, new ItemStack(Items.DIAMOND, 7));
                var valid = live.save(REGISTRIES); valid.putLong("key_id", Long.MIN_VALUE); valid.putBoolean("opened", true);
                live.restoreWorldState(valid, REGISTRIES);
                if (previous == 2) live.restoreWorldState(StringTag.valueOf("opaque main state"), REGISTRIES);
            }
            live.restoreWorldState(null, REGISTRIES);
            assertEquals(0, live.keyId()); assertFalse(live.opened()); assertTrue(live.isEmpty());
            assertFalse(live.hasUnreadableWorldState());
            assertEquals(runtime().save(REGISTRIES), live.saveWorldState(REGISTRIES));
            // An existing typed record is not the absence case, even with missing required fields.
            for (String required : new String[] {"schema_version", "size", "key_id", "opened", "Items"}) {
                var malformed = live.save(REGISTRIES); malformed.remove(required);
                live.restoreWorldState(malformed, REGISTRIES);
                assertTrue(live.hasUnreadableWorldState()); assertEquals(malformed, live.saveWorldState(REGISTRIES));
                live.restoreWorldState(null, REGISTRIES);
            }
        }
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
