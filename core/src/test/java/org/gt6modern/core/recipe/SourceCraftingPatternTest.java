// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.recipe.crafting.SourceCraftingPattern;
import org.junit.jupiter.api.Test;

class SourceCraftingPatternTest {
    @Test
    void sourceThreeByThreeIngotShapeKeepsItsOutsideWhitespace() {
        // MultiItemTechnological218, DEF_REV is not mirrored.
        var source = new SourceCraftingPattern(List.of("x  ", " P ", "   "), false);
        var origin = source.findMatch(3, 3, accepts("x   P    "));
        assertTrue(origin.isPresent(), "Source origin must match its real untrimmed three-row pattern");
        assertEquals('x', source.symbolAt(0, 0, origin.orElseThrow()));
        assertEquals('P', source.symbolAt(1, 1, origin.orElseThrow()));
        assertTrue(source.findMatch(3, 3, accepts(" x   P   ")).isEmpty(),
            "Translation with identical cropped 2x2 items must not match the source 3x3 mould");
        assertTrue(source.findMatch(3, 3, accepts("  x P    ")).isEmpty(),
            "Curved-plate position is a different source mould, not an implicit mirror");
    }

    @Test
    void compactHfXpPatternCanTranslateAndConsumesNoOutsideSlot() {
        var source = new SourceCraftingPattern(List.of("hf", "xP"), false);
        var shifted = source.findMatch(3, 3, accepts("    hf xP"));
        assertTrue(shifted.isPresent(), "Source width two permits the bottom-right offset in a 3x3 grid");
        assertEquals(new SourceCraftingPattern.Placement(1, 1, false), shifted.orElseThrow());
        assertTrue(source.findMatch(3, 3, accepts("a   hf xP")).isEmpty(), "Extra outside input forbids crafting");
    }

    private static java.util.function.BiPredicate<Character, Integer> accepts(String physicalGrid) {
        return (symbol, slot) -> symbol == (slot < 0 ? ' ' : physicalGrid.charAt(slot));
    }
}
