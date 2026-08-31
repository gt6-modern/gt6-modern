// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G batch-local warm Jasper slice from the pinned legacy {@code jasper(...)}
 * factory ({@code MT.java} L212/L1401-L1403).
 *
 * <p>The factory contributes {@code SET_GLASS}, alpha 150, the
 * {@code RANDOM_SMALL_GEM_ORE} carrier and the normalized composition
 * {@code SiO2 x2 + Fe x1}. The modern form surface deliberately stays at the
 * minimum already modeled equivalents: ore, dust and decomposable capability.
 * The unported {@code SET_GLASS} shape family is represented by the NeoForge
 * texture catalog's reviewed placeholder policy.</p>
 */
public final class WarmJasperMaterials {
    public static final Material RED = jasper("red_jasper", 200, 80, 80);
    /** Legacy symbol/extra alias {@code Jasper} names the Red Jasper identity. */
    public static final Material JASPER = RED;
    public static final Material OCEAN = jasper("ocean_jasper", 139, 115, 86);
    public static final Material RAINFOREST = jasper("rainforest_jasper", 129, 123, 55);

    private WarmJasperMaterials() {
    }

    public static List<Material> values() {
        return List.of(RED, OCEAN, RAINFOREST);
    }

    private static Material jasper(String path, int red, int green, int blue) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
            new ThermalProperties(1000, 3000),
            new RgbaColor(red, green, blue, 150),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.DECOMPOSABLE
            ),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 2),
                new MaterialComponent(StarterMaterials.IRON_ID, 1)
            )
        );
    }
}
