// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class MaterialFormStacksTest {
    @Test
    void createsOnlyCapabilityReviewedVariantsWithStableNamespacedState() {
        var copperIngot = MaterialFormStacks.create(
            MaterialId.gt6Modern("copper"), "ingot", 3
        );

        assertEquals(3, copperIngot.getCount());
        assertEquals(
            "gt6modern:copper",
            copperIngot.get(Gt6DataComponents.MATERIAL_ID.get())
        );
        assertEquals(MaterialId.gt6Modern("copper"), MaterialFormStacks.material(copperIngot));
        assertThrows(IllegalArgumentException.class, () -> MaterialFormStacks.create(
            MaterialId.gt6Modern("water"), "ingot", 1
        ));
    }

    @Test
    void rejectsMalformedPersistentMaterialIdentity() {
        assertEquals(
            "gt6modern:copper",
            Gt6DataComponents.MATERIAL_ID_CODEC
                .parse(JsonOps.INSTANCE, new JsonPrimitive("gt6modern:copper"))
                .result()
                .orElseThrow()
        );
        assertTrue(
            Gt6DataComponents.MATERIAL_ID_CODEC
                .parse(JsonOps.INSTANCE, new JsonPrimitive("not namespaced"))
                .error()
                .isPresent()
        );
    }
}
