// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.minecraft.world.item.crafting.CraftingInput;

/** Raw physical bounds retained separately from vanilla's immutable trimmed input view. */
public interface SourceCraftingLayout {
    Layout gt6modern$sourceLayout();
    void gt6modern$sourceLayout(Layout layout);

    record Layout(int width, int height, int left, int top) {
        public boolean cropped(CraftingInput input) {
            return left != 0 || top != 0 || width != input.width() || height != input.height();
        }
        public int trimmedSlot(int physicalSlot, CraftingInput input) {
            if (physicalSlot < 0) return -1;
            int x = physicalSlot % width - left;
            int y = physicalSlot / width - top;
            return x < 0 || y < 0 || x >= input.width() || y >= input.height() ? -1 : x + y * input.width();
        }
    }

    static Layout of(CraftingInput input) {
        if (input instanceof SourceCraftingLayout carrier && carrier.gt6modern$sourceLayout() != null) {
            return carrier.gt6modern$sourceLayout();
        }
        return new Layout(input.width(), input.height(), 0, 0);
    }
}

