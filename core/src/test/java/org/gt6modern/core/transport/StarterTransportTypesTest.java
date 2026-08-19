// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class StarterTransportTypesTest {
    @Test
    void bronzeFluidPipeHasStableFamilyTypeAndMaterialIdentity() {
        TransportType type = StarterTransportTypes.BRONZE_FLUID_PIPE;

        assertEquals("gt6modern:bronze_fluid_pipe", type.toString());
        assertEquals("gt6modern:fluid_pipe", type.familyId().toString());
        assertEquals(StarterMaterials.BRONZE_ID, type.materialId());
    }

    @Test
    void familyIdentityIsIndependentFromConcreteTypeIdentity() {
        assertNotEquals(
            StarterTransportTypes.FLUID_PIPE_FAMILY.value(),
            StarterTransportTypes.BRONZE_FLUID_PIPE.id()
        );
    }

    @Test
    void brassItemPipeIsASeparateStableTransportFamily() {
        TransportType type = StarterTransportTypes.BRASS_ITEM_PIPE;

        assertEquals("gt6modern:brass_item_pipe", type.toString());
        assertEquals("gt6modern:item_pipe", type.familyId().toString());
        assertEquals("gt6modern:brass", type.materialId().toString());
        assertNotEquals(
            StarterTransportTypes.FLUID_PIPE_FAMILY,
            type.familyId()
        );
    }
}
