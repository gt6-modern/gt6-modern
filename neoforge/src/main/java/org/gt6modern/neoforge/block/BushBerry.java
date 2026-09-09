// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.worldgen.BushBerryCatalog;

/** Blockstate names preserve identity without saving enum ordinals. */
public enum BushBerry implements StringRepresentable {
    EMPTY, STRING, BLUEBERRY, CANDLEBERRY, CRANBERRY, CURRANTS_BLACK, CURRANTS_WHITE,
    CURRANTS_RED, BLACKBERRY, RASPBERRY;
    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public BushBerryCatalog.Berry definition() { return BushBerryCatalog.named(getSerializedName()); }
    public ItemStack stack(int count) {
        return this == EMPTY ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse(definition().itemId())), count);
    }
    public static BushBerry fromItem(ItemStack stack) {
        for (BushBerry berry : values()) {
            if (berry != EMPTY && stack.is(berry.stack(1).getItem())) return berry;
        }
        return EMPTY;
    }
}
