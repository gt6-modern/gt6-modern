// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CompleteEnergyCatalogTest {
    @Test
    void loadsEightDistinctSourceFamilies() {
        CompleteEnergyCatalog catalog = CompleteEnergyCatalog.loadDefault();

        assertEquals(8, catalog.entries().size());
        assertEquals(Set.of("EU", "RU", "KU", "HU", "CU", "VIS_IGNIS", "LU", "QU"), catalog.entries().stream()
            .map(EnergyFamilyDefinition::legacySymbol).collect(Collectors.toSet()));

        EnergyFamilyDefinition quantum = catalog.require(StarterEnergyTypes.QUANTUM);
        assertEquals("QU", quantum.legacySymbol());
        assertEquals(EnergyAmountMeaning.QUANTUM_ENERGY, quantum.amountMeaning());
        assertTrue(quantum.negativeSizeAllowed());
        assertTrue(quantum.sizeIrrelevant());
        assertTrue(quantum.exploding());
        assertFalse(quantum.alternating());
        assertFalse(quantum.kinetic());
        assertEquals(140, quantum.sourceLine());

        EnergyFamilyDefinition eu = catalog.require(StarterEnergyTypes.ELECTRICITY);
        assertEquals(EnergySizeMeaning.VOLTAGE, eu.sizeMeaning());
        assertEquals(EnergyAmountMeaning.AMPERAGE, eu.amountMeaning());
        assertTrue(eu.negativeSizeAllowed());
        assertTrue(eu.exploding());
        assertFalse(eu.kinetic());

        EnergyFamilyDefinition ru = catalog.require(StarterEnergyTypes.KINETIC_ROTATION);
        assertEquals(EnergySizeMeaning.ROTATION_SPEED, ru.sizeMeaning());
        assertTrue(ru.kinetic());

        EnergyFamilyDefinition hu = catalog.require(StarterEnergyTypes.HEAT);
        assertTrue(hu.sizeIrrelevant());
        assertFalse(hu.negativeSizeAllowed());
    }
}
