// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/** Reviewed GT6-owned reagents required by the legacy special ore-washing routes. */
public final class OreProcessingReagentMaterials {
    public static final Material MERCURY = Material.element(
        MaterialId.gt6Modern("mercury"),
        new ElementStats("Hg", 80, 120),
        new ThermalProperties(234, 629),
        new RgbaColor(230, 220, 220, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    public static final Material SODIUM_PERSULFATE = Material.alloy(
        MaterialId.gt6Modern("sodium_persulfate"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(130, 180, 250, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    public static final Material POTASSIUM_PERSULFATE = Material.alloy(
        MaterialId.gt6Modern("potassium_persulfate"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(250, 180, 130, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    public static final Material PYROTHEUM = Material.alloy(
        MaterialId.gt6Modern("pyrotheum"),
        new ThermalProperties(3800, 6400),
        new RgbaColor(255, 200, 60, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MOLTEN, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("coal"), 9),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 9),
            new MaterialComponent(MaterialId.gt6Modern("redstone"), 9),
            new MaterialComponent(MaterialId.gt6Modern("blaze"), 1)
        )
    );

    public static final Material OCTINE = Material.simple(
        MaterialId.gt6Modern("octine"),
        new ThermalProperties(2934, 3634),
        new RgbaColor(255, 128, 32, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    private OreProcessingReagentMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            MERCURY,
            SODIUM_PERSULFATE,
            POTASSIUM_PERSULFATE,
            PYROTHEUM,
            OCTINE
        );
    }
}
