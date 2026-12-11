// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link TigerEyeMaterials} (zero test references): the shared T127G tiger-eye
 * factory (issue #281) that both tiger-eye batches delegate to. */
class TigerEyeMaterialsTest {
    @Test
    void factoryBuildsTheSharedAlloySemantics() {
        Material material = TigerEyeMaterials.tigerEye("tiger_eye_test", 10, 20, 30);
        assertEquals(MaterialId.gt6Modern("tiger_eye_test"), material.id());
        assertEquals(MaterialKind.ALLOY, material.kind());
        assertTrue(material.elementStats().isEmpty());
        assertEquals(new ThermalProperties(1000, 3000), material.thermalProperties());
        assertEquals(new RgbaColor(10, 20, 30, 200), material.solidColor());
        assertEquals(List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)),
                material.components());
    }

    @Test
    void factoryAppliesTheSharedTagSet() {
        Material material = TigerEyeMaterials.tigerEye("tiger_eye_tags", 1, 2, 3);
        assertEquals(Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
                material.tags());
    }

    @Test
    void factoryKeepsTheGivenRgbButAFixedAlpha() {
        Material first = TigerEyeMaterials.tigerEye("tiger_eye_a", 1, 2, 3);
        Material second = TigerEyeMaterials.tigerEye("tiger_eye_b", 200, 150, 99);
        assertEquals(new RgbaColor(1, 2, 3, 200), first.solidColor());
        assertEquals(new RgbaColor(200, 150, 99, 200), second.solidColor());
    }
}
