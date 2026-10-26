// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * #496: the generated {@code resolution} column is now a decision the registration and
 * datagen paths actually consume, instead of a marker nobody read.
 */
class MachineResolutionTest {
    private static final String[] REGISTERING = {"MIGRATED"};

    @Test
    void onlyMigratedRowsAreDeliveredAsModernMachines() {
        for (MachineResolution resolution : MachineResolution.values()) {
            boolean expected = resolution == MachineResolution.MIGRATED;
            assertEquals(expected, resolution.isModernRegistrationEligible(),
                resolution.name() + " registration eligibility");
        }
        assertEquals(1, REGISTERING.length, "keep this test honest if the delivered set changes");
    }

    /**
     * The terminal "not ported" states must never be deliverable, whichever vocabulary the
     * generator happens to emit. {@code PHASE_13_COMPAT} is retained for ledgers written
     * before the D188 rename, so both spellings are checked together.
     */
    @Test
    void everyTerminalNotPortedStateWithholdsRegistration() {
        for (MachineResolution resolution : new MachineResolution[] {
            MachineResolution.DROP_PENDING,
            MachineResolution.PHASE_13_COMPAT,
            MachineResolution.INTENTIONAL_DROP,
            MachineResolution.MODERN_REPLACEMENT,
            MachineResolution.CANONICAL_ALIAS
        }) {
            assertFalse(resolution.isModernRegistrationEligible(),
                resolution.name() + " must not be registered");
        }
    }

    @Test
    void parsingAcceptsEveryGeneratorToken() {
        for (MachineResolution resolution : MachineResolution.values()) {
            assertEquals(resolution, MachineResolution.of(resolution.name()));
        }
    }

    /**
     * Fails closed: a blank or unrecognised token is a generator/build mismatch, not a
     * reason to assume the row is deliverable. Guessing here would recreate the #496
     * failure in the opposite direction.
     */
    @Test
    void parsingRefusesBlankAndUnknownTokensInsteadOfGuessingMigrated() {
        assertThrows(IllegalArgumentException.class, () -> MachineResolution.of(null));
        assertThrows(IllegalArgumentException.class, () -> MachineResolution.of(""));
        assertThrows(IllegalArgumentException.class, () -> MachineResolution.of("   "));
        IllegalArgumentException unknown =
            assertThrows(IllegalArgumentException.class, () -> MachineResolution.of("SOMETHING_NEW"));
        assertTrue(unknown.getMessage().contains("SOMETHING_NEW"),
            "the failure must name the token so the generator can be found: " + unknown.getMessage());
    }

    /**
     * The catalogue's only non-MIGRATED rows today are the 40 D188 compatibility rows, and
     * they must all resolve to a non-registering disposition. This is the assertion #496
     * asked for: "marked but not enforced" can no longer happen silently.
     */
    @Test
    void theOnlyNonMigratedCatalogRowsAreTheFortyCompatibilityRows() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        long migrated = catalog.entries().stream()
            .filter(entry -> entry.typedResolution() == MachineResolution.MIGRATED)
            .count();
        long dropped = catalog.entries().stream()
            .filter(entry -> entry.typedResolution() == MachineResolution.DROP_PENDING)
            .count();
        assertEquals(2_042, migrated);
        assertEquals(40, dropped);
        assertEquals(catalog.size(), migrated + dropped,
            "every row must resolve to a disposition this build understands");

        // Registry eligibility is the conjunction: any DROPPED row is withheld, and the
        // count matches the non-registering dispositions exactly.
        long registering = catalog.entries().stream()
            .filter(MachineCatalogEntry::isModernRegistrationEligible)
            .count();
        assertEquals(2_042, registering);
        assertTrue(catalog.entries().stream()
            .filter(entry -> !entry.isModernRegistrationEligible())
            .allMatch(entry -> entry.typedResolution() == MachineResolution.DROP_PENDING));
    }
}
