// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.Test;

/** canCraftInDimensions must claim only grids that fit the recipe's untrimmed source pattern. */
final class SourceCraftingRecipeTest {
    @Test
    void threeWideSourcePatternDoesNotClaimTwoByTwoCapacity() {
        // MultiItemTechnological218 DEF_REV: "x  ", " P ", "   " is a 3x3 untrimmed source mould.
        var recipe = recipe(List.of("x  ", " P ", "   "));
        assertTrue(recipe.canCraftInDimensions(3, 3), "3x3 grid hosts the 3x3 source mould");
        assertFalse(recipe.canCraftInDimensions(2, 2), "3-wide source pattern must not claim 2x2 capacity");
        assertFalse(recipe.canCraftInDimensions(2, 3), "3-wide source pattern must not claim a 2-column grid");
        assertFalse(recipe.canCraftInDimensions(3, 2), "3-row source pattern must not claim a 2-row grid");
    }

    @Test
    void narrowOneByTwoSourcePatternFitsOneByTwoButNotOneByOne() {
        var recipe = recipe(List.of("h", "P"));
        assertTrue(recipe.canCraftInDimensions(1, 2), "narrow 1x2 source pattern fits its exact grid");
        assertTrue(recipe.canCraftInDimensions(3, 3), "bigger grids also host the narrow pattern");
        assertFalse(recipe.canCraftInDimensions(1, 1), "1x2 source pattern must not claim 1x1 capacity");
        assertFalse(recipe.canCraftInDimensions(2, 1), "1x2 source pattern must not claim a one-row grid");
    }

    @Test
    void leadingSourceWhitespaceColumnsStillCountTowardRequiredWidth() {
        var recipe = recipe(List.of(" h", " P"));
        assertFalse(recipe.canCraftInDimensions(1, 2),
            "the trimmed core is one column wide, but the untrimmed source mould needs two columns");
        assertTrue(recipe.canCraftInDimensions(2, 2), "2-column grids host the leading-whitespace source mould");
    }

    @Test
    void capacityContractStaysConsistentWithRealMatching() {
        // Existing SourceCraftingPattern semantics: the source mould matches only at its
        // untrimmed position and rejects translated inputs.
        var wide = recipe(List.of("x  ", " P ", "   "));
        assertTrue(wide.matches(CraftingInput.of(3, 3, grid("x   P    ")), null));
        assertFalse(wide.matches(CraftingInput.of(3, 3, grid(" x   P   ")), null));
        var narrow = recipe(List.of("h", "P"));
        assertTrue(narrow.matches(CraftingInput.of(1, 2, grid("hP")), null));
        assertFalse(narrow.matches(CraftingInput.of(1, 1, List.of(new ItemStack(Items.STICK))), null));
        // The leading-whitespace mould can only match when its items sit in the source
        // column, so a one-column grid genuinely lacks the capacity it must not claim.
        var padded = recipe(List.of(" h", " P"));
        assertTrue(padded.matches(CraftingInput.of(2, 2, grid(" h P")), null));
        assertFalse(padded.matches(CraftingInput.of(1, 2, grid("hP")), null));
    }

    private static SourceCraftingRecipe recipe(List<String> pattern) {
        return new SourceCraftingRecipe(pattern, Map.of(
            "x", item(Items.STICK),
            "h", item(Items.STICK),
            "P", item(Items.FLINT)), false, new ItemStack(Items.ARROW), provenance());
    }

    private static SourceCraftingIngredient item(net.minecraft.world.item.Item item) {
        return new SourceCraftingIngredient(Optional.of(Ingredient.of(item)), Optional.empty());
    }

    private static List<ItemStack> grid(String physical) {
        return physical.chars().mapToObj(symbol -> switch ((char) symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'x', 'h' -> new ItemStack(Items.STICK);
            case 'P' -> new ItemStack(Items.FLINT);
            default -> throw new IllegalArgumentException("Unexpected grid symbol " + (char) symbol);
        }).toList();
    }

    private static Map<String, String> provenance() {
        return Map.of("sourceEntryKey", "fixture", "legacyPath", "fixture",
            "legacyLines", "1", "legacySymbol", "CR.shapeless");
    }
}
