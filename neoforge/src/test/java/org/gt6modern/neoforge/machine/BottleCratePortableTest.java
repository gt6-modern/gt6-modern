// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.junit.jupiter.api.Test;

class BottleCratePortableTest {
    private static final HolderLookup.Provider REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final MachineCatalogEntry OAK = MachineCatalog.loadDefault().getByLegacyId(8700).getFirst();
    private static CatalogBottleCrateRuntime runtime() { return new CatalogBottleCrateRuntime(() -> {}, p -> true, () -> true); }

    @Test void decoratesOnlyExistingSingleCarrierAndPreservesComponents() {
        var runtime = runtime();
        ItemStack named = new ItemStack(Items.GLASS_BOTTLE, 12);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Nine-cell payload"));
        runtime.setItem(8, named);
        ItemStack carrier = new ItemStack(Items.CHEST);
        carrier.set(DataComponents.CUSTOM_NAME, Component.literal("Carrier"));
        var loot = BottleCratePortable.decorateDrops(List.of(carrier, new ItemStack(Items.STICK)), Items.CHEST, OAK, runtime.save(REGISTRIES));
        assertNull(carrier.get(DataComponents.CUSTOM_DATA));
        assertEquals(Component.literal("Carrier"), loot.getFirst().get(DataComponents.CUSTOM_NAME));
        assertEquals(1, loot.getFirst().getMaxStackSize());
        assertTrue(loot.get(1).is(Items.STICK));
        var restored = runtime();
        restored.load(BottleCratePortable.read(loot.getFirst(), Items.CHEST, OAK, REGISTRIES).orElseThrow(), REGISTRIES);
        assertEquals(12, restored.getItem(8).getCount());
        assertEquals(named.get(DataComponents.CUSTOM_NAME), restored.getItem(8).get(DataComponents.CUSTOM_NAME));
        assertTrue(BottleCratePortable.decorateDrops(List.of(), Items.CHEST, OAK, runtime.save(REGISTRIES)).isEmpty());
    }

    @Test void emptyCarrierStaysStackableAndNoPayloadMeansFresh() {
        var result = BottleCratePortable.decorateDrops(List.of(new ItemStack(Items.CHEST)), Items.CHEST, OAK, runtime().save(REGISTRIES)).getFirst();
        assertEquals(64, result.getMaxStackSize());
        assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(Items.CHEST), result));
        assertNull(result.get(DataComponents.CUSTOM_DATA));
        assertTrue(BottleCratePortable.read(result, Items.CHEST, OAK, REGISTRIES).isEmpty());
        ItemStack named = new ItemStack(Items.CHEST);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Loot name"));
        CompoundTag otherData = new CompoundTag();
        otherData.putString("unrelated", "retained");
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(otherData));
        var namedDrop = BottleCratePortable.decorateDrops(List.of(named), Items.CHEST, OAK, runtime().save(REGISTRIES)).getFirst();
        assertTrue(ItemStack.isSameItemSameComponents(named, namedDrop));
        assertFalse(namedDrop.get(DataComponents.CUSTOM_DATA).copyTag().contains(BottleCratePortable.ROOT_KEY));
        assertTrue(BottleCratePortable.read(new ItemStack(Items.CHEST), Items.CHEST, OAK, REGISTRIES).isEmpty());
    }

    @Test void nonemptyCarrierRejectsStackedOrWrongIdentityEnvelopesWithoutMutation() {
        var runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 31));
        var single = BottleCratePortable.decorateDrops(List.of(new ItemStack(Items.CHEST)), Items.CHEST, OAK, runtime.save(REGISTRIES)).getFirst();
        var stacked = single.copyWithCount(2);
        assertThrows(IllegalArgumentException.class, () -> BottleCratePortable.read(stacked, Items.CHEST, OAK, REGISTRIES));
        assertEquals(2, stacked.getCount());
        var missingLimit = single.copy();
        missingLimit.remove(DataComponents.MAX_STACK_SIZE);
        assertThrows(IllegalArgumentException.class, () -> BottleCratePortable.read(missingLimit, Items.CHEST, OAK, REGISTRIES));
        CompoundTag invalid = single.get(DataComponents.CUSTOM_DATA).copyTag();
        invalid.getCompound(BottleCratePortable.ROOT_KEY).putString("machine_id", "gt6modern:machine/storage_item/8600189");
        single.set(DataComponents.CUSTOM_DATA, CustomData.of(invalid));
        assertThrows(IllegalArgumentException.class, () -> BottleCratePortable.read(single, Items.CHEST, OAK, REGISTRIES));
        assertEquals(31, runtime.getItem(0).getCount());
    }

    @Test void oneRemovalRetainsPureLootSnapshotAndInvalidatesCachedAutomation() {
        var runtime = runtime();
        runtime.setItem(5, new ItemStack(Items.GLASS_BOTTLE, 11));
        var view = runtime.itemHandler();
        var before = runtime.previewPortableState(REGISTRIES);
        runtime.removeForRemoval(REGISTRIES);
        runtime.removeForRemoval(REGISTRIES);
        assertTrue(runtime.isEmpty());
        assertEquals(before, runtime.previewPortableState(REGISTRIES));
        assertTrue(view.extractItem(5, 64, false).isEmpty());
        assertEquals(8, view.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 8), false).getCount());
        assertThrows(IllegalStateException.class, () -> runtime.load(before, REGISTRIES));
    }
    @Test void eachMaterialCarrierRetainsIdentityAndRejectsAnotherMaterialPayload() {
        var variants = org.gt6modern.core.machine.MaterialStorageVariant.all().stream().filter(v -> !v.bookshelf()).toList();
        var runtime = runtime(); runtime.setItem(8, new ItemStack(Items.GLASS_BOTTLE, 37));
        for (var variant : variants) {
            var entry = variant.entry();
            var carrier = BottleCratePortable.decorateDrops(List.of(new ItemStack(Items.CHEST)), Items.CHEST, entry, runtime.save(REGISTRIES)).getFirst();
            var state = BottleCratePortable.read(carrier, Items.CHEST, entry, REGISTRIES).orElseThrow();
            assertEquals(runtime.save(REGISTRIES), state);
            var other = variants.stream().filter(v -> !v.entry().id().equals(entry.id())).findFirst().orElseThrow().entry();
            assertThrows(IllegalArgumentException.class, () -> BottleCratePortable.read(carrier, Items.CHEST, other, REGISTRIES));
            assertEquals(1, carrier.getMaxStackSize());
            assertTrue(BottleCratePortable.decorateDrops(List.of(), Items.CHEST, entry, state).isEmpty());
        }
    }

    @Test void eachNativeWoodCarrierPreservesItsComponentsRejectsWoodOrMaterialSwapAndEmptyDropsMerge() {
        var content = runtime(); var supplied = new ItemStack(Items.GLASS_BOTTLE, 37);
        supplied.set(DataComponents.CUSTOM_NAME, Component.literal("Native wood bottle payload")); content.setItem(8, supplied);
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) {
            var entry = MachineCatalog.loadDefault().get(wood.bottleCrateId()).orElseThrow();
            var item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(entry.id().toString()));
            var fresh = new ItemStack(item);
            var full = BottleCratePortable.decorateDrops(List.of(fresh), item, entry, content.save(REGISTRIES)).getFirst();
            assertEquals(1, full.getCount()); assertEquals(1, full.getMaxStackSize()); assertTrue(fresh.getComponentsPatch().isEmpty());
            assertEquals(content.save(REGISTRIES), BottleCratePortable.read(full, item, entry, REGISTRIES).orElseThrow());
            var other = org.gt6modern.core.machine.NativeWoodStorageVariant.values()[(wood.ordinal() + 1) % 17];
            for (var wrongEntry : List.of(MachineCatalog.loadDefault().get(other.bottleCrateId()).orElseThrow(),
                    MachineCatalog.loadDefault().getByLegacyId(8600).getFirst())) {
                var wrongItem = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(wrongEntry.id().toString()));
                var forged = new ItemStack(wrongItem); forged.set(DataComponents.CUSTOM_DATA, full.get(DataComponents.CUSTOM_DATA));
                forged.set(DataComponents.MAX_STACK_SIZE, 1);
                assertThrows(IllegalArgumentException.class, () -> BottleCratePortable.read(forged, wrongItem, wrongEntry, REGISTRIES));
            }
            var empty = BottleCratePortable.decorateDrops(List.of(new ItemStack(item)), item, entry, runtime().save(REGISTRIES)).getFirst();
            assertEquals(16, empty.getMaxStackSize()); assertTrue(ItemStack.isSameItemSameComponents(fresh, empty));
            assertNull(empty.get(DataComponents.CUSTOM_DATA));
            assertTrue(BottleCratePortable.decorateDrops(List.of(), item, entry, content.save(REGISTRIES)).isEmpty());
            assertEquals(37, content.getItem(8).getCount());
        }
    }

}
