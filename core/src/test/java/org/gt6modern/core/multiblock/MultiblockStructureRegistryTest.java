// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MultiblockStructureRegistryTest {

    @Test
    void registerThenLookupById() {
        MultiblockStructureRegistry registry = new MultiblockStructureRegistry();
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        registry.register(def);
        assertEquals(def, registry.byId("coke_oven").orElseThrow());
        assertEquals(1, registry.size());
    }

    @Test
    void unknownIdIsEmpty() {
        MultiblockStructureRegistry registry = new MultiblockStructureRegistry();
        assertTrue(registry.byId("nope").isEmpty());
    }

    @Test
    void duplicateIdsAreRejected() {
        MultiblockStructureRegistry registry = new MultiblockStructureRegistry();
        registry.register(StarterMultiblockStructures.cokeOven());
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(StarterMultiblockStructures.cokeOven()));
    }
}
