// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.UUID;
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

class CatalogMechanicalSafeRuntimeTest {
    private static final UUID OWNER = UUID.fromString("4cbb55d1-89bb-4d8d-96cb-62064d9cd870");
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogMechanicalSafeRuntime runtime() {
        return new CatalogMechanicalSafeRuntime(() -> {}, player -> true);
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

    @Test void nullPlayerNeverClaimsOrOpensEvenWhenHostPredicateReturnsTrue() {
        var runtime = runtime();
        assertFalse(runtime.allowInteraction(null));
        assertFalse(runtime.stillValid(null));
        runtime.placedBy(null);
        assertNull(runtime.owner());
    }

    @Test void mechanicalSelectorDoesNotClaimKeyLockedSafeOrUnrelatedStorage() {
        assertFalse(CatalogMechanicalSafeRuntime.handles(null));
        for (var entry : MachineCatalog.loadDefault().entries()) {
            boolean expected = entry.legacyClass().equals("MultiTileEntitySafeMechanical");
            assertEquals(expected, CatalogMechanicalSafeRuntime.handles(entry), entry.id().toString());
            if (expected) {
                assertEquals(entry.legacyId() == 2000 ? 64 : 16,
                    CatalogMechanicalSafeRuntime.maxItemStack(entry));
            }
        }
    }

    @Test void runtimeHasNoAutomationInterfaceOrPublicHandlerFactory() {
        assertFalse(IItemHandler.class.isAssignableFrom(CatalogMechanicalSafeRuntime.class));
        assertTrue(Arrays.stream(CatalogMechanicalSafeRuntime.class.getMethods())
            .noneMatch(method -> IItemHandler.class.isAssignableFrom(method.getReturnType())));
    }

    @Test void ownerAndAllFifteenSlotsRoundTripWithComponents() {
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
        saved.putUUID("owner", OWNER);
        var restored = runtime();
        restored.load(saved, REGISTRIES);
        assertEquals(OWNER, restored.owner());
        for (int slot = 0; slot < 15; slot++) assertTrue(ItemStack.matches(source.getItem(slot), restored.getItem(slot)));
        assertEquals(saved, restored.save(REGISTRIES));
    }

    @Test void emptySavedSafeIsExplicitlyUnclaimed() {
        CompoundTag tag = runtime().save(REGISTRIES);
        assertFalse(tag.contains("owner"));
        assertEquals(1, tag.getInt("schema_version"));
        assertEquals(15, tag.getInt("size"));
        assertTrue(tag.getList("Items", 10).isEmpty());
        var restored = runtime();
        restored.load(tag, REGISTRIES);
        assertNull(restored.owner());
        assertTrue(restored.isEmpty());
    }

    @Test void malformedOwnerCannotUnlockOrPartiallyReplaceAnExistingSafe() {
        assertRejectedAtomically(tag -> tag.putString("owner", OWNER.toString()));
        assertRejectedAtomically(tag -> tag.putIntArray("owner", new int[]{1, 2, 3}));
        assertRejectedAtomically(tag -> tag.putInt("schema_version", 2));
        assertRejectedAtomically(tag -> tag.putInt("size", 16));
        assertRejectedAtomically(tag -> tag.remove("Items"));
        assertRejectedAtomically(tag -> {
            ListTag wrong = new ListTag();
            wrong.add(StringTag.valueOf("bad inventory"));
            tag.put("Items", wrong);
        });
    }

    @Test void badOrDuplicateSlotRejectsTheCompleteDraftIncludingItsOwner() {
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putInt("Slot", 15));
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).remove("Slot"));
        assertRejectedAtomically(tag -> {
            ListTag items = tag.getList("Items", 10);
            items.add(items.getCompound(0).copy());
        });
        assertRejectedAtomically(tag -> tag.getList("Items", 10).getCompound(0).putInt("count", 65));
    }

    @Test void opaqueWorldStateIsPreservedUntilASupportedRestore() {
        var donor = runtime();
        donor.setItem(14, new ItemStack(Items.DIAMOND, 7));
        CompoundTag supported = donor.save(REGISTRIES);
        supported.putUUID("owner", OWNER);
        CompoundTag unsupported = supported.copy();
        unsupported.putInt("schema_version", Integer.MAX_VALUE);
        CompoundTag malformed = supported.copy();
        malformed.putString("owner", OWNER.toString());
        for (net.minecraft.nbt.Tag raw : java.util.List.of(unsupported, malformed, StringTag.valueOf("bad safe"))) {
            var restored = runtime();
            assertFalse(restored.hasUnreadableWorldState());
            restored.restoreWorldState(raw, REGISTRIES);
            assertTrue(restored.hasUnreadableWorldState());
            assertTrue(restored.isEmpty());
            assertEquals(raw, restored.saveWorldState(REGISTRIES));
            if (raw instanceof CompoundTag) assertNotSame(raw, restored.saveWorldState(REGISTRIES));
            var reloaded = runtime();
            reloaded.restoreWorldState(restored.saveWorldState(REGISTRIES), REGISTRIES);
            assertTrue(reloaded.hasUnreadableWorldState());
            assertEquals(raw, reloaded.saveWorldState(REGISTRIES));
            reloaded.restoreWorldState(supported, REGISTRIES);
            assertFalse(reloaded.hasUnreadableWorldState());
            assertEquals(OWNER, reloaded.owner());
            assertEquals(7, reloaded.getItem(14).getCount());
            assertEquals(supported, reloaded.saveWorldState(REGISTRIES));
        }
    }

    @Test void removalScattersEverySlotExactlyOnceWithoutResettingTheWorldOwner() {
        var runtime = runtime();
        for (int slot = 0; slot < 15; slot++) runtime.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
        CompoundTag tag = runtime.save(REGISTRIES);
        tag.putUUID("owner", OWNER);
        runtime.load(tag, REGISTRIES);
        var removed = runtime.takeContentsForRemoval();
        assertEquals(15, removed.size());
        assertEquals(120, removed.stream().mapToInt(ItemStack::getCount).sum());
        assertTrue(runtime.isEmpty());
        assertTrue(runtime.takeContentsForRemoval().isEmpty());
        assertEquals(OWNER, runtime.owner());
        assertTrue(runtime.save(REGISTRIES).getList("Items", 10).isEmpty());
    }

    private static void assertRejectedAtomically(Consumer<CompoundTag> corruption) {
        AtomicInteger dirty = new AtomicInteger();
        var live = new CatalogMechanicalSafeRuntime(dirty::incrementAndGet, player -> true);
        live.setItem(14, new ItemStack(Items.EMERALD, 23));
        CompoundTag initial = live.save(REGISTRIES);
        initial.putUUID("owner", OWNER);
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
