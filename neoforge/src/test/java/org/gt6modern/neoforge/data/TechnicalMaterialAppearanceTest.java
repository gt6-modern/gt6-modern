// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class TechnicalMaterialAppearanceTest {
    @Test void actualQuartzTechnicalMaterialUsesExplicitStealLooksTarget() {
        var id = MaterialId.gt6Modern("any/quartz");
        var appearance = CompleteMaterialAppearance.display(id);
        assertEquals("QUARTZ", appearance.textureSet());
        assertEquals(0xffd2d2d2, appearance.argb());
        assertEquals(appearance, CompleteMaterialAppearance.require(id));
        assertEquals("gt6modern:block/material_family/quartz/blocksolid", CompleteMaterialAppearance.smooth(id).baseTexture());
        assertEquals("gt6modern:block/material_family/quartz/molten", CompleteMaterialAppearance.molten(id).baseTexture());
        assertEquals(0xffd2d2d2, CompleteMaterialAppearance.molten(id).argb());
    }

    @Test void actualTungstenTechnicalMaterialUsesExplicitStealLooksTarget() {
        var id = MaterialId.gt6Modern("any/w");
        var appearance = CompleteMaterialAppearance.display(id);
        assertEquals("METALLIC", appearance.textureSet());
        assertEquals(0xff323232, appearance.argb());
        assertEquals(appearance, CompleteMaterialAppearance.require(id));
        assertEquals("gt6modern:block/material_family/metallic/blocksolid", CompleteMaterialAppearance.smooth(id).baseTexture());
        assertEquals("gt6modern:block/material_family/metallic/molten", CompleteMaterialAppearance.molten(id).baseTexture());
        assertEquals(0xff323232, CompleteMaterialAppearance.molten(id).argb());
    }
}
