// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class CompleteStoneLayerMaterialConsumptionTest {
    @Test
    void fossilOreCanProduceItsCrushedAndDustForms() {
        var registry = StarterMaterials.createRegistry();
        var bone = registry.get(MaterialId.gt6Modern("bone"));
        assertTrue(bone.isPresent(), "Bone must be usable by the material/form runtime");
        assertTrue(StarterMaterialForms.CRUSHED.supports(bone.orElseThrow()));
        assertTrue(StarterMaterialForms.DUST.supports(bone.orElseThrow()));
    }
}
