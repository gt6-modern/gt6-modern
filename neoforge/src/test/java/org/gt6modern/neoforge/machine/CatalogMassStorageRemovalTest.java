// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.gt6modern.core.machine.storage.MassStorageState;
import org.junit.jupiter.api.Test;

final class CatalogMassStorageRemovalTest {

    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static ItemStack stones(int count, String name) {
        ItemStack stack = new ItemStack(Items.STONE, count);
        if (name != null) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
        return stack;
    }

    private static long physicalTotal(List<ItemStack> drops) {
        long total = 0L;
        for (ItemStack drop : drops) {
            total += drop.getCount();
        }
        return total;
    }

    @Test
    void purePreview() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogMassStorageRuntime runtime =
                new CatalogMassStorageRuntime(100, dirty::incrementAndGet, () -> true);
        runtime.insert(stones(70, null), false);

        CompoundTag saved = runtime.save(REGISTRIES);
        int dirtyBefore = dirty.get();

        MassStorageRemoval owner = new MassStorageRemoval(runtime);

        CompoundTag a = owner.previewPortableState(REGISTRIES, false);
        CompoundTag b = owner.previewPortableState(REGISTRIES, false);
        assertEquals(a, b);
        assertEquals(0, a.getInt("whole"));

        CompoundTag savedAfter = runtime.save(REGISTRIES);
        assertEquals(saved, savedAfter);
        assertEquals(dirtyBefore, dirty.get());

        List<ItemStack> drops = owner.takeDropsForRemoval(REGISTRIES, false);
        assertEquals(70L, physicalTotal(drops));
        for (ItemStack drop : drops) {
            assertTrue(drop.getCount() <= drop.getMaxStackSize(), "drop exceeds max stack size");
        }

        CompoundTag afterRemoval = owner.previewPortableState(REGISTRIES, false);
        assertEquals(a, afterRemoval);

        assertTrue(owner.takeDropsForRemoval(REGISTRIES, false).isEmpty());
    }

    @Test
    void sealedPayload() {
        AtomicInteger dirty = new AtomicInteger();
        CatalogMassStorageRuntime runtime =
                new CatalogMassStorageRuntime(100, dirty::incrementAndGet, () -> true);
        runtime.insert(stones(5, "sealed-gold"), false);
        runtime.setMode(MassStorageState.MODE_SEALED);

        MassStorageRemoval owner = new MassStorageRemoval(runtime);

        CompoundTag before = owner.previewPortableState(REGISTRIES, false);

        List<ItemStack> drops = owner.takeDropsForRemoval(REGISTRIES, false);
        assertTrue(drops.isEmpty());

        assertEquals(0, runtime.wholeCount());
        assertTrue(runtime.filterStack().isEmpty());

        CompoundTag cached = owner.previewPortableState(REGISTRIES, false);
        assertEquals(before, cached);
        assertEquals(5, cached.getInt("whole"));

        CatalogMassStorageRuntime fresh =
                new CatalogMassStorageRuntime(100, dirty::incrementAndGet, () -> true);
        fresh.load(cached.copy(), REGISTRIES);
        assertEquals(5, fresh.wholeCount());
        ItemStack restoredFilter = fresh.filterStack();
        assertTrue(restoredFilter.get(DataComponents.CUSTOM_NAME) != null
                && "sealed-gold".equals(restoredFilter.get(DataComponents.CUSTOM_NAME).getString()));

        cached.putInt("whole", 0);
        assertEquals(5, owner.previewPortableState(REGISTRIES, false).getInt("whole"));
    }

    @Test
    void explosion() {
        for (boolean sealed : new boolean[] {false, true}) {
            AtomicInteger dirty = new AtomicInteger();
            CatalogMassStorageRuntime runtime =
                    new CatalogMassStorageRuntime(100, dirty::incrementAndGet, () -> true);
            runtime.insert(stones(5, null), false);
            if (sealed) {
                runtime.setMode(MassStorageState.MODE_SEALED);
            }

            MassStorageRemoval owner = new MassStorageRemoval(runtime);

            CompoundTag preview = owner.previewPortableState(REGISTRIES, true);
            assertEquals(sealed ? 5 : 0, preview.getInt("whole"));
            assertEquals(0L, preview.getLong("partial"));

            assertEquals(5, runtime.wholeCount());

            List<ItemStack> drops = owner.takeDropsForRemoval(REGISTRIES, true);
            assertTrue(drops.isEmpty());

            assertEquals(0, runtime.wholeCount());

            CompoundTag cached = owner.previewPortableState(REGISTRIES, true);
            assertEquals(preview, cached);

            assertTrue(owner.takeDropsForRemoval(REGISTRIES, true).isEmpty());
        }
    }

    @Test
    void testResidualRoundTrip() {
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
        ItemStack nugget = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "nugget", 1);
        ItemStack chunk = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "chunk_gt", 1);
        runtime.insert(nugget, false);
        runtime.insert(chunk, false);

        MassStorageRemoval owner = new MassStorageRemoval(runtime);
        CompoundTag preview = owner.previewPortableState(REGISTRIES, false);
        assertEquals(0L, preview.getLong("whole"));
        assertEquals(1L * org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36L, preview.getLong("partial"));
        assertEquals(3, physicalTotal(owner.takeDropsForRemoval(REGISTRIES, false)));
        assertEquals(0L, runtime.wholeCount());
        assertEquals(0L, runtime.partialUnits());

        CompoundTag cached = owner.previewPortableState(REGISTRIES, false);
        assertEquals(preview, cached);

        CatalogMassStorageRuntime fresh = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
        fresh.load(cached, REGISTRIES);
        assertEquals(0L, fresh.wholeCount());
        assertEquals(1L * org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36L, fresh.partialUnits());

        fresh.insert(chunk.copyWithCount(3), false);
        assertEquals(7L, fresh.wholeCount());
        assertEquals(0L, fresh.partialUnits());
        ItemStack extracted = fresh.extract(7, false);
        assertEquals(7, extracted.getCount());
    }

    @Test
    void testNoLootAndExplosionFractions() {
        for (boolean sealed : new boolean[] { false, true }) {
            CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
            ItemStack nugget = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "nugget", 1);
            ItemStack chunk = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "chunk_gt", 1);
            runtime.insert(nugget, false);
            runtime.insert(chunk, false);
            if (sealed) {
                runtime.setMode(MassStorageState.MODE_SEALED);
            }

            MassStorageRemoval owner = new MassStorageRemoval(runtime);
            CompoundTag preview = owner.previewPortableState(REGISTRIES, true);
            assertEquals(sealed ? 3 : 0, preview.getInt("whole"));
            assertEquals(0L, preview.getLong("partial"));
            assertTrue(owner.takeDropsForRemoval(REGISTRIES, true).isEmpty());
            assertEquals(0L, runtime.wholeCount());
            assertEquals(0L, runtime.partialUnits());
        }

        CatalogMassStorageRuntime sealedFive = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
        sealedFive.insert(org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "nugget", 5), false);
        sealedFive.setMode(MassStorageState.MODE_SEALED);
        MassStorageRemoval sealedOwner = new MassStorageRemoval(sealedFive);
        assertTrue(sealedOwner.takeDropsForRemoval(REGISTRIES, false).isEmpty());
        assertEquals(0L, sealedFive.wholeCount());
        assertEquals(0L, sealedFive.partialUnits());

        CatalogMassStorageRuntime unsealedFive = new CatalogMassStorageRuntime(100, () -> {}, () -> true);
        unsealedFive.insert(org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "nugget", 5), false);
        MassStorageRemoval unsealedOwner = new MassStorageRemoval(unsealedFive);
        assertEquals(5, physicalTotal(unsealedOwner.takeDropsForRemoval(REGISTRIES, false)));
    }
}