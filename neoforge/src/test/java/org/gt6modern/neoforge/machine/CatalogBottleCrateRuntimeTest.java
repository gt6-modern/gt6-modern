// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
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

    @Test void nineLargeBottleStacksHaveFixedVisualPayloadAndLosslessServerPersistence() throws Exception {
        var server = runtime();
        ItemStack[] expected = new ItemStack[9];
        PotionContents potion = new PotionContents(Potions.LONG_FIRE_RESISTANCE);
        for (int slot = 0; slot < 9; slot++) {
            expected[slot] = slot == 8 ? new ItemStack(Items.POTION) : new ItemStack(Items.GLASS_BOTTLE, 64 - slot);
            if (slot == 8) expected[slot].set(DataComponents.POTION_CONTENTS, potion);
            expected[slot].set(DataComponents.CUSTOM_NAME, Component.literal("large bottle " + slot));
            CompoundTag data = new CompoundTag();
            data.putInt("slot", slot);
            data.putByteArray("payload", new byte[256 * 1024]);
            expected[slot].set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            assertTrue(server.itemHandler().insertItem(slot, expected[slot], false).isEmpty());
        }
        CompoundTag persisted = server.save(REGISTRIES);
        assertTrue(encodedSize(persisted) > 2 * 1024 * 1024, "fixture must exercise multi-megabyte inventory data");
        CompoundTag visual = server.saveVisual(REGISTRIES);
        assertEquals(java.util.Set.of("schema_version", "size", "cells"), visual.getAllKeys());
        assertEquals(1, visual.getInt("schema_version"));
        assertEquals(9, visual.getInt("size"));
        int[] cells = new int[27];
        for (int slot = 0; slot < 9; slot++) cells[slot * 3] = 1;
        cells[24] = 2;
        cells[25] = BuiltInRegistries.FLUID.getId(Fluids.WATER);
        cells[26] = 0xff000000 | potion.getColor();
        assertArrayEquals(cells, visual.getIntArray("cells"));
        assertTrue(encodedSize(visual) < 256, "appearance must remain fixed-size with arbitrarily large components");
        assertEquals(encodedSize(runtime().saveVisual(REGISTRIES)), encodedSize(visual));

        var client = runtime();
        client.loadVisual(visual, REGISTRIES);
        var restored = runtime();
        restored.load(persisted, REGISTRIES);
        var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().getByLegacyId(8700).getFirst();
        ItemStack carrier = new ItemStack(Items.CHEST);
        ItemStack packed = BottleCratePortable.decorateDrops(java.util.List.of(carrier), Items.CHEST, entry,
            server.previewPortableState(REGISTRIES)).getFirst();
        assertEquals(1, packed.getMaxStackSize());
        assertNull(carrier.get(DataComponents.CUSTOM_DATA), "portable decoration must not alias the original carrier");
        var unpacked = runtime();
        unpacked.load(BottleCratePortable.read(packed, Items.CHEST, entry, REGISTRIES).orElseThrow(), REGISTRIES);
        for (int slot = 0; slot < 9; slot++) {
            assertEquals(server.visual(slot), client.visual(slot));
            assertTrue(client.isOccupiedForInteraction(slot, true));
            assertFalse(client.isOccupiedForInteraction(slot, false));
            assertTrue(client.getItem(slot).isEmpty());
            assertTrue(client.itemHandler().extractItem(slot, 64, false).isEmpty());
            assertTrue(ItemStack.matches(expected[slot], server.getItem(slot)));
            assertTrue(ItemStack.matches(expected[slot], restored.itemHandler().extractItem(slot, 64, false)));
            assertTrue(ItemStack.matches(expected[slot], unpacked.itemHandler().extractItem(slot, 64, false)),
                "portable carrier must preserve every component and count, including large potion data");
        }
        assertTrue(restored.isEmpty());
        assertTrue(unpacked.isEmpty());
        assertEquals(persisted, server.save(REGISTRIES), "projection must not change authoritative components or counts");
    }

    @Test void visualProjectionDistinguishesEmptyGlassFilledPotionAndExperienceTint() {
        var server = runtime();
        PotionContents potion = new PotionContents(Potions.LONG_NIGHT_VISION);
        var glass = new ItemStack(Items.GLASS_BOTTLE, 12);
        glass.set(DataComponents.POTION_CONTENTS, potion);
        server.setItem(0, glass);
        for (int slot = 1; slot <= 3; slot++) {
            var item = new net.minecraft.world.item.Item[]{Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION}[slot - 1];
            var stack = new ItemStack(item);
            stack.set(DataComponents.POTION_CONTENTS, potion);
            server.setItem(slot, stack);
        }
        var experience = new ItemStack(Items.EXPERIENCE_BOTTLE, 23);
        experience.set(DataComponents.POTION_CONTENTS, potion);
        server.setItem(4, experience);
        server.setItem(5, new ItemStack(Items.HONEY_BOTTLE, 8));
        var customPotion = new ItemStack(Items.POTION);
        customPotion.set(DataComponents.POTION_CONTENTS, new PotionContents(java.util.Optional.of(Potions.HEALING),
            java.util.Optional.of(0x123456), java.util.List.of()));
        server.setItem(6, customPotion);
        int water = BuiltInRegistries.FLUID.getId(Fluids.WATER);
        assertEquals(new CatalogBottleCrateRuntime.Visual(true, false, 0, 0), server.visual(0));
        for (int slot = 1; slot <= 3; slot++) {
            assertEquals(new CatalogBottleCrateRuntime.Visual(true, true, water, 0xff000000 | potion.getColor()),
                server.visual(slot));
        }
        assertEquals(new CatalogBottleCrateRuntime.Visual(true, true, water,
            0xff000000 | new PotionContents(Potions.LEAPING).getColor()), server.visual(4));
        assertEquals(new CatalogBottleCrateRuntime.Visual(true, true, water, 0), server.visual(5));
        assertEquals(new CatalogBottleCrateRuntime.Visual(true, true, water, 0xff123456), server.visual(6));
        assertEquals(new CatalogBottleCrateRuntime.Visual(false, false, 0, 0), server.visual(8));
        var client = runtime();
        client.loadVisual(server.saveVisual(REGISTRIES), REGISTRIES);
        for (int slot = 0; slot < 9; slot++) {
            assertEquals(server.visual(slot), client.visual(slot));
            assertTrue(client.getItem(slot).isEmpty());
        }
    }

    @Test void visualDecodeIsAtomicDetachedAndNeverNotifiesOrChangesServerOccupancy() {
        AtomicInteger changes = new AtomicInteger();
        var receiver = new CatalogBottleCrateRuntime(changes::incrementAndGet, p -> true, () -> true);
        for (int slot = 1; slot < 9; slot++) receiver.setItem(slot, new ItemStack(Items.GLASS_BOTTLE, 29 + slot));
        CompoundTag persisted = receiver.save(REGISTRIES);
        int changesBefore = changes.get();
        var sender = runtime();
        sender.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
        CompoundTag valid = sender.saveVisual(REGISTRIES);
        receiver.loadVisual(valid, REGISTRIES);
        assertTrue(receiver.isOccupiedForInteraction(0, true));
        assertFalse(receiver.isOccupiedForInteraction(0, false));
        assertFalse(receiver.isOccupiedForInteraction(8, true));
        assertTrue(receiver.isOccupiedForInteraction(8, false));
        for (ItemStack held : new ItemStack[]{ItemStack.EMPTY, new ItemStack(Items.STICK)}) {
            assertFalse(CatalogBottleCrateRuntime.canInsertWholeStack(held));
            assertFalse(!receiver.isOccupiedForInteraction(0, true) && !CatalogBottleCrateRuntime.canInsertWholeStack(held),
                "occupied display must bypass the client PASS-to-offhand preflight even with empty client inventory");
            assertTrue(!receiver.isOccupiedForInteraction(1, true) && !CatalogBottleCrateRuntime.canInsertWholeStack(held),
                "an empty display must still permit the normal offhand attempt");
        }

        for (int invalid = 0; invalid < 13; invalid++) {
            CompoundTag bad = runtime().saveVisual(REGISTRIES);
            int[] cells = bad.getIntArray("cells");
            // Invalid last cells must not publish the earlier empty replacement for slot zero.
            switch (invalid) {
                case 0 -> bad.putInt("schema_version", 2);
                case 1 -> bad.putString("schema_version", "1");
                case 2 -> bad.putInt("size", 8);
                case 3 -> bad.remove("cells");
                case 4 -> bad.putIntArray("cells", new int[26]);
                case 5 -> bad.putIntArray("cells", new int[28]);
                case 6 -> cells[24] = -1;
                case 7 -> cells[24] = 3;
                case 8 -> cells[25] = BuiltInRegistries.FLUID.getId(Fluids.WATER);
                case 9 -> { cells[24] = 1; cells[26] = 0xff123456; }
                case 10 -> { cells[24] = 2; cells[25] = Integer.MAX_VALUE; }
                case 11 -> { cells[24] = 2; cells[25] = BuiltInRegistries.FLUID.getId(Fluids.EMPTY); }
                case 12 -> { cells[24] = 2; cells[25] = BuiltInRegistries.FLUID.getId(Fluids.WATER); cells[26] = 0x80123456; }
                default -> throw new AssertionError();
            }
            assertThrows(IllegalArgumentException.class, () -> receiver.loadVisual(bad, REGISTRIES));
            for (int slot = 0; slot < 9; slot++) assertEquals(sender.visual(slot), receiver.visual(slot));
            assertEquals(persisted, receiver.save(REGISTRIES));
            assertEquals(changesBefore, changes.get());
        }
        valid.getIntArray("cells")[0] = 0;
        assertTrue(receiver.visual(0).occupied(), "decoded appearance must not alias packet arrays");
        receiver.loadVisual(runtime().saveVisual(REGISTRIES), REGISTRIES);
        assertFalse(receiver.visual(0).occupied(), "empty replacement must clear stale appearance");
        assertTrue(receiver.isOccupiedForInteraction(8, false), "empty appearance cannot hide authoritative bottles from interaction");
        assertEquals(persisted, receiver.save(REGISTRIES));
        assertEquals(changesBefore, changes.get());
        assertEquals(0, receiver.saveVisual(REGISTRIES).getIntArray("cells")[0]);
        assertEquals(1, receiver.saveVisual(REGISTRIES).getIntArray("cells")[24], "server projection must ignore a received visual cache");
    }

    private static int encodedSize(CompoundTag tag) throws java.io.IOException {
        var bytes = new java.io.ByteArrayOutputStream();
        try (var output = new java.io.DataOutputStream(bytes)) { net.minecraft.nbt.NbtIo.write(tag, output); }
        return bytes.size();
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
