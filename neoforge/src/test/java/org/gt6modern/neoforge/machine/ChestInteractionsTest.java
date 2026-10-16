// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseEntityBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class ChestInteractionsTest {
    private static CatalogChestRuntime chest() { return new CatalogChestRuntime(() -> {}, p -> true); }
    private static ItemStack named(net.minecraft.world.item.Item item, int count) {
        ItemStack result = new ItemStack(item, count);
        result.set(DataComponents.CUSTOM_NAME, Component.literal("preserved"));
        return result;
    }
    @Test void mergesExactComponentsInAll36BeforeTakingPlainStackableIntoMainOnly() {
        var source = chest(); var target = new SimpleContainer(36);
        source.setItem(0, named(Items.DIAMOND, 3));
        source.setItem(1, new ItemStack(Items.COAL, 7));
        source.setItem(2, named(Items.EMERALD, 5));
        target.setItem(0, named(Items.DIAMOND, 63));
        var plan = ChestInteractions.preview(source, target);
        assertEquals(8, plan.count());
        assertEquals(3, source.getItem(0).getCount(), "preview never mutates");
        assertEquals(63, target.getItem(0).getCount());
        plan.commit(source, target);
        assertEquals(64, target.getItem(0).getCount());
        assertEquals(2, source.getItem(0).getCount());
        assertEquals(5, source.getItem(2).getCount(), "named stage is skipped after any earlier success");
        assertTrue(target.getItem(9).is(Items.COAL));
        for (int i = 1; i < 9; i++) assertTrue(target.getItem(i).isEmpty());
    }
    @Test void laterStagesOnlyRunWhenEarlierStagesTransferredNothing() {
        var source = chest(); var target = new SimpleContainer(36);
        source.setItem(0, named(Items.DIAMOND, 5));
        ItemStack damaged = new ItemStack(Items.IRON_SWORD); damaged.setDamageValue(10);
        source.setItem(1, damaged);
        source.setItem(2, new ItemStack(Items.SADDLE));
        var first = ChestInteractions.preview(source, target);
        assertEquals(5, first.count()); first.commit(source, target);
        assertEquals(Component.literal("preserved"), target.getItem(9).get(DataComponents.CUSTOM_NAME));
        assertEquals(10, source.getItem(1).getDamageValue());
        var second = ChestInteractions.preview(source, target);
        assertEquals(1, second.count()); second.commit(source, target);
        assertEquals(10, target.getItem(10).getDamageValue());
        assertTrue(source.getItem(2).is(Items.SADDLE));
        var third = ChestInteractions.preview(source, target);
        assertEquals(1, third.count()); third.commit(source, target);
        assertTrue(target.getItem(11).is(Items.SADDLE));
        assertTrue(source.isEmpty());
    }
    @Test void fullOrRefusingInventoryIsUntouchedAndActualPartialAcceptanceIsCounted() {
        var source = chest(); var target = new SimpleContainer(36);
        source.setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
        for (int i = 0; i < 36; i++) target.setItem(i, new ItemStack(Items.DIRT, 64));
        assertEquals(0, ChestInteractions.preview(source, target).count());
        target.setItem(35, new ItemStack(Items.ENDER_PEARL, 15));
        var partial = ChestInteractions.preview(source, target);
        assertEquals(1, partial.count()); partial.commit(source, target);
        assertEquals(15, source.getItem(0).getCount()); assertEquals(16, target.getItem(35).getCount());
        var refusing = new SimpleContainer(36) {
            @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
        };
        assertEquals(0, ChestInteractions.preview(source, refusing).count());
    }
    @Test void heldToolStateUpdatedAfterPreviewIsNotOverwrittenByCommit() {
        var source = chest(); var target = new SimpleContainer(36);
        ItemStack tool = new ItemStack(Items.IRON_SWORD);
        target.setItem(0, tool); source.setItem(0, new ItemStack(Items.COAL, 2));
        var plan = ChestInteractions.preview(source, target);
        target.getItem(0).setDamageValue(13);
        plan.commit(source, target);
        assertEquals(13, target.getItem(0).getDamageValue());
        assertEquals(2, target.getItem(9).getCount());
    }
    @Test void sourceExplosionConsumesOneRandomDrawPerSlotAndNeverAppliesTwice() {
        for (String id : new String[] {"0177", "7300183", "500178", "526", "550"}) {
            BaseEntityBlock block = (BaseEntityBlock) Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/storage_item/" + id)).get();
            MachineBlockEntity host = (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            net.minecraft.world.Container inventory = host.chest() != null ? host.chest() : host.locker();
            var originals = new java.util.ArrayList<ItemStack>();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = named(host.chest() != null ? Items.DIAMOND : Items.DIAMOND_BOOTS, host.chest() != null ? i + 1 : 1);
                stack.set(DataComponents.CUSTOM_NAME, Component.literal("preserved-" + id + "-" + i));
                originals.add(stack.copy()); inventory.setItem(i, stack);
            }
            RandomSource expected = RandomSource.create(12936);
            boolean[] survives = new boolean[inventory.getContainerSize()];
            for (int i = 0; i < survives.length; i++) survives[i] = expected.nextInt(3) == 0;
            var pool = new EnderGarbageItemPool();
            for (long seed : new long[] {12936, 999}) {
                host.applyChestLockerExplosion(RandomSource.create(seed), pool);
                int pooledTotal = 0, survivingTotal = 0;
                for (int i = 0; i < survives.length; i++) {
                    var original = originals.get(i); var survivor = inventory.getItem(i);
                    int pooled = 0;
                    for (int slot = 0; slot < pool.getSlots(); slot++) {
                        if (ItemStack.isSameItemSameComponents(original, pool.getStackInSlot(slot))) pooled += pool.getQuantityInSlot(slot);
                    }
                    assertEquals(survives[i] ? original.getCount() : 0, survivor.getCount(), id + " slot " + i);
                    if (survives[i]) assertTrue(ItemStack.matches(original, survivor), id + " survivor components " + i);
                    assertEquals(survives[i] ? 0 : original.getCount(), pooled, id + " whole-slot garbage recovery " + i);
                    assertEquals(original.getCount(), survivor.getCount() + pooled, id + " exclusive recovery " + i);
                    pooledTotal += pooled; survivingTotal += survivor.getCount();
                }
                assertEquals(originals.stream().mapToInt(ItemStack::getCount).sum(), pooledTotal + survivingTotal);
                assertTrue(pooledTotal > 0 && survivingTotal > 0, "fixture must exercise both source branches");
            }
        }
    }
}
