// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;

class ConstructionFoamSprayStateTest {
    static ItemStack can(int id) { return new ItemStack(BuiltInRegistries.ITEM.get(ConstructionFoamSprayState.id(id))); }
    static void charge(ItemStack stack, int schema, int remaining) {
        CompoundTag custom = new CompoundTag(), charge = new CompoundTag();
        charge.putInt("schema", schema); charge.putInt("remaining", remaining);
        custom.put(ConstructionFoamSprayState.KEY, charge); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
    }
    @Test void exactSixtyEightIdentitiesAndSourcePalette() {
        for (int id = 0, matches = 0; id <= 1200; id++) {
            var profile = ConstructionFoamSprayState.profile(ConstructionFoamSprayState.id(id));
            boolean expected = id >= 1100 && id <= 1163 || id >= 1196 && id <= 1199;
            assertEquals(expected, profile.isPresent(), "id=" + id);
            if (expected) { matches++; assertInstanceOf(ConstructionFoamSprayItem.class, can(id).getItem()); }
            if (id == 1200) assertEquals(68, matches);
            if (id >= 1100 && id <= 1163) {
                assertEquals(((id - 1100) % 32) / 2, profile.orElseThrow().color());
                assertEquals(id >= 1132, profile.orElseThrow().owned());
            }
        }
        assertTrue(ConstructionFoamSprayState.profile(net.minecraft.resources.ResourceLocation.parse(
            "other:standalone_multi_item_random_tools_1100")).isEmpty());
    }
    @Test void everyFullCanHas256PaidTransitionsAndNoUsefulEmptyCharge() {
        for (int full : java.util.stream.IntStream.concat(java.util.stream.IntStream.range(0, 32).map(i -> 1100 + 2 * i),
                java.util.stream.IntStream.of(1196, 1198)).toArray()) {
            ItemStack stack = can(full); stack.set(DataComponents.CUSTOM_NAME, Component.literal("retained"));
            for (int use = 0; use < 256; use++) {
                assertEquals(2560 - 10 * use, ConstructionFoamSprayState.remaining(stack));
                ItemStack prior = stack.copy();
                stack = ConstructionFoamSprayState.afterUse(stack);
                assertFalse(stack.isEmpty()); assertEquals(1, stack.getCount());
                assertEquals(2560 - 10 * use, ConstructionFoamSprayState.remaining(prior));
                assertEquals("retained", stack.get(DataComponents.CUSTOM_NAME).getString());
            }
            assertEquals(ConstructionFoamSprayState.id(999), BuiltInRegistries.ITEM.getKey(stack.getItem()));
            assertEquals(0, ConstructionFoamSprayState.remaining(stack));
            assertFalse(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(ConstructionFoamSprayState.KEY));
        }
    }
    @Test void malformedAndShortChargesNeverMintCapacityOrUnderflow() {
        assertEquals(0, ConstructionFoamSprayState.remaining(can(1101)));
        for (int id : new int[]{1100, 1101}) for (int amount : new int[]{-1, 0, 1, 9, 2561}) {
            ItemStack stack = can(id); charge(stack, 1, amount);
            assertTrue(ConstructionFoamSprayState.afterUse(stack).isEmpty());
        }
        ItemStack future = can(1100); charge(future, 2, 2560);
        assertEquals(0, ConstructionFoamSprayState.remaining(future));
        CompoundTag malformed = new CompoundTag(); malformed.put(ConstructionFoamSprayState.KEY, StringTag.valueOf("opaque"));
        future.set(DataComponents.CUSTOM_DATA, CustomData.of(malformed));
        assertEquals(0, ConstructionFoamSprayState.remaining(future));
        ItemStack finalUse = can(1101); charge(finalUse, 1, 10);
        assertEquals(ConstructionFoamSprayState.id(999), BuiltInRegistries.ITEM.getKey(ConstructionFoamSprayState.afterUse(finalUse).getItem()));
        ItemStack stacked = can(1100); stacked.setCount(2);
        assertTrue(ConstructionFoamSprayState.afterUse(stacked).isEmpty());
        ItemStack shortUse = can(1101); charge(shortUse, 1, 19);
        ItemStack remainder = ConstructionFoamSprayState.afterUse(shortUse);
        assertEquals(9, ConstructionFoamSprayState.remaining(remainder));
        assertTrue(ConstructionFoamSprayState.afterUse(remainder).isEmpty());
    }
}
