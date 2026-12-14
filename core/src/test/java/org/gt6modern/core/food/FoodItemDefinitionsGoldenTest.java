// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.gt6modern.core.machine.FoodTrackerState;
import org.junit.jupiter.api.Test;

/**
 * Pins every field of every audited FoodStat row, including the six tracker values
 * and the two flag bits that {@link FoodItemDefinitionsTest} does not spell out.
 * The golden dump was captured from the positional-literal table before it was
 * rewritten to a named builder, so any transposed or dropped value fails here.
 */
class FoodItemDefinitionsGoldenTest {
    private static final String RESOURCE =
        "org/gt6modern/core/food/food-item-definitions.golden.txt";

    static String render(List<FoodItemDefinition> all) {
        StringBuilder out = new StringBuilder();
        for (FoodItemDefinition d : all) {
            FoodTrackerState.Values t = d.tracker();
            out.append(d.itemId()).append('|')
                .append(d.nutrition()).append('|')
                .append(Float.floatToIntBits(d.saturationModifier())).append('|')
                .append(t.alcohol()).append(',').append(t.caffeine()).append(',').append(t.dehydration())
                .append(',').append(t.sugar()).append(',').append(t.fat()).append(',').append(t.radiation())
                .append('|').append(d.alwaysEdible()).append('|').append(d.ambientEffectFlag())
                .append('|').append(d.rotten()).append('|').append(d.autoDetectEmpty())
                .append('|').append(d.consumptionRemainder().map(Object::toString).orElse("-"))
                .append('|').append(d.craftingRemainder())
                .append('|').append(d.legacyFile()).append('|').append(d.legacyLine()).append('|');
            for (FoodItemDefinition.Effect e : d.effects()) {
                out.append(e.legacySymbol()).append(':').append(e.durationTicks()).append(':')
                    .append(e.amplifier()).append(':').append(e.chancePercent()).append(';');
            }
            out.append('-').append('\n');
        }
        return out.toString();
    }

    @Test
    void everyFieldOfEveryRowMatchesTheSourceGolden() throws IOException {
        String golden;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(RESOURCE)) {
            assertNotNull(in, "missing golden " + RESOURCE);
            golden = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        String actual = render(FoodItemDefinitions.all());
        assertEquals(134, actual.split("\n").length, "row count");
        assertEquals(golden, actual);
    }
}
