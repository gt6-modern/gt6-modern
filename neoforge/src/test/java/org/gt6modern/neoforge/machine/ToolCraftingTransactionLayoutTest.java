// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.neoforge.recipe.SourceCraftingIngredient;
import org.gt6modern.neoforge.recipe.SourceCraftingLayout;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

/** Geometry regression for Loader_Tools304; native acceptance verifies real Iron/knife payment. */
class ToolCraftingTransactionLayoutTest {
    @Test void effectiveSupplierRetainsPaddedFileHeadMould() {
        var positioned = CraftingInput.ofPositioned(3, 3, grid(1, 4, 5));
        var effective = new ArrayList<>(positioned.input().items());
        // A replacement supplier may have another count; geometry and original inputs stay unchanged.
        effective.set(0, effective.get(0).copyWithCount(2));
        var rebuilt = ToolCraftingTransaction.effectiveInput(positioned, effective);
        assertTrue(fileHead().matches(rebuilt, null));
        assertEquals(3, SourceCraftingLayout.of(rebuilt).width());
        assertEquals(3, SourceCraftingLayout.of(rebuilt).height());
        assertEquals(positioned.input().size(), rebuilt.size());
        for (int slot = 0; slot < effective.size(); slot++)
            assertTrue(ItemStack.matches(effective.get(slot), rebuilt.getItem(slot)), "trimmed slot " + slot);
        assertEquals(1, positioned.input().getItem(0).getCount());
    }

    @Test void reconstructionDoesNotTranslateOrReflectSourcePattern() {
        for (var physical : List.of(grid(0, 3, 4), grid(1, 4, 3))) {
            var positioned = CraftingInput.ofPositioned(3, 3, physical);
            var rebuilt = ToolCraftingTransaction.effectiveInput(positioned, positioned.input().items());
            assertFalse(fileHead().matches(rebuilt, null), "shifted/reflected mould must remain invalid");
        }
    }

    @Test void sourcePermittedVerticalOffsetRemainsValid() {
        var positioned = CraftingInput.ofPositioned(3, 3, grid(4, 7, 8));
        var rebuilt = ToolCraftingTransaction.effectiveInput(positioned, positioned.input().items());
        assertTrue(fileHead().matches(rebuilt, null));
        assertEquals(positioned.top(), SourceCraftingLayout.of(rebuilt).top());
    }

    @Test void fullGridAndBottomRightInputsKeepTrimmedSlotOrder() {
        for (var physical : List.of(grid(0, 4, 8), grid(7, 8, 5))) {
            var positioned = CraftingInput.ofPositioned(3, 3, physical);
            var rebuilt = ToolCraftingTransaction.effectiveInput(positioned, positioned.input().items());
            assertEquals(positioned.input().width(), rebuilt.width());
            assertEquals(positioned.input().height(), rebuilt.height());
            assertEquals(positioned.left(), SourceCraftingLayout.of(rebuilt).left());
            assertEquals(positioned.top(), SourceCraftingLayout.of(rebuilt).top());
            for (int slot = 0; slot < rebuilt.size(); slot++)
                assertTrue(ItemStack.matches(positioned.input().getItem(slot), rebuilt.getItem(slot)));
        }
    }

    private static List<ItemStack> grid(int firstPlate, int secondPlate, int knife) {
        var grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(firstPlate, new ItemStack(Items.IRON_INGOT));
        grid.set(secondPlate, new ItemStack(Items.IRON_INGOT));
        grid.set(knife, new ItemStack(Items.FLINT));
        return grid;
    }

    private static SourceCraftingRecipe fileHead() {
        // Test stand-ins isolate source geometry; do not register a substitute production recipe.
        return new SourceCraftingRecipe(List.of(" P ", " Pk"), Map.of(
            "P", new SourceCraftingIngredient(Optional.of(Ingredient.of(Items.IRON_INGOT)), Optional.empty()),
            "k", new SourceCraftingIngredient(Optional.of(Ingredient.of(Items.FLINT)), Optional.empty())),
            false, new ItemStack(Items.PAPER), Map.of(
                "sourceEntryKey", "fixture/Loader_Tools304", "legacyPath", "Loader_Tools.java",
                "legacyLines", "304", "legacySymbol", "toolHeadFile"));
    }
}
