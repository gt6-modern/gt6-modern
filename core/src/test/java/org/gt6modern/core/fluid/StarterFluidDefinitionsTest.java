// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StarterFluidDefinitionsTest {
    @Test
    void catalogIsStableNarrowAndDeterministicallyOrdered() {
        assertEquals(
            List.of(
                StarterFluids.DISTILLED_WATER,
                StarterFluids.MOLTEN_BRONZE,
                StarterFluids.MOLTEN_COPPER,
                StarterFluids.MOLTEN_TIN,
                StarterFluids.STEAM,
                StarterFluids.WATER
            ),
            StarterFluidDefinitions.all().stream().map(FluidDefinition::id).toList()
        );
        assertEquals(6, StarterFluidDefinitions.createRegistry().size());
    }

    @Test
    void distilledWaterAndMoltenMetalsCarryInspectedProperties() {
        FluidDefinition distilled = StarterFluidDefinitions.DISTILLED_WATER;
        assertEquals(Set.of("ic2distilledwater"), distilled.legacyNames());
        assertEquals(110, distilled.color().red());
        assertTrue(distilled.hasTag(FluidTags.WATER));
        assertTrue(distilled.hasTag(FluidTags.DISTILLED));

        assertMolten(StarterFluidDefinitions.MOLTEN_COPPER, 1357, "molten.copper");
        assertMolten(StarterFluidDefinitions.MOLTEN_TIN, 505, "molten.tin");
        assertMolten(StarterFluidDefinitions.MOLTEN_BRONZE, 1357, "molten.bronze");
    }

    private static void assertMolten(
        FluidDefinition definition,
        long temperatureKelvin,
        String legacyName
    ) {
        assertEquals(FluidPhase.LIQUID, definition.phase());
        assertEquals(temperatureKelvin, definition.temperatureKelvin());
        assertEquals(Set.of(legacyName), definition.legacyNames());
        assertTrue(definition.hasTag(FluidTags.MOLTEN));
        assertTrue(definition.hasTag(FluidTags.METAL));
    }
}
