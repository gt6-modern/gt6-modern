/*
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.ObjIntConsumer;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class CatalogMassStorageBoundedRemovalTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void removesMillionStoneWithExplicitSurplusSink() {
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(1_000_000, () -> {}, () -> true);
        ItemStack template = new ItemStack(Items.STONE);
        template.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("bounded-test"));
        CompoundTag payload = new CompoundTag();
        payload.putString("k", "v");
        template.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(payload));
        ItemStack templateSnapshot = template.copy();
        ItemStack remainder = runtime.insert(template, false);
        assertTrue(remainder.isEmpty());

        CompoundTag saved = runtime.save(REGISTRIES);
        saved.putInt("whole", 1_000_000);
        runtime.load(saved, REGISTRIES);
        assertEquals(1_000_000, runtime.wholeCount());

        AtomicInteger callbackInvocations = new AtomicInteger();
        AtomicInteger surplusQuantity = new AtomicInteger();
        AtomicReference<ItemStack> surplusTemplate = new AtomicReference<>();
        ObjIntConsumer<ItemStack> surplusSink = (stack, count) -> {
            callbackInvocations.incrementAndGet();
            surplusQuantity.addAndGet(count);
            surplusTemplate.set(stack.copy());
        };

        CatalogMassStorageRuntime.Removal removal = runtime.takeForRemoval(REGISTRIES, surplusSink);

        List<ItemStack> drops = removal.drops();
        assertEquals(512, drops.size());
        ItemStack first = drops.get(0);
        for (ItemStack drop : drops) {
            assertEquals(64, drop.getCount());
            assertTrue(ItemStack.isSameItemSameComponents(templateSnapshot, drop));
        }
        int sum = 0;
        for (ItemStack drop : drops) {
            sum += drop.getCount();
        }
        assertEquals(32768, sum);

        assertEquals(1, callbackInvocations.get());
        assertEquals(967232, surplusQuantity.get());
        ItemStack surplus = surplusTemplate.get();
        assertNotNull(surplus);
        assertEquals(1, surplus.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(templateSnapshot, surplus));

        assertEquals(0, runtime.wholeCount());
    }
    @Test
    void testSinkFailureReentryAndOnceOnlyOwnerCommit() {
        CatalogMassStorageRuntime rt = new CatalogMassStorageRuntime(1000000, () -> {}, () -> true);
        rt.insert(new ItemStack(Items.STONE), false);
        CompoundTag t = rt.save(REGISTRIES);
        t.putInt("whole", 1000000);
        rt.load(t, REGISTRIES);
        CompoundTag snapshot = rt.save(REGISTRIES).copy();

        MassStorageRemoval owner = new MassStorageRemoval(rt);

        AtomicInteger successSinkCalls = new AtomicInteger();
        AtomicInteger failedSinkCalls = new AtomicInteger();
        AtomicReference<Throwable> reentryThrowable = new AtomicReference<>();
        AtomicReference<java.util.List<ItemStack>> outerDrops = new AtomicReference<>();
        AtomicInteger capturedCount = new AtomicInteger(-1);
        AtomicInteger otherSinkCalls = new AtomicInteger();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> {
                    failedSinkCalls.incrementAndGet();
                    throw new IllegalStateException("sink failure");
                }));
        org.junit.jupiter.api.Assertions.assertEquals(snapshot, rt.save(REGISTRIES));
        org.junit.jupiter.api.Assertions.assertFalse(owner.removed());
        org.junit.jupiter.api.Assertions.assertEquals(1, failedSinkCalls.get());

        java.util.List<ItemStack> drops = owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> {
            successSinkCalls.incrementAndGet();
            capturedCount.set(count);
            try {
                owner.takeDropsForRemoval(REGISTRIES, false, (stack2, count2) -> otherSinkCalls.incrementAndGet());
            } catch (Throwable throwable) {
                reentryThrowable.set(throwable);
            }
            ItemStack stone1 = new ItemStack(Items.STONE);
            org.junit.jupiter.api.Assertions.assertEquals(1, rt.insert(stone1, false).getCount());
            org.junit.jupiter.api.Assertions.assertTrue(rt.extract(1, false).isEmpty());
            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> rt.setMode(0));
        });
        outerDrops.set(drops);

        org.junit.jupiter.api.Assertions.assertNotNull(reentryThrowable.get());
        org.junit.jupiter.api.Assertions.assertTrue(reentryThrowable.get() instanceof IllegalStateException);
        org.junit.jupiter.api.Assertions.assertEquals(1, successSinkCalls.get());
        org.junit.jupiter.api.Assertions.assertEquals(0, otherSinkCalls.get());
        org.junit.jupiter.api.Assertions.assertEquals(967232, capturedCount.get());
        org.junit.jupiter.api.Assertions.assertEquals(512, outerDrops.get().size());
        org.junit.jupiter.api.Assertions.assertEquals(32768, outerDrops.get().stream().mapToInt(ItemStack::getCount).sum());
        org.junit.jupiter.api.Assertions.assertEquals(0, rt.wholeCount());
        org.junit.jupiter.api.Assertions.assertTrue(owner.removed());
        CompoundTag afterFirst = owner.previewPortableState(REGISTRIES, false).copy();
        org.junit.jupiter.api.Assertions.assertTrue(owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> {
            otherSinkCalls.incrementAndGet();
        }).isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(1, successSinkCalls.get());
        org.junit.jupiter.api.Assertions.assertEquals(0, otherSinkCalls.get());
        org.junit.jupiter.api.Assertions.assertEquals(afterFirst, owner.previewPortableState(REGISTRIES, false));
    }

    @Test
    public void sealedNormalPreservesWholeThroughPreviewsAndRemoval() {
        CatalogMassStorageRuntime runtime =
                new CatalogMassStorageRuntime(1000000, () -> {}, () -> true);
        runtime.insert(new ItemStack(Items.STONE), false);
        CompoundTag tag = runtime.save(REGISTRIES);
        tag.putInt("whole", 1000000);
        runtime.load(tag, REGISTRIES);
        MassStorageRemoval owner = new MassStorageRemoval(runtime);
        runtime.setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);

        CompoundTag before = runtime.save(REGISTRIES);
        CompoundTag first = owner.previewPortableState(REGISTRIES, false);
        CompoundTag second = owner.previewPortableState(REGISTRIES, false);
        assertEquals(first, second);
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(1000000, first.getInt("whole"));

        AtomicInteger sinkCalls = new AtomicInteger();
        java.util.List<ItemStack> dropped = owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> sinkCalls.incrementAndGet());
        assertTrue(dropped.isEmpty());
        assertEquals(0, sinkCalls.get());
        assertEquals(1000000, owner.previewPortableState(REGISTRIES, false).getInt("whole"));

        assertEquals(0, runtime.save(REGISTRIES).getInt("whole"));
        assertTrue(owner.removed());

        AtomicInteger secondSink = new AtomicInteger();
        java.util.List<ItemStack> secondDrop = owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> secondSink.incrementAndGet());
        assertTrue(secondDrop.isEmpty());
        assertEquals(0, secondSink.get());
    }

    @Test
    public void explosionClearsRuntimeAndBlocksSubsequentDeposit() {
        for (boolean sealed : new boolean[]{false, true}) {
            CatalogMassStorageRuntime runtime =
                    new CatalogMassStorageRuntime(1000000, () -> {}, () -> true);
            runtime.insert(new ItemStack(Items.STONE), false);
            CompoundTag tag = runtime.save(REGISTRIES);
            tag.putInt("whole", 1000000);
            runtime.load(tag, REGISTRIES);
            MassStorageRemoval owner = new MassStorageRemoval(runtime);
            if (sealed) {
                runtime.setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);
            }

            CompoundTag previewBefore = owner.previewPortableState(REGISTRIES, true);
            assertEquals(sealed ? 1000000 : 0, previewBefore.getInt("whole"));

            AtomicInteger sinkCalls = new AtomicInteger();
            java.util.List<ItemStack> dropped = owner.takeDropsForRemoval(REGISTRIES, true, (stack, count) -> sinkCalls.incrementAndGet());
            assertTrue(dropped.isEmpty());
            assertEquals(0, sinkCalls.get());
            assertEquals(0, runtime.save(REGISTRIES).getInt("whole"));
            assertTrue(owner.removed());
            assertEquals(previewBefore, owner.previewPortableState(REGISTRIES, true));

            AtomicInteger afterSink = new AtomicInteger();
            java.util.List<ItemStack> afterDrop = owner.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> afterSink.incrementAndGet());
            assertTrue(afterDrop.isEmpty());
            assertEquals(0, afterSink.get());
        }
    }

    private static CatalogMassStorageRuntime filledForBounded(ItemStack template, int whole) {
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(1000000, () -> {}, () -> true);
        runtime.insert(template.copyWithCount(1), false);
        CompoundTag tag = runtime.save(REGISTRIES);
        tag.putInt("whole", whole);
        runtime.load(tag, REGISTRIES);
        return runtime;
    }

    @Test
    public void boundedRemovalHonorsMax1AndThreshold() {
        // max 1 per sink call: IRON_PICKAXE million -> 512 physical drops, one sink taking 999488
        AtomicInteger pickaxeSinkCalls = new AtomicInteger();
        AtomicInteger pickaxeSinkCount = new AtomicInteger();
        CatalogMassStorageRuntime pickaxeRuntime = filledForBounded(new ItemStack(Items.IRON_PICKAXE), 1000000);
        List<ItemStack> pickaxeDrops = pickaxeRuntime.takeForRemoval(REGISTRIES, (ItemStack template, int count) -> {
            pickaxeSinkCalls.incrementAndGet();
            pickaxeSinkCount.addAndGet(count);
        }).drops();
        assertEquals(512, pickaxeDrops.size());
        int pickaxeSum = 0;
        for (ItemStack drop : pickaxeDrops) {
            assertEquals(1, drop.getCount());
            assertEquals(Items.IRON_PICKAXE, drop.getItem());
            pickaxeSum += drop.getCount();
        }
        assertEquals(512, pickaxeSum);
        assertEquals(1, pickaxeSinkCalls.get());
        assertEquals(999488, pickaxeSinkCount.get());

        // STONE 32768: below threshold boundary -> 512 drops, sum 32768, sink 0 calls
        AtomicInteger stoneSinkCalls = new AtomicInteger();
        CatalogMassStorageRuntime stoneRuntime = filledForBounded(new ItemStack(Items.STONE), 32768);
        List<ItemStack> stoneDrops = stoneRuntime.takeForRemoval(REGISTRIES, (ItemStack template, int count) -> {
            stoneSinkCalls.incrementAndGet();
        }).drops();
        assertEquals(512, stoneDrops.size());
        int stoneSum = 0;
        for (ItemStack drop : stoneDrops) {
            stoneSum += drop.getCount();
        }
        assertEquals(32768, stoneSum);
        assertEquals(0, stoneSinkCalls.get());

        // STONE 32769: above threshold -> 512 drops plus one sink call for surplus
        AtomicInteger stoneOverSinkCalls = new AtomicInteger();
        AtomicInteger stoneOverSinkCount = new AtomicInteger();
        CatalogMassStorageRuntime stoneOverRuntime = filledForBounded(new ItemStack(Items.STONE), 32769);
        List<ItemStack> stoneOverDrops = stoneOverRuntime.takeForRemoval(REGISTRIES, (ItemStack template, int count) -> {
            stoneOverSinkCalls.incrementAndGet();
            stoneOverSinkCount.addAndGet(count);
        }).drops();
        assertEquals(512, stoneOverDrops.size());
        assertEquals(32768, stoneOverDrops.stream().mapToInt(ItemStack::getCount).sum());
        assertEquals(1, stoneOverSinkCalls.get());
        // Surplus after 512 physical stacks of 64: 32769 - 32768 = 1.
        assertEquals(1, stoneOverSinkCount.get());

        // STONE 5: below threshold, no sink -> sum 5, runtime 0
        AtomicInteger stoneSmallSinkCalls = new AtomicInteger();
        CatalogMassStorageRuntime stoneSmallRuntime = filledForBounded(new ItemStack(Items.STONE), 5);
        List<ItemStack> stoneSmallDrops = stoneSmallRuntime.takeForRemoval(REGISTRIES).drops();
        int stoneSmallSum = 0;
        for (ItemStack drop : stoneSmallDrops) {
            stoneSmallSum += drop.getCount();
        }
        assertEquals(5, stoneSmallSum);
        assertEquals(0, stoneSmallRuntime.wholeCount());
    }

    @Test
    public void oldRemovalThrowsOnSurplusThenExplicitSinkSucceeds() {
        // STONE million stored with whole=1000000: old no-sink removal should throw, saving unchanged
        CatalogMassStorageRuntime runtime = filledForBounded(new ItemStack(Items.STONE), 1000000);
        CompoundTag before = runtime.save(REGISTRIES);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> runtime.takeForRemoval(REGISTRIES));
        assertEquals(before, runtime.save(REGISTRIES));

        // SAME runtime with explicit sink succeeds: leftover 967232 to sink, runtime drains to 0
        AtomicInteger sinkCalls = new AtomicInteger();
        AtomicInteger sinkCount = new AtomicInteger();
        runtime.takeForRemoval(REGISTRIES, (ItemStack template, int count) -> {
            sinkCalls.incrementAndGet();
            sinkCount.addAndGet(count);
        });
        assertEquals(1, sinkCalls.get());
        assertEquals(967232, sinkCount.get());
        assertEquals(0, runtime.wholeCount());
    }

    @Test
    void boundedRemovalFullDebugIdsNormalAndSealed() {
        String[] ids = {
                "gt6modern:standalone_multi_item_random_tools_9001",
                "gt6modern:standalone_multi_item_random_tools_9998",
                "gt6modern:standalone_multi_item_random_tools_9999",
                "gt6modern:machine/storage_item/32710"
        };
        for (String id : ids) {
            ItemStack debug = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)).getDefaultInstance();
            assertNotNull(debug);
            assertTrue(debug.getItem() != Items.AIR);

            CatalogMassStorageRuntime normal = filledForBounded(debug, 1000000);
            assertNotNull(normal);
            assertEquals(1000000, normal.wholeCount());
            java.util.concurrent.atomic.AtomicInteger normalSinkCalls = new java.util.concurrent.atomic.AtomicInteger();
            MassStorageRemoval normalRemoval = new MassStorageRemoval(normal);
            List<ItemStack> normalDrops = normalRemoval.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> normalSinkCalls.incrementAndGet());
            assertEquals(0, normalDrops.size());
            assertEquals(0, normalSinkCalls.get());
            assertEquals(0, normal.wholeCount());
            assertTrue(normalRemoval.removed());

            CatalogMassStorageRuntime sealed = filledForBounded(debug, 1000000);
            assertNotNull(sealed);
            assertEquals(1000000, sealed.wholeCount());
            sealed.setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);
            java.util.concurrent.atomic.AtomicInteger sealedSinkCalls = new java.util.concurrent.atomic.AtomicInteger();
            MassStorageRemoval sealedRemoval = new MassStorageRemoval(sealed);
            List<ItemStack> sealedDrops = sealedRemoval.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> sealedSinkCalls.incrementAndGet());
            assertEquals(0, sealedDrops.size());
            assertEquals(0, sealedSinkCalls.get());
            assertEquals(0, sealed.wholeCount());
            assertTrue(sealedRemoval.removed());

            CompoundTag portable = sealedRemoval.previewPortableState(REGISTRIES, false);
            assertNotNull(portable);
            assertEquals(1000000, portable.getInt("whole"));
        }
    }

    @Test
    void boundedRemovalSaturatedPoolIsFinalAndNotRestored() {
        CatalogMassStorageRuntime owner = filledForBounded(new ItemStack(Items.STONE), 1000000);
        assertNotNull(owner);
        assertEquals(1000000, owner.wholeCount());

        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        ItemStack template = new ItemStack(Items.STONE);
        assertTrue(pool.deposit(template, Integer.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));

        AtomicInteger sinkCalls = new AtomicInteger();
        MassStorageRemoval removal = new MassStorageRemoval(owner);
        List<ItemStack> drops = removal.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> {
            sinkCalls.incrementAndGet();
            boolean deposited = pool.deposit(stack, count);
            assertTrue(!deposited);
        });

        assertEquals(1, sinkCalls.get());
        assertEquals(0, owner.wholeCount());
        assertTrue(removal.removed());

        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));

        assertEquals(512, drops.size());
        int physical = drops.stream().mapToInt(ItemStack::getCount).sum();
        assertEquals(32768, physical);

        List<ItemStack> repeatDrops = removal.takeDropsForRemoval(REGISTRIES, false, (stack, count) -> {
            sinkCalls.incrementAndGet();
            boolean deposited = pool.deposit(stack, count);
            assertTrue(!deposited);
        });
        assertEquals(0, repeatDrops.size());
        assertEquals(1, sinkCalls.get());
        assertEquals(0, owner.wholeCount());
        assertTrue(removal.removed());
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
    }

}
