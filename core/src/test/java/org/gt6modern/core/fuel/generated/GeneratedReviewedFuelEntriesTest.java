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

    private static final int EXPECTED_ROW_COUNT = 120;
    private static final String EXPECTED_DIGEST = "fdb4e3ff051853f3dfade728f70dfea07f1d7209e9bf3b7c7ad3f2bab72ef476";

    @Test
    void everyReviewedRowMatchesTheLockedDigest() throws Exception {
        var canonical = new StringBuilder();
        int rows = 0;
        for (List<FuelEntry> list : allLists()) {
            for (FuelEntry entry : list) {
                if (rows++ > 0) canonical.append('\n');
                canonical.append(canonicalForm(entry));
            }
        }
        var digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var hex = new StringBuilder();
        for (byte value : digest) hex.append(String.format("%02x", value));
        assertEquals(EXPECTED_ROW_COUNT, rows, "reviewed fuel row count");
        assertEquals(EXPECTED_DIGEST, hex.toString(),
            "every map, input, form, amount, rate, duration and by-product is locked by this digest");
    }

    @Test
    void fluidInputsAreUniquePerMapRegardlessOfAmount() {
        for (List<FuelEntry> list : allLists()) {
            var seen = new HashSet<String>();
            for (FuelEntry entry : list) {
                if (entry.inputFluid() == null || entry.inputMaterial() != null
                    || entry.inputItemId() != null) continue;
                String identity = entry.map().id() + "|" + entry.inputFluid().fluidId().value();
                assertTrue(seen.add(identity),
                    "two entries share the fluid input " + identity
                        + "; FuelMap.find first-match would be ambiguous");
            }
        }
    }

    private static String canonicalForm(FuelEntry entry) {
        String input;
        if (entry.inputMaterial() != null) {
            input = "MAT:" + entry.inputMaterial() + "|" + entry.inputForm();
        } else if (entry.inputItemId() != null) {
            input = "ITEM:" + entry.inputItemId();
        } else {
            input = "FLUID:" + entry.inputFluid().fluidId().value() + "|"
                + entry.inputFluid().amountMb();
        }
        var fluidOuts = entry.fluidOutputs().stream()
            .map(volume -> volume.fluidId().value() + ":" + volume.amountMb())
            .collect(java.util.stream.Collectors.joining(","));
        var itemOuts = entry.itemOutputs().stream()
            .map(yield -> yield.material() + ":" + yield.form() + ":" + yield.count())
            .collect(java.util.stream.Collectors.joining(","));
        return entry.map().id() + "|" + input + "|" + entry.burnRatePerTick() + "|"
            + entry.burnDurationTicks() + "|" + fluidOuts + "|" + itemOuts;
    }
}
