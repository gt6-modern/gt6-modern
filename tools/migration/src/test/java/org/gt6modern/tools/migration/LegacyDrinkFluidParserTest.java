// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyDrinkFluidParserTest {
    @Test
    void completePinnedDrinkRegistryPreservesNutritionEffectsAndCompatibilityNames() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var source = Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/gregtech/loaders/a/Loader_Fluids.java"));
        var drinks = LegacyDrinkFluidParser.parse(source);
        assertEquals(345, drinks.size());
        var coconut = drinks.stream().filter(d -> d.legacyFluid().equals("coconutmilk"))
            .findFirst().orElseThrow();
        assertEquals(6, coconut.nutrition());
        assertEquals(0.8F, coconut.saturation());
        assertEquals(List.of(0, 0, 0, 20, 0, 0), coconut.trackers());
        assertEquals(List.of(new LegacyDrinkFluidParser.Effect("Potion.damageBoost.id", 200, 1, 25)),
            coconut.effects());
        assertEquals(411, coconut.sourceLine());
        assertFalse(coconut.eating());
        assertTrue(drinks.stream().anyMatch(d -> d.legacyFluid().equals("mayo") && d.eating()));
        assertTrue(drinks.stream().anyMatch(d -> d.legacyFluid().equals("milk") && d.milk()));
        assertTrue(drinks.stream().anyMatch(d -> d.legacyFluid().equals("water") && d.extinguish()));
        assertTrue(drinks.stream().anyMatch(d -> d.legacyFluid().equals("potion.cavejohnsonsgrenadejuice")
            && d.explosive()));
        assertTrue(drinks.stream().anyMatch(d -> d.legacyFluid().startsWith("binnie.")));
    }

    @Test
    void commentsAreNotRegistrationsAndUnknownConstructorShapeFailsClosed() {
        assertTrue(LegacyDrinkFluidParser.parse("// new FoodStatDrink(garbage);\n").isEmpty());
        assertThrows(IllegalArgumentException.class,
            () -> LegacyDrinkFluidParser.parse("new FoodStatDrink(garbage);"));
    }
}
