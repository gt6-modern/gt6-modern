// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel.generated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.fuel.FuelEntry;
import org.junit.jupiter.api.Test;

/** Consumer coverage for {@link GeneratedReviewedFuelEntries} (zero test references): the reviewed
 * fuel rows are generated data, so the test pins the invariants a generator regression would break
 * (an ambiguous duplicate input inside one map) plus the generation-sign semantics. */
class GeneratedReviewedFuelEntriesTest {
    private static List<List<FuelEntry>> allLists() {
        return List.of(GeneratedReviewedFuelEntries.fluidBed(), GeneratedReviewedFuelEntries.burn(),
                GeneratedReviewedFuelEntries.gas(), GeneratedReviewedFuelEntries.hot(),
                GeneratedReviewedFuelEntries.engine(), GeneratedReviewedFuelEntries.turbine(),
                GeneratedReviewedFuelEntries.plasma(), GeneratedReviewedFuelEntries.magic());
    }

    private static String key(FuelEntry entry) {
        String input;
        if (entry.inputMaterial() != null) {
            input = entry.inputMaterial() + "@" + entry.inputForm();
        } else if (entry.inputItemId() != null) {
            input = entry.inputItemId().toString();
        } else {
            input = entry.inputFluid().fluidId() + "@" + entry.inputFluid().amountMb();
        }
        return entry.map().id() + "|" + input;
    }

    @Test
    void generatedListsAreImmutableAndTheUnionIsNotEmpty() {
        var lists = allLists();
        int total = 0;
        for (List<FuelEntry> list : lists) {
            total += list.size();
            assertThrows(UnsupportedOperationException.class, list::clear);
        }
        assertFalse(total == 0, "the reviewed data must contribute at least one fuel row");
    }

    @Test
    void everyEntryKeepsGenerationRateSemantics() {
        for (List<FuelEntry> list : allLists()) {
            for (FuelEntry entry : list) {
                assertTrue(entry.burnRatePerTick() <= 0,
                        "positive burn rate in " + entry.map().id());
                assertTrue(entry.burnDurationTicks() > 0,
                        "non-positive duration in " + entry.map().id());
            }
        }
    }

    @Test
    void eachMapDeclaresEachInputOnce() {
        for (List<FuelEntry> list : allLists()) {
            Set<String> keys = new HashSet<>();
            for (FuelEntry entry : list) {
                assertTrue(keys.add(key(entry)), "duplicate fuel input: " + key(entry));
            }
            assertEquals(list.size(), keys.size());
        }
    }
}
