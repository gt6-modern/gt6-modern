// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import org.junit.jupiter.api.Test;

class LiquidMotorManufacturingRegistrationTest {
    @Test void concreteLubricantContainersReturnExactEmptiesWithoutChangingStackLimits() {
        var bottle=stack("standalone_multi_item_bottles_32764");
        assertEquals(64,bottle.getMaxStackSize());assertTrue(bottle.getCraftingRemainingItem().is(Items.GLASS_BOTTLE));
        assertEquals(1,bottle.getCraftingRemainingItem().getCount());
        var bucket=stack("lubricant_bucket");assertEquals(1,bucket.getMaxStackSize());assertTrue(bucket.getCraftingRemainingItem().is(Items.BUCKET));
        for(int full:new int[]{2010,2110,2210,2310,2410,2510,2610,2710,2810}) {
            var filled=stack("standalone_multi_item_random_tools_"+full);var empty=stack("standalone_multi_item_random_tools_"+(full-10));
            assertFalse(filled.isEmpty());assertFalse(empty.isEmpty());assertEquals(1,filled.getMaxStackSize());assertEquals(1,empty.getMaxStackSize());
            assertTrue(ItemStack.matches(empty,filled.getCraftingRemainingItem()));assertTrue(empty.getCraftingRemainingItem().isEmpty());
        }
        var mercury=stack("standalone_multi_item_bottles_32765");assertEquals(64,mercury.getMaxStackSize());assertTrue(mercury.getCraftingRemainingItem().is(Items.GLASS_BOTTLE));
    }
    private static ItemStack stack(String path){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+path)));}
}
