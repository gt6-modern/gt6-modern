// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * P12-G03 S4 gap 5: the drill-only capability filter must not widen the
 * automation surface of the other {@code MULTIBLOCK_PROCESSOR} machines. The
 * NeoForge registration is per BlockEntity type, so this entry-based predicate
 * is what keeps the Coke Oven's handlers null (D156).
 */
class Gt6MachineCapabilitiesTest {

    @Test
    void onlyTheBedrockDrillExposesTheFamilyHandlers() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        assertTrue(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(
            catalog.get(NamespacedId.parse("gt6modern:machine/multiblock_processor/17999"))
                .orElseThrow()),
            "legacy 17999 owns the RU input, the lubricant tank and the output slot");
        assertFalse(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(
            catalog.get(NamespacedId.parse("gt6modern:machine/multiblock_processor/17000"))
                .orElseThrow()),
            "the coke oven keeps its previous null handlers");
        assertFalse(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(null));
    }
}
